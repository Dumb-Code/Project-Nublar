package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.ActionClips;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.tslat.smartbrainlib.util.BrainUtil;

/** An act of an animal lasts as long as the clip that it plays, and every client plays that one. */
public final class ClipLengthGameTests {
    /** The ticks of a meal of a model with no clip for it. */
    private static final int WITHOUT_CLIP = 60;

    /** The Tyrannosaurus has two clips to eat, so 20 picks for two animals differ at least once. */
    private static final int MEALS = 20;

    private ClipLengthGameTests() {
        throw new AssertionError("No ClipLengthGameTests instances");
    }

    /** The blend of 10 ticks and the clip of 8.25 seconds. */
    public static void theLieDownLastsAsLongAsItsClip(GameTestHelper helper) {
        checkLieDown(helper, EntityInit.BRACHIOSAURUS.get(), 175);
    }

    /** The lie-down of the Gallimimus is a formula. */
    public static void aModelWithNoLengthKeepsTodaysTime(GameTestHelper helper) {
        checkLieDown(helper, EntityInit.GALLIMIMUS.get(), 69);
    }

    /** A tired adult lies down by its own behaviour for some ticks, and then it rests. */
    private static void checkLieDown(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, int ticks) {
        BabyGameTests.prepare(helper);
        Dinosaur animal = GrowthGameTests.spawn(helper, type, 1);
        animal.setNoAi(false);
        long[] start = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            DinoNeedsUtils.setCurrentStamina(
                                    animal, DinoNeedsUtils.getMaxStamina(animal) * 0.1F);
                            BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
                        })
                .thenWaitUntil(() -> helper.assertTrue(animal.isSitting(), "it does not lie down"))
                .thenExecute(() -> start[0] = helper.getTick())
                .thenWaitUntil(() -> helper.assertFalse(animal.isSitting(), "it still lies down"))
                .thenExecute(() -> {
                    GrowthGameTests.assertNear(
                            helper,
                            helper.getTick() - start[0],
                            ticks,
                            1,
                            "the ticks in which " + animal.drawnModel() + " lies down");
                    helper.assertTrue(animal.isResting(), "it does not rest after the lie-down");
                    animal.discard();
                })
                .thenSucceed();
    }

    /**
     * Two animals eat. Each has a pick of its own, and a client gets it in one packet with the
     * state of the meal. The animals are not in the world, so no player takes the packet first.
     */
    public static void theVariantReachesAClientWithItsMeal(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur first = GrowthGameTests.create(helper, type);
        Dinosaur second = GrowthGameTests.create(helper, type);
        Dinosaur onClient =
                type.create(new ClientSideLevel(helper.getLevel()), EntitySpawnReason.LOAD);
        helper.assertTrue(onClient != null, "no animal on the client");
        int different = 0;
        for (int meal = 0; meal < MEALS; meal++) {
            endMeal(first);
            ActionClips.Round round = ActionClips.startMeal(first, WITHOUT_CLIP);
            DinoAnimationUtils.setAnimationState(first, "eat", true);
            ActionClips.Round other = ActionClips.startMeal(second, WITHOUT_CLIP);
            assertVariant(helper, first, round.variant());
            assertVariant(helper, second, other.variant());
            different += round.variant() == other.variant() ? 0 : 1;

            List<SynchedEntityData.DataValue<?>> packet = first.getEntityData().packDirty();
            helper.assertTrue(packet != null, "nothing goes to the client");
            onClient.getEntityData().assignValues(packet);

            helper.assertTrue(onClient.isEating(), "the client does not know that it eats");
            helper.assertValueEqual(onClient.actionVariant(), round.variant(), "on the client");
        }
        helper.assertTrue(different > 0, "the second animal has the pick of the first");
        helper.succeed();
    }

    /** Ends the meal and takes back its pick, and the clients hear of both. */
    private static void endMeal(Dinosaur animal) {
        DinoAnimationUtils.setAnimationState(animal, "eat", false);
        animal.getEntityData().set(Dinosaur.ACTION_VARIANT, (byte) 0);
        animal.getEntityData().packDirty();
    }

    private static void assertVariant(GameTestHelper helper, Dinosaur animal, int variant) {
        int synced = animal.getEntityData().get(Dinosaur.ACTION_VARIANT);
        helper.assertValueEqual(synced, variant + 1, "the synced value of candidate " + variant);
        helper.assertTrue(synced > 0, "the server picked no clip");
    }
}
