package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * What a hungry meat eater takes when it has a choice (F2.1): a carcass before a hunt and before a
 * rest, and a carcass that it can reach before a nearer one that it cannot. The other tests of the
 * carcass are in {@link CarcassGameTests}.
 */
public final class CarcassChoiceGameTests {
    /** Half of the hunger bar of a Velociraptor: hungry, and not starving. */
    private static final float HUNGRY = 50;

    /** A Velociraptor with a maximum of 149 is tired below 59.6. */
    private static final float TIRED_STAMINA = 30;

    /** A growth fraction below the adult one: only an adult roams to find prey. */
    private static final double NOT_GROWN = 0.6;

    /** The ticks from one search for a carcass to the next. */
    private static final int SEARCH_TICKS = 20;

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

    /** The memory comes before the get-up clip: the clip starts a tick or more later. */
    private static boolean isDown(Dinosaur animal) {
        return animal.isResting()
                || animal.isRising()
                || BrainUtil.hasMemory(animal, MemoryModuleTypeInit.GETTING_UP.get());
    }

    /**
     * An adult Velociraptor with an empty hunger bar and little stamina, loaded with no hunger tick
     * left on its day: a hunger tick kills an animal that starves.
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
