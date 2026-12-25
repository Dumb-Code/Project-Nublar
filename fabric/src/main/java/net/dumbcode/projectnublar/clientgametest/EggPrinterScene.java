package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.client.printer.EggPrinterScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Egg Printer of the F1.7 playtests: one printer at {@link #MASTER} that faces north, in front
 * of a blue wall and on a blue floor, seen by a spectator with a narrow view. It has no Creative
 * Generator until {@link #placeSource}: a full buffer keeps an idle printer lit, and pays for 50
 * ticks of a print.
 *
 * <p>{@link #load} gives the printer an exact state through its own save data, as a load of the
 * world does, so a scene needs no print of ten minutes. The pose blends are at rest after it.
 */
final class EggPrinterScene {
    static final BlockPos MASTER = ProcessorScene.MASTER;

    /** The printer with its lid shut; the front is at the least z, and the port at the back. */
    static final AABB CLOSED_BOX = new AABB(-0.8125, 0, -0.125, 0.8125, 1.125, 1.0625).move(MASTER);

    /** The printer with its lid 60 degrees up. */
    static final AABB OPEN_BOX = new AABB(-0.8125, 0, -0.125, 0.8125, 2.1, 1.25).move(MASTER);

    /** From the printer to the camera: the front, a little from above. */
    static final Vec3 FRONT = new Vec3(0, 0.15, -1);

    /** The front from above at 45 degrees. */
    static final Vec3 ABOVE = new Vec3(0, 1, -1);

    static final Vec3 BACK = new Vec3(0, 0.05, 1);

    /** The view of the approved dye sheets: from the viewer's right and from above. */
    static final Vec3 SHEET = new Vec3(-0.52, 0.42, -0.74);

    /** The view of the approved ghost egg: less to the side than {@link #SHEET}. */
    static final Vec3 GHOST_VIEW = new Vec3(-0.27, 0.42, -0.87);

    /** Three times the size of a tile of the approved dye sheets. */
    static final WindowSize SHEET_WINDOW =
            new WindowSize(3 * PictureSheet.TILE_WIDTH, 3 * PictureSheet.TILE_HEIGHT, 2);

    /** The sprite of the ghost egg, which only the renderer draws. */
    static final Identifier GHOST_SPRITE = Constants.modLoc("block/egg_printer_ghost");

    /** A texel of the cable port's copper: the recess at the back of the master cell. */
    static final Vec3 PORT_COPPER =
            new Vec3(0.53, 0.53, 0.9375).add(MASTER.getX(), MASTER.getY(), MASTER.getZ());

    /** A texel of the dark frame around the cable port, above the copper. */
    static final Vec3 PORT_FRAME =
            new Vec3(0.47, 0.594, 1).add(MASTER.getX(), MASTER.getY(), MASTER.getZ());

    static final int FULL_ENERGY_FE = 1000;

    /** The ticks of a print with no chip: ten minutes. */
    static final int PRINT_TICKS = PrintRules.runTicks(10);

    private static final int SYNC_TIMEOUT_TICKS = 200;
    private static final int STARTED_TICKS = 5;
    private static final int REST_FROM_TICKS = 15;
    private static final int REST_UNTIL_TICKS = 50;

    /**
     * The most pixels of the printer that may differ by more than {@link Pictures#CHANGE} between
     * the block model and the renderer at rest: the edges of faces, where rounding picks the pixel.
     * A guess until a first run has measured it.
     */
    private static final double MAX_CHANGED_SHARE = 0.02;

    /**
     * The largest mean difference of a pixel's worst channel over the whole printer, of 255. A
     * guess until a first run has measured it. A missing ghost stays below it, so the ghost has a
     * limit of its own.
     */
    private static final double MAX_MEAN_DIFFERENCE = 3;

    /**
     * The part of the ghost egg that shows above the front of the printer, with the lid shut and
     * with it open.
     */
    private static final AABB GHOST_BOX =
            new AABB(-0.19, 0.62, 0.31, 0.19, 0.85, 0.69).move(MASTER);

    /**
     * The largest mean difference over {@link #GHOST_BOX}, of 255. By a calculation from the model
     * and its textures, a ghost drawn twice gives 6.7 or more, a missing one 10 or more, and an
     * equal one that is a pixel off 0.5. A guess until a first run has measured it.
     */
    private static final double MAX_GHOST_DIFFERENCE = 5;

    private static final double WALL_FRONT_Z = -0.125;
    private static final double TEXELS_PER_BLOCK = 16;
    private static final double RIGHT_WALL_LEFT_X = -0.5;
    private static final double LEFT_WALL_LEFT_X = 0.8125;
    private static final int WALL_U = 60;
    private static final int WALL_TOP_PX = 14;
    private static final int RIGHT_WALL_V = 34;
    private static final int LEFT_WALL_V = 54;

    /**
     * The guessed limits that did not hold in the scenes so far, kept until {@link
     * #reportGuessedLimits}. GameTest thread only.
     */
    private static final Map<String, List<String>> overGuessedLimits = new LinkedHashMap<>();

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final ProcessorScene processor;
    final PlayerInput input;
    final ScreenFrames frames;
    private final EggScene pictures;

    /** Builds the studio with the finished printer in it. */
    EggPrinterScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.pictures = new EggScene(context, world);
        this.processor = this.pictures.processor;
        this.input = this.pictures.input;
        this.frames =
                new ScreenFrames(
                        this.processor,
                        MASTER,
                        client -> GeneratorLookClientGameTest.requireInView(client, MASTER));
        this.input.command("gamerule minecraft:advance_time false");
        this.input.command("fill -12 -60 8 20 -48 8 minecraft:light_blue_concrete");
        this.input.gameMode(GameType.SPECTATOR);
        world.getServer()
                .runOnServer(server -> EggPrinterFixtures.place(server.overworld(), MASTER));
        Fixture.waitForMachine(context, MASTER, EggPrinterFixtures.block());
    }

    static EggPrinterBlockEntity printer(BlockGetter level) {
        require(
                level.getBlockEntity(MASTER) instanceof EggPrinterBlockEntity,
                "Missing the Egg Printer at " + MASTER);
        return (EggPrinterBlockEntity) level.getBlockEntity(MASTER);
    }

    /** Sets the window and a narrow view with no hover box and no status panel until restore. */
    Restore studio(WindowSize size) {
        Restore window = this.processor.window(size);
        Restore view = this.pictures.narrowView();
        Restore readouts = this.processor.hideReadouts();
        return () -> {
            readouts.close();
            view.close();
            window.close();
        };
    }

    /** Changes or checks the printer on the server. */
    void change(Consumer<EggPrinterBlockEntity> change) {
        this.world.getServer().runOnServer(server -> change.accept(printer(server.overworld())));
    }

    /** Puts a Creative Generator in the floor below the printer. */
    void placeSource() {
        this.processor.scene.place(MASTER.below(), BlockInit.CREATIVE_GENERATOR.get());
    }

    /** Puts the floor back where the Creative Generator was. */
    void removeSource() {
        this.processor.scene.place(MASTER.below(), Blocks.CONCRETE.pick(DyeColor.LIGHT_BLUE));
    }

    /**
     * Gives the printer this state through its save data, with fixed break rolls for its next
     * prints: a roll below the break chance of 0.10 breaks the egg.
     */
    void load(Contents contents, float... rolls) {
        change(printer -> {
            printer.setItem(EggPrinterMachine.SLOT_SYRINGE, contents.syringe().copy());
            printer.setItem(EggPrinterMachine.SLOT_BONE_MEAL, ItemStack.EMPTY);
            printer.setItem(EggPrinterMachine.SLOT_EGG_OUTPUT, contents.egg().copy());
            printer.setItem(EggPrinterMachine.SLOT_SYRINGE_OUTPUT, ItemStack.EMPTY);
            var registries = printer.getLevel().registryAccess();
            CompoundTag saved = printer.saveWithFullMetadata(registries);
            boolean powered = contents.energyFe() > 0;
            saved.putInt("energy", contents.energyFe());
            saved.putIntArray("task_progress", new int[] {contents.progressTicks()});
            saved.putBoolean("working", false);
            saved.putBoolean("no_power", !powered && contents.progressTicks() > 0);
            saved.putBoolean("powered", powered);
            saved.putInt("unfed_ticks", 0);
            CompoundTag added = saved.getCompoundOrEmpty(Constants.MODID).copy();
            added.putInt("bone_meal", contents.boneMeal());
            contents.dye().save(added);
            saved.put(Constants.MODID, added);
            printer.loadWithComponents(
                    TagValueInput.create(ProblemReporter.DISCARDING, registries, saved));
            require(
                    EggPrinterFixtures.progress(printer) == contents.progressTicks()
                            && printer.boneMeal() == contents.boneMeal()
                            && printer.dye().equals(contents.dye()),
                    "The printer did not load " + contents);
            printer.queueRolls(rolls);
        });
    }

    /** Waits until the client's printer passes the check. */
    void await(Predicate<EggPrinterBlockEntity> ready) {
        this.context.waitFor(
                client ->
                        client.level.getBlockEntity(MASTER) instanceof EggPrinterBlockEntity printer
                                && ready.test(printer),
                SYNC_TIMEOUT_TICKS);
    }

    /**
     * Loads an idle printer and waits until its picture stands still. The block model shows a
     * printer with no dye, and the renderer adds the ghost egg. The renderer draws all of a dyed
     * printer.
     */
    void loadIdle(boolean powered, MachineDye dye) {
        load(Contents.idle(powered).dyed(dye));
        await(printer -> isIdle(printer, powered, dye));
        if (dye.isNone()) {
            awaitBlockModel();
        }
        settleChunks();
    }

    private static boolean isIdle(EggPrinterBlockEntity printer, boolean powered, MachineDye dye) {
        if (printer.isPowered() != powered
                || printer.eggShow() != EggShow.GHOST
                || !printer.dye().equals(dye)
                || !MachineDyeCache.client().dye(MASTER).equals(dye)) {
            return false;
        }
        // The renderer reads live power. Only the still model updates the block's power flag.
        if (!dye.isNone()) {
            return animated(printer);
        }
        return !animated(printer)
                && printer.getBlockState().getValue(MachineBlock.POWERED) == powered;
    }

    /**
     * Waits until the block model alone draws the printer's body. The renderer draws it on for some
     * ticks after the block model has it back.
     */
    void awaitBlockModel() {
        this.context.waitFor(
                client ->
                        !animated(printer(client.level))
                                && !Pictures.rendererDrawsBody(client, MASTER),
                SYNC_TIMEOUT_TICKS);
    }

    /** Loads a print and waits until the client's renderer shows it at work. */
    void loadPrint(EntityType<?> species, int progressTicks, MachineDye dye) {
        load(Contents.print(species, progressTicks).dyed(dye));
        // The first tick after the load pays one tick of the print and starts a new clock.
        await(printer ->
                animated(printer)
                        && printer.eggShow() == EggShow.PRINTING
                        && printer.eggSpecies() == species
                        && printer.clock(EggPrinterMachine.PRINT_TASK).running()
                        && printer.clock(EggPrinterMachine.PRINT_TASK).ticksAtEdge()
                                == progressTicks + 1
                        && printer.dye().equals(dye));
        settleChunks();
    }

    /** Loads a printer with a finished egg on its platform and waits for the open lid. */
    void loadEgg(EntityType<?> species, MachineDye dye) {
        load(Contents.egg(species).dyed(dye));
        await(printer ->
                animated(printer)
                        && printer.eggShow() == EggShow.READY
                        && printer.eggSpecies() == species
                        && printer.lidBlend().active()
                        && printer.dye().equals(dye));
        settleChunks();
    }

    /** Waits until the lid stands still at 60 degrees. */
    void awaitOpenLid() {
        await(printer ->
                animated(printer)
                        && printer.lidBlend().active()
                        && !printer.lidBlend().moving(ClientClock.ticks(printer.getLevel(), 0)));
    }

    /** Returns true when the renderer and not the block model draws the printer. */
    static boolean animated(EggPrinterBlockEntity printer) {
        return printer.getBlockState().getValue(MachineBlock.ANIMATED);
    }

    /** Waits until the client has built the chunk sections again after a block change. */
    void settleChunks() {
        // The change marks the section in a tick; the build is in the queue a frame later.
        this.context.waitTicks(2);
        this.world.getConnection().waitForChunksRender();
        // The queue does not count a section that a worker builds now.
        this.context.waitTicks(2);
    }

    /** Returns the client's clock of the print. */
    RunClock clock() {
        return this.context.computeOnClient(
                client -> printer(client.level).clock(EggPrinterMachine.PRINT_TASK));
    }

    /** Puts the camera at the least distance at which the whole box fits the picture. */
    void look(AABB box, Vec3 direction) {
        this.pictures.look(box, direction);
    }

    /** Saves a picture with no HUD. */
    Path picture(String name) {
        return this.pictures.picture(name);
    }

    /**
     * Saves a picture with no HUD of the frozen world at a client game time. A frozen frame shows
     * the end of the tick, so the renderer's clocks are at {@code shownTime}.
     */
    Path pictureAt(String name, long shownTime) {
        try (Restore _ = hiddenHud()) {
            this.context.runOnClient(client -> {
                ClientTime.set(client.level, shownTime - 1);
                // Show the time once. The clock then keeps it, also when the server's packet with
                // the frozen time comes before the picture.
                ClientClock.now(client.level, 1);
            });
            return this.processor.capture(name);
        }
    }

    /** Hides the HUD, the hand and the block outline until the restore. */
    Restore hiddenHud() {
        setHud(true);
        return () -> setHud(false);
    }

    private void setHud(boolean hidden) {
        this.context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != hidden) {
                client.gui.hud.toggle();
            }
        });
        this.context.waitTick();
    }

    /** Opens the printer's screen from any place in reach, also for a spectator. */
    void openScreen() {
        this.world
                .getServer()
                .runOnServer(server ->
                        Services.PLATFORM.openMenu(
                                this.input.player(), printer(server.overworld()), MASTER));
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitForScreen(EggPrinterScreen.class);
        this.input.parkMouse();
    }

    /**
     * Opens the printer's screen and hides it on this client only, so that the open menu keeps the
     * lid up in a picture of the world. The restore closes the menu.
     */
    Restore openBehindWorld() {
        openScreen();
        return hideOpenScreen();
    }

    /** Hides the current screen for world pictures. Closing the restore closes its menu. */
    Restore hideOpenScreen() {
        Screen open = this.context.computeOnClient(client -> client.gui.screen());
        this.context.runOnClient(client -> client.gui.setScreen(null));
        return () -> {
            this.context.runOnClient(client -> open.onClose());
            this.input.sync();
        };
    }

    /** Keeps every start of one machine sound that the client's sound engine gets. */
    static final class SoundProbe implements SoundEventListener, AutoCloseable {
        private final EggPrinterScene scene;
        private final Identifier soundId;
        private final List<SoundInstance> plays = new ArrayList<>();
        private boolean hears;

        /** Starts to listen; fails when the game has no sound device and so plays no sound. */
        SoundProbe(EggPrinterScene scene, Identifier soundId) {
            this.soundId = soundId;
            this.scene = scene;
            scene.context.runOnClient(client -> {
                client.getSoundManager().addListener(this);
                client.getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1F));
                require(this.hears, "The game started no sound engine");
            });
        }

        @Override
        public void onPlaySound(SoundInstance sound, WeighedSoundEvents event, float range) {
            this.hears = true;
            if (sound.getIdentifier().equals(this.soundId)) {
                this.plays.add(sound);
            }
        }

        /** Returns true while the last matching sound plays. Client thread only. */
        boolean playing(Minecraft client) {
            return !this.plays.isEmpty() && client.getSoundManager().isActive(this.plays.getLast());
        }

        int starts() {
            return this.plays.size();
        }

        @Override
        public void close() {
            this.scene.context.runOnClient(client -> client.getSoundManager().removeListener(this));
        }
    }

    /** Returns the pixels that a box of the world covers in a picture of the present view. */
    PixelBox boxOf(AABB box) {
        return this.context.computeOnClient(client -> {
            double left = Double.MAX_VALUE;
            double top = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            double bottom = -Double.MAX_VALUE;
            for (double x : new double[] {box.minX, box.maxX}) {
                for (double y : new double[] {box.minY, box.maxY}) {
                    for (double z : new double[] {box.minZ, box.maxZ}) {
                        Vec3 pixel = onPicture(client, new Vec3(x, y, z));
                        left = Math.min(left, pixel.x);
                        top = Math.min(top, pixel.y);
                        right = Math.max(right, pixel.x);
                        bottom = Math.max(bottom, pixel.y);
                    }
                }
            }
            PixelBox covered =
                    new PixelBox(
                            (int) Math.floor(left),
                            (int) Math.floor(top),
                            (int) Math.ceil(right),
                            (int) Math.ceil(bottom));
            require(
                    covered.left() >= 0
                            && covered.top() >= 0
                            && covered.right() <= client.getWindow().getWidth()
                            && covered.bottom() <= client.getWindow().getHeight(),
                    "The view cuts the box " + covered);
            return covered;
        });
    }

    private static Vec3 onPicture(Minecraft client, Vec3 point) {
        Vec3 place = client.gameRenderer.projectPointToScreen(point);
        return new Vec3(
                (place.x + 1) / 2 * client.getWindow().getWidth(),
                (1 - place.y) / 2 * client.getWindow().getHeight(),
                0);
    }

    /** Returns the colour that a point of the world has in a picture of the present view. */
    int colourAt(BufferedImage image, Vec3 point) {
        Vec3 pixel = this.context.computeOnClient(client -> onPicture(client, point));
        int x = (int) pixel.x;
        int y = (int) pixel.y;
        require(
                x >= 1 && y >= 1 && x < image.getWidth() - 1 && y < image.getHeight() - 1,
                "The view does not show " + point);
        return PictureSheet.mean(image, x - 1, y - 1, 3);
    }

    /**
     * Returns the middle of a texel of the front of the viewer's left wall: the red screen at u 61
     * to 63 and v 55 to 58, the meters at u 61 and 63 and v 60 to 63.
     */
    static Vec3 leftWall(int u, int v) {
        return wall(LEFT_WALL_LEFT_X, u, v - LEFT_WALL_V);
    }

    /**
     * Returns the middle of a texel of the front of the viewer's right wall: the blue screen at u
     * 60 to 64 and v 35 to 37, the six lamps at u 61 and 63 and v 39, 41 and 43.
     */
    static Vec3 rightWall(int u, int v) {
        return wall(RIGHT_WALL_LEFT_X, u, v - RIGHT_WALL_V);
    }

    private static Vec3 wall(double leftX, int u, int row) {
        // The viewer looks south, so the texture runs from the east to the west.
        return new Vec3(
                        leftX - (u - WALL_U + 0.5) / TEXELS_PER_BLOCK,
                        (WALL_TOP_PX - row - 0.5) / TEXELS_PER_BLOCK,
                        WALL_FRONT_Z)
                .add(MASTER.getX(), MASTER.getY(), MASTER.getZ());
    }

    /**
     * Photographs the idle printer from the front and from above, once as the block model and once
     * drawn by the renderer at rest, each two with one camera, and compares each two ({@link
     * #compare}). The renderer always draws a dyed printer, so there the first picture is the
     * renderer's own before any work.
     *
     * <p>The renderer at rest: a print starts, its syringe is taken out after {@value
     * #STARTED_TICKS} ticks, and from {@value #REST_FROM_TICKS} to {@value #REST_UNTIL_TICKS} ticks
     * after that the renderer still draws the printer with its lid shut, its needle in the middle
     * and its platform up. The two pictures are taken in the stopped world of the first of these
     * ticks, and the checks run again at the last. Saves {@code <prefix>_block_<view>} ({@code
     * <prefix>_idle_<view>} of a dyed printer), {@code <prefix>_renderer_<view>} and both beside
     * each other as {@code <prefix>_pair_<view>}.
     */
    void comparePair(String prefix, MachineDye dye) {
        loadIdle(true, dye);
        List<View> views = List.of(new View("front", FRONT), new View("above", ABOVE));
        List<Path> idle = new ArrayList<>();
        for (View view : views) {
            look(CLOSED_BOX, view.direction());
            if (dye.isNone()) {
                this.context.runOnClient(EggPrinterScene::requireBlockModel);
            } else {
                this.context.runOnClient(EggPrinterScene::requireRendererAtRest);
            }
            String drawer = dye.isNone() ? "_block_" : "_idle_";
            idle.add(picture(prefix + drawer + view.name()));
        }
        long stopped = startAndStopPrint();
        this.world
                .getServer()
                .waitFor(server -> server.overworld().getGameTime() >= stopped + REST_FROM_TICKS);
        try (Restore _ = this.frames.freeze()) {
            for (int i = 0; i < views.size(); i++) {
                View view = views.get(i);
                look(CLOSED_BOX, view.direction());
                this.context.runOnClient(EggPrinterScene::requireRendererAtRest);
                Path renderer = picture(prefix + "_renderer_" + view.name());
                PictureSheet.beside(
                        renderer,
                        prefix + "_pair_" + view.name(),
                        Pictures.read(idle.get(i)),
                        Pictures.read(renderer));
                compare(prefix + " " + view.name(), idle.get(i), renderer);
            }
            int left = (int) (stopped + REST_UNTIL_TICKS - this.frames.gameTime());
            require(left > 0, "The pair pictures began " + -left + " ticks too late");
            this.frames.step(left);
            this.context.runOnClient(EggPrinterScene::requireRendererAtRest);
        }
        if (dye.isNone()) {
            awaitBlockModel();
        }
        settleChunks();
    }

    /** Starts a print, takes its syringe out and returns the game time of that. */
    private long startAndStopPrint() {
        change(printer ->
                printer.setItem(
                        EggPrinterMachine.SLOT_SYRINGE,
                        EggPrinterMachine.embryoSyringe(EntityInit.GALLIMIMUS.get())));
        var server = this.world.getServer();
        server.waitFor(
                s -> EggPrinterFixtures.progress(printer(s.overworld())) >= STARTED_TICKS,
                SYNC_TIMEOUT_TICKS);
        return server.computeOnServer(s -> {
            ServerLevel level = s.overworld();
            EggPrinterBlockEntity printer = printer(level);
            printer.setItem(EggPrinterMachine.SLOT_SYRINGE, ItemStack.EMPTY);
            require(EggPrinterFixtures.progress(printer) == 0, "The print goes on with no syringe");
            return level.getGameTime();
        });
    }

    /**
     * Requires that the block model alone draws the printer's body, with no egg of its own, and
     * that the renderer draws the ghost egg and nothing else. Client thread.
     */
    static void requireBlockModel(Minecraft client) {
        require(
                !animated(printer(client.level)) && !Pictures.rendererDrawsBody(client, MASTER),
                "The renderer still draws the idle printer");
        require(
                !GeneratorLookClientGameTest.requireTexturedModel(client, MASTER)
                        .contains(GHOST_SPRITE),
                "The idle block model has a ghost egg of its own beside the renderer's");
        Set<Identifier> egg = Pictures.submittedItemSprites(client, MASTER);
        require(
                egg.equals(Set.of(GHOST_SPRITE)),
                "The renderer draws " + egg + " on the idle block model, not the ghost egg");
    }

    /** Returns the number of faces of the ghost egg; fails when anything else shows. */
    static int ghostFaces(Minecraft client) {
        Set<Identifier> egg = Pictures.submittedItemSprites(client, MASTER);
        require(
                egg.equals(Set.of(GHOST_SPRITE)),
                "The renderer draws " + egg + " in place of the ghost egg");
        return Pictures.submittedItemFaces(client, MASTER);
    }

    /** Requires that the renderer draws the printer at rest, with the ghost. Client thread. */
    static void requireRendererAtRest(Minecraft client) {
        EggPrinterBlockEntity printer = printer(client.level);
        long now = client.level.getGameTime();
        require(
                animated(printer) && Pictures.rendererDrawsBody(client, MASTER),
                "The renderer stopped before the end of the working look");
        require(
                printer.eggShow() == EggShow.GHOST
                        && !printer.clock(EggPrinterMachine.PRINT_TASK).running(),
                "The printer still prints: " + printer.eggShow());
        require(
                !printer.platformBlend().active()
                        && !printer.platformBlend().moving(now)
                        && !printer.needleBlend().active()
                        && !printer.needleBlend().moving(now)
                        && !printer.lidBlend().active()
                        && !printer.lidBlend().moving(now),
                "The platform, the needle or the lid is not at rest");
        Set<Identifier> egg = Pictures.submittedItemSprites(client, MASTER);
        require(
                egg.equals(Set.of(GHOST_SPRITE)),
                "The renderer at rest draws " + egg + " in place of the ghost egg");
    }

    /** Checks that two pictures of the present view show the same printer with one ghost egg. */
    void compare(String what, Path first, Path second) {
        BufferedImage one = Pictures.read(first);
        BufferedImage two = Pictures.read(second);
        Difference printer = Difference.of(one, two, boxOf(CLOSED_BOX));
        Difference ghost = Difference.of(one, two, boxOf(GHOST_BOX));
        String measured =
                String.format(
                        Locale.ROOT,
                        "%s: %s, limits %.0f %% and %.0f; at the ghost egg %s, limit of the mean"
                                + " %.0f; %s against %s",
                        what,
                        printer,
                        MAX_CHANGED_SHARE * 100,
                        MAX_MEAN_DIFFERENCE,
                        ghost,
                        MAX_GHOST_DIFFERENCE,
                        first.getFileName(),
                        second.getFileName());
        Constants.LOG.info("Egg Printer pictures, {}", measured);
        checkGuessedLimit(
                printer.changedShare() <= MAX_CHANGED_SHARE
                        && printer.mean() <= MAX_MEAN_DIFFERENCE
                        && ghost.mean() <= MAX_GHOST_DIFFERENCE,
                measured);
    }

    /**
     * Keeps a failure when a picture breaks a limit that is a guess, and lets the run go on, so
     * that one run gives every picture and every measured value of all scenes.
     *
     * @param holds true when the limit holds
     * @param measured the measured value and its limit
     */
    static void checkGuessedLimit(boolean holds, String measured) {
        checkGuessedLimit("Egg Printer", holds, measured);
    }

    /** Keeps the scene name in both the immediate log and the end-of-run failure. */
    static void checkGuessedLimit(String scene, boolean holds, String measured) {
        if (!holds) {
            Constants.LOG.error("{}, over a limit that is a guess: {}", scene, measured);
            overGuessedLimits.computeIfAbsent(scene, unused -> new ArrayList<>()).add(measured);
        }
    }

    /**
     * Fails with every kept failure of all scenes, and forgets them. Only the last entrypoint of
     * the printer's scenes calls it, also when it is not selected itself.
     */
    static void reportGuessedLimits() {
        if (overGuessedLimits.isEmpty()) {
            return;
        }
        List<String> failures = new ArrayList<>();
        for (var entry : overGuessedLimits.entrySet()) {
            String label =
                    entry.getKey().equals("Egg Printer")
                            ? "Over a limit that is a guess; look at the pictures before you blame the printer: "
                            : entry.getKey() + ", over a limit that is a guess: ";
            failures.add(label + String.join("; ", entry.getValue()));
        }
        overGuessedLimits.clear();
        throw new IllegalStateException(String.join("\n", failures));
    }

    /**
     * What a printer holds.
     *
     * @param energyFe the stored energy
     * @param progressTicks the paid ticks of the print; 0 for none
     * @param syringe the syringe in the input slot, or an empty stack
     * @param boneMeal the bone meal in the gauge
     * @param egg the stack in the egg slot, or an empty stack
     * @param dye the two colours
     */
    record Contents(
            int energyFe,
            int progressTicks,
            ItemStack syringe,
            int boneMeal,
            ItemStack egg,
            MachineDye dye) {
        /** Returns a printer with a full gauge and no syringe. */
        static Contents idle(boolean powered) {
            return new Contents(
                    powered ? FULL_ENERGY_FE : 0,
                    0,
                    ItemStack.EMPTY,
                    PrintRules.GAUGE_UNITS,
                    ItemStack.EMPTY,
                    MachineDye.NONE);
        }

        /** Returns a printer in the middle of a print. */
        static Contents print(EntityType<?> species, int progressTicks) {
            return new Contents(
                    FULL_ENERGY_FE,
                    progressTicks,
                    EggPrinterMachine.embryoSyringe(species),
                    PrintRules.GAUGE_UNITS,
                    ItemStack.EMPTY,
                    MachineDye.NONE);
        }

        /** Returns a printer with a finished egg in its egg slot. */
        static Contents egg(EntityType<?> species) {
            ItemStack egg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
            DefaultBase.cleanGenome(species).saveTo(egg);
            return new Contents(FULL_ENERGY_FE, 0, ItemStack.EMPTY, 0, egg, MachineDye.NONE);
        }

        /** Returns the same contents in a printer of these colours. */
        Contents dyed(MachineDye colours) {
            return new Contents(
                    this.energyFe,
                    this.progressTicks,
                    this.syringe,
                    this.boneMeal,
                    this.egg,
                    colours);
        }
    }

    /**
     * How two pictures differ in a box.
     *
     * @param changedShare the share of the pixels, 0 to 1, that differ by more than {@link
     *     Pictures#CHANGE}
     * @param mean the mean over the pixels of the largest channel difference, of 255
     */
    record Difference(double changedShare, double mean) {
        static Difference of(BufferedImage first, BufferedImage second, PixelBox box) {
            require(box.area() > 0, "Nothing to compare in " + box);
            int changed = 0;
            long total = 0;
            for (int y = box.top(); y < box.bottom(); y++) {
                for (int x = box.left(); x < box.right(); x++) {
                    int largest = distance(first.getRGB(x, y), second.getRGB(x, y));
                    total += largest;
                    if (largest > Pictures.CHANGE) {
                        changed++;
                    }
                }
            }
            return new Difference((double) changed / box.area(), (double) total / box.area());
        }

        /** Returns the largest difference of the red, green and blue of two colours. */
        static int distance(int first, int second) {
            int largest = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int channel = ((first >> shift) & 0xFF) - ((second >> shift) & 0xFF);
                largest = Math.max(largest, Math.abs(channel));
            }
            return largest;
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "%.2f %% of the pixels changed, mean difference %.2f of 255",
                    this.changedShare * 100,
                    this.mean);
        }
    }

    /**
     * A camera direction with a name for its pictures.
     *
     * @param name the end of the picture names
     * @param direction from the printer to the camera
     */
    private record View(String name, Vec3 direction) {}
}
