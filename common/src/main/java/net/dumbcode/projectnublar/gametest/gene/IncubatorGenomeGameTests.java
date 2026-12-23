package net.dumbcode.projectnublar.gametest.gene;

import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What the end of an incubation does with the genome of the egg: the ready egg keeps it, and its
 * risk decides whether the egg dies. The class lives in this package because the machine tests name
 * no genome class.
 */
public final class IncubatorGenomeGameTests {
    private static final BlockPos MASTER = new BlockPos(10, 1, 10);

    /** A pane x whose egg would cut the one in the middle of the bed. */
    private static final int NEAR_PX = 60;

    /** The genome of {@link #riskyGenome} fails on the first roll and not on the second one. */
    private static final float LOW_ROLL = 0.1F;

    private static final float HIGH_ROLL = 0.5F;

    private IncubatorGenomeGameTests() {
        throw new AssertionError("No instances");
    }

    /** A Tyrannosaurus with 40 % of a donor: a failure chance of 25 % x 0.8² = 16 %. */
    private static DinoData riskyGenome() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.TYRANNOSAURUS_REX.get());
        genome.setBasePercentage(60);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 40);
        return genome;
    }

    private static ItemStack riskyEgg() {
        DinoData genome = riskyGenome();
        genome.setIncubationProgress(0);
        ItemStack egg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        genome.saveTo(egg);
        return egg;
    }

    /**
     * The ready egg has the genome with no progress left on it, and the colours that are hidden.
     */
    public static void aFinishedIncubatorEggKeepsItsGenomeAndItsHiddenColours(
            GameTestHelper helper) {
        HiddenColours hidden = new HiddenColours(Map.of(VariantLayer.ownSet("base"), 0x8E583D));
        ItemStack egg = riskyEgg();
        hidden.saveTo(egg);
        ItemStack ready = IncubatorFixtures.incubate(helper, MASTER, egg);
        assertItem(helper, ready, ItemInit.INCUBATED_EGG.get());
        helper.assertValueEqual(DinoData.fromStack(ready), riskyGenome(), "the genome");
        helper.assertValueEqual(HiddenColours.of(ready), hidden, "the hidden colours");
        helper.succeed();
    }

    /** A dead egg stays where it was, and its body still takes its room on the bed. */
    public static void aForcedFailureLeavesACrackedArtificialEggAtItsSpot(GameTestHelper helper) {
        double chance = DinoData.fromStack(riskyEgg()).eggValues().failureChance();
        helper.assertTrue(
                chance > LOW_ROLL && chance < HIGH_ROLL, "the genome fails with " + chance);
        IncubatorBlockEntity incubator = withEgg(helper, riskyEgg());
        var spot = incubator.eggSpot(0);
        incubator.queueRolls(new float[] {LOW_ROLL});
        IncubatorFixtures.finish(helper, incubator, 1);

        assertItem(helper, incubator.getItem(0), ItemInit.CRACKED_ARTIFICIAL_EGG.get());
        helper.assertValueEqual(incubator.eggKind(0), EggKind.DEAD, "what the place shows");
        helper.assertTrue(spot != null && spot.equals(incubator.eggSpot(0)), "the spot changed");
        helper.assertValueEqual(
                incubator.eggSpecies(0), EntityInit.TYRANNOSAURUS_REX.get(), "the species");

        ItemStack next = IncubatorFixtures.rexEgg();
        helper.assertFalse(offer(helper, incubator, next), "an egg cuts the dead one");
        incubator.removeItem(0, 1);
        helper.assertTrue(offer(helper, incubator, next), "the free spot is refused");
        helper.succeed();
    }

    private static boolean offer(
            GameTestHelper helper, IncubatorBlockEntity incubator, ItemStack egg) {
        return IncubatorFixtures.offerEgg(
                helper, incubator, egg, NEAR_PX, IncubatorFixtures.MID_PY);
    }

    /** The same genome with a better roll. */
    public static void aRollOverTheChanceGivesTheIncubatedEgg(GameTestHelper helper) {
        IncubatorBlockEntity incubator = withEgg(helper, riskyEgg());
        incubator.queueRolls(new float[] {HIGH_ROLL});
        IncubatorFixtures.finish(helper, incubator, 1);
        assertItem(helper, incubator.getItem(0), ItemInit.INCUBATED_EGG.get());
        helper.assertValueEqual(incubator.eggKind(0), EggKind.READY, "what the place shows");
        helper.succeed();
    }

    /** A genome with no donor and no edit is ready also on the lowest roll. */
    public static void anEggOfACleanGenomeNeverFails(GameTestHelper helper) {
        ItemStack egg = IncubatorFixtures.rexEgg();
        helper.assertValueEqual(
                DinoData.fromStack(egg).eggValues().failureChance(), 0.0, "the failure chance");
        IncubatorBlockEntity incubator = withEgg(helper, egg);
        incubator.queueRolls(new float[] {0});
        IncubatorFixtures.finish(helper, incubator, 1);
        assertItem(helper, incubator.getItem(0), ItemInit.INCUBATED_EGG.get());
        helper.succeed();
    }

    /** Places an Incubator with power, plant matter and this egg in the middle of its bed. */
    private static IncubatorBlockEntity withEgg(GameTestHelper helper, ItemStack egg) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        incubator.setItem(IncubatorMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, 5));
        IncubatorFixtures.putEgg(
                helper, incubator, egg, IncubatorFixtures.MID_PX, IncubatorFixtures.MID_PY);
        return incubator;
    }

    private static void assertItem(GameTestHelper helper, ItemStack stack, Item item) {
        helper.assertTrue(
                stack.is(item) && stack.getCount() == 1, "the stack is " + stack + ", not " + item);
    }
}
