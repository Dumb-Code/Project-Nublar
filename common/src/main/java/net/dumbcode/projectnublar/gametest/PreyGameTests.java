package net.dumbcode.projectnublar.gametest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Lifecycle;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.CladeResolution;
import net.dumbcode.projectnublar.data.ReloadHooks;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PreyRules;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.SetHunting;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.LargeCarnivoreFight;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the prey lists and the clade tags (F2.1): which animals a Tyrannosaurus hunts, and
 * of the end of a chase: a hunter with an empty stamina bar gives up and rests, and one with no way
 * to its prey gives up. Run a test with {@code /test run projectnublar:<name>}, where the name is
 * the method name in lower case.
 *
 * <p>The hunter has its AI and picks its target itself; the prey has none, so it stays in its
 * place. Each test needs an environment of its own: a hunter sees 35 blocks far, so it could find
 * the animals of a test that runs beside it. The four tests with a test data pack change the clades
 * of the whole server, so they run only on the GameTest server ({@link TestPack}). So do the two
 * tests that give the Velociraptor the diet of a plant eater ({@link SpeciesRecordSwap}).
 */
public final class PreyGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    private static final BlockPos HUNTER_POS = new BlockPos(12, FLOOR_Y, 12);
    private static final BlockPos PREY_POS = new BlockPos(6, FLOOR_Y, 12);
    private static final BlockPos NEARER_PREY_POS = new BlockPos(17, FLOOR_Y, 12);
    private static final BlockPos LATE_PREY_POS = new BlockPos(12, FLOOR_Y, 18);

    /** The two ends of the arena: 17 blocks apart, a run of more than 20 ticks. */
    private static final BlockPos WEST_POS = new BlockPos(3, FLOOR_Y, 12);

    private static final BlockPos EAST_POS = new BlockPos(20, FLOOR_Y, 12);

    /** A little more than the 35 blocks that a hunter sees. */
    private static final double HUNTER_SIGHT = 40;

    /**
     * Hungry, and far from starving: 50 of the 80 points of a Tyrannosaurus, or 50 % in save data,
     * which names no maximum.
     */
    private static final float HUNGRY = 50F;

    private static final float STARVING = 0F;

    /** The share of the hunger bar at which an animal is hungry, and far from starving. */
    private static final float HUNGRY_SHARE = 0.5F;

    /** How long a test watches a hunter that starves: twenty scans of the entity sensor. */
    private static final int LONG_WATCH_TICKS = 400;

    /** A hunter trusts a player whose reputation is above 50. */
    private static final int TRUSTED = 60;

    /** Gives a player a threat of 562: more than ten times that of a wounded Velociraptor. */
    private static final float TOUGH_HEALTH = 400F;

    /** An empty hunger bar takes 5 of it in the longest watch. */
    private static final float WOUNDED_HEALTH = 10F;

    /** How long a test watches that no target comes: five scans of the 20-tick entity sensor. */
    private static final int WATCH_TICKS = 100;

    /** How long a hungry animal keeps its hunting flag before its diet changes. */
    private static final int KEEP_TICKS = 5;

    /** The most ticks from a clade that changes to the end of the hunt. */
    private static final int DROP_TICKS = 20;

    /** The most ticks from an empty hunger bar to the end of the rest. */
    private static final int AWAKE_TICKS = LadderGameTests.REFRESH_TICKS + 2;

    /** The most ticks from the end of a rest to the next hunt. The hunter first gets up. */
    private static final int NEXT_HUNT_TICKS = 200;

    /**
     * The morning of day 0, outside the sleep windows of every species. At noon a Velociraptor
     * sleeps. The save data of {@link #loadAnimal} is of the same day.
     */
    private static final long MORNING = 1_000L;

    /** A player so far away is in sight, and the hunter has to run to it. */
    private static final int PLAYER_BLOCKS = 15;

    /** The most ticks from a hungry hunter to its target: three scans of the entity sensor. */
    private static final int TARGET_TICKS = 60;

    /** The most ticks of the run to the player. */
    private static final int CHASE_TICKS = 200;

    /** Under this distance the run to the player is over, in blocks. */
    private static final double NEAR_BLOCKS = 4;

    private static final String HUNGER_BAR_KEY = "hunger_bar";
    private static final String DAY_COUNT_KEY = "day_count";
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";

    private PreyGameTests() {
        throw new AssertionError("No PreyGameTests instances");
    }

    /**
     * On the GameTest server, removes the dinosaurs and every other animal that an earlier test
     * left within the sight of a hunter: a cow on the pillar of a neighbour test is prey too. Each
     * test here has an environment of its own, so no other test runs now. Removes nothing on any
     * other server, as {@link WalkScenes#removeLeftoverDinosaurs}.
     */
    static void removeLeftovers(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        if (LeftoverDinosaurCleanup.allowedOn(helper.getLevel().getServer().getClass())) {
            helper.getLevel()
                    .getEntitiesOfClass(Mob.class, helper.getBounds().inflate(HUNTER_SIGHT))
                    .forEach(Mob::discard);
        }
    }

    /**
     * The Velociraptor is the easier prey, so before the prey lists the hunter took it first. It
     * avoids the clade of the Velociraptor, so it takes the Triceratops.
     */
    public static void aHungryTyrannosaurusHuntsATriceratopsAndNotAVelociraptor(
            GameTestHelper helper) {
        removeLeftovers(helper);
        Dinosaur triceratops =
                GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), PREY_POS, 1);
        Dinosaur raptor =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), NEARER_PREY_POS, 1);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        helper.onEachTick(() -> assertDoesNotHunt(helper, hunter, raptor));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    DinoNeedsUtils.getHuntTargetValue(raptor)
                                            > DinoNeedsUtils.getHuntTargetValue(triceratops),
                                    "the Velociraptor is not the easier prey");
                            DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY);
                        })
                .thenWaitUntil(() -> assertHunts(helper, hunter, triceratops))
                .thenSucceed();
    }

    /** The same hunter leaves the Velociraptor alone while it is only hungry. */
    public static void aStarvingTyrannosaurusHuntsAVelociraptor(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        removeLeftovers(helper);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS, 1);
        Dinosaur hunter = loadHunter(helper, HUNGRY);
        helper.startSequence()
                .thenExecuteFor(WATCH_TICKS, () -> assertHuntsNothing(helper, hunter))
                .thenExecute(() -> DinoNeedsUtils.setCurrentHunger(hunter, STARVING))
                .thenWaitUntil(() -> assertHunts(helper, hunter, raptor))
                .thenSucceed();
    }

    /**
     * A Tyrannosaurus avoids its own kind. A cow that comes later is hunted, which proves that the
     * hunter was ready to hunt.
     */
    public static void aHungryTyrannosaurusDoesNotHuntATyrannosaurus(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        removeLeftovers(helper);
        Dinosaur other =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), PREY_POS, 1);
        Dinosaur hunter = loadHunter(helper, HUNGRY);
        Mob[] cow = new Mob[1];
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertHuntsNothing(helper, hunter);
                            helper.assertFalse(
                                    PreyRules.mayHunt(hunter, other),
                                    "the lists of a Tyrannosaurus allow a hunt of its own kind");
                        })
                .thenExecute(() -> cow[0] = spawnPrey(helper, EntityTypes.COW, LATE_PREY_POS))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow[0]))
                .thenSucceed();
    }

    /**
     * No shipped species has a {@code never_attacks} list, so a data pack gives the Tyrannosaurus
     * one, and puts the pig into its clade. A cow that comes later is hunted.
     */
    public static void aTestPackCladeInNeverAttacksIsNeverHuntedAlsoByAStarvingHunter(
            GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        TestPack pack = new TestPack(helper);
        removeLeftovers(helper);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, PREY_POS);
        Dinosaur[] hunter = new Dinosaur[1];
        Mob[] cow = new Mob[1];
        helper.startSequence()
                .thenExecute(
                        pack.step(() -> {
                            CladeResolution.rebuild(
                                    TestPack.load(Map.of("test_clade", TestPack.PIG_TAG)));
                            pack.setNeverAttacks(
                                    EntityInit.TYRANNOSAURUS_REX.get(), List.of("test_clade"));
                            hunter[0] = loadHunter(helper, STARVING);
                        }))
                .thenExecuteFor(
                        WATCH_TICKS,
                        pack.step(() -> {
                            assertHuntsNothing(helper, hunter[0]);
                            helper.assertFalse(
                                    PreyRules.mayHunt(hunter[0], pig),
                                    "the lists of a Tyrannosaurus allow a hunt of the pig");
                        }))
                .thenExecute(() -> cow[0] = spawnPrey(helper, EntityTypes.COW, LATE_PREY_POS))
                .thenWaitUntil(() -> assertHunts(helper, hunter[0], cow[0]))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /**
     * The fight over a place is no hunt, so the prey lists do not end it, although a Tyrannosaurus
     * hunts a Tyrannosaurus only when it starves.
     */
    public static void twoAdultTyrannosaurusStillFightOverTheirPlace(GameTestHelper helper) {
        removeLeftovers(helper);
        Dinosaur rival =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), PREY_POS, 1);
        Dinosaur host = spawnHunter(helper, HUNTER_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertFalse(
                                    host.canTarget(rival),
                                    "the rival is prey, so this proves"
                                            + " nothing about the fight");
                            new TestFight(host, rival).doFight(host);
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertHasTarget(helper, host, rival);
                            helper.assertTrue(
                                    host.huntTarget() == null, "the rival is a hunt target");
                        })
                .thenSucceed();
    }

    /**
     * A data pack puts the pig into a clade that the Tyrannosaurus avoids, beside an optional
     * animal of a mod that is not there. The pig is nearer than the cow, and as easy to kill.
     */
    public static void
            aTestPackCladeKeepsAHungryTyrannosaurusOffAPigAndAnAbsentModEntryLoadsWithNoError(
                    GameTestHelper helper) {
        TestPack pack = new TestPack(helper);
        removeLeftovers(helper);
        Mob cow = spawnPrey(helper, EntityTypes.COW, PREY_POS);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, NEARER_PREY_POS);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        helper.onEachTick(pack.step(() -> assertDoesNotHunt(helper, hunter, pig)));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        pack.step(() -> {
                            // The hook of a data load, so the test also needs its line for clades.
                            ReloadHooks.afterDataLoad(
                                    TestPack.load(
                                            Map.of(
                                                    "paraves",
                                                    """
                                                    {"values": ["minecraft:pig",
                                                      {"id": "othermod:deer", "required": false}]}
                                                    """)));
                            String clade = CladeResolution.cladeOf(pig);
                            // Not assertValueEqual: it throws on a null, which stops the server.
                            helper.assertTrue(
                                    "paraves".equals(clade), "the clade of a pig is " + clade);
                            helper.assertTrue(
                                    CladeResolution.cladeOf(cow) == null, "a cow has a clade");
                            DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY);
                        }))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /**
     * Two packs disagree about the pig: it counts as an animal with no clade, so it is hunted as
     * before, and the one warning names it and both tags.
     */
    public static void aPigInTwoCladeTagsHasNoCladeAndLogsOneWarning(GameTestHelper helper) {
        TestPack pack = new TestPack(helper);
        removeLeftovers(helper);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, PREY_POS);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        pack.step(() -> {
                            List<String> warnings = new ArrayList<>();
                            CladeResolution.rebuild(
                                    TestPack.load(
                                            Map.of(
                                                    "paraves",
                                                    TestPack.PIG_TAG,
                                                    "tyrannosauridae",
                                                    TestPack.PIG_TAG)),
                                    warnings::add);
                            helper.assertValueEqual(
                                    warnings,
                                    List.of(
                                            "minecraft:pig: in more than one clade tag, so it gets"
                                                    + " no clade: projectnublar:clade/paraves,"
                                                    + " projectnublar:clade/tyrannosauridae"),
                                    "the warnings");
                            helper.assertTrue(
                                    CladeResolution.cladeOf(pig) == null, "the pig has a clade");
                            DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY);
                        }))
                .thenWaitUntil(() -> assertHunts(helper, hunter, pig))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /** A reload in the middle of a hunt: the hunter gives up the pig and does not take it again. */
    public static void aPigThatEntersAnAvoidedCladeDuringAHuntIsDroppedWithin20Ticks(
            GameTestHelper helper) {
        TestPack pack = new TestPack(helper);
        removeLeftovers(helper);
        Mob pig = spawnPrey(helper, EntityTypes.PIG, EAST_POS);
        Dinosaur hunter = spawnHunter(helper, WEST_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY))
                .thenWaitUntil(() -> assertHunts(helper, hunter, pig))
                .thenExecute(
                        pack.step(() ->
                                CladeResolution.rebuild(
                                        TestPack.load(Map.of("paraves", TestPack.PIG_TAG)))))
                .thenExecuteAfter(
                        DROP_TICKS,
                        pack.step(() -> {
                            // A dead pig would end the hunt too.
                            helper.assertTrue(
                                    pig.isAlive() && pig.getLastHurtByMob() == null,
                                    "the hunter has bitten the pig, so this proves nothing");
                            assertHuntsNothing(helper, hunter);
                        }))
                .thenExecuteFor(WATCH_TICKS, pack.step(() -> assertHuntsNothing(helper, hunter)))
                .thenExecute(pack::restore)
                .thenSucceed();
    }

    /** Neither has a clade, so the prey lists say nothing about them. */
    public static void aHungryTyrannosaurusStillHuntsACowAndASurvivalPlayer(GameTestHelper helper) {
        removeLeftovers(helper);
        Mob cow = spawnPrey(helper, EntityTypes.COW, PREY_POS);
        Dinosaur hunter = spawnHunter(helper, HUNTER_POS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runBeforeTestEnd(player::discard);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow))
                .thenExecute(() -> {
                    cow.discard();
                    Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(LATE_PREY_POS));
                    player.snapTo(at.x, at.y, at.z, 0F, 0F);
                    helper.getLevel().addFreshEntity(player);
                })
                .thenWaitUntil(() -> assertHunts(helper, hunter, player))
                // Vanilla's clean-up of a test leaves players in the world.
                .thenExecute(player::discard)
                .thenSucceed();
    }

    /**
     * A player stands 15 blocks away. The three parts of a hunt fail with a message each: the
     * hunter takes the player for its target, runs to it and bites it.
     */
    public static void aHungryTyrannosaurusChasesAndBitesAPlayerFifteenBlocksAway(
            GameTestHelper helper) {
        removeLeftovers(helper);
        Dinosaur hunter = spawnHunter(helper, WEST_POS);
        hunter.setYRot(-90F);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runBeforeTestEnd(player::discard);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(WEST_POS.east(PLAYER_BLOCKS)));
        long[] hungrySince = new long[1];
        long[] targetSince = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            player.snapTo(at.x, at.y, at.z, 90F, 0F);
                            helper.getLevel().addFreshEntity(player);
                            DinoNeedsUtils.setCurrentHunger(
                                    hunter, DinoNeedsUtils.getMaxHunger(hunter) / 2);
                            hungrySince[0] = helper.getTick();
                        })
                .thenWaitUntil(() -> assertHunts(helper, hunter, player))
                .thenExecute(() -> {
                    targetSince[0] = helper.getTick();
                    assertInTime(helper, hungrySince[0], TARGET_TICKS, "it took the player");
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                hunter.distanceTo(player) < NEAR_BLOCKS,
                                "the hunter is still " + hunter.distanceTo(player) + " away"))
                .thenExecute(
                        () -> assertInTime(helper, targetSince[0], CHASE_TICKS, "it came near"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                player.getHealth() < player.getMaxHealth(),
                                "the hunter has not hurt the player, it is "
                                        + hunter.distanceTo(player)
                                        + " away"))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    private static void assertInTime(
            GameTestHelper helper, long since, int mostTicks, String event) {
        long ticks = helper.getTick() - since;
        helper.assertTrue(ticks <= mostTicks, event + " only after " + ticks + " ticks");
    }

    /** It does not eat wheat, and it cannot get away from the feeder in the arena. */
    public static void aFeederWithOnlyWheatDoesNotStopAHunt(GameTestHelper helper) {
        Meal meal = startNearOpenFeeder(helper, Items.WHEAT);
        Mob cow = spawnPrey(helper, EntityTypes.COW, PREY_POS);
        helper.startSequence()
                .thenIdle(DROP_TICKS)
                .thenExecute(meal::makeHungry)
                .thenWaitUntil(() -> assertHunts(helper, meal.animal(), cow))
                .thenExecute(() -> helper.setBlock(EAST_POS, Blocks.AIR))
                .thenSucceed();
    }

    /** The cow is nearer than the feeder, and the hunter eats the meat all the same. */
    public static void aFeederWithMeatStillStopsAHunt(GameTestHelper helper) {
        Meal meal = startNearOpenFeeder(helper, Items.BEEF);
        spawnPrey(helper, EntityTypes.COW, PREY_POS);
        helper.startSequence()
                .thenWaitUntil(meal::assertKnowsFeeder)
                .thenExecute(() -> {
                    meal.makeHungry();
                    helper.onEachTick(() -> assertHuntsNothing(helper, meal.animal()));
                })
                .thenWaitUntil(meal::assertFed)
                .thenExecute(() -> helper.setBlock(EAST_POS, Blocks.AIR))
                .thenSucceed();
    }

    // A carnivore whose diet holds no meat.

    /** The same hungry Velociraptor starts a hunt with its own diet, and none with wheat. */
    public static void aCarnivoreClassWithAPlantDietStartsNoHunt(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        Dinosaur raptor = hungryRaptor(helper);
        helper.assertTrue(startsToHunt(helper, raptor), "with its own diet it starts no hunt");
        SpeciesRegistry.replace(withPlantDiet(loaded));
        try {
            helper.assertFalse(startsToHunt(helper, raptor), "with a plant diet it starts a hunt");
        } finally {
            SpeciesRegistry.replace(loaded);
        }
        helper.succeed();
    }

    /** It is hungry all the time, so only the diet can end the flag. */
    public static void aDietThatLosesItsMeatAtAReloadEndsTheHuntingFlag(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        Dinosaur raptor = hungryRaptor(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            BabyGameTests.makeHungry(raptor);
                            BrainUtil.setMemory(raptor, MemoryModuleTypeInit.HUNTING.get(), true);
                        })
                .thenExecuteFor(
                        KEEP_TICKS,
                        () -> helper.assertTrue(hasHuntingFlag(raptor), "it lost its hunting flag"))
                .thenExecute(() -> SpeciesRegistry.replace(withPlantDiet(loaded)))
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        SpeciesRecordSwap.restoringSpecies(
                                loaded,
                                () -> {
                                    helper.assertTrue(
                                            DinoNeedsUtils.isHungry(raptor), "it is not hungry");
                                    helper.assertFalse(
                                            hasHuntingFlag(raptor), "it keeps its hunting flag");
                                }))
                .thenExecute(() -> SpeciesRegistry.replace(loaded))
                .thenSucceed();
    }

    /** A hungry adult with no AI, so only the test starts a hunt. */
    private static Dinosaur hungryRaptor(GameTestHelper helper) {
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        BabyGameTests.makeHungry(raptor);
        return raptor;
    }

    /** Asks a new {@link SetHunting} once, and takes the flag away again. */
    private static boolean startsToHunt(GameTestHelper helper, Dinosaur animal) {
        ServerLevel level = helper.getLevel();
        new SetHunting<>().tryStart(level, animal, level.getGameTime());
        boolean isHunting = hasHuntingFlag(animal);
        BrainUtil.clearMemory(animal, MemoryModuleTypeInit.HUNTING.get());
        return isHunting;
    }

    private static boolean hasHuntingFlag(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.HUNTING.get());
    }

    /** The loaded records, in which the Velociraptor eats what a Triceratops eats. */
    static Map<EntityType<?>, SpeciesData> withPlantDiet(Map<EntityType<?>, SpeciesData> loaded) {
        EntityType<?> raptor = EntityInit.VELOCIRAPTOR.get();
        SpeciesData.Diet plants = loaded.get(EntityInit.TRICERATOPS.get()).diet();
        return SpeciesRecordSwap.withRecord(loaded, raptor, withDiet(loaded.get(raptor), plants));
    }

    private static SpeciesData withDiet(SpeciesData data, SpeciesData.Diet diet) {
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                data.group(),
                data.breeding(),
                data.growth(),
                data.behaviour(),
                diet,
                data.fossil(),
                data.movement(),
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }

    /** The hunter gives up when its stamina bar is empty, and it stops. */
    public static void aChaseThatCannotSucceedEndsWhenTheStaminaIsEmpty(GameTestHelper helper) {
        Chase chase = new Chase(helper, HUNGRY);
        chase.startSequence()
                .thenIdle(Chase.STOP_TICKS)
                .thenExecute(chase::assertStopped)
                .thenSucceed();
    }

    /** The cow stands still, 6 blocks away, and the hunter rests first. */
    public static void aHunterThatGaveUpStartsNoHuntUntilItsRestEnds(GameTestHelper helper) {
        Chase chase = new Chase(helper, HUNGRY);
        Dinosaur hunter = chase.hunter;
        long[] restEnd = new long[1];
        chase.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(hunter.isResting(), "the hunter does not rest"))
                .thenExecute(() ->
                        // One recovery before the end of the rest.
                        DinoNeedsUtils.setCurrentStamina(
                                hunter, DinoNeedsUtils.getMaxStamina(hunter) - 10F))
                .thenWaitUntil(() -> assertRestEnded(helper, hunter))
                .thenExecute(() -> restEnd[0] = helper.getTick())
                .thenWaitUntil(() -> assertHunts(helper, hunter, chase.cow))
                .thenExecute(() -> assertHuntsAgainInTime(helper, restEnd[0]))
                .thenSucceed();
    }

    /**
     * Hunger gets an animal up from its rest, but not a tired one: before, a starving hunter got up
     * at once and never got stamina back.
     */
    public static void aStarvingHunterGivesUpAtTheSameTickAndHuntsAgainWhenItIsNoLongerTired(
            GameTestHelper helper) {
        Chase chase = new Chase(helper, STARVING);
        Dinosaur hunter = chase.hunter;
        long[] restEnd = new long[1];
        chase.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(isDown(hunter), "the hunter does not lie down"))
                .thenWaitUntil(() -> assertRestEnded(helper, hunter))
                .thenExecute(() -> {
                    float stamina = DinoNeedsUtils.getCurrentStamina(hunter);
                    float maximum = DinoNeedsUtils.getMaxStamina(hunter);
                    helper.assertTrue(
                            stamina >= 0.4F * maximum && stamina < maximum,
                            "the hunter got up with the stamina " + stamina + " of " + maximum);
                    restEnd[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHunts(helper, hunter, chase.cow))
                .thenExecute(() -> assertHuntsAgainInTime(helper, restEnd[0]))
                .thenSucceed();
    }

    /**
     * The cow stands on a pillar 6 blocks high. The hunter plans a path again and again, and none
     * gets there. Ten seconds after the first one it gives the cow up.
     */
    public static void aHunterWithNoWayToItsPreyGivesUpTenSecondsAfterItsFirstPath(
            GameTestHelper helper) {
        removeLeftovers(helper);
        NoWayHunt hunt = new NoWayHunt(helper, PREY_POS);
        helper.startSequence()
                .thenWaitUntil(() -> TargetGameTests.assertDayGoesOn(helper))
                .thenExecute(hunt::start)
                .thenWaitUntil(() -> helper.assertTrue(hunt.endTime != 0, "the hunter still hunts"))
                .thenExecute(() -> {
                    long ticks = hunt.endTime - hunt.firstFailure;
                    helper.assertTrue(
                            ticks > 200 && ticks <= 205,
                            "the hunt ended " + ticks + " ticks after the first path");
                    int paths = hunt.failedPaths.size();
                    helper.assertTrue(paths >= 2, "only " + paths + " paths");
                })
                .thenSucceed();
    }

    /**
     * The control: stairs to the cow come 100 ticks after the first path, so the hunt goes on. Each
     * tick counts until the end of the ten seconds: a hunter that gave up could take the cow again.
     */
    public static void aHunterThatGetsAWayToItsPreyInTimeHuntsOn(GameTestHelper helper) {
        removeLeftovers(helper);
        NoWayHunt hunt = new NoWayHunt(helper, HUNTER_POS);
        helper.startSequence()
                .thenWaitUntil(() -> TargetGameTests.assertDayGoesOn(helper))
                .thenExecute(hunt::start)
                .thenWaitUntil(() -> helper.assertTrue(hunt.firstFailure != 0, "no path yet"))
                .thenExecuteAfter(100, hunt::placeStairs)
                .thenExecuteFor(120, () -> assertHunts(helper, hunt.hunter, hunt.cow))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                hunt.cow.getLastHurtByMob() == hunt.hunter,
                                "the hunter has not bitten the cow"))
                .thenSucceed();
    }

    /**
     * It rests with food in its stomach, and then its hunger bar is empty. The rest gate hears of
     * that within 5 ticks, and the rest stops in the tick after it.
     */
    public static void aStarvingAnimalThatIsNotTiredStillGetsUpAtOnce(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        removeLeftovers(helper);
        // Fed: a hungry one sometimes goes to graze before it lies down.
        Dinosaur animal =
                loadAnimal(
                        helper,
                        EntityInit.TRICERATOPS.get(),
                        DrinkGameTests.FULL_PERCENT,
                        HUNTER_POS);
        long[] hungryAt = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            halveStamina(animal);
                            BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
                        })
                .thenWaitUntil(
                        () -> helper.assertTrue(animal.isResting(), "the animal does not rest"))
                .thenExecute(() -> {
                    halveStamina(animal);
                    DinoNeedsUtils.setCurrentHunger(animal, STARVING);
                    hungryAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertRestEnded(helper, animal))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - hungryAt[0];
                    helper.assertTrue(ticks <= AWAKE_TICKS, "it got up only after " + ticks);
                })
                .thenSucceed();
    }

    // Prey behind a fence, and a player that the hunter trusts.

    /** It sees the cow between the wires. With one wire gone it hunts the cow. */
    public static void aStarvingHunterLeavesPreyBehindAFence(GameTestHelper helper) {
        Dinosaur hunter = spawnRaptorAtFence(helper);
        Mob cow = spawnPrey(helper, EntityTypes.COW, TargetGameTests.WIRE_POS.east(3));
        leavesItUntilTheFenceIsOpen(helper, hunter, cow);
    }

    /** The trust protects no player from a hunter that starves; the fence does. */
    public static void aStarvingHunterLeavesATrustedPlayerBehindAFence(GameTestHelper helper) {
        Dinosaur hunter = spawnRaptorAtFence(helper);
        Player player = joinTrustedPlayer(helper, hunter, TargetGameTests.WIRE_POS.east(3));
        leavesItUntilTheFenceIsOpen(helper, hunter, player);
    }

    private static void leavesItUntilTheFenceIsOpen(
            GameTestHelper helper, Dinosaur hunter, LivingEntity prey) {
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> stand(hunter, STARVING))
                .thenExecuteFor(LONG_WATCH_TICKS, () -> assertStarvesInPeace(helper, hunter))
                .thenExecute(() -> helper.setBlock(TargetGameTests.WIRE_POS, Blocks.AIR))
                .thenWaitUntil(() -> assertHunts(helper, hunter, prey))
                .thenSucceed();
    }

    /** It is hungry, but it does not starve. The cow that comes later is hunted. */
    public static void aFedHunterSparesATrustedPlayer(GameTestHelper helper) {
        Dinosaur hunter = spawnRaptor(helper, HUNTER_POS);
        joinTrustedPlayer(helper, hunter, PREY_POS);
        Mob[] cow = new Mob[1];
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> stand(hunter, HUNGRY_SHARE))
                .thenExecuteFor(LONG_WATCH_TICKS, () -> assertHuntsNothing(helper, hunter))
                .thenExecute(() -> cow[0] = spawnPrey(helper, EntityTypes.COW, LATE_PREY_POS))
                .thenWaitUntil(() -> assertHunts(helper, hunter, cow[0]))
                .thenSucceed();
    }

    /** It hunts the player as soon as he is the weaker one. */
    public static void aStarvingWeakHunterSparesATrustedPlayer(GameTestHelper helper) {
        Dinosaur hunter = spawnRaptor(helper, HUNTER_POS);
        Player player = joinTrustedPlayer(helper, hunter, PREY_POS);
        float health = player.getHealth();
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            stand(hunter, STARVING);
                            hunter.setHealth(WOUNDED_HEALTH);
                            setToughness(player, TOUGH_HEALTH);
                        })
                .thenExecuteFor(
                        LONG_WATCH_TICKS,
                        () -> {
                            assertStarvesInPeace(helper, hunter);
                            helper.assertFalse(
                                    hunter.isStrongEnoughFor(player),
                                    "the player is weaker, so this proves nothing");
                        })
                .thenExecute(() -> setToughness(player, health))
                .thenWaitUntil(() -> assertHunts(helper, hunter, player))
                .thenSucceed();
    }

    public static void aStarvingStrongHunterTakesATrustedPlayerInTheOpen(GameTestHelper helper) {
        Dinosaur hunter = spawnRaptor(helper, HUNTER_POS);
        Player player = joinTrustedPlayer(helper, hunter, PREY_POS);
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> stand(hunter, STARVING))
                .thenWaitUntil(() -> assertHunts(helper, hunter, player))
                .thenSucceed();
    }

    /** The empty bar ends a hunt only. */
    public static void theFightOfTwoTyrannosaurusDoesNotEndAtAnEmptyBar(GameTestHelper helper) {
        removeLeftovers(helper);
        Dinosaur host = spawnHunter(helper, WEST_POS);
        Dinosaur rival = spawnHunter(helper, EAST_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            new TestFight(host, rival).doFight(host);
                            new TestFight(rival, host).doFight(rival);
                        })
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            DinoNeedsUtils.setCurrentStamina(host, 0F);
                            DinoNeedsUtils.setCurrentStamina(rival, 0F);
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertHasTarget(helper, host, rival);
                            assertHasTarget(helper, rival, host);
                            helper.assertTrue(
                                    DinoNeedsUtils.isExhausted(host)
                                            && DinoNeedsUtils.isExhausted(rival),
                                    "a fighter has stamina, so this proves nothing");
                        })
                .thenSucceed();
    }

    /**
     * An adult Tyrannosaurus with its AI and full need bars. It sets the clock to the morning,
     * because a hunter does not hunt in its sleep window and the clock of the test world goes on
     * from test to test. So the test needs a growth clock environment.
     */
    private static Dinosaur spawnHunter(GameTestHelper helper, BlockPos pos) {
        WalkScenes.requireClockChangeAllowed(helper);
        helper.setTime(MORNING);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), pos, 1);
        hunter.setNoAi(false);
        MoveMetrics.noStandingTurn(helper, hunter);
        return hunter;
    }

    /** An adult Velociraptor with its AI, on a morning and with no other animal near. */
    static Dinosaur spawnRaptor(GameTestHelper helper, BlockPos pos) {
        WalkScenes.requireClockChangeAllowed(helper);
        removeLeftovers(helper);
        helper.setTime(MORNING);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), pos, 1);
        hunter.setNoAi(false);
        MoveMetrics.noStandingTurn(helper, hunter);
        return hunter;
    }

    /** The hunter of {@link #spawnRaptor}, on the west side of an electric fence with no power. */
    private static Dinosaur spawnRaptorAtFence(GameTestHelper helper) {
        TargetGameTests.placeElectricFence(helper);
        return spawnRaptor(helper, TargetGameTests.HUNTER_POS);
    }

    /** The animal cannot leave its place from now on, and it has this share of its hunger bar. */
    static void stand(Dinosaur animal, float hungerShare) {
        animal.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
        setHunger(animal, hungerShare);
    }

    static void setHunger(Dinosaur animal, float share) {
        DinoNeedsUtils.setCurrentHunger(animal, share * DinoNeedsUtils.getMaxHunger(animal));
    }

    /** A player of the server in survival mode whom this animal trusts. */
    private static Player joinTrustedPlayer(GameTestHelper helper, Dinosaur animal, BlockPos pos) {
        Player player = new ServerTestPlayer(helper, pos);
        Map<Player, Integer> reputation = new HashMap<>();
        reputation.put(player, TRUSTED);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.PLAYER_REPUTATION.get(), reputation);
        helper.assertValueEqual(
                animal.getReputationForPlayer(player), TRUSTED, "the reputation of the player");
        return player;
    }

    /** Sets the maximum of the health and the health, which counts most in a threat score. */
    private static void setToughness(LivingEntity entity, float health) {
        entity.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        entity.setHealth(health);
    }

    /** A Tyrannosaurus with an open feeder at the east end of the arena, not hungry yet. */
    private static Meal startNearOpenFeeder(GameTestHelper helper, Item food) {
        removeLeftovers(helper);
        LandPathGameTests.setMorning(helper);
        Meal.placeFeeder(helper, EAST_POS, food);
        Meal meal = new Meal(helper, EntityInit.TYRANNOSAURUS_REX.get(), HUNTER_POS);
        meal.start();
        MoveMetrics.noStandingTurn(helper, meal.animal());
        return meal;
    }

    /** An adult Tyrannosaurus of {@link #loadAnimal}. */
    private static Dinosaur loadHunter(GameTestHelper helper, float hunger) {
        return loadAnimal(helper, EntityInit.TYRANNOSAURUS_REX.get(), hunger, HUNTER_POS);
    }

    /**
     * An adult with its AI and this hunger in percent, loaded from save data with no hunger tick
     * left on its day. It sets the clock to that day, so the test needs a growth clock environment.
     */
    private static Dinosaur loadAnimal(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            float hunger,
            BlockPos pos) {
        helper.setTime(MORNING);
        CompoundTag tag = new CompoundTag();
        tag.putFloat(HUNGER_BAR_KEY, hunger);
        tag.putInt(DAY_COUNT_KEY, 0);
        DinosaurSaveGameTests.putTimes(tag, HUNGER_TIMES_KEY, List.of());
        DinosaurSaveGameTests.putTimes(tag, THIRST_TIMES_KEY, List.of());
        Dinosaur animal = WalkScenes.loadDinosaur(helper, type, tag, pos);
        MoveMetrics.noStandingTurn(helper, animal);
        return animal;
    }

    /** An animal with no AI, so it stays in its place. */
    static Mob spawnPrey(GameTestHelper helper, EntityType<? extends Mob> type, BlockPos pos) {
        Mob prey = helper.spawn(type, pos);
        prey.setNoAi(true);
        return prey;
    }

    static void assertHunts(GameTestHelper helper, Dinosaur hunter, LivingEntity prey) {
        assertHasTarget(helper, hunter, prey);
        helper.assertTrue(hunter.huntTarget() == prey, "the hunt did not name its target: " + prey);
    }

    private static void assertDoesNotHunt(
            GameTestHelper helper, Dinosaur hunter, LivingEntity spared) {
        helper.assertFalse(
                BrainUtil.getTargetOfEntity(hunter) == spared, "the hunter hunts " + spared);
    }

    static void assertHuntsNothing(GameTestHelper helper, Dinosaur hunter) {
        helper.assertTrue(hunter.isAlive(), "the hunter is dead");
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        helper.assertTrue(target == null, "the hunter has the target " + target);
    }

    private static void assertStarvesInPeace(GameTestHelper helper, Dinosaur hunter) {
        assertHuntsNothing(helper, hunter);
        helper.assertTrue(DinoNeedsUtils.starving(hunter), "the hunter does not starve");
    }

    private static void assertHasTarget(
            GameTestHelper helper, Dinosaur hunter, LivingEntity expected) {
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        helper.assertTrue(target == expected, "the target is " + target + ", not " + expected);
    }

    /** Half of the maximum: the animal is not tired, and its rest goes on. */
    private static void halveStamina(Dinosaur animal) {
        DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal) / 2F);
    }

    /** From the start of {@code Rest} to its end: the animal sits down, and then it rests. */
    private static boolean isDown(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_RESTING.get());
    }

    private static void assertRestEnded(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(
                isDown(animal),
                "the animal rests, stamina " + DinoNeedsUtils.getCurrentStamina(animal));
    }

    private static void assertHuntsAgainInTime(GameTestHelper helper, long restEnd) {
        long ticks = helper.getTick() - restEnd;
        helper.assertTrue(
                ticks <= NEXT_HUNT_TICKS, "the next hunt came " + ticks + " ticks after the rest");
    }

    /**
     * An adult Velociraptor that hunts a cow which it cannot catch, on a flat lane 46 blocks long:
     * the test needs the structure {@link WalkScenes#TRACK}. The cow has no AI: the test keeps it 6
     * blocks ahead until the hunter gives up, and then it stands still.
     */
    private static final class Chase {
        /** How long after the end of the hunt the hunter stands. */
        static final int STOP_TICKS = 40;

        private static final BlockPos START_POS = new BlockPos(4, FLOOR_Y, 12);

        /** How far the cow is ahead. */
        private static final double LEAD_BLOCKS = 6;

        /** Three drains of a run, at 4 points each and one each 20 ticks. */
        private static final float LAST_STAMINA = 12F;

        private static final int LAST_RUN_TICKS = 60;

        private static final int TOLERANCE_TICKS = 6;

        /** The lane less the lead of the cow. */
        private static final double MAX_RUN_BLOCKS = 40;

        /** Under this speed, in blocks per tick, the hunter stands. */
        private static final double STANDS_BELOW = 0.05;

        final Dinosaur hunter;
        final Mob cow;
        private final GameTestHelper helper;

        /** Where the hunter was one tick ago. */
        private Vec3 lastPlace;

        private double lastStep;
        private double runBlocks;

        /** The tick of the first drain; 0 before it. */
        private long firstDrain;

        /** The tick in which the hunter had no target any more; 0 before it. */
        private long gaveUp;

        Chase(GameTestHelper helper, float hunger) {
            WalkScenes.requireClockChangeAllowed(helper);
            removeLeftovers(helper);
            this.helper = helper;
            this.hunter = loadAnimal(helper, EntityInit.VELOCIRAPTOR.get(), hunger, START_POS);
            this.cow = spawnPrey(helper, EntityTypes.COW, START_POS);
            this.lastPlace = this.hunter.position();
            moveCowAhead();
            BrainUtil.setTargetOfEntity(this.hunter, this.cow);
            this.hunter.setHuntTarget(this.cow);
        }

        /**
         * Runs the chase. The next step of the sequence runs when the hunter has given up. From
         * then on each tick checks that it starts no hunt with an empty bar or in its rest.
         */
        GameTestSequence startSequence() {
            this.helper.onEachTick(this::tick);
            return this.helper
                    .startSequence()
                    .thenWaitUntil(() ->
                            this.helper.assertTrue(this.gaveUp != 0, "the hunter still hunts"));
        }

        private void tick() {
            Vec3 place = this.hunter.position();
            this.lastStep = place.subtract(this.lastPlace).horizontalDistance();
            this.runBlocks += this.lastStep;
            this.lastPlace = place;

            if (this.gaveUp != 0) {
                assertNoHuntBeforeItIsRested();
                return;
            }
            // Its first server tick fills the bar.
            if (this.firstDrain == 0
                    && this.hunter.tickCount > 1
                    && !DinoNeedsUtils.isStaminaFull(this.hunter)) {
                this.firstDrain = this.helper.getTick();
                DinoNeedsUtils.setCurrentStamina(this.hunter, LAST_STAMINA);
            }
            if (BrainUtil.getTargetOfEntity(this.hunter) == null) {
                this.gaveUp = this.helper.getTick();
                long ticks = this.gaveUp - this.firstDrain;
                this.helper.assertTrue(
                        this.firstDrain != 0 && Math.abs(ticks - LAST_RUN_TICKS) <= TOLERANCE_TICKS,
                        "the hunter gave up " + ticks + " ticks after its first drain");
                assertNoHuntBeforeItIsRested();
                return;
            }
            this.helper.assertFalse(
                    this.firstDrain != 0
                            && this.helper.getTick()
                                    > this.firstDrain + LAST_RUN_TICKS + TOLERANCE_TICKS,
                    "the hunter does not give up, stamina "
                            + DinoNeedsUtils.getCurrentStamina(this.hunter));
            moveCowAhead();
        }

        private void moveCowAhead() {
            Vec3 lane = this.helper.absoluteVec(Vec3.atBottomCenterOf(START_POS));
            this.cow.setPos(this.hunter.getX() + LEAD_BLOCKS, lane.y, lane.z);
        }

        private void assertNoHuntBeforeItIsRested() {
            if (DinoNeedsUtils.isExhausted(this.hunter) || isDown(this.hunter)) {
                assertHuntsNothing(this.helper, this.hunter);
                this.helper.assertTrue(
                        this.hunter.isHuntingBlocked(), "the hunter may start a hunt");
            }
        }

        void assertStopped() {
            this.helper.assertTrue(
                    this.lastStep < STANDS_BELOW,
                    "the hunter still moves at " + this.lastStep + " blocks per tick");
            this.helper.assertTrue(
                    this.runBlocks < MAX_RUN_BLOCKS, "the hunter ran " + this.runBlocks);
        }
    }

    /**
     * A Velociraptor that starves and hunts a cow on a pillar, to which it has no way. It picks the
     * cow itself. A starving hunter does not sleep, so the test does not set the clock.
     */
    private static final class NoWayHunt {
        private static final int PILLAR_BLOCKS = 6;

        /** The cow lives through the bites of the whole test. */
        private static final float TOUGH_HEALTH = 100F;

        final Mob cow;

        /** The game time of the first path that did not reach the cow; 0 before it. */
        long firstFailure;

        /** The game time in which the hunter had no target any more; 0 before it. */
        long endTime;

        /** The paths that did not reach the cow, each once. */
        final Set<Path> failedPaths = new ReferenceOpenHashSet<>();

        private final GameTestHelper helper;
        private final BlockPos pillar;
        private boolean hasStairs;

        /** Null before {@link #start}. */
        private @Nullable Dinosaur hunter;

        /** Puts the cow on its pillar. */
        NoWayHunt(GameTestHelper helper, BlockPos pillar) {
            this.helper = helper;
            this.pillar = pillar;
            for (int up = 0; up < PILLAR_BLOCKS; up++) {
                helper.setBlock(pillar.above(up), Blocks.STONE);
            }
            this.cow = spawnPrey(helper, EntityTypes.COW, pillar.above(PILLAR_BLOCKS));
            this.cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH_HEALTH);
            this.cow.setHealth(TOUGH_HEALTH);
        }

        /** Loads the hunter 6 blocks from the pillar. */
        void start() {
            this.hunter = TargetGameTests.loadStarvingToday(this.helper, this.pillar.east(6));
            MoveMetrics.noStandingTurn(this.helper, this.hunter);
            this.helper.onEachTick(this::tick);
        }

        private void tick() {
            if (this.endTime != 0 || this.hasStairs) {
                return;
            }
            long now = this.helper.getLevel().getGameTime();
            if (BrainUtil.getTargetOfEntity(this.hunter) == null) {
                this.endTime = this.firstFailure != 0 ? now : 0;
                return;
            }
            Long since =
                    BrainUtil.getMemory(this.hunter, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
            if (since != null) {
                this.firstFailure = this.firstFailure == 0 ? since : this.firstFailure;
                this.helper.assertTrue(
                        since == this.firstFailure,
                        "a later path moved the time by " + (since - this.firstFailure) + " ticks");
            }
            Path path = BrainUtil.getMemory(this.hunter, MemoryModuleType.PATH);
            if (path != null && !path.canReach()) {
                this.failedPaths.add(path);
            }
        }

        /** Three blocks wide, on the side of the pillar that the hunter does not come from. */
        void placeStairs() {
            this.hasStairs = true;
            for (int down = 1; down < PILLAR_BLOCKS; down++) {
                BlockPos foot = this.pillar.west(down);
                for (BlockPos pos :
                        BlockPos.betweenClosed(
                                foot.north(), foot.south().above(PILLAR_BLOCKS - 1 - down))) {
                    this.helper.setBlock(pos, Blocks.STONE);
                }
            }
        }
    }

    /**
     * A player of the server in survival mode, in the world and with no client. He leaves by
     * himself soon after the end of the test, however it ends.
     */
    private static final class ServerTestPlayer extends ServerPlayer {
        private static final int LEAVE_AFTER_TICKS = 3;

        private int ticksWithoutTest;

        ServerTestPlayer(GameTestHelper helper, BlockPos pos) {
            super(
                    helper.getLevel().getServer(),
                    helper.getLevel(),
                    new GameProfile(UUID.randomUUID(), "test-prey"),
                    ClientInformation.createDefault());
            // The listener's constructor sets itself as the player's connection.
            new DebugToolGameTests.KeepingListener(this);
            this.setGameMode(GameType.SURVIVAL);
            this.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(pos)));
            helper.getLevel().addNewPlayer(this);
            helper.onEachTick(() -> this.ticksWithoutTest = 0);
        }

        @Override
        public void tick() {
            this.ticksWithoutTest++;
            if (this.ticksWithoutTest > LEAVE_AFTER_TICKS) {
                this.level().removePlayerImmediately(this, Entity.RemovalReason.DISCARDED);
                return;
            }
            super.tick();
        }
    }

    /**
     * The end of the turf war, which sets the attack target. No brain runs this behaviour yet, so
     * the test gives it its two animals.
     */
    private static final class TestFight extends LargeCarnivoreFight<Dinosaur> {
        private final Dinosaur host;
        private final Dinosaur rival;

        TestFight(Dinosaur host, Dinosaur rival) {
            this.host = host;
            this.rival = rival;
        }

        @Override
        public Dinosaur getHost() {
            return this.host;
        }

        @Override
        public Dinosaur getTarget() {
            return this.rival;
        }
    }

    /**
     * Gives the animals of the server the clades of a test data pack, and a species a changed prey
     * list. The clades and the records of the real data load go back on every exit: after the last
     * step ({@link #restore}), when a step fails ({@link #step}) and one tick before the time
     * limit.
     */
    private static final class TestPack {
        /** A clade tag with the pig. */
        static final String PIG_TAG = "{\"values\": [\"minecraft:pig\"]}";

        private static final String REFUSAL =
                "This test changes the clade of every pig. It runs only on the GameTest server.";

        private final GameTestHelper helper;

        /** The species records of the data load, while this pack changes one; else null. */
        private @Nullable Map<EntityType<?>, SpeciesData> loaded;

        /** Fails the test at once when its server is not the GameTest server. */
        TestPack(GameTestHelper helper) {
            if (!SpeciesRecordSwap.allowedOn(helper.getLevel().getServer().getClass())) {
                helper.fail(REFUSAL);
            }
            this.helper = helper;
            helper.runBeforeTestEnd(this::restore);
        }

        Runnable step(Runnable step) {
            return () -> {
                try {
                    step.run();
                } catch (RuntimeException e) {
                    restore();
                    throw e;
                }
            };
        }

        /** Gives the species file of a hunter this {@code never_attacks} list. */
        void setNeverAttacks(EntityType<?> hunter, List<String> clades) {
            this.loaded = SpeciesRegistry.records();
            SpeciesData data = this.loaded.get(hunter);
            SpeciesData.Diet diet = data.diet();
            SpeciesData changed =
                    withDiet(
                            data,
                            new SpeciesData.Diet(
                                    diet.diet(), diet.preyPreferences(), diet.avoids(), clades));
            SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(this.loaded, hunter, changed));
        }

        void restore() {
            if (this.loaded != null) {
                SpeciesRegistry.replace(this.loaded);
                this.loaded = null;
            }
            CladeResolution.rebuild(this.helper.getLevel().registryAccess());
        }

        /**
         * The entity types of the game, with their tags as vanilla's tag loader reads them from a
         * data pack with these clade tags only. A tag that does not load is left out.
         *
         * @param cladeTags clade name to the text of its tag file
         */
        static HolderLookup.Provider load(Map<String, String> cladeTags) {
            MappedRegistry<EntityType<?>> types =
                    new MappedRegistry<>(Registries.ENTITY_TYPE, Lifecycle.stable());
            BuiltInRegistries.ENTITY_TYPE
                    .entrySet()
                    .forEach(type ->
                            types.register(
                                    type.getKey(), type.getValue(), RegistrationInfo.BUILT_IN));
            try (var packs =
                    new MultiPackResourceManager(
                            PackType.SERVER_DATA, List.of(new MemoryPack(cladeTags)))) {
                types.bindTags(
                        TagLoader.loadTagsForRegistry(
                                packs,
                                types.key(),
                                TagLoader.ElementLookup.fromWritableRegistry(types)));
            }
            types.freeze();
            return HolderLookup.Provider.create(Stream.of(types));
        }
    }

    /** A data pack in memory that holds clade tags only. */
    private static final class MemoryPack extends AbstractPackResources {
        private final Map<Identifier, String> files = new HashMap<>();

        /**
         * Makes the pack.
         *
         * @param cladeTags clade name to the text of its tag file
         */
        MemoryPack(Map<String, String> cladeTags) {
            super(
                    new PackLocationInfo(
                            "clade_test",
                            Component.literal("clade_test"),
                            PackSource.BUILT_IN,
                            Optional.empty()));
            cladeTags.forEach((clade, text) ->
                    this.files.put(
                            Constants.modLoc("tags/entity_type/clade/" + clade + ".json"), text));
        }

        @Override
        public @Nullable IoSupplier<InputStream> getRootResource(String... path) {
            return null;
        }

        @Override
        public @Nullable IoSupplier<InputStream> getResource(PackType type, Identifier location) {
            String text = this.files.get(location);
            return text == null ? null : supplierOf(text);
        }

        @Override
        public void listResources(
                PackType type, String namespace, String directory, ResourceOutput output) {
            this.files.forEach((id, text) -> {
                if (id.getNamespace().equals(namespace)
                        && id.getPath().startsWith(directory + "/")) {
                    output.accept(id, supplierOf(text));
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return Set.of(Constants.MODID);
        }

        @Override
        public void close() {}

        private static IoSupplier<InputStream> supplierOf(String text) {
            Objects.requireNonNull(text, "text");
            return () -> new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
        }
    }
}
