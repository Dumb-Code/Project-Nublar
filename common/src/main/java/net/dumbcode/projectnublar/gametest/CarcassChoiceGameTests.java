package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * What a hungry meat eater takes when it has a choice (F2.1): a carcass before a hunt and before a
 * rest, a carcass that it can reach before a nearer one that it cannot, and no meal through a wall.
 * The other tests of the carcass are in {@link CarcassGameTests}.
 *
 * <p>Each test has an environment of its own, because a hungry meat eater finds the carcass of a
 * test beside it. A hungry animal looks for a carcass before it lies down, so only a test of a hunt
 * or of a rest sets the clock ({@link CarcassGameTests#prepareMeatEaters}).
 */
public final class CarcassChoiceGameTests {
    /**
     * Of the 27 points of a Velociraptor: hungry, and not starving. With one share of a carcass
     * more ({@link #HALF_POOL}) it is still hungry.
     */
    private static final float HUNGRY = 5;

    /** A Velociraptor with a maximum of 149 is tired below 59.6. */
    private static final float TIRED_STAMINA = 30;

    /** A growth fraction below the adult one: only an adult roams to find prey. */
    private static final double NOT_GROWN = 0.6;

    /** The ticks from one search for a carcass to the next. */
    private static final int SEARCH_TICKS = 20;

    /** The food in the carcass of a grown Velociraptor, in two shares. */
    private static final float FULL_POOL = 27;

    private static final float HALF_POOL = 13.5F;

    /** The two sides of a barrier one block thick: 2 blocks from middle to middle. */
    private static final BlockPos BARRIER = GrowthGameTests.MIDDLE;

    private static final BlockPos WEST_OF_BARRIER = BARRIER.west();
    private static final BlockPos EAST_OF_BARRIER = BARRIER.east();

    /** Higher than a Velociraptor jumps. */
    private static final int BARRIER_HEIGHT = 4;

    /** The first search comes within 20 ticks, and the first bite 20 ticks after it. */
    private static final int NO_BITE_TICKS = 60;

    /** Four rows of ten, up to 13 blocks from the middle of the arena. */
    private static final int HERD_COLUMNS = 10;

    private static final int[] HERD_ROWS = {4, 6, 18, 20};

    /** Forty animals over 20 ticks are two for each tick. The first tick has those of two. */
    private static final int MOST_SEARCHES_PER_TICK = 4;

    /** From the graze spot of a pack follower to its carcass. */
    private static final int BLOCKS_FROM_SPOT = 8;

    /**
     * The area of a pack of two reaches 4.9 blocks from its leader. A graze spot is more than 3.7
     * blocks from the leader, so at the scale 1 of the other tests, 3.3 blocks, there is none.
     */
    private static final double PACK_AREA_SCALE = 1.5;

    /** Under a third of its stamina a swimmer wants a bank. */
    private static final float TIRED_SHARE = 0.3F;

    private CarcassChoiceGameTests() {
        throw new AssertionError("No CarcassChoiceGameTests instances");
    }

    /**
     * The raptor sees the pig before it gets hungry, so it could hunt at once. It gets hungry one
     * tick after a multiple of the search time: a search in a fixed tick of each second would come
     * 19 ticks too late.
     */
    public static void aHungryVelociraptorEatsACarcassBeforeItHuntsAPig(GameTestHelper helper) {
        CarcassGameTests.prepareMeatEaters(helper);
        CarcassEntity carcass = carcassAt(helper, GrowthGameTests.MIDDLE.west(6));
        Pig pig = helper.spawn(EntityTypes.PIG, GrowthGameTests.MIDDLE.east(4));
        pig.setNoAi(true);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        raptor.setNoAi(false);
        float full = carcass.pool();
        helper.onEachTick(() -> {
            if (carcass.pool() == full) {
                helper.assertTrue(
                        BrainUtil.getTargetOfEntity(raptor) == null && raptor.huntTarget() == null,
                        "the raptor hunts before it eats");
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(sees(raptor, pig), "the raptor does not see the pig");
                    helper.assertTrue(
                            (raptor.tickCount + raptor.getId()) % SEARCH_TICKS == 1,
                            "not the tick after a multiple of the search time");
                })
                .thenExecute(() -> {
                    helper.assertTrue(raptor.canTarget(pig), "a raptor never hunts a pig");
                    CarcassGameTests.makeHungry(raptor, HUNGRY);
                })
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < full, "no bite"))
                .thenExecute(() -> {
                    helper.assertTrue(raptor.needs().getHunger() > HUNGRY, "the raptor is not fed");
                    pig.discard();
                    CarcassGameTests.clear(helper);
                })
                .thenSucceed();
    }

    /**
     * Two carcasses lie 5 and 6 blocks away in a closed ring of fences, and a free one 10 blocks
     * away on the other side. Two, because an animal that only avoids the last one that it missed
     * would go from the one to the other. The raptor is not grown and has no strolls, so it stays
     * where a failed walk leaves it: a stroll could bring it nearer to the free one by chance.
     */
    public static void aVelociraptorEatsAFreeCarcassWhenTheNearerOnesAreFencedIn(
            GameTestHelper helper) {
        CarcassGameTests.prepareMeatEaters(helper);
        BlockPos start = GrowthGameTests.MIDDLE;
        placeFences(helper, start.east(5), 4);
        CarcassEntity nearest = carcassAt(helper, start.east(5));
        CarcassEntity second = carcassAt(helper, start.east(6));
        CarcassEntity free = carcassAt(helper, start.west(10));
        float full = free.pool();
        Dinosaur raptor =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), start, NOT_GROWN);
        BabyGameTests.stopStrolls(raptor);
        CarcassGameTests.makeHungry(raptor, HUNGRY);
        raptor.setNoAi(false);
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(free.pool() < full, "no bite of the free carcass"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            nearest.pool() == full && second.pool() == full,
                            "a bite through the fence");
                    CarcassGameTests.clear(helper);
                })
                .thenSucceed();
    }

    /**
     * The meal comes before the rest, but not in the middle of one. The raptor is as after a long
     * hunt: its hunger bar is empty, and it is tired. It eats the carcass beside it, and then it
     * lies down. A second carcass comes to the same place while it rests. Hunger gets it up, and it
     * eats only when it stands.
     */
    public static void aStarvingTiredVelociraptorEatsFirstAndLiesDownAfter(GameTestHelper helper) {
        CarcassGameTests.prepareMeatEaters(helper);
        BlockPos place = GrowthGameTests.MIDDLE.west(2);
        CarcassEntity first = carcassAt(helper, place);
        float full = first.pool();
        Dinosaur raptor = loadStarvingAndTired(helper);
        helper.onEachTick(() -> {
            if (first.pool() == full) {
                helper.assertFalse(raptor.isSitting(), "the raptor lies down beside the meat");
            }
            helper.assertFalse(
                    raptor.isEating() && isDown(raptor),
                    "the raptor eats while it rests or gets up");
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest yet"))
                .thenExecute(() -> {
                    helper.assertTrue(first.isRemoved(), "the raptor rests before it ate all");
                    // In reach of the raptor, which must not eat from it before it stands.
                    carcassAt(helper, place);
                    // No longer tired, so that hunger gets it up at once.
                    DinoNeedsUtils.setCurrentStamina(
                            raptor, DinoNeedsUtils.getMaxStamina(raptor) / 2);
                    CarcassGameTests.makeHungry(raptor, 0);
                })
                .thenWaitUntil(() -> helper.assertTrue(raptor.isRising(), "it does not get up"))
                .thenWaitUntil(() ->
                        helper.assertTrue(raptor.needs().getHunger() > 0, "no meal after the rest"))
                .thenExecute(() -> CarcassGameTests.clear(helper))
                .thenSucceed();
    }

    // After a hit.

    /** Without its meal it would hunt the pig, which it sees. */
    public static void aHitHunterGoesBackToItsCarcassAndNotToAPig(GameTestHelper helper) {
        CarcassGameTests.prepareMeatEaters(helper);
        Pig pig = helper.spawn(EntityTypes.PIG, GrowthGameTests.MIDDLE.east(4));
        pig.setNoAi(true);
        eatsOnAfterAHit(
                helper,
                raptor -> {
                    helper.assertTrue(sees(raptor, pig), "the raptor does not see the pig");
                    helper.assertTrue(raptor.canTarget(pig), "a raptor never hunts a pig");
                });
    }

    /** Without its meal it would lie down. */
    public static void aHitTiredHunterGoesBackToItsCarcassBeforeItRests(GameTestHelper helper) {
        CarcassGameTests.prepareMeatEaters(helper);
        eatsOnAfterAHit(
                helper,
                raptor -> {
                    DinoNeedsUtils.setCurrentStamina(raptor, TIRED_STAMINA);
                    BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_TIRED.get(), true);
                });
    }

    /**
     * A raptor beside a carcass of two shares is hit after the first one, when it is still hungry.
     * It neither hunts nor lies down before it took the second one.
     *
     * @param beforeHit checks or sets what else the raptor could do
     */
    private static void eatsOnAfterAHit(GameTestHelper helper, Consumer<Dinosaur> beforeHit) {
        CarcassEntity carcass = carcassAt(helper, GrowthGameTests.MIDDLE);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        CarcassGameTests.makeHungry(raptor, HUNGRY);
        raptor.setNoAi(false);
        helper.onEachTick(() -> {
            if (carcass.pool() > 0) {
                helper.assertTrue(
                        BrainUtil.getTargetOfEntity(raptor) == null && raptor.huntTarget() == null,
                        "the raptor hunts before it ate all");
                helper.assertFalse(isDown(raptor), "the raptor lies down before it ate all");
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < FULL_POOL, "no bite"))
                .thenExecute(() -> {
                    beforeHit.accept(raptor);
                    raptor.hurtServer(helper.getLevel(), raptor.damageSources().generic(), 1);
                    helper.assertTrue(raptor.isInterrupted(), "the raptor does not flinch");
                    helper.assertTrue(DinoNeedsUtils.isHungry(raptor), "one share is enough");
                })
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() == 0, "it eats no more"))
                .thenExecute(() -> CarcassGameTests.clear(helper))
                .thenSucceed();
    }

    // The way to the meat.

    /**
     * The follower of a pack of two holds a graze spot, and a carcass comes to lie 8 blocks from
     * it. In the ticks in which the follower comes to a stand at the meat, the pack must not call
     * it back to its spot.
     */
    public static void aPackFollowerEatsFarFromItsGrazeSpot(GameTestHelper helper) {
        CarcassGameTests.prepareMeatEaters(helper);
        List<Dinosaur> pack =
                List.of(
                        GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1),
                        GrowthGameTests.spawn(
                                helper,
                                EntityInit.VELOCIRAPTOR.get(),
                                GrowthGameTests.MIDDLE.south(3),
                                1));
        for (Dinosaur raptor : pack) {
            new JoinGroup<Dinosaur>()
                    .tryStart(helper.getLevel(), raptor, helper.getLevel().getGameTime());
            raptor.setNoAi(false);
        }
        DinoGroup group = HerdScenes.herdOf(pack);
        helper.assertTrue(group != null, "the two are no pack");
        group.setAreaScale(PACK_AREA_SCALE);
        group.pinGraze(true);
        Dinosaur leader = GroupManager.leaderOf(group, helper.getLevel());
        Dinosaur follower = leader == pack.get(0) ? pack.get(1) : pack.get(0);
        CarcassEntity[] carcass = new CarcassEntity[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertFalse(
                                Double.isNaN(group.spotX(follower.getUUID())), "it has no spot"))
                .thenExecute(() -> {
                    helper.assertTrue(GroupManager.groupOf(follower) == group, "it left its pack");
                    carcass[0] = carcassAt(helper, awayFromSpot(helper, group, follower));
                    CarcassGameTests.makeHungry(follower, HUNGRY);
                })
                .thenWaitUntil(() -> helper.assertTrue(carcass[0].pool() < FULL_POOL, "no bite"))
                .thenExecute(() -> CarcassGameTests.clear(helper))
                .thenSucceed();
    }

    /** A place {@link #BLOCKS_FROM_SPOT} from the graze spot, on the side with more room. */
    private static BlockPos awayFromSpot(
            GameTestHelper helper, DinoGroup group, Dinosaur follower) {
        UUID id = follower.getUUID();
        Vec3 spot = helper.relativeVec(new Vec3(group.spotX(id), follower.getY(), group.spotZ(id)));
        int side = spot.x < GrowthGameTests.MIDDLE.getX() ? BLOCKS_FROM_SPOT : -BLOCKS_FROM_SPOT;
        return BlockPos.containing(spot.x + side, GrowthGameTests.MIDDLE.getY(), spot.z);
    }

    /**
     * The barrier goes from one side wall of the arena to the other, so there is no way round it.
     * Each time another raptor comes when it is gone, because the first one leaves the carcass
     * alone for a while. It eats, which proves that the place is in its reach.
     */
    public static void aVelociraptorEatsNoCarcassThroughAWallOrAFence(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        for (Block barrier : List.of(Blocks.STONE, Blocks.OAK_FENCE)) {
            CarcassEntity[] carcass = new CarcassEntity[1];
            Dinosaur[] raptor = new Dinosaur[1];
            sequence.thenExecute(
                            () -> {
                                fillBarrier(helper, barrier);
                                carcass[0] = carcassAt(helper, EAST_OF_BARRIER);
                                raptor[0] = spawnHungry(helper, WEST_OF_BARRIER);
                            })
                    .thenExecuteFor(
                            NO_BITE_TICKS,
                            () ->
                                    helper.assertTrue(
                                            carcass[0].pool() == FULL_POOL,
                                            "a bite through " + barrier))
                    .thenExecute(() -> {
                        raptor[0].discard();
                        fillBarrier(helper, Blocks.AIR);
                        spawnHungry(helper, WEST_OF_BARRIER);
                    })
                    .thenWaitUntil(() ->
                            helper.assertTrue(
                                    carcass[0].pool() < FULL_POOL, "no bite without " + barrier))
                    .thenExecute(() -> CarcassGameTests.clear(helper));
        }
        sequence.thenSucceed();
    }

    /** The wall is 5 blocks long, and the raptor and the carcass are at its middle. */
    public static void aVelociraptorWalksRoundAWallToACarcass(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        BlockPos.betweenClosed(BARRIER.north(2), BARRIER.south(2).above(BARRIER_HEIGHT - 1))
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        CarcassEntity carcass = carcassAt(helper, EAST_OF_BARRIER);
        Dinosaur raptor = spawnHungry(helper, WEST_OF_BARRIER);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < FULL_POOL, "no bite"))
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, raptor).x;
                    helper.assertTrue(
                            x >= EAST_OF_BARRIER.getX(), "it bites from the other side, at x " + x);
                    CarcassGameTests.clear(helper);
                })
                .thenSucceed();
    }

    // The search.

    /**
     * Forty raptors come into the world in one tick and are hungry from the start, as after a load.
     * The walk of each to the carcass begins in the tick of its first search.
     */
    public static void fortyVelociraptorsDoNotLookForACarcassInOneTick(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        CarcassEntity carcass = carcassAt(helper, GrowthGameTests.MIDDLE);
        List<Dinosaur> waiting = new ArrayList<>();
        for (int row : HERD_ROWS) {
            for (int column = 0; column < HERD_COLUMNS; column++) {
                BlockPos place = new BlockPos(2 + 2 * column, GrowthGameTests.MIDDLE.getY(), row);
                waiting.add(spawnHungry(helper, place));
            }
        }
        helper.assertValueEqual(waiting.size(), 40, "the raptors");
        helper.onEachTick(() -> {
            int before = waiting.size();
            waiting.removeIf(raptor -> walksTo(raptor, carcass));
            int searches = before - waiting.size();
            helper.assertTrue(
                    searches <= MOST_SEARCHES_PER_TICK, searches + " searches in one tick");
        });
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                waiting.isEmpty(), waiting.size() + " have not looked yet"))
                .thenExecute(() -> CarcassGameTests.clear(helper))
                .thenSucceed();
    }

    /**
     * The west bank is the near one. The raptor gets hungry on its way there, and the carcass lies
     * on the east bank behind it. It is not grown, because an adult hunts and seeks no bank then.
     */
    public static void aTiredHungrySwimmerGoesToTheBankBeforeACarcass(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        SwimLake lake = SwimLake.pit(helper, 6, 17, 1, 22, 4);
        CarcassEntity carcass = carcassAt(helper, new BlockPos(20, 1, 12));
        Dinosaur raptor = lake.dinosaur(EntityInit.VELOCIRAPTOR.get(), NOT_GROWN, 10, 12);
        raptor.setAlone(true);
        BabyGameTests.stopStrolls(raptor);
        helper.startSequence()
                .thenWaitUntil(() -> lake.assertMode(raptor, Mode.SWIM))
                .thenExecute(() -> lake.setStamina(raptor, TIRED_SHARE))
                .thenWaitUntil(() -> {
                    helper.assertTrue(raptor.seeksBank(), "it does not look for a bank");
                    helper.assertTrue(
                            raptor.getNavigation().isInProgress(), "it has no way to a bank");
                })
                .thenExecute(() -> {
                    CarcassGameTests.makeHungry(raptor, HUNGRY);
                    helper.onEachTick(() ->
                            helper.assertFalse(
                                    raptor.seeksBank() && walksTo(raptor, carcass),
                                    "it goes to the carcass first"));
                })
                .thenWaitUntil(() -> lake.assertOnBank(raptor))
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, raptor).x;
                    helper.assertTrue(x < 7, "it got out at x " + x);
                    lake.end(raptor, carcass);
                })
                .thenSucceed();
    }

    /** As when a data pack takes the meat out of its diet: the second bite does not come. */
    public static void aMealEndsWhenTheDietHasNoMeatAnyMore(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        CarcassEntity carcass = carcassAt(helper, GrowthGameTests.MIDDLE);
        DietRaptor raptor = new DietRaptor(helper.getLevel());
        GrowthGameTests.place(
                helper,
                raptor,
                GrowthGameTests.MIDDLE.west(2),
                DefaultBase.cleanGenome(raptor.getType()),
                NOT_GROWN);
        wakeHungry(raptor);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(carcass.pool() < FULL_POOL, "no bite"))
                .thenExecute(() -> {
                    helper.assertTrue(DinoNeedsUtils.isHungry(raptor), "one bite is enough");
                    raptor.hasDiet = false;
                })
                .thenExecuteAfter(2, () -> helper.assertFalse(raptor.isEating(), "it still eats"))
                .thenExecuteFor(
                        NO_BITE_TICKS,
                        () ->
                                helper.assertTrue(
                                        carcass.pool() == HALF_POOL,
                                        "the pool is " + carcass.pool()))
                .thenExecute(() -> CarcassGameTests.clear(helper))
                .thenSucceed();
    }

    /** A Velociraptor whose diet can go away. */
    private static final class DietRaptor extends CarnivoreDinosaur {
        private boolean hasDiet = true;

        DietRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 0);
        }

        @Override
        public @Nullable DinoDietData getDinoDiet() {
            return this.hasDiet ? super.getDinoDiet() : null;
        }

        @Override
        public float adultScaleOffset() {
            return 0.6F;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return EntityDimensions.scalable(0.67F, 2.1F);
        }

        @Override
        public EntityDimensions modelBounds() {
            return EntityDimensions.scalable(10.35F, 3.49F);
        }
    }

    // Set-up and checks.

    /** The memory comes before the get-up clip: the clip starts a tick or more later. */
    private static boolean isDown(Dinosaur animal) {
        return animal.isResting()
                || animal.isRising()
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.GETTING_UP.get());
    }

    /**
     * An adult Velociraptor with an empty hunger bar and little stamina, loaded with no hunger tick
     * left on its day.
     */
    private static Dinosaur loadStarvingAndTired(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("hunger_bar", 0F);
        tag.putFloat("stamina_bar", TIRED_STAMINA);
        tag.putInt("day_count", 0);
        DinosaurSaveGameTests.putTimes(tag, "hunger_times", List.of());
        DinosaurSaveGameTests.putTimes(tag, "thirst_times", List.of());
        return HerdGameTests.loadDinosaur(
                helper, EntityInit.VELOCIRAPTOR.get(), tag, GrowthGameTests.MIDDLE);
    }

    /** A raptor that is hungry in its first tick, joins no herd and takes no stroll. */
    private static Dinosaur spawnHungry(GameTestHelper helper, BlockPos pos) {
        Dinosaur raptor =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), pos, NOT_GROWN);
        wakeHungry(raptor);
        return raptor;
    }

    private static void wakeHungry(Dinosaur raptor) {
        // Without a hatch place this only keeps it out of a herd.
        raptor.setAlone(true);
        BabyGameTests.stopStrolls(raptor);
        CarcassGameTests.makeHungry(raptor, HUNGRY);
        raptor.setNoAi(false);
    }

    private static boolean walksTo(Dinosaur animal, CarcassEntity carcass) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == carcass;
    }

    /** From one side wall of the arena to the other. */
    private static void fillBarrier(GameTestHelper helper, Block block) {
        for (int up = 0; up < BARRIER_HEIGHT; up++) {
            LandPathGameTests.fillLine(
                    helper, BARRIER.getX(), BARRIER.getY() + up, block.defaultBlockState());
        }
    }

    private static boolean sees(Dinosaur animal, Pig pig) {
        NearestVisibleLivingEntities seen =
                BrainUtil.getMemory(animal, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
        return seen != null && seen.contains(pig);
    }

    /** The carcass of a grown Velociraptor. */
    private static CarcassEntity carcassAt(GameTestHelper helper, BlockPos pos) {
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), pos, 1);
        Vec3 place = animal.position();
        CarcassEntity.spawnFrom(animal);
        animal.discard();
        return CarcassGameTests.carcasses(helper).stream()
                .filter(carcass -> carcass.position().equals(place))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no carcass at " + pos));
    }

    /** A closed square of fences round a place; {@code reach} blocks from it to each side. */
    private static void placeFences(GameTestHelper helper, BlockPos middle, int reach) {
        for (int along = -reach; along <= reach; along++) {
            helper.setBlock(middle.offset(along, 0, -reach), Blocks.OAK_FENCE);
            helper.setBlock(middle.offset(along, 0, reach), Blocks.OAK_FENCE);
            helper.setBlock(middle.offset(-reach, 0, along), Blocks.OAK_FENCE);
            helper.setBlock(middle.offset(reach, 0, along), Blocks.OAK_FENCE);
        }
    }
}
