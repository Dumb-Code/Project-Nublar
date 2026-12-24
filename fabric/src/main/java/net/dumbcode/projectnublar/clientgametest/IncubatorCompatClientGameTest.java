package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.FULL_ENERGY_FE;
import static net.dumbcode.projectnublar.clientgametest.EggPrinterScene.MASTER;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.CLOSED;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.OPEN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.ORIGIN;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.WINDOW;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.await;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.machine;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.show;
import static net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.studio;
import static net.dumbcode.projectnublar.clientgametest.IncubatorLooksClientGameTest.waitForLight;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.client.renderer.IrisHook;
import net.dumbcode.projectnublar.client.renderer.RecolourMode;
import net.dumbcode.projectnublar.clientgametest.EggPrinterScene.Difference;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * F1.8 compatibility. The Incubator beside a group of other mods, played the same way in each run,
 * so that the pictures of two runs can lie side by side. It is opt-in: only a run that names it
 * plays it. The system property {@value IncubatorCompatRig#PROPERTY} names the group; {@code
 * <group>} in the picture names below is its value, or {@code none}.
 *
 * <p>Light, shading, the edges of the screens and the overlays of other mods (an item list, a map,
 * a box at the crosshair) may differ between two runs. All else must be the same. A green message
 * bar over the bed ("+64 plant matter") runs on real time, so it may be there or not.
 *
 * <p>Code checks beside the pictures: the machine's state on the client, the light level, both
 * sides' slots and egg spots after each mouse action, and the count of every item before and after.
 *
 * <p>World, with a plain light blue wall and floor. All names start with {@code f18_c_<group>_}:
 *
 * <ul>
 *   <li>{@code leaves_front}, {@code leaves_back}, {@code leaves_side}, {@code leaves_arm_side} and
 *       {@code leaves_above}: a grey pedestal with green leaves in its tray under a clear closed
 *       dome, the arm folded beside it and no egg.
 *   <li>{@code eggs_front}, {@code eggs_back}, {@code eggs_side}, {@code eggs_arm_side} and {@code
 *       eggs_above}: the same with nine whole eggs of five shapes on the leaves, seen through the
 *       dome.
 *   <li>{@code dyed_front}, {@code dyed_back}, {@code dyed_side}, {@code dyed_arm_side} and {@code
 *       dyed_above}: the same nine eggs, with a red housing and a cyan, still transparent dome.
 *   <li>{@code lid_screen}: the open Incubator screen with nine eggs on its bed.
 *   <li>{@code lid_up}: the dome hangs in the air above the tray, and the nine eggs lie bare.
 *   <li>{@code arm_grip_front} and {@code arm_grip_side}: the dome is up, and the closed claw of
 *       the arm holds one egg of the bed.
 *   <li>{@code arm_chain_front} and {@code arm_chain_side}: the dome is up, and the claw is above
 *       the eggs on its way from one egg to the next.
 *   <li>{@code night_base_front} and {@code night_base_above}: at midnight the lamp lights the dome
 *       with its three eggs and the floor around the machine.
 *   <li>{@code night_hot_front} and {@code night_hot_above}: the same, clearly brighter and wider.
 *   <li>{@code night_dark_front} and {@code night_dark_above}: no lamp and no lit screen on the
 *       machine; the bed has no egg.
 * </ul>
 *
 * <p>Screen, opened by a right click in the world:
 *
 * <ul>
 *   <li>{@code fill_start}: 64 leaves in the slot at the bottom left of the bed, the number 0
 *       beside it, an empty bar and a bare bed.
 *   <li>{@code fill_part}: about 48 leaves in the slot, a number of about 16, a short bar and the
 *       first leaves on the bed.
 *   <li>{@code fill_end} and {@code fill_reopened}: an empty slot, the number 64, a bar about two
 *       thirds full and leaves over much of the bed.
 *   <li>{@code egg_placed}: one egg on the bed, left of the middle, and an empty inventory.
 *   <li>{@code egg_drag}: the egg at the mouse, right of its old place, over a green mark with a
 *       check; no second egg.
 *   <li>{@code egg_on_cursor}: the same with the egg on the mouse again at its first place.
 *   <li>{@code egg_no_hover} and {@code egg_hover}: the egg on the bed without and with its text:
 *       Gallimimus, incubation progress 0 %, a time left and a line about the shift key.
 *   <li>{@code l_shape_screen}, {@code l_shape_nest} and the sheet {@code l_shape} with both: the
 *       bed on the screen at the left, and the nest from straight above at the right. The three
 *       eggs form the same L in both halves: top left, top right and bottom right, none at the
 *       bottom left.
 *   <li>{@code sweep_left_bed} and {@code sweep_right_bed}: after a drag of eight eggs over the
 *       bed; {@code sweep_left_slots} and {@code sweep_right_slots}: after a drag over three empty
 *       inventory slots. The log says what moved; the eggs on the bed, in the inventory and at the
 *       mouse are nine in all.
 *   <li>{@code wheel_plant_slot}, {@code wheel_egg} and {@code wheel_inventory}: after a turn of
 *       the wheel up and down over the leaves slot, the egg and the leaves in the inventory. The
 *       log says what moved.
 *   <li>{@code shift_in}: 16 leaves, a bulb and a container in the three slots under the bed, and
 *       an empty inventory; {@code shift_out}: the three slots empty and the items in the
 *       inventory.
 * </ul>
 *
 * <p>World with the HUD, from three blocks away:
 *
 * <ul>
 *   <li>{@code look_pedestal}, {@code look_dome} and {@code look_arm_base}: the crosshair on that
 *       part, a thin outline around the machine and each box of text whole and readable.
 *   <li>{@code sneak_pedestal}, {@code sneak_arm_base} and {@code sneak_arm}: after a sneaking
 *       right click with an empty hand: the whole Incubator stands there, or none of it because the
 *       player carries it. Never a part of it.
 *   <li>{@code broken}: no Incubator; its parts, three eggs, leaves, a bulb and a container lie on
 *       the floor. The places of the items differ from run to run.
 * </ul>
 */
public final class IncubatorCompatClientGameTest implements FabricClientGameTest {
    private static final Vec3 WEST_VIEW = new Vec3(-1, 0.15, 0);
    private static final Vec3 EAST_VIEW = new Vec3(1, 0.15, 0);
    private static final AABB GROUND = new AABB(-2, 0, -2, 2, 2.2, 1.5).move(MASTER);

    /** The camera straight above the closed dome. */
    private static final double TOP_VIEW_HEIGHT = 5.5;

    private static final int TOP_VIEW_FOV = 36;

    /** The place of the mixed bed whose Velociraptor egg goes for one of the same model. */
    private static final int SIXTH_SPECIES_PLACE = 8;

    /** The run ticks of the eggs in the still pictures. */
    private static final int SHOWN_RUN_TICKS = 200;

    /** The end of the grip in the first turn of a chain: the claw is closed, no egg turned yet. */
    private static final int GRIP_TICK =
            ArmTimeline.LID
                    + ArmTimeline.YAW
                    + ArmTimeline.SETTLE
                    + ArmTimeline.REACH
                    + ArmTimeline.DOWN
                    + ArmTimeline.GRIP;

    /** The middle of the way between two eggs in a chain. */
    private static final int CROSSING_TICK = ArmTimeline.LIFT + ArmTimeline.REACH / 2;

    private static final int BASE_LIGHT = 9;
    private static final int HOT_LIGHT = 15;

    /** The part of a picture, from its middle, in which two states of the machine are compared. */
    private static final double COMPARED_SHARE = 0.6;

    /** The least share of those pixels that another state changes. */
    private static final double MIN_CHANGED_SHARE = 0.005;

    /** Iris compiles its pack when the world first draws: up to a minute. */
    private static final int PACK_LOAD_TICKS = 1200;

    /** Boxes of text at the crosshair ask the server for their lines. */
    private static final int READOUT_TICKS = 20;

    private static final double STAND_OFF_BLOCKS = 3;

    /** Carry On lifts a block whose centre is less than 2.5 blocks from the player's feet. */
    private static final double PICK_UP_BLOCKS = 1.5;

    private static final int GAUGE = 100;
    private static final int SPARE_LEAVES = 16;
    private static final int POSE_TICKS = 5;
    private static final int GONE_TICKS = 40;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        String group = IncubatorCompatRig.groupName();
        IncubatorCompatRig.logMods(group);
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            IncubatorCompatRig rig = new IncubatorCompatRig(studio(context, world), group);
            IncubatorCompatMouse mouse = new IncubatorCompatMouse(rig);
            try (Restore _ = rig.noWobble()) {
                if (FabricLoader.getInstance().isModLoaded("iris")) {
                    rig.step("shader_pack", () -> awaitPack(rig));
                }
                rig.step("world", () -> world(rig));
                rig.step("lid_and_arm", () -> lidAndArm(rig));
                rig.step("night", () -> night(rig));
                rig.step("screen", mouse::leaves);
                rig.step("eggs", mouse::eggs);
                rig.step("shift_click", mouse::shiftClicks);
                rig.step("look", () -> look(rig));
                for (Target target : List.of(Target.PEDESTAL, Target.ARM_BASE, Target.ARM)) {
                    rig.step("sneak_" + target.label, () -> sneakUse(rig, target));
                }
                rig.step("break", () -> breakMachine(rig));
            }
            rig.report();
        }
    }

    private static void awaitPack(IncubatorCompatRig rig) {
        rig.context.waitFor(client -> IrisHook.mode() != RecolourMode.RECOLOUR, PACK_LOAD_TICKS);
        RecolourMode mode = rig.context.computeOnClient(client -> IrisHook.mode());
        Constants.LOG.info("[F18] compat {} draws with a shader pack, mode {}", rig.group, mode);
        require(mode == RecolourMode.PACK_TINT, "The hook of Iris failed: mode " + mode);
    }

    // Step 1: the machine at noon.

    private static void world(IncubatorCompatRig rig) {
        EggPrinterScene scene = rig.scene;
        try (Restore _ = scene.studio(WINDOW)) {
            show(scene, Bed.LEAVES);
            Path leaves = views(rig, "leaves");
            allSpecies(rig, MachineDye.NONE);
            Path eggs = views(rig, "eggs");
            allSpecies(rig, new MachineDye(DyeColor.RED, DyeColor.CYAN));
            Path dyed = views(rig, "dyed");
            requireChange("C1 nine eggs", leaves, eggs);
            requireChange("C1 two dyes", eggs, dyed);
        }
    }

    /** Lays the nine eggs of the mixed bed, with one egg of the sixth species among them. */
    private static void allSpecies(IncubatorCompatRig rig, MachineDye dye) {
        show(rig.scene, Bed.MIXED, dye, FULL_ENERGY_FE, 0);
        rig.change(machine -> {
            machine.setItem(
                    SIXTH_SPECIES_PLACE,
                    IncubatorMachine.unincubatedEgg(Species.DILOPHOSAURUS.type()));
            IncubatorCompatRig.setSpot(
                    machine, SIXTH_SPECIES_PLACE, Bed.MIXED.spot(SIXTH_SPECIES_PLACE));
        });
        await(rig.scene, machine -> hasAllSpecies(machine) && machine.dye().equals(dye));
        rig.scene.settleChunks();
    }

    private static boolean hasAllSpecies(IncubatorBlockEntity machine) {
        for (int place = 0; place < EGG_PLACES; place++) {
            if (machine.eggKind(place) != EggKind.INCUBATING
                    || !Bed.MIXED.spot(place).equals(machine.eggSpot(place))) {
                return false;
            }
        }
        return machine.clock(0).running()
                && machine.eggSpecies(SIXTH_SPECIES_PLACE) == Species.DILOPHOSAURUS.type();
    }

    /** Saves the five views of a bed at one tick of its run and returns the front one. */
    private static Path views(IncubatorCompatRig rig, String state) {
        EggPrinterScene scene = rig.scene;
        try (Restore _ = scene.frames.freeze()) {
            long shown =
                    rig.context.computeOnClient(client -> {
                        var clock = machine(client).clock(0);
                        return clock.running()
                                ? ScreenFrames.runTime(clock, 0) + SHOWN_RUN_TICKS
                                : client.level.getGameTime();
                    });
            scene.look(CLOSED, EggPrinterScene.FRONT);
            Path front = rig.worldAt(state + "_front", shown);
            scene.look(CLOSED, EggPrinterScene.BACK);
            rig.worldAt(state + "_back", shown);
            scene.look(CLOSED, WEST_VIEW);
            rig.worldAt(state + "_side", shown);
            scene.look(CLOSED, EAST_VIEW);
            rig.worldAt(state + "_arm_side", shown);
            rig.aboveAt(state + "_above", TOP_VIEW_HEIGHT, TOP_VIEW_FOV, shown);
            return front;
        }
    }

    /** Requires that two pictures with one camera show two states, whatever the light is. */
    private static void requireChange(String what, Path before, Path after) {
        var first = Pictures.read(before);
        var difference =
                Difference.of(first, Pictures.read(after), Pictures.middle(first, COMPARED_SHARE));
        Constants.LOG.info("[F18] {}: {}", what, difference);
        require(
                difference.changedShare() >= MIN_CHANGED_SHARE,
                what + " do not show in " + after + ": " + difference);
    }

    // Step 2: the lid and the arm.

    private static void lidAndArm(IncubatorCompatRig rig) {
        EggPrinterScene scene = rig.scene;
        // The ring of the status chip turns on real time.
        try (Restore _ = scene.studio(WINDOW);
                Restore _ = scene.processor.reducedMotion()) {
            allSpecies(rig, MachineDye.NONE);
            // Inside the eight blocks in which the menu stays open.
            try (Restore _ =
                    scene.frames.closeUp(
                            ORIGIN.add(-2.6, 1.3, -4.1), ORIGIN.add(-0.1, 1.5, 0.3), 48)) {
                IncubatorBuildAndTurnClientGameTest.open(scene);
                rig.window("lid_screen");
                try (Restore _ = scene.hideOpenScreen()) {
                    await(scene, machine -> machine.screenOpen() && machine.lid().up());
                    rig.world("lid_up");
                }
            }
            rig.awaitLid(false);
            turns(rig);
        }
    }

    /** Pictures the first turn of a chain at its grip and the second one on its way. */
    private static void turns(IncubatorCompatRig rig) {
        EggPrinterScene scene = rig.scene;
        scene.look(OPEN, EggPrinterScene.FRONT);
        show(scene, Bed.TURN);
        await(scene, machine -> machine.armEvent().chainStep() == 1 && machine.lid().up());
        try (Restore _ = scene.frames.freeze()) {
            ArmEvent first = armEvent(rig);
            Constants.LOG.info("[F18] C2 first turn {}", first);
            require(first.kind() == ArmEvent.Kind.TURN, "No turn of an egg: " + first);
            armViews(rig, "arm_grip", first.startGameTime() + GRIP_TICK);

            // The clock alone starts no second turn. The server has to finish the first one.
            scene.frames.restoreClock();
            long next = first.startGameTime() + ArmTimeline.FIRST_TURN_TICKS;
            scene.frames.step(Math.toIntExact(next - scene.frames.gameTime()));
            await(scene, machine -> machine.armEvent().chainStep() == 2);
            ArmEvent second = armEvent(rig);
            Constants.LOG.info("[F18] C2 second turn {}", second);
            require(
                    second.kind() == ArmEvent.Kind.TURN && second.place() != first.place(),
                    "No second egg in the chain: " + second);
            armViews(rig, "arm_chain", second.startGameTime() + CROSSING_TICK);
        }
    }

    private static ArmEvent armEvent(IncubatorCompatRig rig) {
        return rig.context.computeOnClient(client -> machine(client).armEvent());
    }

    private static void armViews(IncubatorCompatRig rig, String name, long gameTime) {
        rig.scene.look(OPEN, EggPrinterScene.FRONT);
        rig.worldAt(name + "_front", gameTime);
        rig.scene.look(OPEN, EggPrinterScene.SHEET);
        rig.worldAt(name + "_side", gameTime);
    }

    // Step 3: the night.

    private static void night(IncubatorCompatRig rig) {
        EggPrinterScene scene = rig.scene;
        try (Restore _ = scene.studio(WINDOW)) {
            scene.frames.daylight("midnight");
            show(scene, Bed.THREE);
            waitForLight(scene, BASE_LIGHT);
            Path base = nightViews(rig, "night_base");
            rig.change(machine ->
                    machine.setItem(
                            IncubatorMachine.SLOT_BULB, new ItemStack(ItemInit.HOT_BULB.get())));
            waitForLight(scene, HOT_LIGHT);
            nightViews(rig, "night_hot");

            // No egg: a stalled one smokes, and no two runs have the same smoke.
            rig.change(IncubatorBlockEntity::clearContent);
            scene.removeSource();
            show(scene, Bed.LEAVES, MachineDye.NONE, 0, 0);
            waitForLight(scene, 0);
            Path dark = nightViews(rig, "night_dark");
            Constants.LOG.info("[F18] C3 light {}, {} and 0", BASE_LIGHT, HOT_LIGHT);
            requireChange("C3 the lamp and the eggs", dark, base);
        } finally {
            scene.frames.daylight("noon");
        }
    }

    private static Path nightViews(IncubatorCompatRig rig, String name) {
        rig.scene.look(CLOSED, EggPrinterScene.FRONT);
        Path front = rig.world(name + "_front");
        rig.scene.look(GROUND, EggPrinterScene.ABOVE);
        rig.world(name + "_above");
        return front;
    }

    // Step 7: the crosshair.

    private static void look(IncubatorCompatRig rig) {
        show(rig.scene, Bed.THREE);
        try (Restore _ = rig.scene.processor.window(IncubatorCompatRig.SCREEN_WINDOW)) {
            rig.survival();
            for (Target target : List.of(Target.PEDESTAL, Target.DOME, Target.ARM_BASE)) {
                target.aim(rig, STAND_OFF_BLOCKS);
                rig.context.waitTicks(READOUT_TICKS);
                rig.context.runOnClient(client -> logHit(client, target));
                try (Restore _ = rig.scene.frames.freeze()) {
                    long start =
                            rig.context.computeOnClient(
                                    client -> ScreenFrames.runTime(machine(client).clock(0), 0));
                    rig.windowAt("look_" + target.label, start + SHOWN_RUN_TICKS);
                }
            }
        }
    }

    private static void logHit(Minecraft client, Target target) {
        require(
                client.hitResult instanceof BlockHitResult hit && partAt(hit) == target.part,
                "The crosshair left the " + target.label + ": " + client.hitResult);
        BlockPos pos = ((BlockHitResult) client.hitResult).getBlockPos();
        var state = client.level.getBlockState(pos);
        var part = BlockInit.INCUBATOR.partItems().get(target.part).get();
        require(
                MASTER.equals(MachineBlock.findMaster(client.level, pos, state)),
                "The block at " + pos + " belongs to no Incubator: " + state);
        Constants.LOG.info(
                "[F18] C7 {}: block \"{}\" at {}, part {} \"{}\"",
                target.label,
                state.getBlock().getName().getString(),
                pos.toShortString(),
                IncubatorMachine.DEFINITION.parts().get(target.part).name(),
                new ItemStack(part).getHoverName().getString());
    }

    /** Returns the index of the first part whose shape holds the hit point, or -1. */
    private static int partAt(BlockHitResult hit) {
        Vec3 local = hit.getLocation().subtract(ORIGIN);
        var parts = IncubatorMachine.DEFINITION.parts();
        for (int part = 0; part < parts.size(); part++) {
            for (AABB box : parts.get(part).shape().toAabbs()) {
                if (box.inflate(Target.SURFACE_BLOCKS).contains(local)) {
                    return part;
                }
            }
        }
        return -1;
    }

    // Step 8: the pick-up and the break.

    /**
     * Fills the machine with three eggs, a bulb, a container and leaves that find no room in the
     * gauge, and returns every item on the stage.
     */
    private static Map<String, Integer> fill(IncubatorCompatRig rig) {
        show(rig.scene, Bed.THREE);
        rig.survival();
        rig.change(machine -> {
            machine.setItem(IncubatorMachine.SLOT_BULB, new ItemStack(ItemInit.HOT_BULB.get()));
            machine.setItem(
                    IncubatorMachine.SLOT_CONTAINER,
                    new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
            IncubatorCompatRig.editSave(
                    machine,
                    added -> {
                        added.putInt("plant_matter", machine.plantCapacity());
                        added.putInt("drain", 0);
                    });
            require(
                    machine.plantMatter() == machine.plantCapacity()
                            && machine.plantCapacity() > GAUGE,
                    "The gauge is not full: " + machine.plantMatter());
            machine.setItem(
                    IncubatorMachine.SLOT_PLANT_MATTER,
                    new ItemStack(Items.OAK_LEAVES, SPARE_LEAVES));
        });
        rig.input.sync();
        return rig.stock();
    }

    private static void sneakUse(IncubatorCompatRig rig, Target target) {
        ClientGameTestContext context = rig.context;
        try (Restore _ = rig.scene.processor.window(IncubatorCompatRig.SCREEN_WINDOW)) {
            Map<String, Integer> before = fill(rig);
            context.getInput().holdKey(options -> options.keyShift);
            try {
                context.waitTicks(POSE_TICKS);
                target.aim(rig, PICK_UP_BLOCKS);
                require(
                        context.computeOnClient(client -> client.player.isShiftKeyDown()),
                        "The player does not sneak");
                context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
                rig.input.sync();
                context.waitTicks(POSE_TICKS);
            } finally {
                context.getInput().releaseKey(options -> options.keyShift);
            }
            context.waitTicks(POSE_TICKS);
            String screen = rig.openScreen();
            rig.closeScreens();
            List<BlockPos> standing = rig.onServer(IncubatorCompatRig::standing);
            boolean whole = rig.onServer(level -> IncubatorCompatRig.isWhole(level, MASTER));
            Constants.LOG.info(
                    "[F18] C8 sneaking use of the {}: screen \"{}\", whole at its place {},"
                            + " Incubators at {}, on the ground {}",
                    target.label,
                    screen,
                    whole,
                    standing,
                    rig.loose());
            require(
                    !screen.isEmpty() || !whole,
                    "The click on the " + target.label + " did nothing");
            rig.input.stand(IncubatorCompatRig.feetBefore(target.point()), target.point());
            if (standing.contains(MASTER)) {
                // The open screen lifted the lid.
                rig.awaitLid(false);
            }
            rig.window("sneak_" + target.label);
            if (standing.isEmpty()) {
                putDown(rig);
            }
            requireWhole(rig, target, before);
        }
    }

    /** Tries to put a carried Incubator down on the floor one block to the west. */
    private static void putDown(IncubatorCompatRig rig) {
        BlockPos floor = MASTER.west().below();
        rig.input.useOn(
                IncubatorCompatRig.feetBefore(Vec3.atBottomCenterOf(floor)), floor, Direction.UP);
        rig.context.waitTicks(POSE_TICKS);
        Constants.LOG.info(
                "[F18] C8 put down: Incubators at {}, on the ground {}",
                rig.onServer(IncubatorCompatRig::standing),
                rig.loose());
    }

    private static void requireWhole(
            IncubatorCompatRig rig, Target target, Map<String, Integer> before) {
        Map<String, Integer> after = rig.stock();
        boolean whole =
                rig.onServer(level -> {
                    List<BlockPos> standing = IncubatorCompatRig.standing(level);
                    return standing.size() == 1
                            && IncubatorCompatRig.isWhole(level, standing.getFirst());
                });
        Constants.LOG.info(
                "[F18] C8 {}: whole {}, items before {}, after {}",
                target.label,
                whole,
                before,
                after);
        require(before.equals(after), "The items were " + before + " and are " + after);
        require(whole, "No whole Incubator stands after the use of the " + target.label);
    }

    private static void breakMachine(IncubatorCompatRig rig) {
        ClientGameTestContext context = rig.context;
        try (Restore _ = rig.scene.processor.window(IncubatorCompatRig.SCREEN_WINDOW)) {
            Map<String, Integer> before = fill(rig);
            Target.PEDESTAL.aim(rig, STAND_OFF_BLOCKS);
            context.getInput().pressMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
            context.waitFor(
                    client -> !client.level.getBlockState(MASTER).is(IncubatorFixtures.block()),
                    GONE_TICKS);
            rig.input.sync();
            context.waitTicks(READOUT_TICKS);
            rig.window("broken");
            rig.onServer(level -> {
                for (int cell = 0; cell < IncubatorMachine.DEFINITION.cellCount(); cell++) {
                    BlockPos pos = IncubatorFixtures.cell(MASTER, cell);
                    require(
                            level.getBlockState(pos).isAir(),
                            "The break left " + level.getBlockState(pos) + " at " + pos);
                }
                return null;
            });
            Map<String, Integer> dropped = rig.loose();
            Constants.LOG.info("[F18] C8 break: before {}, dropped {}", before, dropped);
            require(before.equals(dropped), "The Incubator " + before + " dropped " + dropped);
        }
    }

    /** A point on the north side of one part, in blocks from the master cell's corner. */
    private enum Target {
        PEDESTAL("pedestal", new Vec3(-0.5, 0.55, 0.0625), IncubatorMachine.BASE),
        DOME("dome", new Vec3(-0.5, 1.375, -0.125), IncubatorMachine.LID),
        ARM_BASE("arm_base", new Vec3(0.59, 0.7, 0.3125), IncubatorMachine.ARM_BASE),
        ARM("arm", new Vec3(0.59, 1.7, 0.25), IncubatorMachine.ARM);

        private static final double SURFACE_BLOCKS = 1.0 / 256;

        private final String label;
        private final Vec3 local;
        private final int part;

        Target(String label, Vec3 local, int part) {
            this.label = label;
            this.local = local;
            this.part = part;
        }

        private Vec3 point() {
            return ORIGIN.add(local);
        }

        /** Stands this many blocks in front of the part and puts the crosshair on it. */
        private void aim(IncubatorCompatRig rig, double blocks) {
            rig.input.aim(
                    IncubatorCompatRig.feetBefore(point(), blocks),
                    point(),
                    hit -> partAt(hit) == part);
        }
    }
}
