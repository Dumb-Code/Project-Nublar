package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PiebaldPattern;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGene;
import net.dumbcode.projectnublar.api.dinosaur.PigmentGenes;
import net.dumbcode.projectnublar.api.dinosaur.PigmentLook;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.api.fossil.FossilSet;
import net.dumbcode.projectnublar.api.fossil.FossilTable;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/** The carcass that a dead dinosaur leaves (F2.1): its stages, its meat, its bones and its end. */
public final class CarcassGameTests {
    private static final double TOLERANCE = 1.0E-3;

    /** How far a hunger bar may sink by itself in a test. */
    private static final double HUNGER_TOLERANCE = 0.5;

    private static final float TYRANNOSAURUS_POOL = 80;
    private static final int TYRANNOSAURUS_STAGES = 4;

    /** The ticks in which a player can harvest a carcass once. */
    private static final int USE_GAP_TICKS = 10;

    private static final int CARCASS_TICKS = 24_000;

    /** What an old carcass has left to lie: longer than the blows of the test on it take. */
    private static final int AGEING_TICKS = 40;

    /** No meat eater sleeps for the next 1,000 ticks: a sleeping one does not go to a carcass. */
    private static final int MORNING = 1_000;

    /**
     * The first round of a Velociraptor's eat clip in ticks: the blend of 10 and the 80 of the
     * animation file.
     */
    private static final int VELOCIRAPTOR_ROUND_TICKS = 90;

    /** An animal that still wanted food would take more than one share in this time. */
    private static final int NO_MORE_BITES_TICKS = 40;

    /** The clip runs, and the first bite is still to come. */
    private static final int BEFORE_A_BITE_TICKS = 10;

    /** A body that moves so far in each tick does not stand. */
    private static final double SWAY_BLOCKS = 0.1;

    /** The brain of the animal has seen a change of its food. */
    private static final int NOTICE_TICKS = 2;

    /** The least ticks between two meals: a client reads the clip only when the pose begins. */
    private static final int LEAST_GAP_TICKS = 3;

    private static final float DEADLY = 100_000F;
    private static final String DEATH_TIME_KEY = "death_game_time";
    private static final String REMAINS_KEY = "remains";

    private CarcassGameTests() {
        throw new AssertionError("No CarcassGameTests instances");
    }

    // The death and the end of a carcass.

    /** A Triceratops has 67 hunger, so its carcass holds 67 points; the dead animal is gone. */
    public static void aKilledTriceratopsLeavesOneCarcassAfterItsDeathClip(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), 1);
        kill(helper, animal);
        helper.assertTrue(carcasses(helper).isEmpty(), "a carcass before the death clip");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isRemoved(), "still dying"))
                .thenExecute(() -> {
                    CarcassEntity carcass = onlyCarcass(helper);
                    assertPool(helper, carcass, 67, 4);
                    assertNear(helper, carcass.getBbWidth(), 1.45, "the width");
                    assertNear(helper, carcass.getBbHeight(), 3.0, "the height");
                    helper.assertTrue(
                            carcass.species() == EntityInit.TRICERATOPS.get(), "the species");
                    helper.assertTrue(
                            entities(helper, Dinosaur.class).isEmpty(), "a dinosaur is left");
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** The test sets the death back by a day but ten ticks: the carcass goes with no drops. */
    public static void aCarcassGoesAfter24000Ticks(GameTestHelper helper) {
        CarcassEntity fresh = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        CompoundTag saved = save(helper, fresh);
        fresh.discard();
        long now = helper.getLevel().getGameTime();
        helper.assertValueEqual(saved.getLongOr(DEATH_TIME_KEY, -1), now, "the death time");
        saved.putLong(DEATH_TIME_KEY, now - CARCASS_TICKS + 10);
        CarcassEntity old = load(helper, saved);
        helper.assertValueEqual(old.tintStep(), 3, "the tint step of an old carcass");
        helper.startSequence()
                .thenExecuteAfter(
                        8, () -> helper.assertFalse(old.isRemoved(), "the carcass went too soon"))
                .thenExecuteAfter(
                        4,
                        () -> {
                            helper.assertTrue(old.isRemoved(), "the carcass stays after its time");
                            helper.assertTrue(drops(helper).isEmpty(), "drops: " + drops(helper));
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** A plain entity is not picked by the crosshair, so this one must say it is. */
    public static void theCarcassIsPickable(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        helper.assertTrue(carcass.isPickable(), "the carcass is not pickable");
        carcass.discard();
        helper.assertFalse(carcass.isPickable(), "a carcass that is gone is pickable");
        succeed(helper);
    }

    /** A hatchling that is seen from 48 blocks does not vanish when its carcass appears. */
    public static void aNewbornCarcassIsDrawnFrom48Blocks(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        helper.assertTrue(carcass.shouldRenderAtSqrDistance(47 * 47), "not drawn at 47 blocks");
        helper.assertFalse(carcass.shouldRenderAtSqrDistance(49 * 49), "drawn at 49 blocks");
        succeed(helper);
    }

    /** Between two tests of its ground it gets no gravity: a new speed goes to each player near. */
    public static void aRestingCarcassHasNoSpeedAndFallsWhenItsBlockGoes(GameTestHelper helper) {
        BlockPos block = GrowthGameTests.MIDDLE;
        helper.setBlock(block, Blocks.STONE);
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), block.above(), 1);
        double top = carcass.getY();
        helper.startSequence()
                .thenIdle(5)
                .thenExecuteFor(
                        20,
                        () ->
                                helper.assertValueEqual(
                                        carcass.getDeltaMovement(), Vec3.ZERO, "the speed at rest"))
                .thenExecute(() -> {
                    assertNear(helper, carcass.getY(), top, "the height at rest");
                    helper.setBlock(block, Blocks.AIR);
                })
                .thenExecuteAfter(
                        15, () -> assertNear(helper, carcass.getY(), top - 1, "the height after"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    // The harvest.

    /** A use takes a stage; one in the same tick and one nine ticks later take none. */
    public static void aUseTakesOneStageAndASecondUseWithinTenTicksTakesNone(
            GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Player player = player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        assertPool(helper, carcass, TYRANNOSAURUS_POOL, TYRANNOSAURUS_STAGES);
        use(player, carcass);
        assertPool(helper, carcass, 60, 3);
        use(player, carcass);
        assertPool(helper, carcass, 60, 3);
        helper.startSequence()
                .thenExecuteAfter(
                        USE_GAP_TICKS - 1,
                        () -> {
                            use(player, carcass);
                            assertPool(helper, carcass, 60, 3);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            use(player, carcass);
                            assertPool(helper, carcass, 40, 2);
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** 200 uses on fresh carcasses: 1 or 2 pieces each, and both counts come up. */
    public static void aUseDropsOneOrTwoRawMeatOfTheSpecies(GameTestHelper helper) {
        checkUses(helper, ItemStack.EMPTY, 1, 2);
        succeed(helper);
    }

    /** 200 uses with Looting III: the table adds 3 pieces, never fewer and never more. */
    public static void aUseWithLootingThreeDropsFourOrFive(GameTestHelper helper) {
        checkUses(helper, enchanted(helper, Enchantments.LOOTING, 3), 4, 5);
        succeed(helper);
    }

    public static void anAdventurePlayerGetsNothingAndTheCarcassKeepsItsPool(
            GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        use(player(helper, GameType.ADVENTURE, new ItemStack(Items.IRON_SWORD)), carcass);
        assertUntouched(helper, carcass);
        // The refused use must not start the gap of the next player.
        use(player(helper, GameType.SURVIVAL, ItemStack.EMPTY), carcass);
        assertPool(helper, carcass, 60, 3);
        succeed(helper);
    }

    public static void aSurvivalPlayerWithAnEmptyHandHarvests(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        int before = carcass.stagesLeft();
        InteractionResult result = use(player(helper, GameType.SURVIVAL, ItemStack.EMPTY), carcass);
        helper.assertTrue(result.consumesAction(), "the use gave " + result);
        helper.assertValueEqual(carcass.stagesLeft(), before - 1, "the stages");
        int meat = count(helper, meat(helper, "velociraptor_raw_meat"));
        helper.assertTrue(meat == 1 || meat == 2, "raptor meat: " + meat);
        succeed(helper);
    }

    public static void anOffHandUseDoesNothing(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Player player = player(helper, GameType.SURVIVAL, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.IRON_SWORD));
        player.interactOn(carcass, InteractionHand.OFF_HAND, Vec3.ZERO);
        assertUntouched(helper, carcass);
        succeed(helper);
    }

    /**
     * A table of the test gives 1 leather only for shears: the roll tells a table what the player
     * cuts with. A sword and an empty hand get nothing.
     */
    public static void aPackTableCanAskForTheTool(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        ItemPredicate.Builder shears =
                ItemPredicate.Builder.item()
                        .of(
                                helper.getLevel().registryAccess().lookupOrThrow(Registries.ITEM),
                                Items.SHEARS);
        LootTable table =
                LootTable.lootTable()
                        .withPool(
                                LootPool.lootPool()
                                        .add(LootItem.lootTableItem(Items.LEATHER))
                                        .when(MatchTool.toolMatches(shears)))
                        .build();
        List<ItemStack> cut = roll(helper, table, carcass, new ItemStack(Items.SHEARS));
        helper.assertTrue(
                cut.size() == 1 && cut.getFirst().is(Items.LEATHER) && cut.getFirst().count() == 1,
                "with shears: " + cut);
        List<ItemStack> hand = roll(helper, table, carcass, ItemStack.EMPTY);
        helper.assertTrue(hand.isEmpty(), "with an empty hand: " + hand);
        List<ItemStack> sword = roll(helper, table, carcass, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(sword.isEmpty(), "with a sword: " + sword);
        succeed(helper);
    }

    // Cooked meat.

    public static void theCarcassOfAnAnimalThatDiedOnFireGivesCookedMeat(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        animal.igniteForSeconds(10);
        kill(helper, animal);
        assertGivesCookedMeatAfterTheDeath(helper, animal);
    }

    public static void ofOneKilledWithFireAspectToo(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Player killer =
                player(helper, GameType.SURVIVAL, enchanted(helper, Enchantments.FIRE_ASPECT, 1));
        ServerLevel level = helper.getLevel();
        animal.hurtServer(level, level.damageSources().playerAttack(killer), DEADLY);
        helper.assertTrue(animal.isDeadOrDying(), "the animal lives");
        helper.assertFalse(animal.isOnFire(), "the animal burns, which hides the sword's rule");
        assertGivesCookedMeatAfterTheDeath(helper, animal);
    }

    /** The fire goes out, and the meat stays cooked. */
    public static void aCarcassSetOnFireGivesCookedMeatFromThenOn(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        helper.assertFalse(carcass.isCooked(), "a fresh carcass is cooked");
        carcass.igniteForTicks(100);
        helper.startSequence()
                .thenExecuteAfter(3, carcass::clearFire)
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertFalse(carcass.isOnFire(), "the carcass still burns");
                            assertGivesCookedMeat(helper, carcass);
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    // The remains.

    /** The meat goes with the last use; then one bone per tick drops, and the last one ends it. */
    public static void theLastStageOfATyrannosaurusDropsFreshBonesOfItsSetOneStackPerTickThenGoes(
            GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        for (int stage = 1; stage < TYRANNOSAURUS_STAGES; stage++) {
            carcass.takeShare();
        }
        helper.assertValueEqual(carcass.stagesLeft(), 1, "the stages before the last use");
        use(player(helper, GameType.SURVIVAL, ItemStack.EMPTY), carcass);
        assertPool(helper, carcass, 0, 0);
        helper.assertValueEqual(boneCount(helper), 0, "the bones at the last use");
        int[] last = {0};
        helper.startSequence()
                .thenWaitUntil(() -> {
                    int bones = boneCount(helper);
                    boolean isOneMore = bones == last[0] + 1;
                    if (!isOneMore && bones > last[0]) {
                        helper.fail(bones - last[0] + " bones in one tick");
                    }
                    last[0] = bones;
                    helper.assertTrue(carcass.isRemoved(), "the carcass still drops its bones");
                    helper.assertTrue(isOneMore, "the carcass went a tick after its last bone");
                })
                .thenExecute(() -> {
                    helper.assertTrue(last[0] > 1, "bones: " + last[0]);
                    assertBonesOf(helper, EntityInit.TYRANNOSAURUS_REX.get());
                })
                .thenExecuteAfter(
                        3, () -> helper.assertValueEqual(boneCount(helper), last[0], "the bones"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** A save between two bones: the old and the new carcass drop the rolled list, each once. */
    public static void aSaveAfterTheFirstBoneLoadsWithTheSameListAndDropsTheRest(
            GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        drain(carcass);
        List<CarcassEntity> loaded = new ArrayList<>();
        List<ItemStack> rolled = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(boneCount(helper), 1, "the bones"))
                .thenExecute(() -> {
                    CompoundTag saved = save(helper, carcass);
                    rolled.addAll(saved.read(REMAINS_KEY, ItemStack.CODEC.listOf()).orElseThrow());
                    helper.assertTrue(rolled.size() > 2, "a short list: " + rolled);
                    carcass.discard();
                    loaded.add(load(helper, saved));
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(loaded.getFirst().isRemoved(), "still dropping"))
                .thenExecute(() -> {
                    helper.assertValueEqual(boneCount(helper), rolled.size(), "all bones");
                    assertBonesOf(helper, EntityInit.TYRANNOSAURUS_REX.get());
                    for (ItemStack bone : rolled) {
                        helper.assertValueEqual(
                                countSame(drops(helper), bone),
                                countSame(rolled, bone),
                                "the count of " + bone);
                    }
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** A Tyrannosaurus of half its growth holds 40 points and leaves no bone. */
    public static void aCarcassOfAHalfGrownAnimalLeavesMeatAndNoBones(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.5);
        assertNear(helper, carcass.pool(), 40, "the pool");
        use(player(helper, GameType.SURVIVAL, ItemStack.EMPTY), carcass);
        drain(carcass);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(carcass.isRemoved(), "the empty carcass stays");
                            helper.assertTrue(
                                    count(helper, meat(helper, "tyrannosaurus_rex_raw_meat")) > 0,
                                    "no meat");
                            helper.assertValueEqual(boneCount(helper), 0, "the bones");
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    public static void aNewbornCarcassHasOneStageAndThenGoes(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        assertPool(helper, carcass, 1, 1);
        use(player(helper, GameType.SURVIVAL, ItemStack.EMPTY), carcass);
        helper.assertValueEqual(carcass.stagesLeft(), 0, "the stages after a use");
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(carcass.isRemoved(), "the empty carcass stays");
                            helper.assertValueEqual(boneCount(helper), 0, "the bones");
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** Needs {@code body.remains_min_growth} = 0, which its environment sets. */
    public static void withAMinimumGrowthOfZeroANewbornCarcassLeavesBones(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0);
        drain(carcass);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(carcass.isRemoved(), "still dropping"))
                .thenExecute(() -> helper.assertTrue(boneCount(helper) > 0, "no bones"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** Harvests a whole raptor carcass: its meat and its bones, and no tooth of the old drops. */
    public static void aKilledVelociraptorDropsNoTeeth(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Player killer = player(helper, GameType.SURVIVAL, new ItemStack(Items.IRON_SWORD));
        ServerLevel level = helper.getLevel();
        animal.hurtServer(level, level.damageSources().playerAttack(killer), DEADLY);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isRemoved(), "still dying"))
                .thenExecute(() -> {
                    helper.assertTrue(drops(helper).isEmpty(), "at the death: " + drops(helper));
                    use(killer, onlyCarcass(helper));
                    drain(onlyCarcass(helper));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                carcasses(helper).isEmpty(), "the carcass still drops its bones"))
                .thenExecute(() -> {
                    Item meat = meat(helper, "velociraptor_raw_meat");
                    helper.assertTrue(count(helper, meat) > 0, "no meat");
                    helper.assertTrue(boneCount(helper) > 0, "no bones");
                    assertBonesOf(helper, EntityInit.VELOCIRAPTOR.get());
                    for (ItemStack stack : drops(helper)) {
                        helper.assertTrue(
                                stack.is(meat) || stack.is(ItemInit.FRESH_BONE.get()),
                                "a wrong drop: " + stack);
                    }
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    // The meat eaters.

    /** With its own AI beside the carcass: one bite a second, each a share of 20 points. */
    public static void aBiteShrinksThePoolByOneShareAndFeedsTheBiter(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Dinosaur biter = GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        makeHungry(biter, 20);
        biter.setNoAi(false);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(carcass.pool() < TYRANNOSAURUS_POOL, "no bite"))
                .thenExecute(() -> {
                    assertPool(helper, carcass, 60, 3);
                    assertHunger(helper, biter, 40);
                })
                .thenExecuteAfter(15, () -> assertPool(helper, carcass, 60, 3))
                .thenExecuteAfter(
                        10,
                        () -> {
                            assertPool(helper, carcass, 40, 2);
                            assertHunger(helper, biter, 60);
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** With its own AI: the raptor starts ten blocks away, and it eats only when it stands. */
    public static void aHungryVelociraptorWalksToACarcassAndEats(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass =
                carcassOf(helper, EntityInit.TRICERATOPS.get(), GrowthGameTests.MIDDLE.east(4), 1);
        Dinosaur raptor =
                GrowthGameTests.spawn(
                        helper, EntityInit.VELOCIRAPTOR.get(), GrowthGameTests.MIDDLE.west(6), 1);
        float full = carcass.pool();
        makeHungry(raptor, 2);
        raptor.setNoAi(false);
        helper.onEachTick(() ->
                helper.assertFalse(
                        raptor.isEating() && !raptor.stoodInLastTick(), "it glides as it eats"));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < full, "no bite"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            raptor.distanceTo(carcass) < 5,
                            "the raptor eats from " + raptor.distanceTo(carcass) + " blocks");
                    helper.assertTrue(raptor.needs().getHunger() > 10, "the raptor is not fed");
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** One share fills it in the middle of its clip. The rest of the meat stays. */
    public static void aFullAnimalFinishesItsRound(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Biter biter = new Biter(helper, 0.5F);
        helper.startSequence()
                .thenWaitUntil(biter::assertMealIsOver)
                .thenExecute(() -> {
                    helper.assertFalse(DinoNeedsUtils.isHungry(biter.raptor), "it is not full");
                    biter.assertAteOneRound();
                })
                .thenExecuteFor(NO_MORE_BITES_TICKS, () -> assertPool(helper, carcass, 60, 3))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** The carcass of a newborn is one bite. It is gone while the raptor still eats. */
    public static void anEmptyCarcassDoesNotCutTheClip(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        Biter biter = new Biter(helper, 0.5F);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(carcass.isRemoved(), "the carcass is not eaten up"))
                .thenExecute(() -> helper.assertTrue(biter.raptor.isEating(), "the clip is cut"))
                .thenWaitUntil(biter::assertMealIsOver)
                .thenExecute(() -> {
                    helper.assertTrue(DinoNeedsUtils.isHungry(biter.raptor), "one bite fills it");
                    biter.assertAteOneRound();
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /**
     * The carcass is pushed 8 blocks away, and the raptor goes after it. At its second meal the
     * carcass goes with all its meat.
     */
    public static void aLostCarcassStopsTheMealAtOnce(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Biter biter = new Biter(helper, 0.25F);
        helper.startSequence()
                .thenWaitUntil(() -> biter.assertEatsFor(BEFORE_A_BITE_TICKS))
                .thenExecute(() -> pushAway(helper, carcass))
                .thenExecuteAfter(
                        NOTICE_TICKS,
                        () -> helper.assertFalse(biter.raptor.isEating(), "it eats from afar"))
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(biter.meals, 2, "the meals");
                    biter.assertEatsFor(BEFORE_A_BITE_TICKS);
                })
                .thenExecute(() -> {
                    biter.assertClientSawTheGap();
                    assertUntouched(helper, carcass);
                    carcass.discard();
                })
                .thenExecuteAfter(
                        NOTICE_TICKS,
                        () -> helper.assertFalse(biter.raptor.isEating(), "it eats nothing"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** Nothing cuts the last round of a full animal but the loss of its carcass. */
    public static void aFullAnimalStopsWhenItsCarcassIsPushedAway(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Biter biter = new Biter(helper, 0.5F);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertFalse(DinoNeedsUtils.isHungry(biter.raptor), "it is not full"))
                .thenExecute(() -> {
                    helper.assertTrue(biter.raptor.isEating(), "the clip is cut");
                    pushAway(helper, carcass);
                })
                .thenExecuteAfter(
                        NOTICE_TICKS,
                        () -> helper.assertFalse(biter.raptor.isEating(), "it eats from afar"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** The share that it took counts. After the flinch a new meal begins with a whole round. */
    public static void aHitStopsACarcassMealAndItBeginsAnew(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        float full = carcass.pool();
        Biter biter = new Biter(helper, 0.1F);
        float[] fed = new float[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < full, "no bite"))
                .thenExecute(() -> {
                    fed[0] = biter.raptor.needs().getHunger();
                    biter.raptor.hurtServer(
                            helper.getLevel(), biter.raptor.damageSources().generic(), 1);
                })
                .thenExecuteAfter(
                        NOTICE_TICKS,
                        () -> {
                            helper.assertFalse(biter.raptor.isEating(), "it eats on");
                            assertHunger(helper, biter.raptor, fed[0]);
                            assertNear(helper, carcass.pool(), full / 2, "the pool");
                        })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(biter.meals, 2, "the meals");
                    biter.assertMealIsOver();
                })
                .thenExecute(() -> {
                    biter.assertAteOneRound();
                    helper.assertValueEqual(carcass.stagesLeft(), 0, "the stages");
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /**
     * The test moves the raptor to and fro in its water, as a current can. It eats all the same,
     * until it wants to get to a bank.
     */
    public static void aWaderEatsFromACarcassUntilItSeeksABank(GameTestHelper helper) {
        prepareMeatEaters(helper);
        WaterGameTests.Pond pond = WaterGameTests.Pond.pit(helper, 7, 17, 7, 17, 1);
        BlockPos place = GrowthGameTests.MIDDLE.below();
        carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), place, 1);
        Biter biter = new Biter(helper, place, 0.25F);
        Dinosaur raptor = biter.raptor;
        Vec3 start = raptor.position();
        helper.onEachTick(() -> {
            double aside = raptor.tickCount % 2 == 0 ? 0 : SWAY_BLOCKS;
            raptor.setPos(start.x + aside, raptor.getY(), start.z);
        });
        helper.startSequence()
                .thenWaitUntil(() -> biter.assertEatsFor(1))
                .thenExecute(() -> {
                    helper.assertValueEqual(raptor.waterMode(), Mode.WADE, "the water mode");
                    helper.assertFalse(raptor.stoodInLastTick(), "the raptor stands still");
                    raptor.setSeeksBank(true);
                })
                .thenExecuteAfter(
                        NOTICE_TICKS, () -> helper.assertFalse(raptor.isEating(), "it eats on"))
                .thenExecute(() -> clear(helper))
                .thenExecute(pond::end)
                .thenSucceed();
    }

    /** Out of the reach of an animal in the middle of the arena. */
    private static void pushAway(GameTestHelper helper, CarcassEntity carcass) {
        BlockPos place = GrowthGameTests.MIDDLE.west(8);
        carcass.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(place)));
    }

    /** A client reads the clip in the packet in which the pose begins. */
    public static void theVariantIsSetBeforeTheFlag(GameTestHelper helper) {
        prepareMeatEaters(helper);
        carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Biter biter = new Biter(helper, 0.5F);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(biter.raptor.isEating(), "it does not eat"))
                .thenExecute(() -> {
                    helper.assertValueEqual(biter.eatTicks, 1, "the ticks it eats");
                    byte variant = biter.raptor.getEntityData().get(Dinosaur.ACTION_VARIANT);
                    helper.assertTrue(variant != 0, "the pose begins with no clip");
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** A hungry Velociraptor with its own AI, and its meals so far. */
    private static final class Biter {
        private final GameTestHelper helper;
        private final Dinosaur raptor;
        private int meals;

        /** The ticks of the last meal. */
        private int eatTicks;

        /** The ticks since the last meal, or between the last two. */
        private int gapTicks;

        private boolean wasEating;

        Biter(GameTestHelper helper, float hungerShare) {
            this(helper, GrowthGameTests.MIDDLE, hungerShare);
        }

        Biter(GameTestHelper helper, BlockPos pos, float hungerShare) {
            this.helper = helper;
            this.raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), pos, 1);
            makeHungry(this.raptor, hungerShare * DinoNeedsUtils.getMaxHunger(this.raptor));
            this.raptor.setNoAi(false);
            helper.onEachTick(this::watch);
        }

        private void watch() {
            boolean isEating = this.raptor.isEating();
            if (isEating && !this.wasEating) {
                this.meals++;
                this.eatTicks = 0;
            } else if (!isEating && this.wasEating) {
                this.gapTicks = 0;
            }
            this.eatTicks += isEating ? 1 : 0;
            this.gapTicks += isEating ? 0 : 1;
            this.wasEating = isEating;
        }

        void assertEatsFor(int ticks) {
            this.helper.assertTrue(this.wasEating && this.eatTicks >= ticks, "it does not eat");
        }

        void assertMealIsOver() {
            this.helper.assertTrue(this.meals > 0 && !this.wasEating, "its meal is not over");
        }

        void assertClientSawTheGap() {
            this.helper.assertTrue(
                    this.gapTicks >= LEAST_GAP_TICKS,
                    "only " + this.gapTicks + " ticks between two meals");
        }

        void assertAteOneRound() {
            GrowthGameTests.assertNear(
                    this.helper, this.eatTicks, VELOCIRAPTOR_ROUND_TICKS, 1, "the ticks it eats");
        }
    }

    /**
     * The hatchling stands 5 blocks from its home, which reaches 8 blocks. One carcass lies 4
     * blocks from it and outside; the other one lies inside, and 7 blocks from it.
     */
    public static void aLoneHatchlingEatsTheCarcassInsideItsHomeAndNotTheNearerOneOutside(
            GameTestHelper helper) {
        prepareMeatEaters(helper);
        BlockPos start = GrowthGameTests.MIDDLE;
        EntityType<? extends Dinosaur> prey = EntityInit.VELOCIRAPTOR.get();
        CarcassEntity inside = carcassOf(helper, prey, start.west(7), 1);
        CompoundTag saved = save(helper, inside);
        Dinosaur hatchling =
                GrowthGameTests.spawn(helper, EntityInit.DILOPHOSAURUS.get(), start.west(5), 0);
        LabHatchling.onHatch(hatchling);
        hatchling.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(start)));
        CarcassEntity outside = load(helper, saved);
        outside.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(start.east(4))));
        float full = outside.pool();
        helper.startSequence()
                // A growth pass reads the home; the hatchling has no AI until then.
                .thenWaitUntil(() ->
                        helper.assertFalse(
                                LabHatchling.mayGoTo(hatchling, outside.getX(), outside.getZ()),
                                "the hatchling has no home yet"))
                .thenExecute(() -> {
                    makeHungry(hatchling, 1);
                    hatchling.setNoAi(false);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(inside.pool() < full, "no bite of the carcass inside"))
                .thenExecute(() -> assertNear(helper, outside.pool(), full, "the pool outside"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    public static void aHungryTriceratopsIgnoresIt(GameTestHelper helper) {
        prepareMeatEaters(helper);
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Dinosaur plantEater =
                GrowthGameTests.spawn(
                        helper, EntityInit.TRICERATOPS.get(), GrowthGameTests.MIDDLE.west(4), 1);
        Dinosaur meatEater =
                GrowthGameTests.spawn(
                        helper, EntityInit.VELOCIRAPTOR.get(), GrowthGameTests.MIDDLE.east(8), 1);
        helper.assertTrue(new CarcassEntity.MeatDiet().hasMeat(meatEater), "a raptor eats no meat");
        helper.assertFalse(
                new CarcassEntity.MeatDiet().hasMeat(plantEater), "a Triceratops eats meat");
        makeHungry(plantEater, 5);
        plantEater.setNoAi(false);
        helper.startSequence()
                .thenExecuteAfter(100, () -> assertUntouched(helper, carcass))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /**
     * The carcass is that of the death: that age counts for the meat and the bones, and the carcass
     * decays from that moment. Tyrannosaurus die just below, at and just above the growth of 0.75
     * that bones need, and then the growth clock moves by days while they fall. The second three
     * are saved in their fall and loaded again a day later.
     */
    public static void aCarcassHasTheAgeAndTheTimeOfTheDeath(GameTestHelper helper) {
        long deathTime = helper.getLevel().getGameTime();
        List<Fallen> fallen = new ArrayList<>();
        for (boolean isLoadedAgain : new boolean[] {false, true}) {
            int z = isLoadedAgain ? 18 : 6;
            fallen.add(Fallen.of(helper, new BlockPos(4, 1, z), 0.7499, 59.992, isLoadedAgain));
            fallen.add(Fallen.of(helper, new BlockPos(12, 1, z), 0.75, 60, isLoadedAgain));
            fallen.add(Fallen.of(helper, new BlockPos(20, 1, z), 0.7501, 60.008, isLoadedAgain));
        }
        GrowthGameTests.skipTicks(helper, GrowthCurve.TICKS_PER_DAY);

        int[] bones = {0};
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                carcasses(helper).size(), 6, "the number of carcasses"))
                .thenExecute(() -> {
                    fallen.forEach(animal -> animal.check(helper, deathTime));
                    for (int leavesNone : new int[] {0, 1, 3, 4}) {
                        drain(fallen.get(leavesNone).carcass(helper));
                    }
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(
                                    carcasses(helper).size(), 2, "the carcasses above 0.75");
                            helper.assertValueEqual(boneCount(helper), 0, "the bones up to 0.75");
                            drain(fallen.get(2).carcass(helper));
                        })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                carcasses(helper).size(),
                                1,
                                "the carcasses after the first with bones"))
                .thenExecute(() -> {
                    bones[0] = boneCount(helper);
                    helper.assertTrue(bones[0] > 0, "no bones above 0.75");
                    drain(fallen.get(5).carcass(helper));
                })
                .thenWaitUntil(() -> helper.assertTrue(carcasses(helper).isEmpty(), "a carcass"))
                .thenExecute(() ->
                        helper.assertTrue(
                                boneCount(helper) > bones[0], "no bones above 0.75 after a load"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /**
     * A dead Tyrannosaurus, and what its carcass must hold.
     *
     * @param animal the animal, in its fall
     * @param fraction its growth fraction at the death
     * @param pool the hunger points of its carcass
     */
    private record Fallen(Dinosaur animal, double fraction, double pool) {
        /** Kills an animal; {@code isLoadedAgain}: then saves it and loads it a day later. */
        static Fallen of(
                GameTestHelper helper,
                BlockPos pos,
                double fraction,
                double pool,
                boolean isLoadedAgain) {
            EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
            Dinosaur animal = GrowthGameTests.spawn(helper, type, pos, fraction);
            kill(helper, animal);
            if (isLoadedAgain) {
                CompoundTag saved = GrowthGameTests.save(helper, animal);
                animal.discard();
                GrowthGameTests.skipTicks(helper, GrowthCurve.TICKS_PER_DAY);
                animal = WalkScenes.loadDinosaur(helper, type, saved, pos);
            }
            return new Fallen(animal, fraction, pool);
        }

        CarcassEntity carcass(GameTestHelper helper) {
            Optional<UUID> id = Optional.of(this.animal.getUUID());
            return carcasses(helper).stream()
                    .filter(found -> found.animalId().equals(id))
                    .findFirst()
                    .orElseThrow(() ->
                            helper.assertionException(
                                    Component.literal(
                                            "no carcass of the animal of " + this.fraction)));
        }

        void check(GameTestHelper helper, long deathTime) {
            CarcassEntity carcass = this.carcass(helper);
            CompoundTag saved = save(helper, carcass);
            String who = " of the animal of " + this.fraction;
            assertNear(helper, carcass.pool(), this.pool, "the pool" + who);
            GrowthGameTests.assertNear(
                    helper,
                    saved.getFloatOr("growth_fraction", -1),
                    this.fraction,
                    1.0E-6,
                    "the growth fraction" + who);
            helper.assertValueEqual(
                    saved.getLongOr(DEATH_TIME_KEY, -1), deathTime, "the time of the death" + who);
        }
    }

    // The save, the look and the damage.

    public static void aCarcassSurvivesSaveAndLoad(GameTestHelper helper) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.8);
        CarcassEntity.spawnFrom(animal);
        CarcassEntity carcass = onlyCarcass(helper);
        carcass.igniteForTicks(5);
        carcass.takeShare();
        helper.startSequence()
                .thenExecuteAfter(
                        8,
                        () -> {
                            CompoundTag saved = save(helper, carcass);
                            carcass.discard();
                            CarcassEntity loaded = load(helper, saved);
                            helper.assertTrue(
                                    loaded.species() == EntityInit.TYRANNOSAURUS_REX.get(),
                                    "the species");
                            helper.assertValueEqual(
                                    loaded.displayGenome(0), animal.getDinoData(), "the genome");
                            helper.assertValueEqual(
                                    loaded.animalId().orElseThrow(),
                                    animal.getUUID(),
                                    "the animal");
                            assertNear(
                                    helper,
                                    loaded.sizeRatio(),
                                    BodyMass.sizeRatio(animal),
                                    "the size ratio");
                            EntityDimensions body = animal.bodyBox();
                            assertNear(helper, loaded.getBbWidth(), body.width(), "the width");
                            assertNear(helper, loaded.getBbHeight(), body.height(), "the height");
                            assertNear(helper, loaded.pool(), carcass.pool(), "the pool");
                            helper.assertTrue(
                                    loaded.pool() < 64, "the pool is full: " + loaded.pool());
                            helper.assertValueEqual(
                                    loaded.stagesLeft(), carcass.stagesLeft(), "the stages");
                            helper.assertTrue(loaded.isCooked(), "the meat is raw again");
                            helper.assertValueEqual(
                                    save(helper, loaded).getLongOr(DEATH_TIME_KEY, -1),
                                    saved.getLongOr(DEATH_TIME_KEY, -2),
                                    "the death time");
                            // The bones of an 0.8 grown animal: the growth fraction was kept.
                            drain(loaded);
                            animal.discard();
                        })
                .thenWaitUntil(() -> helper.assertTrue(carcasses(helper).isEmpty(), "bones"))
                .thenExecute(() -> helper.assertTrue(boneCount(helper) > 0, "no bones"))
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /**
     * A piebald Velociraptor that carries albino, of a skin set that is not the base set, with a
     * belly of the base set. Its carcass has each of these values after a save and a load, and the
     * colours of a piebald carcass stay as they are for the skin to darken.
     */
    public static void aCarcassKeepsThePigmentGenesAndTheSkinSetOverSaveAndLoad(
            GameTestHelper helper) {
        PigmentGenes genes =
                PigmentGenes.NORMAL
                        .with(PigmentGene.CELLS, PigmentCondition.PIEBALD, PigmentCondition.PIEBALD)
                        .with(PigmentGene.DARK, PigmentCondition.NORMAL, PigmentCondition.ALBINO);
        PigmentLook look =
                new PigmentLook(
                        new PigmentLook.HalfLook(
                                0.75,
                                1234,
                                Optional.of(
                                        new PigmentLook.Piebald(PiebaldPattern.SPLASHES, 9, 0.4)),
                                0),
                        Optional.empty(),
                        Optional.empty());
        LayerPicks picks =
                new LayerPicks(
                        Map.of("base", "sorna"),
                        List.of(new VariantLayer("sorna", "back"), VariantLayer.ownSet("belly")));
        Map<VariantLayer, LayerColour> colours =
                Map.of(new VariantLayer("sorna", "back"), LayerColour.of(0xC86432));
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        DinoData genome =
                DefaultBase.cleanGenome(type)
                        .withPigment(genes)
                        .withLookChoices(sornaLook(picks))
                        .withVariation(rolledMale(colours, look));
        Dinosaur animal =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, type),
                        GrowthGameTests.MIDDLE,
                        genome,
                        1);
        CarcassEntity.spawnFrom(animal);
        animal.discard();
        CarcassEntity carcass = onlyCarcass(helper);
        CompoundTag saved = save(helper, carcass);
        carcass.discard();

        CarcassEntity loaded = load(helper, saved);

        for (int step = 0; step < 4; step++) {
            DinoData shown = loaded.displayGenome(step);
            String when = " at step " + step;
            helper.assertValueEqual(shown.pigment(), genes, "the pigment genes" + when);
            helper.assertValueEqual(
                    shown.variation().pigmentLook(), look, "the strength and the patches" + when);
            Phenotype phenotype = shown.lookChoices().phenotype();
            helper.assertValueEqual(phenotype.modelVariant(), "sorna", "the skin set" + when);
            helper.assertValueEqual(
                    phenotype.layers().orElseThrow(), picks, "the layer picks" + when);
            helper.assertValueEqual(
                    shown.variation().layerColours(), colours, "the rolled colours" + when);
            helper.assertValueEqual(shown.gender(), Gender.MALE, "the sex" + when);
        }
        succeed(helper);
    }

    private static LookChoices sornaLook(LayerPicks picks) {
        Phenotype phenotype =
                new Phenotype(Optional.of("sorna"), Optional.empty(), Optional.of(picks));
        return new LookChoices(phenotype, Optional.empty(), Optional.empty(), List.of());
    }

    private static CloneVariation rolledMale(
            Map<VariantLayer, LayerColour> colours, PigmentLook look) {
        return new CloneVariation(
                Map.of(),
                1,
                Optional.of(Gender.MALE),
                RiskBehaviour.NONE,
                Map.of(),
                colours,
                Optional.empty(),
                false,
                false,
                look);
    }

    /** 0xC86432 times 0.7 is 0x8C4623, and step 2 keeps 0.6 of the saturation. */
    public static void aDarkenedCarcassHasDarkerLayerColours(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        DinoData genome = DefaultBase.cleanGenome(type);
        String variant = genome.lookChoices().phenotype().modelVariant();
        genome =
                genome.withLayerColours(
                        Map.of(new VariantLayer(variant, "base"), LayerColour.of(0xC86432)));
        Dinosaur animal =
                GrowthGameTests.place(
                        helper,
                        GrowthGameTests.create(helper, type),
                        GrowthGameTests.MIDDLE,
                        genome,
                        1);
        CarcassEntity.spawnFrom(animal);
        animal.discard();
        CarcassEntity carcass = onlyCarcass(helper);
        LayerColour fresh = carcass.displayGenome(0).modelColours().get("base");
        helper.assertValueEqual(fresh, LayerColour.of(0xC86432), "the fresh colour");
        LayerColour dark = carcass.displayGenome(2).modelColours().get("base");
        helper.assertValueEqual(dark, new LayerColour(0x8C4623, 60, 100, 100), "at step 2");
        succeed(helper);
    }

    /**
     * An arrow, a sword, a mob's bite of 100 and a blast beside it change nothing. A second carcass
     * that nothing touches is from the same tick, a day less {@link #AGEING_TICKS} ago: the two
     * have the same tint step in each tick and go in the same tick.
     */
    public static void noBlowOrBlastUsesUpACarcass(GameTestHelper helper) {
        CarcassEntity fresh = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        CompoundTag saved = save(helper, fresh);
        fresh.discard();
        ServerLevel level = helper.getLevel();
        long death = level.getGameTime() - CARCASS_TICKS + AGEING_TICKS;
        saved.putLong(DEATH_TIME_KEY, death);
        CarcassEntity carcass = load(helper, saved);
        CarcassEntity untouched = load(helper, saved);
        untouched.setPos(helper.absoluteVec(new Vec3(4, 1, 4)));
        helper.onEachTick(() -> assertSameAge(helper, carcass, untouched));
        Vec3 place = carcass.position();
        AABB box = carcass.getBoundingBox();
        Vec3 beside = new Vec3(box.maxX + 1, box.minY + 1, box.getCenter().z);
        Arrow arrow = shootWest(level, beside);
        helper.startSequence()
                .thenExecuteAfter(
                        10,
                        () -> {
                            // One that hits nothing lies 10 blocks further on.
                            helper.assertTrue(
                                    arrow.isRemoved() || arrow.getX() > box.minX,
                                    "the arrow missed the carcass: " + arrow.position());
                            assertUntouched(helper, carcass);
                            player(helper, GameType.SURVIVAL, new ItemStack(Items.IRON_SWORD))
                                    .attack(carcass);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertUntouched(helper, carcass);
                            Zombie zombie =
                                    EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
                            boolean hurt =
                                    carcass.hurtServer(
                                            level, level.damageSources().mobAttack(zombie), 100F);
                            helper.assertFalse(hurt, "the mob hurt the carcass");
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertUntouched(helper, carcass);
                            level.explode(
                                    null,
                                    beside.x,
                                    beside.y,
                                    beside.z,
                                    4F,
                                    Level.ExplosionInteraction.NONE);
                        })
                .thenExecuteAfter(
                        10,
                        () -> {
                            assertUntouched(helper, carcass);
                            helper.assertTrue(
                                    carcass.position().distanceTo(place) < TOLERANCE,
                                    "the carcass moved from "
                                            + place
                                            + " to "
                                            + carcass.position());
                            helper.assertValueEqual(
                                    save(helper, carcass).getLongOr(DEATH_TIME_KEY, -1),
                                    death,
                                    "the death time");
                        })
                .thenWaitUntil(() -> helper.assertTrue(untouched.isRemoved(), "it is not a day"))
                .thenExecute(() -> {
                    assertSameAge(helper, carcass, untouched);
                    helper.assertTrue(drops(helper).isEmpty(), "drops: " + drops(helper));
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /** 100 ticks on fire cook the meat and take none of it. */
    public static void aBurningCarcassLosesNoMeat(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        carcass.igniteForTicks(200);
        helper.startSequence()
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertTrue(carcass.isOnFire(), "the fire is out");
                            carcass.clearFire();
                            helper.assertTrue(carcass.isCooked(), "the meat is raw");
                            assertUntouched(helper, carcass);
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    public static void aKilledCarcassGoesWithNoDrops(GameTestHelper helper) {
        CarcassEntity carcass = carcassOf(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        carcass.kill(helper.getLevel());
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            helper.assertTrue(carcasses(helper).isEmpty(), "the carcass stays");
                            helper.assertTrue(drops(helper).isEmpty(), "drops: " + drops(helper));
                        })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    /**
     * Shoots an arrow west through a place, from half a block east of it. The arrow flies 2 blocks
     * a tick: from a whole number of blocks away a step would end on the face of the box, which
     * vanilla does not count as a hit.
     */
    private static Arrow shootWest(ServerLevel level, Vec3 through) {
        ItemStack stack = new ItemStack(Items.ARROW);
        Arrow arrow = new Arrow(level, through.x + 0.5, through.y, through.z, stack, null);
        arrow.shoot(-1, 0, 0, 2F, 0F);
        level.addFreshEntity(arrow);
        return arrow;
    }

    // Carcasses.

    private static CarcassEntity carcassOf(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction) {
        return carcassOf(helper, type, GrowthGameTests.MIDDLE, fraction);
    }

    /** The carcass of an animal with no death clip before it; the animal is gone. */
    private static CarcassEntity carcassOf(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            double fraction) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, pos, fraction);
        CarcassEntity.spawnFrom(animal);
        animal.discard();
        return onlyCarcass(helper);
    }

    private static void drain(CarcassEntity carcass) {
        while (carcass.stagesLeft() > 0) {
            carcass.takeShare();
        }
    }

    private static CarcassEntity onlyCarcass(GameTestHelper helper) {
        List<CarcassEntity> found = carcasses(helper);
        helper.assertValueEqual(found.size(), 1, "the number of carcasses");
        return found.getFirst();
    }

    static List<CarcassEntity> carcasses(GameTestHelper helper) {
        return entities(helper, CarcassEntity.class);
    }

    private static <T extends Entity> List<T> entities(GameTestHelper helper, Class<T> type) {
        return helper.getLevel().getEntitiesOfClass(type, helper.getBounds());
    }

    private static CompoundTag save(GameTestHelper helper, CarcassEntity carcass) {
        TagValueOutput output =
                TagValueOutput.createWithContext(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        carcass.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        // A new carcass of its own, so that the old one's removal cannot get in its way.
        tag.remove("UUID");
        return tag;
    }

    /** Saves the one carcass of the arena, takes it out of the level and loads it again. */
    static CarcassEntity reload(GameTestHelper helper) {
        CarcassEntity carcass = onlyCarcass(helper);
        CompoundTag saved = save(helper, carcass);
        carcass.discard();
        return load(helper, saved);
    }

    private static CarcassEntity load(GameTestHelper helper, CompoundTag saved) {
        Entity loaded =
                EntityType.loadEntityRecursive(
                        EntityInit.CARCASS.get(),
                        saved,
                        helper.getLevel(),
                        EntitySpawnReason.LOAD,
                        entity -> entity);
        helper.assertTrue(loaded instanceof CarcassEntity, "no carcass loaded from " + saved);
        helper.getLevel().addFreshEntity(loaded);
        return (CarcassEntity) loaded;
    }

    private static void kill(GameTestHelper helper, Dinosaur animal) {
        ServerLevel level = helper.getLevel();
        animal.hurtServer(level, level.damageSources().genericKill(), DEADLY);
        helper.assertTrue(animal.isDeadOrDying(), "the animal lives");
    }

    /**
     * An empty arena in the morning, for a test in which an animal has its AI: an animal that an
     * earlier test left could eat first. It sets the clock of the world, so each test that calls it
     * has an environment of its own.
     */
    static void prepareMeatEaters(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING);
    }

    private static void succeed(GameTestHelper helper) {
        clear(helper);
        helper.succeed();
    }

    /**
     * Takes away what a test left. The server keeps it in the world, and a hungry meat eater of a
     * later test in the next arena would come for the carcass.
     */
    static void clear(GameTestHelper helper) {
        carcasses(helper).forEach(Entity::discard);
        entities(helper, ItemEntity.class).forEach(Entity::discard);
        entities(helper, Dinosaur.class).forEach(Entity::discard);
    }

    static void makeHungry(Dinosaur animal, float hunger) {
        DinoNeedsUtils.setCurrentHunger(animal, hunger);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
    }

    // Players and items.

    private static Player player(GameTestHelper helper, GameType mode, ItemStack mainHand) {
        Player player = helper.makeMockPlayer(mode);
        // The mock leaves the abilities of a survival player, who may build.
        mode.updatePlayerAbilities(player.getAbilities());
        player.setItemInHand(InteractionHand.MAIN_HAND, mainHand);
        return player;
    }

    private static InteractionResult use(Player player, CarcassEntity carcass) {
        return player.interactOn(carcass, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    private static ItemStack enchanted(
            GameTestHelper helper, ResourceKey<Enchantment> enchantment, int strength) {
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(
                helper.getLevel()
                        .registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(enchantment),
                strength);
        return sword;
    }

    private static List<ItemStack> roll(
            GameTestHelper helper, LootTable table, CarcassEntity carcass, ItemStack tool) {
        Player player = player(helper, GameType.SURVIVAL, tool);
        return CarcassEntity.rollHarvest(helper.getLevel(), table, carcass, player, tool);
    }

    private static Item meat(GameTestHelper helper, String path) {
        Identifier id = Constants.modLoc(path);
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(id), "no item " + id);
        return BuiltInRegistries.ITEM.getValue(id);
    }

    private static List<ItemStack> drops(GameTestHelper helper) {
        return entities(helper, ItemEntity.class).stream().map(ItemEntity::getItem).toList();
    }

    /** The pieces of an item that lie in the arena: two stacks of one kind can merge. */
    private static int count(GameTestHelper helper, Item item) {
        return drops(helper).stream()
                .filter(stack -> stack.is(item))
                .mapToInt(ItemStack::count)
                .sum();
    }

    private static int boneCount(GameTestHelper helper) {
        return count(helper, ItemInit.FRESH_BONE.get());
    }

    private static int countSame(List<ItemStack> stacks, ItemStack wanted) {
        return stacks.stream()
                .filter(stack -> ItemStack.isSameItemSameComponents(stack, wanted))
                .mapToInt(ItemStack::count)
                .sum();
    }

    // Checks.

    /** Uses 200 fresh Tyrannosaurus carcasses: each drops one of the two counts, and both occur. */
    private static void checkUses(GameTestHelper helper, ItemStack tool, int low, int high) {
        Item meat = meat(helper, "tyrannosaurus_rex_raw_meat");
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1);
        Player player = player(helper, GameType.SURVIVAL, tool);
        int lows = 0;
        int highs = 0;
        for (int i = 0; i < 200; i++) {
            CarcassEntity.spawnFrom(animal);
            CarcassEntity carcass = onlyCarcass(helper);
            use(player, carcass);
            int count = count(helper, meat);
            lows += count == low ? 1 : 0;
            highs += count == high ? 1 : 0;
            helper.assertTrue(count == low || count == high, "use " + i + " dropped " + count);
            helper.assertValueEqual(
                    drops(helper).stream().mapToInt(ItemStack::count).sum(), count, "all drops");
            entities(helper, ItemEntity.class).forEach(Entity::discard);
            carcass.discard();
        }
        helper.assertTrue(
                lows > 0 && highs > 0, lows + " of " + low + ", " + highs + " of " + high);
    }

    private static void assertGivesCookedMeatAfterTheDeath(GameTestHelper helper, Dinosaur animal) {
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(animal.isRemoved(), "still dying"))
                .thenExecute(() -> {
                    CarcassEntity carcass = onlyCarcass(helper);
                    helper.assertFalse(carcass.isOnFire(), "the new carcass burns");
                    assertGivesCookedMeat(helper, carcass);
                })
                .thenExecute(() -> clear(helper))
                .thenSucceed();
    }

    private static void assertGivesCookedMeat(GameTestHelper helper, CarcassEntity carcass) {
        use(player(helper, GameType.SURVIVAL, ItemStack.EMPTY), carcass);
        int cooked = count(helper, meat(helper, "velociraptor_cooked_meat"));
        int raw = count(helper, meat(helper, "velociraptor_raw_meat"));
        helper.assertTrue(
                (cooked == 1 || cooked == 2) && raw == 0, cooked + " cooked and " + raw + " raw");
    }

    private static void assertPool(
            GameTestHelper helper, CarcassEntity carcass, double pool, int stages) {
        assertNear(helper, carcass.pool(), pool, "the pool");
        helper.assertValueEqual(carcass.stagesLeft(), stages, "the stages");
    }

    /** A Tyrannosaurus carcass with all its meat, and no meat or bone of it on the ground. */
    private static void assertUntouched(GameTestHelper helper, CarcassEntity carcass) {
        helper.assertFalse(carcass.isRemoved(), "the carcass is gone");
        assertPool(helper, carcass, TYRANNOSAURUS_POOL, TYRANNOSAURUS_STAGES);
        int meat =
                count(helper, meat(helper, "tyrannosaurus_rex_raw_meat"))
                        + count(helper, meat(helper, "tyrannosaurus_rex_cooked_meat"));
        helper.assertValueEqual(meat + boneCount(helper), 0, "the pieces on the ground");
    }

    private static void assertSameAge(
            GameTestHelper helper, CarcassEntity hit, CarcassEntity untouched) {
        helper.assertValueEqual(hit.tintStep(), untouched.tintStep(), "the tint step");
        helper.assertValueEqual(hit.isRemoved(), untouched.isRemoved(), "whether it is gone");
    }

    /** Each fresh bone on the ground is of this species, and its piece is in the species' set. */
    private static void assertBonesOf(
            GameTestHelper helper, EntityType<? extends Dinosaur> species) {
        Identifier id = EntityType.getKey(species);
        List<String> pieces =
                FossilTable.current().species().stream()
                        .filter(entry -> entry.species().equals(id))
                        .flatMap(entry -> entry.set().pieces().stream())
                        .map(FossilSet.Entry::piece)
                        .toList();
        for (ItemStack stack : drops(helper)) {
            if (stack.is(ItemInit.FRESH_BONE.get())) {
                DNAData data = DNAData.fromStack(stack);
                helper.assertTrue(
                        data.getEntityType() == species
                                && pieces.contains(data.getFossilPiece().getSerializedName()),
                        "not a bone of " + id + ": " + stack);
            }
        }
    }

    private static void assertHunger(GameTestHelper helper, Dinosaur animal, double expected) {
        GrowthGameTests.assertNear(
                helper, animal.needs().getHunger(), expected, HUNGER_TOLERANCE, "the hunger");
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        GrowthGameTests.assertNear(helper, actual, expected, TOLERANCE, what);
    }
}
