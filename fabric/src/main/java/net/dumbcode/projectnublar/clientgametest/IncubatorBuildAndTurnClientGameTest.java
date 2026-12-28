package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.client.incubator.IncubatorScreen;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.SoundProbe;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.time.ClientClock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * F1.8 I2. The five stages of the build, their outlines, two full beds and a turn. The world
 * pictures use P2's studio and clock. Only the machine on the stage changes.
 *
 * <p>F1.14 ({@link IncubatorArmScenes}). What to look for:
 *
 * <ul>
 *   <li>{@code f114_p22_outline_screen}: the black outline goes round the screen plate on the
 *       tower. No part of the plate stands out of it (P22).
 *   <li>{@code f114_p24_turn_000} to {@code _154}: each tick of a turn from the front. The arm gets
 *       lighter and darker a little at a time, with no picture that is much brighter or darker than
 *       those beside it (P24).
 *   <li>{@code f114_p25_elbow_<tick>_outside} and {@code _inside}: the elbow from near, where the
 *       forearm meets the upper arm. Each side shows one plain surface with no flicker pattern of
 *       two textures in one plane (P25).
 *   <li>{@code f114_p23_wide_<tick>} and {@code f114_p23_turn_<tick>}: three Incubators side by
 *       side, the arm of the middle one at work. No part of it is in the glass dome of the machines
 *       at its left and right (P23). Behind and in front of a machine the claw may reach into the
 *       next dome, as the lead decided, so no picture shows that.
 *   <li>{@code f114_p26_before} and {@code f114_p26_moved_01} to {@code _71}: the claw holds an
 *       egg, then the egg lies at the other end of the bed and turns to its rest there, a little in
 *       each picture, while the arm goes back. It never stands on its tip and never jumps (P26).
 * </ul>
 *
 * <p>F1.15 E7 (PT9, {@link IncubatorArmScenes}). What to look for: {@code f115_pt9_<egg>_closed} is
 * the claw before it moves the egg, {@code f115_pt9_<egg>_spin} is it half way to the new
 * direction. The camera looks across the claw, with one finger at each side of the egg. No finger
 * cuts the shell, and the gap to the widest box of the egg is one pixel of the model at most.
 */
public final class IncubatorBuildAndTurnClientGameTest implements FabricClientGameTest {
    static final WindowSize WINDOW = new WindowSize(1280, 960, 2);
    static final AABB CLOSED = new AABB(-1.25, 0, -0.85, 1, 2.05, 1.15).move(MASTER);
    static final AABB OPEN = new AABB(-1.25, 0, -0.85, 1, 3, 1.15).move(MASTER);
    static final Vec3 ORIGIN = Vec3.atLowerCornerOf(MASTER);
    static final int BASE_TICKS = 36_000;
    static final int TIMEOUT = 200;
    static final int LAST_STALL = 5999;
    static final List<Direction> SIDES =
            List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    private static final List<Integer> FIRST = List.of(10, 30, 65, 80, 90, 120, 150);
    private static final List<Integer> CHAIN = List.of(5, 20, 35);
    private static final int HOLD_SOUND_TICKS = 60;

    /** The hum fades for 40 ticks, and the client looks for work every 10. */
    private static final int END_SOUND_TICKS = 100;

    private static final int TURN_DUE = 6000;
    private static final int FINISHED = 31;
    private static final int WITH_TOWER = 15;
    private static final int BASE = 1;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggPrinterScene scene = studio(context, world);
            try (Restore _ = scene.studio(WINDOW)) {
                build(scene);
                listen(scene);
                beds(scene);
                IncubatorArmScenes.run(scene);
                turns(scene);
            }
        }
    }

    static EggPrinterScene studio(ClientGameTestContext context, TestSingleplayerContext world) {
        EggPrinterScene scene = new EggPrinterScene(context, world);
        world.getServer()
                .runOnServer(server -> IncubatorFixtures.place(server.overworld(), MASTER));
        Fixture.waitForMachine(context, MASTER, IncubatorFixtures.block());
        return scene;
    }

    static IncubatorBlockEntity machine(Minecraft client) {
        return (IncubatorBlockEntity) ScreenFrames.machine(client.level, MASTER);
    }

    static void await(EggPrinterScene scene, Predicate<IncubatorBlockEntity> ready) {
        scene.context.waitFor(client -> ready.test(machine(client)), TIMEOUT);
    }

    /** Returns true while the player sees the lid move. */
    private static boolean lidMoves(IncubatorBlockEntity client) {
        return client.lid().moving(ClientClock.ticks(client.getLevel(), 0));
    }

    /** The spots of ArmSweepTest. The first three of THREE are spread across the tray. */
    enum Bed {
        EMPTY,
        LEAVES,
        SINGLE,
        THREE,
        MIXED,
        ROUND,
        TURN,

        /** One due egg. To turn it, the elbow comes as near to the next dome as it may. */
        WIDE,

        // One due egg of each model, which gets a new direction.
        GRIP_ROUND,
        GRIP_TALL_3,
        GRIP_NORMAL,
        GRIP_VELOCIRAPTOR,
        GRIP_TYRANNOSAURUS;

        /** The beds with one egg of each model, in the order of {@link EggShapes}. */
        static final List<Bed> GRIPS =
                List.of(
                        GRIP_ROUND,
                        GRIP_TALL_3,
                        GRIP_NORMAL,
                        GRIP_VELOCIRAPTOR,
                        GRIP_TYRANNOSAURUS);

        private static final List<Species> MODELS =
                List.of(
                        Species.BRACHIOSAURUS,
                        Species.TRICERATOPS,
                        Species.GALLIMIMUS,
                        Species.VELOCIRAPTOR,
                        Species.TYRANNOSAURUS);
        private static final List<Integer> THREE_SPOTS = List.of(3, 2, 6);
        private static final List<Integer> YAW = List.of(0, 0, 0, 60, 0, -45, 45, 0, -45);

        int count() {
            return switch (this) {
                case EMPTY, LEAVES -> 0;
                case SINGLE,
                        WIDE,
                        GRIP_ROUND,
                        GRIP_TALL_3,
                        GRIP_NORMAL,
                        GRIP_VELOCIRAPTOR,
                        GRIP_TYRANNOSAURUS ->
                        1;
                case THREE -> 3;
                case MIXED, ROUND, TURN -> EGG_PLACES;
            };
        }

        private int index(int place) {
            return switch (this) {
                case SINGLE -> 3;
                case THREE -> THREE_SPOTS.get(place);
                default -> place;
            };
        }

        private boolean isGrip() {
            return GRIPS.contains(this);
        }

        private int shape(int place) {
            if (isGrip()) {
                return GRIPS.indexOf(this);
            }
            return switch (this) {
                case ROUND -> EggShapes.ROUND;
                case WIDE -> EggShapes.TALL_3;
                default -> index(place) % MODELS.size();
            };
        }

        EggSpot spot(int place) {
            if (this == WIDE) {
                // ArmClearanceTest: at 52 degrees the arm has no room beside the next dome.
                return EggSpot.of(10.5F, -2.5F, 53, 0, shape(place));
            }
            if (isGrip()) {
                return EggSpot.of(13.5F, 0, 80, 0, shape(place));
            }
            int i = index(place);
            int yaw = this == ROUND && i == 3 ? 45 : YAW.get(i);
            return EggSpot.of(
                    8.5F + 5 * (i / 3),
                    6.5F * (i % 3 - 1),
                    i == 6 || i == 8 ? 70 : 80,
                    yaw,
                    shape(place));
        }

        /** Restores the exact spots through the machine save, bypassing random placement. */
        void load(
                IncubatorBlockEntity machine, MachineDye dye, int energy, int progress, int stall) {
            for (int place = 0; place < EGG_PLACES; place++) {
                machine.setItem(
                        place,
                        place < count()
                                ? IncubatorMachine.unincubatedEgg(MODELS.get(shape(place)).type())
                                : ItemStack.EMPTY);
            }
            var level = machine.getLevel();
            var registries = level.registryAccess();
            CompoundTag save = machine.saveWithFullMetadata(registries);
            int[] ticks = new int[EGG_PLACES];
            CompoundTag added = save.getCompoundOrEmpty(Constants.MODID);
            var eggs = added.getListOrEmpty("eggs");
            for (int place = 0; place < count(); place++) {
                var egg = eggs.getCompoundOrEmpty(place);
                egg.store("spot", EggSpot.CODEC, spot(place));
                egg.putInt("turn_wait", waitTicks(place));
                egg.putInt("stall", stall);
                egg.putFloat("spin", 0);
                ticks[place] = progress;
            }
            added.remove("arm");
            added.putBoolean("lid_up", false);
            added.putInt("plant_matter", this == EMPTY ? 0 : 100);
            added.putInt("drain_milli", 0);
            added.putInt("run_ticks", BASE_TICKS);
            dye.save(added);
            save.putIntArray("task_progress", ticks);
            save.putInt("energy", energy);
            save.putBoolean("powered", energy > 0);
            save.putBoolean("working", false);
            save.putBoolean("no_power", false);
            save.putInt("unfed_ticks", 0);
            machine.loadWithComponents(
                    TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
            if (isGrip()) {
                // A pitch of 52.5 degrees and a yaw of 60 to the front, then half a turn.
                machine.queueArmRolls(new float[] {0.5F, 0, IncubatorFixtures.drawOf(2)});
            } else {
                // The pictures of F1.8 and F1.14 show eggs that keep their direction.
                IncubatorFixtures.halfTurnsInPlace(machine, 2);
            }
            // A new dye or bedding alone changes no slot and causes no work edge.
            var state = machine.getBlockState();
            level.sendBlockUpdated(machine.getBlockPos(), state, state, Block.UPDATE_CLIENTS);
        }

        private int waitTicks(int place) {
            if (this == WIDE || isGrip()) {
                return TURN_DUE - 1;
            }
            if (this != TURN) {
                return 0;
            }
            // Prefer the front egg. The second falls due during the first turn.
            return switch (place) {
                case 3 -> TURN_DUE - 1;
                case 6 -> TURN_DUE - 2;
                default -> 0;
            };
        }

        boolean matches(IncubatorBlockEntity client) {
            if (client.bedded() != (this != EMPTY)) {
                return false;
            }
            for (int place = 0; place < EGG_PLACES; place++) {
                if (place < count()) {
                    if (client.eggKind(place) != EggKind.INCUBATING
                            || !spot(place).equals(client.eggSpot(place))
                            || client.eggSpecies(place) != MODELS.get(shape(place)).type()) {
                        return false;
                    }
                } else if (client.eggKind(place) != EggKind.NONE) {
                    return false;
                }
            }
            return true;
        }
    }

    static void show(EggPrinterScene scene, Bed bed, MachineDye dye, int energy, int progress) {
        scene.world
                .getServer()
                .runOnServer(server ->
                        bed.load(
                                (IncubatorBlockEntity) scene.frames.machine(server),
                                dye,
                                energy,
                                progress,
                                0));
        await(
                scene,
                client ->
                        bed.matches(client)
                                && client.dye().equals(dye)
                                && client.isPowered() == (energy > 0)
                                && (bed.count() == 0
                                        ? !client.isActive()
                                        : client.clock(0).running()
                                                && client.clock(0).ticksAtEdge() == progress + 1));
        scene.settleChunks();
    }

    static void show(EggPrinterScene scene, Bed bed) {
        show(scene, bed, MachineDye.NONE, EggPrinterScene.FULL_ENERGY_FE, 0);
    }

    static void open(EggPrinterScene scene) {
        scene.world
                .getServer()
                .runOnServer(server ->
                        Services.PLATFORM.openMenu(
                                scene.input.player(), scene.frames.machine(server), MASTER));
        scene.world.getConnection().waitForClientboundPackets();
        scene.context.waitForScreen(IncubatorScreen.class);
        scene.input.parkMouse();
        await(scene, client -> client.screenOpen() && client.lid().up() && !lidMoves(client));
    }

    private static void build(EggPrinterScene scene) {
        for (int mask : List.of(BASE, 3, 7, WITH_TOWER, FINISHED)) {
            scene.world
                    .getServer()
                    .runOnServer(server -> {
                        var level = server.overworld();
                        level.setBlockAndUpdate(
                                MASTER,
                                level.getBlockState(MASTER).setValue(MachineBlock.PARTS, mask));
                    });
            Fixture.waitForMachine(scene.context, MASTER, IncubatorFixtures.block(), mask);
            if (mask == FINISHED) {
                show(scene, Bed.EMPTY);
            }
            scene.settleChunks();
            scene.look(CLOSED, EggPrinterScene.SHEET);
            scene.picture("f18_i02_parts_" + mask);
            if (mask == BASE || mask >= WITH_TOWER) {
                outlines(scene, mask);
            }
        }
        compare(scene, EggPrinterScene.FRONT, "long-arm", "long-arm");
        compare(scene, EggPrinterScene.BACK, "cable-port", "cable-port");
        scene.look(CLOSED, EggPrinterScene.ABOVE);
        scene.picture("f18_i02_bare");
        show(scene, Bed.LEAVES);
        scene.picture("f18_i02_leaves");
    }

    private static void compare(EggPrinterScene scene, Vec3 direction, String part, String name) {
        scene.look(CLOSED, direction);
        Path game = scene.picture("f18_i02_" + name);
        PictureSheet.beside(
                game,
                "f18_i02_sheet_" + name,
                PictureSheet.mockUp(game, "2026-12-22-incubator-" + part + ".png"),
                Pictures.read(game));
    }

    private static void outlines(EggPrinterScene scene, int mask) {
        scene.input.gameMode(GameType.CREATIVE);
        scene.processor.scene.machines.hold(ItemStack.EMPTY);
        for (Direction side : SIDES) {
            double x = MASTER.getX() - (mask == BASE ? 0.5 : 0.2);
            double z = MASTER.getZ() + 0.5;
            Vec3 feet = new Vec3(x + 4 * side.getStepX(), MASTER.getY(), z + 4 * side.getStepZ());
            Vec3 target = new Vec3(x, MASTER.getY() + (mask == BASE ? 0.55 : 0.95), z);
            try (Restore _ = scene.frames.closeUp(feet, target, 44)) {
                scene.context.waitFor(IncubatorBuildAndTurnClientGameTest::onMachine, TIMEOUT);
                scene.processor.capture("f18_i02_outline_" + mask + "_" + side.getName());
            }
        }
        scene.input.gameMode(GameType.SPECTATOR);
    }

    static boolean onMachine(Minecraft client) {
        if (!(client.hitResult instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockPos pos = hit.getBlockPos();
        return MASTER.equals(
                MachineBlock.findMaster(client.level, pos, client.level.getBlockState(pos)));
    }

    private static void beds(EggPrinterScene scene) {
        for (Bed bed : List.of(Bed.MIXED, Bed.ROUND)) {
            String name = bed == Bed.MIXED ? "f18_i02_mixed" : "f18_i02_round";
            show(scene, bed);
            if (bed == Bed.MIXED) {
                compare(scene, EggPrinterScene.SHEET, "long-arm", "long-arm_mixed");
            }
            scene.look(CLOSED, EggPrinterScene.FRONT);
            scene.picture(name + "_closed");
            scene.look(CLOSED, new Vec3(-1, 0.15, 0));
            scene.picture(name + "_side");
            // The auto-fit camera at 30 degrees is outside the menu's eight-block reach.
            try (Restore _ =
                    scene.frames.closeUp(
                            ORIGIN.add(-2.6, 1.3, -4.1), ORIGIN.add(-0.1, 1.5, 0.3), 48)) {
                open(scene);
                Path screen = scene.processor.capture(name + "_screen");
                try (Restore _ = scene.hideOpenScreen()) {
                    await(scene, IncubatorBlockEntity::screenOpen);
                    scene.picture(name + "_lid_up");
                    Path nest = above(scene, name + "_nest", 2.10, 98);
                    PictureSheet.beside(
                            screen, name + "_pair", Pictures.read(screen), Pictures.read(nest));
                }
            }
            await(scene, client -> !client.lid().up() && !lidMoves(client));
        }
        above(scene, "f18_i02_top", 5.5, 36);
        above(scene, "f18_i02_top_near", 5.25, 36);
        stall(scene);
        scene.look(CLOSED, EggPrinterScene.ABOVE);
        scene.picture("f18_i02_dead");
    }

    /** The open-lid view is inside the gap. Looking south makes model +x run right. */
    static Path above(EggPrinterScene scene, String name, double height, int fov) {
        Vec3 target = ORIGIN.add(-0.5, 1.1875, 0.5);
        double eyes =
                scene.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        Vec3 feet = ORIGIN.add(-0.5, height - eyes, 0.49999);
        try (Restore _ = scene.frames.closeUp(feet, target, fov)) {
            return scene.picture(name);
        }
    }

    static void stall(EggPrinterScene scene) {
        scene.removeSource();
        scene.world
                .getServer()
                .runOnServer(server ->
                        Bed.SINGLE.load(
                                (IncubatorBlockEntity) scene.frames.machine(server),
                                MachineDye.NONE,
                                0,
                                0,
                                LAST_STALL));
        await(
                scene,
                client ->
                        client.eggKind(0) == EggKind.DEAD
                                && Bed.SINGLE.spot(0).equals(client.eggSpot(0)));
    }

    private static void turns(EggPrinterScene scene) {
        scene.placeSource();
        // The south view of the full lift puts the camera beyond P2's backdrop.
        scene.input.command("fill -12 -60 8 20 -48 8 minecraft:air");
        for (Direction facing : SIDES) {
            if (facing != Direction.NORTH) {
                scene.world.getServer().runOnServer(server -> replace(server.overworld(), facing));
                Fixture.waitForMachine(scene.context, MASTER, IncubatorFixtures.block());
            }
            var left = facing.getCounterClockWise();
            Vec3 middle =
                    Vec3.atCenterOf(MASTER).add(0.5 * left.getStepX(), 0, 0.5 * left.getStepZ());
            AABB room = new AABB(middle.add(-1.25, -0.5, -1.25), middle.add(1.25, 2.5, 1.25));
            scene.look(room, new Vec3(facing.getStepX(), 0.18, facing.getStepZ()));
            show(scene, Bed.TURN);
            await(
                    scene,
                    client ->
                            client.getBlockState().getValue(MachineBlock.FACING) == facing
                                    && client.armEvent().chainStep() == 1
                                    && client.lid().up());
            try (Restore _ = scene.frames.freeze()) {
                ArmEvent turn = scene.context.computeOnClient(client -> machine(client).armEvent());
                require(
                        turn.kind() == ArmEvent.Kind.TURN && turn.place() == 3,
                        "Unexpected first grip " + turn);
                scene.pictureAt("f18_i02_grip_" + facing.getName(), turn.startGameTime() + 120);
                if (facing == Direction.NORTH) {
                    sequence(scene, turn);
                }
            }
        }
    }

    private static void replace(ServerLevel level, Direction facing) {
        ((IncubatorBlockEntity) level.getBlockEntity(MASTER)).clearContent();
        level.setBlockAndUpdate(MASTER, Blocks.AIR.defaultBlockState());
        var registration = BlockInit.INCUBATOR;
        var shapes = new MachineShapes(registration.definition());
        level.setBlockAndUpdate(
                MASTER,
                IncubatorFixtures.block()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, facing)
                        .setValue(MachineBlock.PARTS, FINISHED));
        for (int cell = 1; cell < registration.definition().cellCount(); cell++) {
            level.setBlockAndUpdate(
                    MASTER.offset(shapes.turnedCellOffset(facing, cell)),
                    registration
                            .partBlock()
                            .get()
                            .defaultBlockState()
                            .setValue(MachinePartBlock.FACING, facing)
                            .setValue(MachinePartBlock.CELL, cell));
        }
    }

    private static void sequence(EggPrinterScene scene, ArmEvent first) {
        for (int tick : FIRST) {
            scene.pictureAt("f18_i02_turn_" + tick, first.startGameTime() + tick);
        }
        // A clock change alone cannot create the second event. Let the server finish the turn.
        scene.frames.restoreClock();
        long next = first.startGameTime() + ArmTimeline.FIRST_TURN_TICKS;
        scene.frames.step(Math.toIntExact(next - scene.frames.gameTime()));
        await(scene, client -> client.armEvent().chainStep() == 2);
        ArmEvent second = scene.context.computeOnClient(client -> machine(client).armEvent());
        require(
                second.place() == 6 && second.startGameTime() == next,
                "Unexpected chain " + second);
        for (int tick : CHAIN) {
            scene.pictureAt("f18_i02_chain_" + tick, next + tick);
        }
        scene.frames.restoreClock();
        scene.frames.step(ArmTimeline.CHAIN_TURN_TICKS + ArmTimeline.RETURN_TICKS + 10);
        await(
                scene,
                client ->
                        !client.lid().up()
                                && !lidMoves(client)
                                && Math.abs(client.eggSpin(3) - 180) < ScreenFrames.TOLERANCE);
        scene.picture("f18_i02_rest");
    }

    private static void listen(EggPrinterScene scene) {
        scene.placeSource();
        scene.look(CLOSED, EggPrinterScene.FRONT);
        try (SoundProbe sound = new SoundProbe(scene, SoundInit.INCUBATOR_HUM.get().location())) {
            show(scene, Bed.SINGLE);
            scene.context.waitFor(sound::playing, HOLD_SOUND_TICKS);
            checkScale(scene);
            scene.context.waitTicks(HOLD_SOUND_TICKS);
            scene.context.runOnClient(client ->
                    require(
                            machine(client).clock(0).running()
                                    && sound.playing(client)
                                    && sound.starts() == 1,
                            "Incubator hum after 60 ticks, starts " + sound.starts()));
            scene.world
                    .getServer()
                    .runOnServer(
                            server -> scene.frames.machine(server).setItem(0, ItemStack.EMPTY));
            await(scene, client -> !client.isActive());
            scene.context.waitFor(client -> !sound.playing(client), END_SOUND_TICKS);
            scene.context.runOnClient(
                    client -> require(sound.starts() == 1, "Hum restarted at stop"));
        }
    }

    /** Compare the projected shell against half the 10.1 pixel item at the front spot. */
    private static void checkScale(EggPrinterScene scene) {
        double halfHeight = 10.1 / (2 * 16);
        Vec3 base = ORIGIN.add(-0.34375, 1.1875, 0.09375);
        var expected = scene.boxOf(new AABB(base, base.add(0, halfHeight, 0)));
        var actual =
                scene.context.computeOnClient(client ->
                        Pictures.submittedItemBox(client, MASTER, WINDOW.width(), WINDOW.height()));
        double ratio =
                (double) (actual.bottom() - actual.top()) / (expected.bottom() - expected.top());
        // The long axis leans ten degrees. The near edges project a little larger.
        EggPrinterScene.checkGuessedLimit(
                "F1.8 I2 IncubatorBuildAndTurnClientGameTest",
                Math.abs(ratio - 1) < 0.15,
                "Incubator egg height relative to half the item was " + ratio);
    }
}
