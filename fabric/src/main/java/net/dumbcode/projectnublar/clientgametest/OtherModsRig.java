package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.mixin.client.gametest.input.MouseHandlerAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * The flat stage of the scenes that play other mods beside Project Nublar. It runs each part on a
 * cleared stage, only when its mod is there, and keeps each failure for the end. GameTest thread
 * only: each method schedules its own work on the client or the server.
 */
final class OtherModsRig {
    /** The system property that names the group of mods of this run. */
    static final String PROPERTY = "nublar.clientgametest.compat";

    /** The first cell of the block under test, on the floor. */
    static final BlockPos SPOT = new BlockPos(4, -60, 0);

    /** Two free places, each 12 blocks from every other place. */
    static final BlockPos FREE = SPOT.east(12);

    static final BlockPos SECOND_FREE = FREE.north(12);

    /** The window of the pictures with a HUD or a screen. Overlay mods get room at both sides. */
    static final WindowSize WINDOW = new WindowSize(1290, 1080, 3);

    /** From here a player opens a screen. */
    static final double USE_BLOCKS = 2.5;

    /** How long a mod may take to answer a click: some click the slots one by one with a timer. */
    static final int ANSWER_TICKS = 20;

    /** The start of each line that these scenes write to the log. */
    static final String PREFIX = "[MODS] ";

    private static final String NO_GROUP = "none";
    private static final String FAILED = "FAILED";
    private static final String GROUP_PATTERN = "[a-z0-9_-]+";
    private static final BlockPos STAGE_FIRST = new BlockPos(-14, -60, -18);
    private static final BlockPos STAGE_LAST = new BlockPos(26, -51, 16);
    private static final Vec3 HOME = new Vec3(4.5, -60, -9.5);
    private static final int TIMEOUT_TICKS = 200;
    private static final int PAST_THE_POINT = 2;
    private static final int FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final ProcessorScene scene;
    final PlayerInput input;
    final AnimalScene animals;
    private final String value;
    private final OtherModsLog log;
    private final Map<String, String> outcomes = new LinkedHashMap<>();
    private final List<String> problems = new ArrayList<>();
    private final List<String> findings = new ArrayList<>();

    /** Keeps the failures of the scene and reads the errors of the log after each part. */
    OtherModsRig(ClientGameTestContext context, TestSingleplayerContext world, OtherModsLog log) {
        this.context = context;
        this.world = world;
        this.log = log;
        this.value = groupName();
        this.scene = new ProcessorScene(context, world);
        this.input = new PlayerInput(context, world);
        this.animals = new AnimalScene(context, world);
        note("mods beside Nublar: group {}", this.value);
    }

    /**
     * Returns the name of the group of mods of this run.
     *
     * @throws IllegalArgumentException when the name does not fit in a picture name
     */
    static String groupName() {
        String group = System.getProperty(PROPERTY, "");
        if (group.isBlank()) {
            return NO_GROUP;
        }
        if (!group.matches(GROUP_PATTERN)) {
            throw new IllegalArgumentException(
                    PROPERTY + "=" + group + " must match " + GROUP_PATTERN);
        }
        return group;
    }

    static boolean isLoaded(String mod) {
        return FabricLoader.getInstance().isModLoaded(mod);
    }

    // The parts.

    /** Writes a line to the log with the prefix of these scenes. */
    static void note(String text, Object... values) {
        Constants.LOG.info(PREFIX + text, values);
    }

    /** Keeps a problem of the running part, which goes on. */
    void check(boolean passed, String problem) {
        if (!passed) {
            note("problem: {}", problem);
            this.problems.add(problem);
        }
    }

    /** Adds a fact to the outcome line of the running part. It does not fail the part. */
    void finding(String fact) {
        this.findings.add(fact);
    }

    /** Runs a part on a cleared stage when one of its mods is there. */
    void part(List<String> mods, String name, Runnable body) {
        List<String> loaded = mods.stream().filter(OtherModsRig::isLoaded).toList();
        if (loaded.isEmpty()) {
            finish(String.join("+", mods) + " " + name, "not installed");
            return;
        }
        run(String.join("+", loaded) + " " + name, body);
    }

    /** Runs a part that needs no other mod. */
    void part(String name, Runnable body) {
        run(name, body);
    }

    private void run(String name, Runnable body) {
        this.problems.clear();
        this.findings.clear();
        note("{} starts", name);
        try {
            reset();
            body.run();
        } catch (RuntimeException | AssertionError failure) {
            // The other parts still have to run; the caller fails the scene at the end.
            Constants.LOG.error(PREFIX + "{} with the trace", name, failure);
            this.problems.add(String.valueOf(failure.getMessage()));
        }
        logErrors(name);
        String outcome = "ok";
        if (!this.problems.isEmpty()) {
            outcome = FAILED + " " + String.join("; ", this.problems).replace('\n', ' ');
        }
        if (!this.findings.isEmpty()) {
            outcome += "; finding: " + String.join("; ", this.findings);
        }
        finish(name, outcome);
    }

    private void finish(String name, String outcome) {
        note("{} {}", name, outcome);
        this.outcomes.put(name, outcome);
    }

    /** Writes the errors of the log since the last call; one that names Nublar is a problem. */
    void logErrors(String name) {
        for (OtherModsLog.Entry entry : this.log.drain()) {
            note("{} log: {}", name, entry.text().replace('\n', ' '));
            if (entry.isNublarError()) {
                this.problems.add("an error names Nublar: " + entry.text());
            }
        }
    }

    /** Logs the outcome of each part again, in one place, and returns the failed ones. */
    List<String> failures() {
        List<String> failed = new ArrayList<>();
        this.outcomes.forEach((name, outcome) -> {
            note("result {} {}", name, outcome);
            if (outcome.startsWith(FAILED)) {
                failed.add(name + ": " + outcome);
            }
        });
        return List.copyOf(failed);
    }

    /**
     * Fails the scene when a part of it failed.
     *
     * @throws IllegalStateException with each failure
     */
    static void requireNone(List<String> failures) {
        if (!failures.isEmpty()) {
            throw new IllegalStateException(
                    "Other mods \"" + groupName() + "\": " + String.join("\n", failures));
        }
    }

    // The stage.

    private void reset() {
        this.input.command("tick unfreeze");
        closeScreens();
        if (isLoaded("carryon")) {
            this.input.command("carryon clear @p");
        }
        this.input.command("effect clear @p");
        this.input.command("time set noon");
        this.input.gameMode(GameType.SPECTATOR);
        this.input.stand(HOME, Vec3.atCenterOf(SPOT));
        runOnServer(OtherModsRig::clear);
        this.input.give(Map.of());
        this.input.gameMode(GameType.SURVIVAL);
        this.input.sync();
        this.world.getConnection().waitForChunksRender();
        clearChat();
    }

    private static void clear(ServerLevel level) {
        var air = Blocks.AIR.defaultBlockState();
        var floor = Blocks.SMOOTH_STONE.defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(STAGE_FIRST, STAGE_LAST)) {
            if (!level.getBlockState(pos).isAir()) {
                level.setBlock(pos, air, FLAGS);
            }
        }
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        STAGE_FIRST.below(), STAGE_LAST.atY(STAGE_FIRST.getY() - 1))) {
            if (!level.getBlockState(pos).equals(floor)) {
                level.setBlock(pos, floor, FLAGS);
            }
        }
        List<Entity> entities = new ArrayList<>();
        level.getAllEntities().forEach(entities::add);
        for (Entity entity : entities) {
            if (!(entity instanceof Player)) {
                entity.discard();
            }
        }
    }

    /** Closes the open screens, also the ones that another mod opened. */
    void closeScreens() {
        for (int tries = 0; tries < 5 && !screenName().isEmpty(); tries++) {
            this.context.runOnClient(client -> client.gui.screen().onClose());
            this.context.waitTicks(2);
        }
        this.context.runOnClient(client -> client.gui.setScreen(null));
        this.input.sync();
    }

    /** Returns the class name of the open screen, or an empty text. */
    String screenName() {
        return this.context.computeOnClient(client ->
                client.gui.screen() == null ? "" : client.gui.screen().getClass().getName());
    }

    /** Returns true when the class of the open screen has this simple name. Client thread only. */
    static boolean isScreen(Minecraft client, String simpleName) {
        return client.gui.screen() != null
                && client.gui.screen().getClass().getSimpleName().equals(simpleName);
    }

    /** Places a block at a place, empty or filled, and waits for the client to have it. */
    void place(OtherModsThing thing, BlockPos pos, boolean isFilled) {
        runOnServer(level -> {
            thing.place(level, pos);
            if (isFilled) {
                thing.fill(level, pos);
            }
        });
        this.input.sync();
        this.context.waitFor(client -> client.level.getBlockState(pos).is(thing.block()));
        this.context.waitTicks(ANSWER_TICKS);
        this.world.getConnection().waitForChunksRender();
    }

    /** Puts a Creative Generator in the floor below a machine. */
    void power(BlockPos master) {
        runOnServer(level ->
                level.setBlockAndUpdate(
                        master.below(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState()));
    }

    /** Runs work on the server thread with the overworld and returns its result. */
    <T> T onServer(Function<ServerLevel, T> work) {
        return this.world.getServer().computeOnServer(server -> work.apply(server.overworld()));
    }

    void runOnServer(Consumer<ServerLevel> work) {
        this.world.getServer().runOnServer(server -> work.accept(server.overworld()));
    }

    /** Counts the items on the ground by their id. */
    Map<String, Integer> loose() {
        return onServer(level -> {
            Map<String, Integer> found = new TreeMap<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof ItemEntity item) {
                    OtherModsThing.add(found, item.getItem());
                }
            }
            return found;
        });
    }

    /** Counts the items that the player has in the inventory and at the mouse. */
    Map<String, Integer> held() {
        return onServer(level -> {
            Map<String, Integer> found = new TreeMap<>();
            Inventory inventory = this.input.player().getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                OtherModsThing.add(found, inventory.getItem(slot));
            }
            OtherModsThing.add(found, this.input.player().containerMenu.getCarried());
            return found;
        });
    }

    /** Returns the sum of counts. */
    @SafeVarargs
    static Map<String, Integer> sum(Map<String, Integer> first, Map<String, Integer>... more) {
        Map<String, Integer> total = new TreeMap<>(first);
        for (Map<String, Integer> counts : more) {
            counts.forEach((id, count) -> total.merge(id, count, Integer::sum));
        }
        return total;
    }

    /** Returns what the first count has more than the second one. */
    static Map<String, Integer> missing(Map<String, Integer> before, Map<String, Integer> after) {
        Map<String, Integer> lost = new TreeMap<>();
        before.forEach((id, count) -> {
            int left = after.getOrDefault(id, 0);
            if (left < count) {
                lost.put(id, count - left);
            }
        });
        return lost;
    }

    // The crosshair.

    /**
     * Stands the player on the floor this many blocks from the middle of a cell, on the first side
     * from which the crosshair can meet the cell, and turns the eyes to it.
     */
    void aim(BlockPos cell, double blocks) {
        Aim aim =
                this.context
                        .computeOnClient(client -> findAim(client, cell, blocks))
                        .orElseThrow(() ->
                                new IllegalStateException(
                                        "No side shows the cell at " + cell.toShortString()));
        this.input.aim(aim.feet(), aim.target(), hit -> hit.getBlockPos().equals(cell));
    }

    /** Returns true when a player on the floor can point at the cell from this distance. */
    boolean canAim(BlockPos cell, double blocks) {
        return this.context.computeOnClient(client -> findAim(client, cell, blocks).isPresent());
    }

    private static Optional<Aim> findAim(Minecraft client, BlockPos cell, double blocks) {
        List<Vec3> points = new ArrayList<>();
        for (AABB box : client.level.getBlockState(cell).getShape(client.level, cell).toAabbs()) {
            Vec3 centre = box.move(cell).getCenter();
            points.add(centre);
            for (Direction face : Direction.values()) {
                double half = box.getSize() / 2;
                Vec3 onFace = centre.relative(face, Math.min(half, sizeOn(box, face) / 2));
                points.add(onFace);
            }
        }
        for (Direction side :
                List.of(Direction.NORTH, Direction.WEST, Direction.EAST, Direction.SOUTH)) {
            Vec3 middle = Vec3.atBottomCenterOf(cell);
            Vec3 feet = new Vec3(middle.x, SPOT.getY(), middle.z).relative(side, blocks);
            AABB body =
                    client.player.getBoundingBox().move(feet.subtract(client.player.position()));
            if (!client.level.noCollision(client.player, body.deflate(0.01))) {
                continue;
            }
            Vec3 eyes = feet.add(0, client.player.getEyeHeight(), 0);
            for (Vec3 point : points) {
                if (meets(client, eyes, point, cell)) {
                    return Optional.of(new Aim(feet, point));
                }
            }
        }
        return Optional.empty();
    }

    private static double sizeOn(AABB box, Direction face) {
        return switch (face.getAxis()) {
            case X -> box.getXsize();
            case Y -> box.getYsize();
            case Z -> box.getZsize();
        };
    }

    private static boolean meets(Minecraft client, Vec3 eyes, Vec3 point, BlockPos cell) {
        Vec3 end = eyes.add(point.subtract(eyes).scale(PAST_THE_POINT));
        BlockHitResult hit =
                client.level.clip(
                        new ClipContext(
                                eyes,
                                end,
                                ClipContext.Block.OUTLINE,
                                ClipContext.Fluid.NONE,
                                client.player));
        return hit.getBlockPos().equals(cell);
    }

    /** Presses the right mouse button at the crosshair and waits for both sides. */
    void use() {
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
        this.input.sync();
    }

    /** Opens the screen of a block with a right click in the world. */
    void open(OtherModsThing thing, BlockPos pos) {
        aim(firstShown(thing, pos), USE_BLOCKS);
        use();
        this.context.waitFor(
                client ->
                        client.gui.screen() instanceof AbstractContainerScreen<?>
                                && client.player.containerMenu != client.player.inventoryMenu,
                TIMEOUT_TICKS);
        this.input.parkMouse();
        // A mod adds its buttons and its list in the first frames of a screen.
        this.context.waitTicks(ANSWER_TICKS);
    }

    /** Returns the first cell of a block that a player on the floor can point at. */
    BlockPos firstShown(OtherModsThing thing, BlockPos pos) {
        return this.context.computeOnClient(client -> {
            for (BlockPos cell : thing.cells(client.level, pos)) {
                if (findAim(client, cell, USE_BLOCKS).isPresent()) {
                    return cell;
                }
            }
            throw new IllegalStateException("No side shows the " + thing.label() + " at " + pos);
        });
    }

    /** Holds the left mouse button on a cell until the client has no block there. */
    void mine(BlockPos cell, double blocks) {
        aim(cell, blocks);
        this.context.runOnClient(client -> client.mouseHandler.grabMouse());
        // The grab blocks the attack until a tick with no button down.
        this.context.waitTicks(2);
        this.context.runOnClient(client ->
                require(client.mouseHandler.isMouseGrabbed(), "The world does not have the mouse"));
        this.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        try {
            this.context.waitFor(client -> client.level.getBlockState(cell).isAir(), TIMEOUT_TICKS);
        } finally {
            this.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        }
        this.input.sync();
    }

    // The mouse on a screen.

    /**
     * Moves the mouse over every place of the window in steps, with no tick between, and returns
     * what the probe finds at each place.
     */
    <T> Map<GuiPoint, T> sweep(int step, Function<Minecraft, Optional<T>> probe) {
        Map<GuiPoint, T> found =
                this.context.computeOnClient(client -> {
                    Map<GuiPoint, T> hits = new LinkedHashMap<>();
                    var window = client.getWindow();
                    for (int y = step / 2; y < window.getGuiScaledHeight(); y += step) {
                        for (int x = step / 2; x < window.getGuiScaledWidth(); x += step) {
                            moveMouse(client, x, y);
                            GuiPoint place = new GuiPoint(x, y);
                            probe.apply(client).ifPresent(hit -> hits.put(place, hit));
                        }
                    }
                    return hits;
                });
        this.input.parkMouse();
        return found;
    }

    private static void moveMouse(Minecraft client, int x, int y) {
        var window = client.getWindow();
        double scale = (double) window.getScreenWidth() / window.getGuiScaledWidth();
        ((MouseHandlerAccessor) client.mouseHandler)
                .invokeOnMove(window.handle(), x * scale, y * scale);
    }

    /** Clicks a place in GUI pixels with the left button and waits for the answer of a mod. */
    void click(GuiPoint point) {
        this.input.pointAtGui(point.x(), point.y());
        this.context.waitTicks(2);
        this.context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        this.input.sync();
        this.context.waitTicks(ANSWER_TICKS);
    }

    /** Returns the panel of the open container screen in GUI pixels. */
    Panel panel() {
        return this.context.computeOnClient(client -> {
            require(
                    client.gui.screen() instanceof AbstractContainerScreen<?>,
                    "No container screen is open: " + client.gui.screen());
            var screen = (AbstractContainerScreen<?>) client.gui.screen();
            GuiPoint corner = PlayerInput.corner(screen);
            return new Panel(
                    corner.x(),
                    corner.y(),
                    (int) OtherModsApi.read(screen, "imageWidth"),
                    (int) OtherModsApi.read(screen, "imageHeight"));
        });
    }

    // The pictures.

    /** Returns the full name of a picture. */
    String name(String what) {
        return "f18_m_" + this.value + "_" + what;
    }

    void clearChat() {
        this.context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
    }

    /** Saves a picture of the window as the player sees it. */
    Path picture(String what) {
        clearChat();
        return this.scene.capture(name(what));
    }

    /** Sets the window until the restore. */
    Restore window(WindowSize size) {
        return this.scene.window(size);
    }

    /** Hides the HUD, the hand and the block outline until the restore. */
    Restore hiddenHud() {
        setHudHidden(true);
        return () -> setHudHidden(false);
    }

    private void setHudHidden(boolean isHidden) {
        this.context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != isHidden) {
                client.gui.hud.toggle();
            }
        });
        this.context.waitTicks(2);
    }

    /** Returns the colour that a point of the world has in a picture of the present view. */
    int colourAt(BufferedImage image, Vec3 point) {
        Vec3 pixel =
                this.context.computeOnClient(client -> EggPrinterScene.onPicture(client, point));
        int x = (int) pixel.x;
        int y = (int) pixel.y;
        require(
                x >= 1 && y >= 1 && x < image.getWidth() - 1 && y < image.getHeight() - 1,
                "The view does not show " + point);
        return PictureSheet.mean(image, x, y, 1);
    }

    private record Aim(Vec3 feet, Vec3 target) {}

    /**
     * A panel in GUI pixels.
     *
     * @param left pixels from the left edge of the window
     * @param top pixels from the top edge of the window
     * @param width the width of the panel
     * @param height the height of the panel
     */
    record Panel(int left, int top, int width, int height) {
        boolean contains(GuiPoint point) {
            return point.x() >= this.left
                    && point.x() < this.left + this.width
                    && point.y() >= this.top
                    && point.y() < this.top + this.height;
        }

        GuiPoint middle() {
            return new GuiPoint(this.left + this.width / 2, this.top + this.height / 2);
        }

        /** Returns the part that the two share; only for two that meet. */
        Panel shared(Panel other) {
            int x = Math.max(this.left, other.left);
            int y = Math.max(this.top, other.top);
            return new Panel(
                    x,
                    y,
                    Math.min(this.left + this.width, other.left + other.width) - x,
                    Math.min(this.top + this.height, other.top + other.height) - y);
        }

        /** Returns true when the two share a pixel. */
        boolean meets(Panel other) {
            return this.left < other.left + other.width
                    && other.left < this.left + this.width
                    && this.top < other.top + other.height
                    && other.top < this.top + this.height;
        }
    }
}
