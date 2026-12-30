package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.START;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Frame;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Model;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Recording;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Where grounded feet stay when two adults stop between a walk and a run.
 *
 * <p>Each {@code f22_stance_<model>_stride} shows the last steady pace, side on. In {@code _down}
 * the planted feet are still in place and the raised feet have come down. In {@code _later} the
 * Tyrannosaurus is taking a leg back, while the Triceratops still stands in the same step ten
 * seconds later.
 */
public final class StopAndStanceClientGameTest implements FabricClientGameTest {
    private static final int DOWN = 10;
    private static final int RETURN = 30;
    private static final int HOLD = 200;
    private static final double STILL_PIXELS = 0.001;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.hiddenHudView(45)) {
                TestSpecies.keepMainIdle(context);
                stop(scene, Model.REX);
                stop(scene, Model.TRIKE);
            }
        }
    }

    private static void stop(AnimalScene scene, Model model) {
        scene.lookFrom(START.add(0, 4, -13), START.add(0, 2, 0));
        UUID id = model.spawn(scene, START, EAST);
        var gait = scene.onClient(id, animal -> new GaitNumbers().of(animal));
        WalkLegs legs = scene.onClient(id, Dinosaur::walkLegs);
        double pace = (gait.walkClipSpeed() + gait.runClipSpeed()) / 40;
        Vec3 centre = START.add(30 * pace, 1.8, 0);
        scene.lookFrom(centre.add(0, 2, -13), centre);
        String name = "f22_stance_" + model.file;
        try (Recording recording = new Recording(scene, id, false, true)) {
            try (Restore _ = GaitMixClientGameTest.drive(scene, id, pace)) {
                scene.context.waitTicks(35);
                scene.capture(name + "_stride", id);
            }
            // A blocked step stops immediately, so braking cannot reduce the mix to a pure walk.
            try (Restore _ = GaitMixClientGameTest.drive(scene, id, 0)) {
                scene.waitForClient(
                        id,
                        animal -> !GaitMixClientGameTest.phase(animal).isWalking(),
                        60,
                        name + " stops");
                scene.context.waitTicks(DOWN);
                scene.capture(name + "_down", id);
                scene.context.waitTicks((model == Model.REX ? RETURN + 8 : HOLD + 2) - DOWN);
                scene.capture(name + "_later", id);
            }
            check(recording.finish(), model, gait, legs);
        }
        scene.discard(id);
    }

    private static void check(
            List<Frame> frames, Model model, GaitMix.Numbers gait, WalkLegs legs) {
        int stop = 1;
        while (stop < frames.size()
                && (!frames.get(stop - 1).walking() || frames.get(stop).walking())) {
            stop++;
        }
        require(stop < frames.size(), model + " no end of the walk");
        Frame last = frames.get(stop - 1);
        require(
                last.feet().size() >= legs.steps().size(),
                model + " missing feet " + last.feet().keySet());
        require(last.share() > 0 && last.share() < 1, model + " stopped at " + last.share());
        double age = frames.get(stop).age();
        Frame down =
                frames.stream()
                        .filter(frame -> frame.age() >= age + DOWN)
                        .findFirst()
                        .orElseThrow();
        int planted = 0;
        for (var entry : last.feet().entrySet()) {
            String name = entry.getKey();
            var leg = GaitMixClientGameTest.leg(name);
            var step = legs.steps().get(leg);
            if (step == null) {
                continue;
            }
            double shift =
                    leg.ordinal() < gait.legShifts().length ? gait.legShifts()[leg.ordinal()] : 0;
            double phase = last.point() + last.share() * shift - step.lands();
            if (phase - Math.floor(phase) <= step.onGround()) {
                planted++;
                for (int i = stop; i < frames.size(); i++) {
                    Frame frame = frames.get(i);
                    require(
                            frame.feet().containsKey(name),
                            model + " lost " + name + " at " + frame.age());
                    double slide = entry.getValue().distance(frame.feet().get(name));
                    require(slide < 1, model + " " + name + " slid " + slide + " pixels");
                    if (frame == down) {
                        break;
                    }
                }
            }
        }
        require(planted > 0, model + " no grounded foot");
        double firstMove = Double.POSITIVE_INFINITY;
        for (Frame frame : frames) {
            if (frame.age() < down.age()) {
                continue;
            }
            for (var entry : down.feet().entrySet()) {
                require(
                        frame.feet().containsKey(entry.getKey()),
                        model + " dropped the stance at " + frame.age());
                if (entry.getValue().distance(frame.feet().get(entry.getKey())) > STILL_PIXELS) {
                    firstMove = Math.min(firstMove, frame.age() - age);
                }
            }
        }
        if (model == Model.REX) {
            require(Math.abs(firstMove - RETURN) <= 2, "Rex first moved at " + firstMove);
        } else {
            require(
                    frames.getLast().age() >= age + HOLD && firstMove > HOLD,
                    "Triceratops lost its stance at " + firstMove);
        }
    }

    /** Sole centres in model pixels, including the transforms of the bones carrying each leg. */
    static Map<String, Vector3f> feet(Map<String, BoneSnapshot> pose) {
        Map<String, Vector3f> places = new HashMap<>();
        Map<GeoBone, BoneSnapshot> previous = new HashMap<>();
        try {
            for (BoneSnapshot snapshot : pose.values()) {
                GeoBone bone = snapshot.getBone();
                previous.put(bone, bone.frameSnapshot);
                snapshot.apply();
            }
            for (GeoBone bone : previous.keySet()) {
                if ((bone.name().startsWith("foot") || bone.name().startsWith("hand"))
                        && bone instanceof CuboidGeoBone foot
                        && foot.cubes.length > 0) {
                    places.put(bone.name(), sole(foot));
                }
            }
        } finally {
            previous.forEach((bone, snapshot) -> bone.frameSnapshot = snapshot);
        }
        return places;
    }

    private static void prepare(PoseStack stack, GeoBone bone) {
        if (bone.parent() != null) {
            prepare(stack, bone.parent());
        }
        RenderUtil.prepMatrixForBone(stack, bone);
    }

    private static Vector3f sole(CuboidGeoBone foot) {
        PoseStack stack = new PoseStack();
        prepare(stack, foot);
        Vector3f sum = new Vector3f();
        float lowest = Float.POSITIVE_INFINITY;
        int count = 0;
        for (var cube : foot.cubes) {
            stack.pushPose();
            cube.translateToPivotPoint(stack);
            cube.rotate(stack);
            cube.translateAwayFromPivotPoint(stack);
            for (var quad : cube.quads()) {
                if (quad != null) {
                    for (var vertex : quad.vertices()) {
                        Vector3f point =
                                stack.last()
                                        .pose()
                                        .transformPosition(
                                                vertex.posX(),
                                                vertex.posY(),
                                                vertex.posZ(),
                                                new Vector3f());
                        sum.add(point);
                        lowest = Math.min(lowest, point.y);
                        count++;
                    }
                }
            }
            stack.popPose();
        }
        sum.div(count);
        return new Vector3f(sum.x, lowest, sum.z).mul(16);
    }
}
