package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which order of a hunter is a sprint. */
class DinoMoveControlTest {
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
}
