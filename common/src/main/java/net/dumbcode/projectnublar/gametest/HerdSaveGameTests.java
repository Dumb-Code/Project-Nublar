package net.dumbcode.projectnublar.gametest;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The saved herd (F2.2): a herd is the same herd after a restart, a member comes back into it when
 * it loads, and a part that stays apart for 3 Minecraft days becomes a herd of its own.
 *
 * <p>A restart is played for one herd: all members unload, the record of the herd goes, and the
 * members load again from what they saved ({@link #stop}, {@link Member#load}). The world's clock
 * does not move: a test that needs three days moves the stamps back.
 *
 * <p>The animals have no AI, so they stand where the test puts them and look for a herd only when
 * the test says so. The game looks for parts that are apart every {@value #LOOK_TICKS} ticks.
 */
public final class HerdSaveGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The ticks between two looks for parts that are apart. */
    private static final int LOOK_TICKS = 200;

    /** Three Minecraft days. */
    private static final int THREE_DAYS = 72_000;

    /** An animal that loads is in its herd after its first tick. */
    private static final int LOADED_TICKS = 2;

    /** A herd that is made again takes in nobody and joins no other herd for 20 ticks. */
    private static final int GATHER_TICKS = 21;

    /** Farther than the 32 blocks up to which two members are together, and than a join. */
    private static final int APART_BLOCKS = 40;

    /** A look at a newcomer starts within 20 ticks and lasts 40. */
    private static final int WATCH_TICKS = 80;

    /** Everything that an animal saves of its herd. */
    private static final List<String> HERD_KEYS =
            List.of(
                    "herd",
                    "herd_former",
                    "herd_former_since",
                    "herd_former_merged",
                    "herd_social_factor",
                    "herd_apart_since",
                    "herd_size",
                    "herd_size_at",
                    "herd_reserved_since");

    /** The growth of an animal that never outranks an adult. */
    private static final double WEAK = 0.9;

    private HerdSaveGameTests() {
        throw new AssertionError("no instances");
    }

    // The restart.

    /** The animals have no AI, so without the saved herd nothing would bring them together. */
    public static void aHerdIsTheSameHerdAfterSaveAndLoadWithMembersFortyBlocksApart(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Member> herd = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4), floor(8, 8));
        UUID[] before = new UUID[2];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            DinoGroup group = formHerd(helper, herd);
                            before[0] = group.id();
                            before[1] = leaderOf(helper, group);
                            herd.subList(2, 4).forEach(member -> member.moveBy(APART_BLOCKS));
                            stop(helper, group, herd);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    herd.stream().noneMatch(Member::isInWorld),
                                    "an animal did not unload");
                            herd.forEach(Member::load);
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            DinoGroup after = assertOneHerd(helper, herd);
                            helper.assertValueEqual(after.id(), before[0], "the id of the herd");
                            helper.assertValueEqual(
                                    leaderOf(helper, after), before[1], "the leader");
                            end(herd);
                        })
                .thenSucceed();
    }

    /** The maximum is 5, then 2. A newcomer has no place, and each old member has its own. */
    public static void afterTheMaximumWasLoweredEveryOldMemberIsStillInItsHerdAfterARestart(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 5);
        List<Member> herd =
                spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4), floor(8, 8), floor(12, 4));
        List<Member> newcomer = spawn(helper, WEAK, floor(12, 8));
        UUID[] before = new UUID[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            DinoGroup group = formHerd(helper, herd);
                            before[0] = group.id();
                            HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 2);
                            stop(helper, group, herd);
                        })
                .thenExecuteAfter(1, () -> herd.forEach(Member::load))
                // Before anybody looks for a herd: a look brings those back that it finds.
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        assertOneHerd(helper, herd).id(), before[0], "the id"))
                .thenExecuteAfter(
                        GATHER_TICKS,
                        () -> {
                            lookForHerd(helper, newcomer.getFirst());
                            helper.assertTrue(
                                    newcomer.getFirst().herd() == null, "a newcomer joins it");
                            assertOneHerd(helper, herd);
                            end(herd);
                            end(newcomer);
                        })
                .thenSucceed();
    }

    /**
     * The maximum is 2, and the Social gene of the founder makes it 3. After the restart a third
     * animal joins and a fourth one does not.
     */
    public static void aHerdHasTheSameLimitAfterARestart(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        HerdScenes.swapCapacity(helper, type, 2);
        DinoData social = DefaultBase.cleanGenome(type);
        social.setGeneValue(GeneInit.SOCIAL.get(), 50D);
        Dinosaur founder =
                GrowthGameTests.place(
                        helper, GrowthGameTests.create(helper, type), floor(4, 4), social, 1);
        List<Member> herd = new ArrayList<>();
        herd.add(new Member(helper, founder));
        herd.addAll(spawn(helper, 1, floor(4, 8)));
        // Farther from the founder than the partner: it takes the nearest one.
        List<Member> newcomers = spawn(helper, WEAK, floor(14, 4), floor(14, 8));
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    founder.geneFactors().factor(GeneInit.SOCIAL.get()),
                                    1.5,
                                    "the Social factor of the founder");
                            stop(helper, formHerd(helper, herd), herd);
                        })
                // The founder comes last: the herd has its factor from the other one.
                .thenExecuteAfter(1, () -> herd.getLast().load())
                .thenExecuteAfter(LOADED_TICKS, () -> herd.getFirst().load())
                .thenExecuteAfter(
                        GATHER_TICKS,
                        () -> {
                            DinoGroup group = assertOneHerd(helper, herd);
                            lookForHerd(helper, newcomers.getFirst());
                            helper.assertTrue(
                                    newcomers.getFirst().herd() == group, "no place for a third");
                            lookForHerd(helper, newcomers.getLast());
                            helper.assertTrue(
                                    newcomers.getLast().herd() == null, "a place for a fourth");
                            end(herd);
                            end(newcomers);
                        })
                .thenSucceed();
    }

    /**
     * The limit is 3, and one animal of each herd loads. The herds stand beside each other, so only
     * the places of the members that are not back yet keep them apart. The second restart comes
     * before the rest is back.
     */
    public static void twoFullHerdsBesideEachOtherStayTwoAfterARestart(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 3);
        List<Member> strong = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
        List<Member> weak = spawn(helper, WEAK, floor(48, 4), floor(48, 8), floor(52, 4));
        UUID[] before = new UUID[2];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            DinoGroup first = formHerd(helper, strong);
                            DinoGroup second = formHerd(helper, weak);
                            before[0] = first.id();
                            before[1] = second.id();
                            weak.forEach(member -> member.moveBy(-APART_BLOCKS));
                            stop(helper, first, strong);
                            stop(helper, second, weak);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            strong.getFirst().load();
                            weak.getFirst().load();
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            stop(helper, strong.getFirst().herd(), strong.subList(0, 1));
                            stop(helper, weak.getFirst().herd(), weak.subList(0, 1));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            strong.getFirst().load();
                            weak.getFirst().load();
                        })
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> {
                            lookForHerd(helper, weak.getFirst());
                            lookForHerd(helper, strong.getFirst());
                            strong.subList(1, 3).forEach(Member::load);
                            weak.subList(1, 3).forEach(Member::load);
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            weak.forEach(member -> lookForHerd(helper, member));
                            helper.assertValueEqual(
                                    assertOneHerd(helper, strong).id(), before[0], "the first id");
                            helper.assertValueEqual(
                                    assertOneHerd(helper, weak).id(), before[1], "the second id");
                            end(strong);
                            end(weak);
                        })
                .thenSucceed();
    }

    /**
     * The limit is 3, and one of the herd loads. When one of the herd is dead, there is a place.
     */
    public static void aNewcomerThatAFullHerdRefusedIsRefusedAfterARestartToo(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 3);
        List<Member> herd = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
        Member newcomer = spawn(helper, WEAK, floor(14, 8)).getFirst();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            DinoGroup group = formHerd(helper, herd);
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(newcomer.herd() == null, "a place before it");
                            stop(helper, group, herd);
                        })
                .thenExecuteAfter(1, () -> herd.getFirst().load())
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> {
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(newcomer.herd() == null, "a place after it");
                            herd.subList(1, 3).forEach(Member::load);
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            DinoGroup group = assertOneHerd(helper, herd);
                            herd.getLast().animal.discard();
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(newcomer.herd() == group, "no place of the dead one");
                            end(herd);
                            newcomer.animal.discard();
                        })
                .thenSucceed();
    }

    /**
     * An animal at the edge of the loaded land can load, be saved and unload with no tick. And an
     * animal with no herd that sees it before its first tick starts no herd with it. It joins the
     * saved herd when that one has gathered.
     */
    public static void anAnimalSavedAgainBeforeItsFirstTickKeepsItsHerd(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Member> herd = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
        List<Member> loner = spawn(helper, WEAK, floor(8, 8));
        UUID[] before = new UUID[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            DinoGroup group = formHerd(helper, herd);
                            before[0] = group.id();
                            stop(helper, group, herd);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Member first = herd.getFirst();
                            first.load();
                            helper.assertTrue(first.herd() == null, "it has ticked");
                            first.unload();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Member first = herd.getFirst();
                            first.load();
                            helper.assertTrue(first.herd() == null, "it has ticked");
                            lookForHerd(helper, loner.getFirst());
                            helper.assertTrue(loner.getFirst().herd() == null, "a herd of the two");
                            helper.assertTrue(
                                    first.herd() != null && first.herd().id().equals(before[0]),
                                    "it is not in its saved herd");
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            herd.get(1).load();
                            herd.get(2).load();
                        })
                .thenExecuteAfter(
                        GATHER_TICKS,
                        () -> {
                            lookForHerd(helper, loner.getFirst());
                            herd.addAll(loner);
                            DinoGroup after = assertOneHerd(helper, herd);
                            helper.assertValueEqual(after.id(), before[0], "the id of the herd");
                            end(herd);
                        })
                .thenSucceed();
    }

    /** The save was changed by hand or is damaged: the animal has no herd, and it can join one. */
    public static void anAnimalWhoseSavedHerdCannotBeReadHasNoHerdAndJoinsOne(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Member> pair = spawn(helper, 1, floor(4, 4), floor(4, 8));
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Member damaged = pair.getFirst();
                            damaged.unload();
                            helper.assertTrue(
                                    damaged.saved.contains("projectnublar"), "no container");
                            for (String key : HERD_KEYS) {
                                damaged.saved
                                        .getCompoundOrEmpty("projectnublar")
                                        .putString(key, "no value");
                            }
                        })
                .thenExecuteAfter(1, () -> pair.getFirst().load())
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            helper.assertTrue(pair.getFirst().herd() == null, "it has a herd");
                            DinoGroup herd = formHerd(helper, pair);
                            assertIsAndSaves(helper, pair.getFirst(), herd);
                        })
                // It goes through a look at the herd with a stamp that is no number.
                .thenExecuteAfter(
                        LOOK_TICKS + 1,
                        () -> {
                            assertOneHerd(helper, pair);
                            end(pair);
                        })
                .thenSucceed();
    }

    /** These animals have their AI. A herd that comes back greets nobody. */
    public static void afterAReloadNoMemberLooksAtAMemberThatCameBack(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Member> herd = new ArrayList<>();
        for (Dinosaur animal :
                HerdScenes.hatch(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        List.of(at(6, 12), at(12, 8), at(18, 12)))) {
            herd.add(new Member(helper, animal));
        }
        helper.startSequence()
                .thenWaitUntil(() -> assertOneHerd(helper, herd))
                .thenExecute(() -> stop(helper, herd.getFirst().herd(), herd))
                .thenExecuteAfter(
                        1,
                        () -> {
                            herd.get(0).load();
                            herd.get(1).load();
                        })
                // The last one comes back to two that are there.
                .thenExecuteAfter(5, () -> herd.get(2).load())
                .thenExecuteAfter(LOADED_TICKS, () -> assertOneHerd(helper, herd))
                .thenExecuteFor(WATCH_TICKS, () -> assertNobodyLooksAtAMate(helper, herd))
                .thenExecute(() -> end(herd))
                .thenSucceed();
    }

    // The record of the running server.

    /**
     * Two ways to miss a merge: a member that unloaded before it, and one that has not loaded at
     * all since the server started.
     */
    public static void aMemberThatWasNotLoadedWhenItsHerdMergedIsInTheMergedHerdWhenItLoads(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Member> strong = spawn(helper, 1, floor(46, 4), floor(46, 8));
        List<Member> weak = spawn(helper, WEAK, floor(4, 4), floor(4, 8), floor(4, 12));
        List<Member> weakToo = spawn(helper, WEAK, floor(4, 16), floor(8, 16), floor(8, 20));
        DinoGroup[] into = new DinoGroup[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            into[0] = formHerd(helper, strong);
                            // Away, so that the two weak herds do not become one.
                            weakToo.forEach(Member::unload);
                            formHerd(helper, weak);
                            weak.getLast().unload();
                            mergeInto(helper, weak.subList(0, 2), into[0]);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            // Saved again before its first tick: number and id are of one herd.
                            weak.getLast().load();
                            weak.getLast().unload();
                            helper.assertTrue(
                                    weak.getLast().unloadedHerdSize() == 3,
                                    "it saves the number of the merged herd beside its old id");
                        })
                .thenExecuteAfter(1, () -> weak.getLast().load())
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            assertIsAndSaves(helper, weak.getLast(), into[0]);
                            weak.getLast().moveBy(APART_BLOCKS);
                            weakToo.forEach(Member::load);
                        })
                .thenExecuteAfter(
                        LOADED_TICKS, () -> stop(helper, formHerd(helper, weakToo), weakToo))
                .thenExecuteAfter(1, () -> weakToo.subList(0, 2).forEach(Member::load))
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> mergeInto(helper, weakToo.subList(0, 2), into[0]))
                .thenExecuteAfter(1, () -> weakToo.getLast().load())
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            assertIsAndSaves(helper, weakToo.getLast(), into[0]);
                            helper.assertValueEqual(into[0].size(), 8, "the members");
                            end(strong);
                            end(weak);
                            end(weakToo);
                        })
                .thenSucceed();
    }

    /** The herd is full with 3. One goes to the Nether and comes back. */
    public static void anAnimalThatChangesDimensionHasLeftItsHerdAndItsPlaceIsFree(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 3);
        List<Member> herd = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
        List<Member> newcomer = spawn(helper, WEAK, floor(8, 8));
        DinoGroup[] group = new DinoGroup[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            group[0] = formHerd(helper, herd);
                            lookForHerd(helper, newcomer.getFirst());
                            helper.assertTrue(newcomer.getFirst().herd() == null, "a place");
                            Member traveller = herd.getFirst();
                            traveller.goTo(Level.NETHER);
                            helper.assertTrue(
                                    traveller.savedHerd() == null, "it takes its herd along");
                            helper.assertValueEqual(group[0].size(), 2, "the members");
                            lookForHerd(helper, newcomer.getFirst());
                            helper.assertTrue(
                                    newcomer.getFirst().herd() == group[0], "its place is taken");
                            traveller.goTo(helper.getLevel().dimension());
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            helper.assertTrue(
                                    herd.getFirst().herd() == null, "it is back in its herd");
                            helper.assertValueEqual(group[0].size(), 3, "the members");
                            end(herd);
                            end(newcomer);
                        })
                .thenSucceed();
    }

    /**
     * The herd is full with 3. After a restart the last one loads and goes to the Nether in one
     * tick, before it is back in the herd. Nobody waits for it from then on.
     */
    public static void anAnimalThatChangesDimensionBeforeItsFirstTickKeepsNoPlaceInItsHerd(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 3);
        List<Member> herd = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
        Member newcomer = spawn(helper, WEAK, floor(8, 8)).getFirst();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> stop(helper, formHerd(helper, herd), herd))
                .thenExecuteAfter(1, () -> herd.subList(0, 2).forEach(Member::load))
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> {
                            DinoGroup group = assertOneHerd(helper, herd.subList(0, 2));
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(newcomer.herd() == null, "a place before it");
                            Member traveller = herd.getLast();
                            traveller.load();
                            helper.assertTrue(traveller.herd() == null, "it has ticked");
                            traveller.goTo(Level.NETHER);
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(newcomer.herd() == group, "its place is taken");
                            end(herd);
                            newcomer.animal.discard();
                        })
                .thenSucceed();
    }

    /** The limit is 3. An operator puts the data of a member into a spawn egg and uses it. */
    public static void anAnimalFromASpawnEggWithTheDataOfAMemberIsNotInItsHerd(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 3);
        List<Member> herd = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
        Member[] copy = new Member[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            formHerd(helper, herd);
                            CompoundTag data = GrowthGameTests.save(helper, herd.getLast().animal);
                            helper.assertTrue(
                                    data.getCompoundOrEmpty("projectnublar").contains("herd"),
                                    "the data holds no herd");
                            copy[0] =
                                    new Member(
                                            helper,
                                            GrowthGameTests.useSpawnEgg(
                                                    helper,
                                                    EntityInit.GALLIMIMUS.get(),
                                                    data,
                                                    floor(8, 8)));
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            helper.assertTrue(copy[0].herd() == null, "it is a member");
                            helper.assertTrue(copy[0].savedHerd() == null, "it saves the herd");
                            assertOneHerd(helper, herd);
                            end(herd);
                            copy[0].animal.discard();
                        })
                .thenSucceed();
    }

    // The part that stays apart.

    /** The head unloads. The two of the tail have a leader then, and keep their stamps. */
    public static void whenOnlyTheTailOfAHerdIsLoadedItsStampsStayAndItSplitsAfterThreeDays(
            GameTestHelper helper) {
        SplitHerd herd = new SplitHerd(helper);
        long[] since = new long[1];
        DinoGroup[] own = new DinoGroup[1];
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, herd::formAndPart)
                .thenWaitUntil(herd::assertTailIsApart)
                .thenExecute(() -> {
                    since[0] = helper.getLevel().getGameTime();
                    herd.assertTailSince(since[0]);
                    herd.head.forEach(Member::unload);
                })
                .thenExecuteAfter(
                        LOOK_TICKS + 1,
                        () -> {
                            helper.assertValueEqual(
                                    leaderOf(helper, herd.group),
                                    herd.tail.getLast().id,
                                    "the leader of the loaded animals");
                            herd.assertTailSince(since[0]);
                            helper.assertValueEqual(herd.group.size(), 5, "the members");
                            herd.setTailSince(since[0] - THREE_DAYS);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                herd.tail.getFirst().herd() != herd.group,
                                "the tail is no herd yet"))
                .thenExecute(() -> {
                    own[0] = herd.assertTailIsAHerd();
                    herd.head.forEach(Member::load);
                })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            helper.assertTrue(
                                    assertOneHerd(helper, herd.head) == herd.group,
                                    "the head is in another herd");
                            herd.head.forEach(
                                    member -> assertIsAndSaves(helper, member, herd.group));
                            herd.tail.forEach(member -> assertIsAndSaves(helper, member, own[0]));
                            herd.end();
                        })
                .thenSucceed();
    }

    /** The tail would be a herd of its own at the next look, but the head comes back beside it. */
    public static void whenTheHeadLoadsAgainBesideTheTailBeforeThatTheStampsGo(
            GameTestHelper helper) {
        SplitHerd herd = new SplitHerd(helper);
        long[] since = new long[1];
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, herd::formAndPart)
                .thenWaitUntil(herd::assertTailIsApart)
                .thenExecute(() -> {
                    since[0] = helper.getLevel().getGameTime();
                    herd.head.forEach(Member::unload);
                })
                .thenExecuteAfter(
                        LOOK_TICKS + 1,
                        () -> {
                            herd.assertTailSince(since[0]);
                            herd.setTailSince(since[0] - THREE_DAYS);
                            herd.head.forEach(member -> {
                                member.load();
                                member.moveBy(APART_BLOCKS);
                            });
                        })
                .thenWaitUntil(() -> assertNoStamp(helper, herd.tail))
                .thenExecuteAfter(
                        LOOK_TICKS,
                        () -> {
                            assertNoStamp(helper, herd.all);
                            helper.assertTrue(
                                    assertOneHerd(helper, herd.all) == herd.group,
                                    "it is another herd");
                            herd.end();
                        })
                .thenSucceed();
    }

    /**
     * Two of the herd are apart and one of them leads. Of the other two parts the one with three
     * animals is the main body, whichever loads first; the one with two gets the stamp.
     */
    public static void
            whenTheTailHasElectedALeaderAndTwoOtherPartsLoadInEitherOrderTheSamePartIsTheMainBodyAndTheTailKeepsItsStamps(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Member> tail = spawn(helper, 1, floor(4, 50), floor(4, 54));
        List<Member> large = spawn(helper, WEAK, floor(8, 50), floor(8, 54), floor(8, 58));
        List<Member> small = spawn(helper, WEAK, floor(12, 50), floor(12, 54));
        List<Member> all = new ArrayList<>(tail);
        all.addAll(large);
        all.addAll(small);
        DinoGroup[] group = new DinoGroup[1];
        long[] since = new long[1];
        var sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                LandPathGameTests.STAND_TICKS,
                                () -> {
                                    group[0] = formHerd(helper, all);
                                    large.forEach(member -> member.moveBy(APART_BLOCKS));
                                    small.forEach(member -> member.moveBy(2 * APART_BLOCKS));
                                    since[0] = helper.getLevel().getGameTime() - 1000;
                                    tail.forEach(member -> member.setApartSince(since[0]));
                                    large.forEach(Member::unload);
                                    small.forEach(Member::unload);
                                });
        for (List<Member> first : List.of(large, small)) {
            List<Member> second = first == large ? small : large;
            sequence.thenExecuteAfter(1, () -> first.forEach(Member::load))
                    .thenExecuteAfter(
                            LOOK_TICKS + 1,
                            () -> {
                                assertNoStamp(helper, first);
                                second.forEach(Member::load);
                            })
                    .thenExecuteAfter(
                            LOOK_TICKS + 1,
                            () -> {
                                assertNoStamp(helper, large);
                                for (Member member : small) {
                                    helper.assertTrue(
                                            member.apartSince() != null, "no stamp: " + member);
                                }
                                tail.forEach(member -> assertStamp(helper, member, since[0]));
                                UUID leader = leaderOf(helper, group[0]);
                                helper.assertTrue(
                                        tail.stream().anyMatch(member -> member.id.equals(leader)),
                                        "the tail does not lead");
                                helper.assertTrue(
                                        assertOneHerd(helper, all) == group[0], "another herd");
                                small.forEach(member -> member.setApartSince(null));
                                small.forEach(Member::unload);
                                large.forEach(Member::unload);
                            });
        }
        sequence.thenExecute(() -> end(tail)).thenSucceed();
    }

    /**
     * The stamp gives the time of a look, and the next looks come 200 and 400 ticks after it. At
     * the first of them the band is apart for 71,999 ticks and at the second one for 72,000. The
     * herd is saved and loaded before each of them.
     */
    public static void
            aBandHeldFortyBlocksAwayIsInItsHerdAfter71999TicksAndItsOwnHerdAfter72000WithASaveAndLoadBetween(
                    GameTestHelper helper) {
        SplitHerd herd = new SplitHerd(helper);
        long[] look = new long[1];
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, herd::formAndPart)
                .thenWaitUntil(herd::assertTailIsApart)
                .thenExecute(() -> {
                    look[0] = helper.getLevel().getGameTime();
                    herd.assertTailSince(look[0]);
                    herd.setTailSince(look[0] + LOOK_TICKS - THREE_DAYS + 1);
                    stop(helper, herd.group, herd.all);
                })
                .thenExecuteAfter(1, () -> herd.all.forEach(Member::load))
                .thenWaitUntil(() -> assertTime(helper, look[0] + LOOK_TICKS))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            assertOneHerd(helper, herd.all).id(),
                            herd.group.id(),
                            "the id of the herd after 71,999 ticks");
                    herd.assertTailSince(look[0] + LOOK_TICKS - THREE_DAYS + 1);
                    herd.setTailSince(look[0] + 2 * LOOK_TICKS - THREE_DAYS);
                    stop(helper, herd.head.getFirst().herd(), herd.all);
                })
                .thenExecuteAfter(1, () -> herd.all.forEach(Member::load))
                .thenWaitUntil(() -> assertTime(helper, look[0] + 2 * LOOK_TICKS))
                .thenExecute(() -> {
                    herd.assertTailIsAHerd();
                    helper.assertValueEqual(
                            assertOneHerd(helper, herd.head).id(),
                            herd.group.id(),
                            "the id of the old herd");
                    herd.end();
                })
                .thenSucceed();
    }

    /** The herd of the stronger leader takes the other one, and stays the herd after a restart. */
    public static void theTwoHerdsAreOneAgainWhenTheyMeet(GameTestHelper helper) {
        SplitHerd herd = new SplitHerd(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, herd::formAndPart)
                .thenWaitUntil(herd::assertTailIsApart)
                .thenExecute(() -> herd.setTailSince(helper.getLevel().getGameTime() - THREE_DAYS))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                herd.tail.getFirst().herd() != herd.group,
                                "the tail is no herd yet"))
                .thenExecute(() -> {
                    herd.assertTailIsAHerd();
                    herd.tail.forEach(member -> member.moveBy(-APART_BLOCKS));
                    herd.all.forEach(member -> lookForHerd(helper, member));
                    helper.assertTrue(
                            assertOneHerd(helper, herd.all) == herd.group,
                            "the herd of the weaker leader took the other one");
                    assertNoStamp(helper, herd.all);
                    stop(helper, herd.group, herd.all);
                })
                .thenExecuteAfter(1, () -> herd.all.forEach(Member::load))
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    assertOneHerd(helper, herd.all).id(),
                                    herd.group.id(),
                                    "the id of the herd");
                            herd.end();
                        })
                .thenSucceed();
    }

    /**
     * The limit is 5. The head of 3 was saved while the tail of 2 was still in its herd, and the
     * tail became a herd of its own before the restart. The two places that wait in the herd of the
     * head are those of the tail, so there is room for it.
     */
    public static void aTailThatSplitOffWhileTheHeadWasUnloadedJoinsTheHeadAfterARestart(
            GameTestHelper helper) {
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 5);
        SplitHerd herd = new SplitHerd(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, herd::formAndPart)
                .thenWaitUntil(herd::assertTailIsApart)
                .thenExecute(() -> {
                    herd.head.forEach(Member::unload);
                    herd.setTailSince(helper.getLevel().getGameTime() - THREE_DAYS);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                herd.tail.getFirst().herd() != herd.group,
                                "the tail is no herd yet"))
                .thenExecute(() -> {
                    stop(helper, assertOneHerd(helper, herd.tail), herd.tail);
                    GroupManager.dropRecord(herd.group, helper.getLevel());
                })
                .thenExecuteAfter(1, () -> herd.all.forEach(Member::load))
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> {
                            assertOneHerd(helper, herd.head);
                            assertOneHerd(helper, herd.tail);
                            herd.tail.forEach(member -> member.moveBy(-APART_BLOCKS));
                            herd.all.forEach(member -> lookForHerd(helper, member));
                            helper.assertValueEqual(
                                    assertOneHerd(helper, herd.all).id(),
                                    herd.group.id(),
                                    "the id of the herd");
                            herd.end();
                        })
                .thenSucceed();
    }

    /**
     * The herd of five splits while all of it is loaded, so each part saves its own number. After
     * the restart one of each part is late, and the parts become one herd again. The places of the
     * two late ones wait, so nobody else gets in.
     */
    public static void whenAHerdAndTheTailThatLeftItJoinAgainThePlacesOfTheLateOnesWait(
            GameTestHelper helper) {
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 5);
        SplitHerd herd = new SplitHerd(helper);
        List<Member> early = List.of(herd.head.get(0), herd.head.get(1), herd.tail.getLast());
        List<Member> late = List.of(herd.head.get(2), herd.tail.getFirst());
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, herd::formAndPart)
                .thenWaitUntil(herd::assertTailIsApart)
                .thenExecute(() -> herd.setTailSince(helper.getLevel().getGameTime() - THREE_DAYS))
                .thenWaitUntil(herd::assertTailIsAHerd)
                .thenExecuteAfter(
                        1,
                        () -> {
                            stop(helper, assertOneHerd(helper, herd.tail), herd.tail);
                            stop(helper, assertOneHerd(helper, herd.head), herd.head);
                        })
                .thenExecuteAfter(1, () -> early.forEach(Member::load))
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> {
                            herd.tail.getLast().moveBy(-APART_BLOCKS);
                            early.forEach(member -> lookForHerd(helper, member));
                            assertOneHerd(helper, early);
                            Member loner = spawn(helper, WEAK, floor(12, 8)).getFirst();
                            lookForHerd(helper, loner);
                            helper.assertTrue(loner.herd() == null, "it took a kept place");
                            loner.animal.discard();
                            late.forEach(Member::load);
                        })
                .thenExecuteAfter(
                        LOADED_TICKS,
                        () -> {
                            assertOneHerd(helper, herd.all);
                            herd.end();
                        })
                .thenSucceed();
    }

    /**
     * The limit is 8. Herds of 6 and 2 became one while one of the 6 was not loaded. After the
     * restart that one is a herd of its own, and it joins the others. Then no place waits for
     * anybody: with a limit of 9 one newcomer has room.
     */
    public static void aMemberThatMissedAMergeJoinsTheMergedHerdAfterARestart(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 8);
        List<Member> strong = spawn(helper, 1, floor(46, 4), floor(46, 8));
        List<Member> weak =
                spawn(
                        helper,
                        WEAK,
                        floor(4, 4),
                        floor(4, 8),
                        floor(4, 12),
                        floor(8, 4),
                        floor(8, 8),
                        floor(8, 12));
        Member late = weak.getLast();
        List<Member> merged = new ArrayList<>(strong);
        merged.addAll(weak.subList(0, 5));
        List<Member> all = new ArrayList<>(merged);
        all.add(late);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            DinoGroup into = formHerd(helper, strong);
                            formHerd(helper, weak);
                            late.unload();
                            mergeInto(helper, weak.subList(0, 5), into);
                            stop(helper, into, merged);
                        })
                .thenExecuteAfter(1, () -> all.forEach(Member::load))
                .thenExecuteAfter(
                        LOADED_TICKS + GATHER_TICKS,
                        () -> {
                            DinoGroup herd = assertOneHerd(helper, merged);
                            assertOneHerd(helper, List.of(late));
                            late.moveBy(APART_BLOCKS);
                            lookForHerd(helper, late);
                            helper.assertTrue(
                                    assertOneHerd(helper, all) == herd, "it is another herd");

                            HerdScenes.swapCapacity(helper, EntityInit.GALLIMIMUS.get(), 9);
                            Member newcomer = spawn(helper, WEAK, floor(46, 12)).getFirst();
                            lookForHerd(helper, newcomer);
                            helper.assertTrue(newcomer.herd() == herd, "a place still waits");
                            end(all);
                            newcomer.animal.discard();
                        })
                .thenSucceed();
    }

    // The scene.

    /** An animal of a test. When it unloads and loads again, the entity is new and the id stays. */
    private static final class Member {
        private final GameTestHelper helper;
        private final UUID id;
        private Dinosaur animal;
        private @Nullable CompoundTag saved;

        private Member(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
            this.id = animal.getUUID();
        }

        /** Takes the animal out of the world as a chunk does that unloads. */
        void unload() {
            TagValueOutput output =
                    TagValueOutput.createWithContext(
                            ProblemReporter.DISCARDING, this.helper.getLevel().registryAccess());
            this.animal.saveWithoutId(output);
            this.animal.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            this.saved = output.buildResult();
        }

        /** Puts the animal back into the world at the place where it was. */
        void load() {
            ServerLevel level = this.helper.getLevel();
            Dinosaur loaded = EntityInit.GALLIMIMUS.get().create(level, EntitySpawnReason.LOAD);
            this.helper.assertTrue(loaded != null && this.saved != null, "nothing to load");
            loaded.load(
                    TagValueInput.create(
                            ProblemReporter.DISCARDING, level.registryAccess(), this.saved));
            this.helper.assertTrue(level.addFreshEntity(loaded), "the world does not take it");
            this.animal = loaded;
            this.saved = null;
        }

        boolean isInWorld() {
            return this.helper.getLevel().getEntity(this.id) != null;
        }

        /** Moves the animal along the arena, also when the test is turned. */
        void moveBy(int blocks) {
            Vec3 place = this.helper.relativeVec(this.animal.position());
            Vec3 to = this.helper.absoluteVec(place.add(blocks, 0, 0));
            this.animal.snapTo(to.x, to.y, to.z, 0F, 0F);
        }

        /** Takes the animal to the same place in a dimension, as a portal does. */
        void goTo(ResourceKey<Level> dimension) {
            ServerLevel level = this.helper.getLevel().getServer().getLevel(dimension);
            this.helper.assertTrue(level != null, "the server has no " + dimension.identifier());
            Entity arrived =
                    this.animal.teleport(
                            new TeleportTransition(
                                    level,
                                    this.animal.position(),
                                    Vec3.ZERO,
                                    0F,
                                    0F,
                                    TeleportTransition.DO_NOTHING));
            this.helper.assertTrue(arrived instanceof Dinosaur, "it did not arrive");
            this.animal = (Dinosaur) arrived;
        }

        @Nullable
        DinoGroup herd() {
            return GroupManager.groupOf(this.animal);
        }

        @Nullable
        UUID savedHerd() {
            return this.animal.saveContainer().get("herd", UUIDUtil.CODEC).orElse(null);
        }

        int unloadedHerdSize() {
            return this.saved == null
                    ? 0
                    : this.saved.getCompoundOrEmpty("projectnublar").getIntOr("herd_size", 0);
        }

        @Nullable
        Long apartSince() {
            return this.animal.saveContainer().get("herd_apart_since", Codec.LONG).orElse(null);
        }

        void setApartSince(@Nullable Long gameTime) {
            this.animal.saveContainer().put("herd_apart_since", Codec.LONG, gameTime);
        }

        @Override
        public String toString() {
            return this.animal.toString();
        }
    }

    /** A herd of five: a head of three, and a tail of two that is held 40 blocks away. */
    private static final class SplitHerd {
        private final GameTestHelper helper;
        private final List<Member> head;

        /** Weaker than the head, and the last one is the stronger of the two. */
        private final List<Member> tail;

        private final List<Member> all;
        private DinoGroup group;

        SplitHerd(GameTestHelper helper) {
            this.helper = helper;
            HerdGameTests.removeLeftoverDinosaurs(helper);
            this.head = spawn(helper, 1, floor(4, 4), floor(4, 8), floor(8, 4));
            this.tail = spawn(helper, 0.8, floor(8, 8));
            this.tail.addAll(spawn(helper, WEAK, floor(8, 12)));
            this.all = new ArrayList<>(this.head);
            this.all.addAll(this.tail);
        }

        void formAndPart() {
            this.group = formHerd(this.helper, this.all);
            this.tail.forEach(member -> member.moveBy(APART_BLOCKS));
        }

        /** Waits for the look at the herd that gives the tail its stamps. */
        void assertTailIsApart() {
            for (Member member : this.tail) {
                this.helper.assertTrue(member.apartSince() != null, "no stamp: " + member);
            }
            assertNoStamp(this.helper, this.head);
        }

        void assertTailSince(long gameTime) {
            this.tail.forEach(member -> assertStamp(this.helper, member, gameTime));
        }

        void setTailSince(long gameTime) {
            this.tail.forEach(member -> member.setApartSince(gameTime));
        }

        /** Returns the herd of the tail after it left the old one. */
        DinoGroup assertTailIsAHerd() {
            DinoGroup own = assertOneHerd(this.helper, this.tail);
            this.helper.assertFalse(own.id().equals(this.group.id()), "it has the old id");
            this.helper.assertValueEqual(
                    leaderOf(this.helper, own), this.tail.getLast().id, "the leader of the tail");
            assertNoStamp(this.helper, this.tail);
            return own;
        }

        void end() {
            HerdSaveGameTests.end(this.all);
        }
    }

    private static BlockPos floor(int x, int z) {
        return new BlockPos(x, FLOOR_Y, z);
    }

    private static Vec3 at(int x, int z) {
        return Vec3.atBottomCenterOf(floor(x, z));
    }

    /** Animals with no AI. The dominance follows the growth. */
    private static List<Member> spawn(
            GameTestHelper helper, double growthFraction, BlockPos... places) {
        List<Member> members = new ArrayList<>();
        for (BlockPos place : places) {
            Dinosaur animal =
                    GrowthGameTests.spawn(
                            helper, EntityInit.GALLIMIMUS.get(), place, growthFraction);
            members.add(new Member(helper, animal));
        }
        return members;
    }

    /** Lets an animal look for a herd now, as it does every 2 seconds in play. */
    private static void lookForHerd(GameTestHelper helper, Member member) {
        ServerLevel level = helper.getLevel();
        new JoinGroup<Dinosaur>().tryStart(level, member.animal, level.getGameTime());
    }

    private static DinoGroup formHerd(GameTestHelper helper, List<Member> members) {
        members.forEach(member -> lookForHerd(helper, member));
        return assertOneHerd(helper, members);
    }

    /** The leader of a herd that stands 40 blocks away comes to the other herd and joins it. */
    private static void mergeInto(GameTestHelper helper, List<Member> members, DinoGroup into) {
        members.forEach(member -> member.moveBy(APART_BLOCKS));
        // In play a follower asks for the leader in each tick, so one that unloaded is replaced.
        leaderOf(helper, members.getFirst().herd());
        members.forEach(member -> lookForHerd(helper, member));
        members.forEach(member -> assertIsAndSaves(helper, member, into));
    }

    /** Unloads a herd and drops its record, as the stop of a server does. */
    private static void stop(GameTestHelper helper, DinoGroup herd, List<Member> members) {
        members.forEach(Member::unload);
        GroupManager.dropRecord(herd, helper.getLevel());
    }

    private static UUID leaderOf(GameTestHelper helper, @Nullable DinoGroup herd) {
        helper.assertTrue(herd != null, "no herd");
        Dinosaur leader = GroupManager.leaderOf(herd, helper.getLevel());
        helper.assertTrue(leader != null, "the herd has no leader");
        return leader.getUUID();
    }

    private static void end(List<Member> members) {
        members.forEach(member -> member.animal.discard());
    }

    // Checks.

    /** Checks that the animals are one herd with no other member, and returns it. */
    private static DinoGroup assertOneHerd(GameTestHelper helper, List<Member> members) {
        HerdScenes.assertOneHerd(helper, members.stream().map(member -> member.animal).toList());
        return members.getFirst().herd();
    }

    private static void assertIsAndSaves(GameTestHelper helper, Member member, DinoGroup herd) {
        helper.assertTrue(member.herd() == herd, member + " is in another herd");
        helper.assertTrue(herd.id().equals(member.savedHerd()), member + " saves another herd");
    }

    private static void assertStamp(GameTestHelper helper, Member member, long gameTime) {
        Long since = member.apartSince();
        helper.assertTrue(
                since != null && since == gameTime,
                member + " has the stamp " + since + " in place of " + gameTime);
    }

    private static void assertNoStamp(GameTestHelper helper, List<Member> members) {
        for (Member member : members) {
            helper.assertTrue(member.apartSince() == null, "it has a stamp: " + member);
        }
    }

    private static void assertTime(GameTestHelper helper, long gameTime) {
        helper.assertTrue(helper.getLevel().getGameTime() >= gameTime, "not yet");
    }

    private static void assertNobodyLooksAtAMate(GameTestHelper helper, List<Member> herd) {
        for (Member member : herd) {
            LookControl look = member.animal.getLookControl();
            for (Member mate : herd) {
                double x = look.getWantedX() - mate.animal.getX();
                double z = look.getWantedZ() - mate.animal.getZ();
                helper.assertFalse(
                        member != mate && look.isLookingAtTarget() && Math.hypot(x, z) < 1,
                        member + " looks at " + mate);
            }
        }
    }
}
