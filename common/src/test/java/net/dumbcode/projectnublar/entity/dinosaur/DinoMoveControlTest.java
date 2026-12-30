package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesGait.LegShifts;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which order of a hunter is a sprint, what a step really was, and how fast one goes backward. */
class DinoMoveControlTest {
    private static final double TINY = 1.0E-9;
    private static final double TICKS_PER_SECOND = 20;

    /** The model of a skin set that has a gait of its own. */
    private static final Identifier OWN_MODEL = model("brachiosaurus_sorna");

    private static final Identifier SPECIES_MODEL = model("brachiosaurus");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The planner takes the limits of a calm walk for it, so the control must not sprint. */
    @Test
    void aStraightWalkOfAHunterIsNoSprint() {
        BareDinosaur hunter = BareDinosaur.make();
        BareDinosaur prey = BareDinosaur.make();
        List<MemoryModuleType<?>> memories =
                List.of(MemoryModuleType.ATTACK_TARGET, MemoryModuleType.WALK_TARGET);
        Brain<?> brain =
                Brain.<BareDinosaur>provider(memories, List.of(), animal -> List.of())
                        .makeBrain(hunter, Brain.Packed.EMPTY);
        brain.setMemory(MemoryModuleType.ATTACK_TARGET, prey);
        brain.setMemory(
                MemoryModuleType.WALK_TARGET, new WalkTarget(new EntityTracker(prey, false), 1, 0));
        hunter.useBrain(brain);
        DinoMoveControl control = new DinoMoveControl(hunter);

        control.noteOrder(1);
        assertTrue(control.isSprint(), "on its path to its prey");
        control.noteCalmOrder();
        assertFalse(control.isSprint(), "straight to a free place, as when blocks hold it");
    }

    /**
     * A current, or a push, takes a part of its step away again, or all of it. Its legs went the
     * whole step, so it keeps its speed, but the body turns only by the way that it made.
     */
    @Test
    void aStepThatIsTakenAwayAgainGivesNoTurnAndNoWay() {
        Limits limits = new Limits(2, 0.1, 0.2, 0.01, 0.01, 0.03);
        Pose before = new Pose(0, 0, 0, 0.1, 0.4);
        Pose planned = CurveStep.next(before, 0.1, 0.4, limits, false);
        for (double share : new double[] {0, 0.25, 1}) {
            DinoMoveControl.Walk walk = new DinoMoveControl.Walk();
            walk.plan(before, planned, false);
            Vec3 made = walk.step().scale(share);
            Vec3 outside = made.subtract(walk.step());

            Pose after = walk.settle(outside, made, made.x, made.z, limits);

            assertEquals(share * 0.1, after.speed(), TINY, "the way of a share of " + share);
            assertEquals(Math.min(0.04, share * 0.1 / 2), after.yaw(), TINY, "its turn");
            assertEquals(0.1, walk.poseAt(0, 0, 0).speed(), TINY, "the speed of its legs");
        }
    }

    /** The two models of the Brachiosaurus: 1.8 times 1.17, and 1.8 times 0.95. */
    @Test
    void theClipOfTheModelThatIsDrawnGivesThePaceBackward() {
        SkinNumbers numbers =
                numbers(1.3, Optional.of(gait(1.17)), Map.of(OWN_MODEL.getPath(), gait(0.95)));
        assertEquals(2.106, backward(numbers, SPECIES_MODEL, 1.3), TINY);
        assertEquals(1.71, backward(numbers, OWN_MODEL, 1.3), TINY);
        assertEquals(0.855, backward(numbers, OWN_MODEL, 0.65), TINY, "at half its pace");
    }

    /** Such as an animal with a strong speed gene. */
    @Test
    void noBodyGoesBackwardFasterThan2Point6() {
        SkinNumbers numbers = numbers(3, Optional.of(gait(2.81)), Map.of());
        assertEquals(2.6, backward(numbers, SPECIES_MODEL, 3), TINY);
        assertEquals(2.6, backward(numbers, SPECIES_MODEL, 3.9), TINY);
        assertEquals(1.3, backward(numbers, SPECIES_MODEL, 1.5), TINY, "a slow one");
    }

    @Test
    void aSpeciesWithNoGaitGoesBackwardToo() {
        assertEquals(
                2.16, backward(numbers(1.2, Optional.empty(), Map.of()), SPECIES_MODEL, 1.2), TINY);
        assertEquals(2.6, backward(numbers(3, Optional.empty(), Map.of()), SPECIES_MODEL, 3), TINY);
    }

    /** Returns its pace backward, in blocks per second. */
    private static double backward(SkinNumbers numbers, Identifier model, double ownWalk) {
        double perTick =
                DinoMoveControl.landBackPace(numbers, model, false, ownWalk / TICKS_PER_SECOND);
        return perTick * TICKS_PER_SECOND;
    }

    private static SkinNumbers numbers(
            double walk, Optional<SpeciesGait> gait, Map<String, SpeciesGait> gaitByModel) {
        return new SkinNumbers(4, walk, 2 * walk, walk, 10, 10, gait, gaitByModel);
    }

    private static SpeciesGait gait(double walkClipSpeed) {
        LegShifts shifts = new LegShifts(0, 0, Optional.empty(), Optional.empty());
        return new SpeciesGait(
                Optional.empty(),
                walkClipSpeed,
                2 * walkClipSpeed,
                2,
                3,
                0,
                shifts,
                Optional.empty(),
                Optional.empty());
    }

    private static Identifier model(String name) {
        return Identifier.fromNamespaceAndPath("projectnublar", name);
    }
}
