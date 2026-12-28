package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;

/** The temporary pause between two strolls of an animal with no herd. F2.3 removes both. */
public final class LingerGameTests {
    private static final int WATCH_TICKS = 2_400;
    private static final int SHORTEST_PAUSE_TICKS = 200;

    private LingerGameTests() {
        throw new AssertionError("No LingerGameTests instances");
    }

    /** It is full, so it has no reason for a walk but a stroll. */
    public static void aLoneAnimalStandsBetweenTwoStrolls(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        helper.setTime(DrinkGameTests.MORNING);
        Dinosaur animal =
                DrinkGameTests.load(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        DrinkGameTests.FULL_PERCENT,
                        LandPathGameTests.START);
        int[] strolls = new int[1];
        // The ticks since the last stroll ended; the first pause began before the watch.
        int[] stands = {SHORTEST_PAUSE_TICKS};
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            if (!BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
                                stands[0]++;
                                return;
                            }
                            if (stands[0] > 0) {
                                strolls[0]++;
                                helper.assertTrue(
                                        stands[0] >= SHORTEST_PAUSE_TICKS,
                                        "it strolls again after " + stands[0] + " ticks");
                            }
                            stands[0] = 0;
                        })
                .thenExecute(() -> {
                    helper.assertTrue(strolls[0] >= 2, "the strolls: " + strolls[0]);
                    animal.discard();
                })
                .thenSucceed();
    }
}
