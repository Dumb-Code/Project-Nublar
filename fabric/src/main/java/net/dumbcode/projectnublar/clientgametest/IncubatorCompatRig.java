package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.ORIGIN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.TIMEOUT;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The stage of {@link IncubatorCompatClientGameTest}: it runs each step on a new Incubator, keeps a
 * failure for the end, names the pictures after the group of mods that the run loads and counts
 * every item on the stage. GameTest thread only: each method schedules its own work on the client
 * or the server.
 */
final class IncubatorCompatRig {
    /** The system property that names the group of mods beside Project Nublar. */
    static final String PROPERTY = "nublar.clientgametest.compat";

    /** The window of the pictures with a screen or a HUD. Overlay mods get room at both sides. */
    static final WindowSize SCREEN_WINDOW = new WindowSize(1290, 1080, 3);

    private static final String NO_GROUP = "none";
    private static final String GROUP_PATTERN = "[a-z0-9_-]+";

    /**
     * Each module of Fabric API has this key in its metadata; other {@code fabric-} mods lack it.
     */
    private static final String FABRIC_API_MODULE = "fabric-api:module-lifecycle";

    /** The game, the loader and what Project Nublar needs in every run, by mod id. */
    private static final Set<String> OWN_MODS =
            Set.of(
                    "java",
                    "minecraft",
                    "fabricloader",
                    "fabric-api",
                    "projectnublar",
                    "geckolib",
                    "smartbrainlib",
                    "balm",
                    "balm-fabric",
                    "architectury",
                    "forgeconfigapiport",
                    "team_reborn_energy");

    private static final int STAGE_BLOCKS = 9;
    private static final int STAGE_HEIGHT_BLOCKS = 5;
    private static final double STAND_OFF_BLOCKS = 3;

    /** The server value of the angle by which an egg rocks now and then. */
    private static final String WOBBLE_DEGREES = "incubation.egg_wobble_degrees";

    final String group;
    final EggPrinterScene scene;
    final ClientGameTestContext context;
    final PlayerInput input;
    private final Map<String, String> outcomes = new LinkedHashMap<>();
    private final List<String> failures = new ArrayList<>();

    IncubatorCompatRig(EggPrinterScene scene, String group) {
        this.scene = scene;
        this.group = group;
        this.context = scene.context;
        this.input = scene.input;
        this.input.command("gamerule minecraft:advance_weather false");
        this.input.command("gamerule minecraft:spawn_mobs false");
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

    /** Logs the id and the version of each mod that a run of this mod alone does not load. */
    static void logMods(String group) {
        int others = 0;
        for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
            if (isOther(mod)) {
                others++;
                var metadata = mod.getMetadata();
                Constants.LOG.info(
                        "[F18] compat {} mod {} {}",
                        group,
                        metadata.getId(),
                        metadata.getVersion().getFriendlyString());
            }
        }
        Constants.LOG.info("[F18] compat {} has {} other mods", group, others);
    }

    private static boolean isOther(ModContainer mod) {
        var metadata = mod.getMetadata();
        if (OWN_MODS.contains(metadata.getId())
                || metadata.containsCustomValue(FABRIC_API_MODULE)) {
            return false;
        }
        // A library inside another mod goes with that mod.
        return mod.getContainingMod().map(IncubatorCompatRig::isOther).orElse(true);
    }

    // The steps.

    /** Runs a step on a new Incubator at noon. A failure waits for {@link #report}. */
    void step(String name, Runnable body) {
        String outcome = "ok";
        try {
            resetStage();
            body.run();
        } catch (RuntimeException | AssertionError failure) {
            // A step that fails must not hide what the later steps show; report() fails the run.
            Constants.LOG.error("[F18] {} in the step {}, with the trace", group, name, failure);
            outcome = "FAILED " + String.valueOf(failure.getMessage()).replace('\n', ' ');
            failures.add(name + ": " + failure.getMessage());
        }
        outcomes.put(name, outcome);
    }

    /**
     * Logs one line for each step.
     *
     * @throws IllegalStateException when a step failed
     */
    void report() {
        outcomes.forEach((step, outcome) ->
                Constants.LOG.info("[F18] compat {} {} {}", group, step, outcome));
        if (!failures.isEmpty()) {
            throw new IllegalStateException(
                    "Incubator beside the mods \"" + group + "\": " + String.join("\n", failures));
        }
    }

    /** Leaves one new, empty Incubator with endless power, no loose item and no open screen. */
    private void resetStage() {
        input.command("tick unfreeze");
        closeScreens();
        if (FabricLoader.getInstance().isModLoaded("carryon")) {
            // A block that a failed step left in the player's arms.
            input.command("carryon clear @p");
        }
        onServer(level -> {
            for (BlockPos master : standing(level)) {
                machine(level, master).clearContent();
                level.setBlockAndUpdate(master, Blocks.AIR.defaultBlockState());
            }
            level.getEntitiesOfClass(ItemEntity.class, stage()).forEach(ItemEntity::discard);
            return null;
        });
        input.sync();
        context.waitFor(client -> client.level.getBlockEntity(MASTER) == null, TIMEOUT);
        input.gameMode(GameType.SPECTATOR);
        input.give(Map.of());
        scene.frames.daylight("noon");
        scene.placeSource();
        onServer(level -> {
            ProcessorScene.charge(IncubatorFixtures.place(level, MASTER));
            return null;
        });
        Fixture.waitForMachine(context, MASTER, IncubatorFixtures.block());
        scene.settleChunks();
    }

    /** Closes the open screen, also one that another mod opened. */
    void closeScreens() {
        String open = openScreen();
        if (open.isEmpty()) {
            return;
        }
        Constants.LOG.info("[F18] compat {} closes the open screen {}", group, open);
        context.runOnClient(client -> client.gui.screen().onClose());
        input.sync();
        context.runOnClient(client -> client.gui.setScreen(null));
    }

    /** Returns the class name of the open screen, or an empty text. */
    String openScreen() {
        return context.computeOnClient(client ->
                client.gui.screen() == null ? "" : client.gui.screen().getClass().getName());
    }

    /** Makes the player a survival player on the floor in front of the pedestal. */
    void survival() {
        // On the floor first: a fall would take hearts from the HUD.
        input.stand(feetBefore(ORIGIN.add(-0.5, 0, 0)), ORIGIN.add(-0.5, 0.5, 0));
        input.gameMode(GameType.SURVIVAL);
    }

    /** Returns the place on the floor three blocks north of a point. */
    static Vec3 feetBefore(Vec3 point) {
        return feetBefore(point, STAND_OFF_BLOCKS);
    }

    /** Returns the place on the floor this many blocks north of a point. */
    static Vec3 feetBefore(Vec3 point, double blocks) {
        return new Vec3(point.x, MASTER.getY(), point.z - blocks);
    }

    /** Waits until the lid of the Incubator at the master cell is at rest. */
    void awaitLid(boolean up) {
        IncubatorBuildAndTurnClientGameTest.await(
                scene,
                machine ->
                        machine.lid().up() == up
                                && !machine.lid().moving(machine.getLevel().getGameTime()));
    }

    /**
     * Holds every egg still until the restore. An egg rocks by the absolute game time, which is not
     * the same in two runs.
     */
    Restore noWobble() {
        ModConfigSpec.DoubleValue degrees =
                NublarConfig.SERVER_SPEC.getValues().get(WOBBLE_DEGREES);
        double before =
                onServer(level -> {
                    double old = degrees.get();
                    degrees.set(0.0);
                    return old;
                });
        return () ->
                onServer(level -> {
                    degrees.set(before);
                    return null;
                });
    }

    // The pictures.

    /** Returns the full name of a picture. */
    String name(String what) {
        return "f18_c_" + group + "_" + what;
    }

    /** Removes the chat lines, which other mods write after the start of a world. */
    void clearChat() {
        context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
    }

    /** Saves a picture of the world with no HUD. */
    Path world(String what) {
        clearChat();
        return scene.picture(name(what));
    }

    /** Saves a picture of the frozen world with no HUD at a client game time. */
    Path worldAt(String what, long gameTime) {
        clearChat();
        return scene.pictureAt(name(what), gameTime);
    }

    /** Saves a picture of the frozen world from straight above the tray at a client game time. */
    Path aboveAt(String what, double eyeHeight, int fovDegrees, long gameTime) {
        double eyes = context.computeOnClient(client -> (double) client.player.getEyeHeight());
        // Straight down has no up side; a hair to the north makes the south the top.
        Vec3 feet = ORIGIN.add(-0.5, eyeHeight - eyes, 0.49999);
        try (Restore _ = scene.frames.closeUp(feet, ORIGIN.add(-0.5, 1.1875, 0.5), fovDegrees)) {
            return worldAt(what, gameTime);
        }
    }

    /** Saves a picture of the window as the player sees it. */
    Path window(String what) {
        clearChat();
        return scene.processor.capture(name(what));
    }

    /** Saves a picture of the frozen window as the player sees it at a client game time. */
    Path windowAt(String what, long gameTime) {
        clearChat();
        context.runOnClient(client -> client.level.setTimeFromServer(gameTime));
        return scene.processor.capture(name(what));
    }

    // The machine and the items.

    /** Runs work on the server thread with the overworld and returns its result. */
    <T> T onServer(Function<ServerLevel, T> work) {
        return scene.world.getServer().computeOnServer(server -> work.apply(server.overworld()));
    }

    /** Changes the Incubator at the master cell on the server. */
    void change(Consumer<IncubatorBlockEntity> change) {
        onServer(level -> {
            change.accept(machine(level, MASTER));
            return null;
        });
    }

    static IncubatorBlockEntity machine(ServerLevel level, BlockPos master) {
        return (IncubatorBlockEntity) ScreenFrames.machine(level, master);
    }

    /** Loads the machine's save into it again after a change of the mod's own block of it. */
    static void editSave(IncubatorBlockEntity machine, Consumer<CompoundTag> change) {
        var level = machine.getLevel();
        CompoundTag save = machine.saveWithFullMetadata(level.registryAccess());
        change.accept(save.getCompoundOrEmpty(Constants.MODID));
        machine.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), save));
        var state = machine.getBlockState();
        level.sendBlockUpdated(machine.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
    }

    /** Gives an egg on the bed a chosen spot. Only a click does, and it leans the egg at random. */
    static void setSpot(IncubatorBlockEntity machine, int place, EggSpot spot) {
        editSave(
                machine,
                added -> {
                    var eggs = added.getListOrEmpty("eggs");
                    for (int i = 0; i < eggs.size(); i++) {
                        var egg = eggs.getCompoundOrEmpty(i);
                        if (egg.getIntOr("slot", -1) == place) {
                            egg.store("spot", EggSpot.CODEC, spot);
                        }
                    }
                });
        require(spot.equals(machine.eggSpot(place)), "Egg " + place + " did not get " + spot);
    }

    private static AABB stage() {
        return new AABB(MASTER).inflate(STAGE_BLOCKS);
    }

    /** Returns the master cells of the Incubators on the stage. Server thread only. */
    static List<BlockPos> standing(ServerLevel level) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        MASTER.offset(-STAGE_BLOCKS, -1, -STAGE_BLOCKS),
                        MASTER.offset(STAGE_BLOCKS, STAGE_HEIGHT_BLOCKS, STAGE_BLOCKS))) {
            if (level.getBlockEntity(pos) instanceof IncubatorBlockEntity) {
                found.add(pos.immutable());
            }
        }
        return List.copyOf(found);
    }

    /** Returns true when every part and every cell of the Incubator is there. Server thread. */
    static boolean isWhole(ServerLevel level, BlockPos master) {
        var definition = BlockInit.INCUBATOR.definition();
        var state = level.getBlockState(master);
        if (!state.is(IncubatorFixtures.block())
                || state.getValue(MachineBlock.PARTS) != definition.fullPartsMask()) {
            return false;
        }
        var shapes = new MachineShapes(definition);
        for (int cell = 1; cell < definition.cellCount(); cell++) {
            BlockPos pos =
                    master.offset(
                            shapes.turnedCellOffset(state.getValue(MachineBlock.FACING), cell));
            if (!master.equals(MachineBlock.findMaster(level, pos, level.getBlockState(pos)))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Counts every item on the stage by its id: the parts and the slots of each standing Incubator,
     * the player's inventory and cursor, and the items on the ground. The gauge is no item.
     */
    Map<String, Integer> stock() {
        return onServer(level -> {
            Map<String, Integer> found = new TreeMap<>(loose(level));
            for (BlockPos master : standing(level)) {
                var parts = BlockInit.INCUBATOR.partItems();
                int placed = level.getBlockState(master).getValue(MachineBlock.PARTS);
                for (int part = 0; part < parts.size(); part++) {
                    if ((placed & 1 << part) != 0) {
                        add(found, new ItemStack(parts.get(part).get()));
                    }
                }
                IncubatorBlockEntity machine = machine(level, master);
                for (int slot = 0; slot < machine.getContainerSize(); slot++) {
                    add(found, machine.getItem(slot));
                }
            }
            ServerPlayer player = input.player();
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                add(found, inventory.getItem(slot));
            }
            add(found, player.containerMenu.getCarried());
            return found;
        });
    }

    /** Counts the items on the ground by their id. */
    Map<String, Integer> loose() {
        return onServer(IncubatorCompatRig::loose);
    }

    private static Map<String, Integer> loose(ServerLevel level) {
        Map<String, Integer> found = new TreeMap<>();
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, stage())) {
            add(found, item.getItem());
        }
        return found;
    }

    private static void add(Map<String, Integer> found, ItemStack stack) {
        if (!stack.isEmpty()) {
            found.merge(itemId(stack), stack.getCount(), Integer::sum);
        }
    }

    /** Returns the registry id of the stack's item. */
    static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
