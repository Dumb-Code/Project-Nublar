package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.START;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Frame;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Model;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Recording;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * An adult of each species walks a half turn on open grass.
 *
 * <p>Each {@code f22_turn_<model>_bend} looks down on the animal mid-stride, broadside to its
 * starting direction. In {@code _round} it faces back along the field toward the west.
 */
public final class TurnRoundClientGameTest implements FabricClientGameTest {
    private static final int TURN_TICKS = 800;
    private static final float HALF_TURN = 165;

    /** A smaller turn between two pictures is not seen, in degrees. */
    private static final float SEEN_TURN = 0.01f;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.hiddenHudView(65)) {
                TestSpecies.keepMainIdle(context);
                for (Model model : Model.values()) {
                    turn(scene, model);
                }
            }
        }
    }

    private static void turn(AnimalScene scene, Model model) {
        double height = Math.max(16, 5 * model.body.boxHeight + 5);
        scene.lookFrom(START.add(-2, height, -1), START.add(-2, 0, 0));
        UUID id = model.spawn(scene, START, EAST);
        String name = "f22_turn_" + model.file;
        try (Recording recording = new Recording(scene, id, false, false)) {
            walkTo(scene, id, new BlockPos(-14, GROUND_Y, 12));
            scene.waitForClient(
                    id,
                    animal -> Mth.degreesDifferenceAbs(EAST, animal.yBodyRot) > 80,
                    TURN_TICKS,
                    "the bend of " + model);
            scene.capture(name + "_bend", id);
            scene.waitForClient(
                    id,
                    animal -> Mth.degreesDifferenceAbs(EAST, animal.yBodyRot) >= HALF_TURN,
                    TURN_TICKS,
                    "the half turn of " + model);
            scene.capture(name + "_round", id);
            scene.waitForClient(
                    id,
                    animal -> !GaitMixClientGameTest.phase(animal).isWalking(),
                    TURN_TICKS,
                    "the end of the turn");
            scene.context.waitTicks(10);
            check(recording.finish(), name);
        }
        scene.discard(id);
    }

    static void walkTo(AnimalScene scene, UUID id, BlockPos goal) {
        scene.runOnServer(
                id,
                animal -> {
                    var path = animal.getNavigation().createPath(goal, 0);
                    require(path != null && path.canReach(), animal + " has no way to " + goal);
                    animal.getNavigation().moveTo(path, 1);
                });
    }

    private static void check(List<Frame> frames, String name) {
        Frame before = frames.getFirst();
        float farthest = 0;
        for (Frame frame : frames) {
            String where = name + " at " + frame.age() + " yaw " + frame.yaw();
            require(
                    Mth.degreesDifferenceAbs(frame.expectedYaw(), frame.yaw()) < 0.001,
                    where + " expected body interpolation " + frame.expectedYaw());
            require(
                    Mth.degreesDifferenceAbs(frame.entityYaw(), frame.yaw())
                            <= DinoBodyRotationControl.YAW_STEP + 0.001,
                    where + " late against the position packets " + frame.entityYaw());
            float turned = Mth.degreesDifferenceAbs(before.yaw(), frame.yaw());
            if (turned > SEEN_TURN) {
                require(
                        frame.footMoved(before),
                        where
                                + " turned by "
                                + turned
                                + " on frozen feet since "
                                + before.age()
                                + ", gait at "
                                + before.point()
                                + " and "
                                + frame.point());
                require(
                        Math.hypot(frame.x() - before.x(), frame.z() - before.z()) > 0,
                        where + " turned in place");
            }
            farthest = Math.max(farthest, Mth.degreesDifferenceAbs(EAST, frame.yaw()));
            before = frame;
        }
        require(farthest >= HALF_TURN, name + " drew only " + farthest + " degrees");
    }
}
