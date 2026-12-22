package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the attack target of the animals (F2.1): who hunts, and whom a young animal leaves
 * alone. Run a test with {@code /test run projectnublar:<name>}, where the name is the method name
 * in lower case.
 *
 * <p>The animals have their AI. Each test needs an environment of its own: an animal sees 35 blocks
 * far, so it could find the animals of a test that runs beside it. That environment is of the type
 * {@code growth_clock}, because each test sets the day time ({@link #prepareMorning}).
 */
public final class TargetGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    /** The morning of day 0: outside the sleep windows of all six species for each whole test. */
    private static final long MORNING = 1_000L;

    private static final BlockPos HUNTER_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos PREY_POS = new BlockPos(13, FLOOR_Y, 12);
    private static final BlockPos LATE_PREY_POS = new BlockPos(12, FLOOR_Y, 17);

    /** Hungry (below 75 %), and far from starving, which changes the hunt rule. */
    private static final float HUNGRY_SHARE = 0.5F;

    /** How long a test watches that no target comes: ten scans of the 20-tick entity sensor. */
    private static final int WATCH_TICKS = 200;

    private static final double HALF_GROWN = 0.5;

    /** Past the two young stages, but not an adult: {@code isChild} is false at this age. */
    private static final double NOT_QUITE_ADULT = 0.7;

    /** Makes the second Velociraptor weaker than the hunter, so only its species protects it. */
    private static final float WEAK_HEALTH = 10F;

    private TargetGameTests() {
        throw new AssertionError("No TargetGameTests instances");
    }

    /** Before F2.1 a Velociraptor attacked only the animal that hurt it. */
    public static void aHungryVelociraptorHuntsAPig(GameTestHelper helper) {
        checkHuntsAPig(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /** Before F2.1 a Dilophosaurus attacked only the animal that hurt it. */
    public static void aHungryDilophosaurusHuntsAPig(GameTestHelper helper) {
        checkHuntsAPig(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** The adult picks the pig as its target, runs to it and bites it. */
    private static void checkHuntsAPig(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        prepareMorning(helper);
        Dinosaur hunter = spawnAwake(helper, type, HUNTER_POS, 1);
        Pig pig = helper.spawn(EntityTypes.PIG, PREY_POS);
        // A bite can miss a pig that walks away.
        pig.setNoAi(true);
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(hunter))
                .thenWaitUntil(() -> assertTargets(helper, hunter, pig))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                pig.getLastHurtByMob() == hunter,
                                name(hunter) + " has not bitten the pig"))
                .thenSucceed();
    }

    public static void aHungryHerbivoreNextToAPigGetsNoAttackTarget(GameTestHelper helper) {
        prepareMorning(helper);
        List<EntityType<? extends Dinosaur>> types =
                List.of(
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get());
        List<Dinosaur> herbivores = new ArrayList<>(types.size());
        List<Pig> pigs = new ArrayList<>(types.size());
        for (int i = 0; i < types.size(); i++) {
            BlockPos pos = new BlockPos(4 + 7 * i, FLOOR_Y, 9);
            herbivores.add(spawnAwake(helper, types.get(i), pos, 1));
            pigs.add(helper.spawn(EntityTypes.PIG, pos.south(4)));
        }
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            for (int i = 0; i < herbivores.size(); i++) {
                                Dinosaur herbivore = herbivores.get(i);
                                makeHungry(herbivore);
                                helper.assertFalse(
                                        herbivore.canTarget(pigs.get(i)),
                                        name(herbivore) + " may attack a pig that did not hurt it");
                            }
                        })
                .thenExecuteFor(WATCH_TICKS, () -> assertNoTargets(helper, herbivores))
                .thenSucceed();
    }

    /**
     * The hit makes the player the last attacker, which is the one target that the herbivore rule
     * allows, so for a herbivore only the base rule refuses the player here. The 200 ticks also
     * hold a later fight-back behaviour to the age rule.
     */
    public static void aYoungOfEachSpeciesHitByASurvivalPlayerNeverTargetsThePlayer(
            GameTestHelper helper) {
        prepareMorning(helper);
        List<EntityType<? extends Dinosaur>> types =
                List.of(
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get());
        List<Dinosaur> young = new ArrayList<>(types.size());
        for (int i = 0; i < types.size(); i++) {
            BlockPos pos = new BlockPos(5 + 7 * (i % 3), FLOOR_Y, 6 + 11 * (i / 3));
            young.add(spawnAwake(helper, types.get(i), pos, HALF_GROWN));
        }
        Player player = joinPlayer(helper, new BlockPos(12, FLOOR_Y, 12));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        discardingOnFailure(
                                player, () -> young.forEach(animal -> hit(helper, player, animal))))
                .thenExecuteFor(
                        WATCH_TICKS,
                        discardingOnFailure(player, () -> assertNoTargets(helper, young)))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    private static void hit(GameTestHelper helper, Player player, Dinosaur animal) {
        boolean hurt =
                animal.hurtServer(
                        helper.getLevel(),
                        helper.getLevel().damageSources().playerAttack(player),
                        1F);
        helper.assertTrue(hurt, "the hit did not hurt " + name(animal));
        helper.assertTrue(
                animal.getLastHurtByMob() == player,
                "the player is not the last attacker of " + name(animal));
        helper.assertFalse(
                animal.canTarget(player), "a young " + name(animal) + " may attack a player");
    }

    /**
     * Three young carnivores leave the player alone, half grown and at 0.7. Then the Velociraptor
     * grows up in the same place and does hunt the player, which proves that the young ones saw a
     * target that they refused. The carnivore rule itself is asked about a pig, which no other age
     * rule protects: false at 0.7, true for the adult.
     */
    public static void aHungryYoungCarnivoreNextToAPlayerGetsNoAttackTarget(GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur raptor = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, HALF_GROWN);
        Dinosaur tyrannosaurus =
                spawnAwake(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(12, FLOOR_Y, 7),
                        HALF_GROWN);
        Dinosaur dilophosaurus =
                spawnAwake(
                        helper,
                        EntityInit.DILOPHOSAURUS.get(),
                        new BlockPos(16, FLOOR_Y, 12),
                        HALF_GROWN);
        List<Dinosaur> young = List.of(raptor, tyrannosaurus, dilophosaurus);
        Player player = joinPlayer(helper, new BlockPos(12, FLOOR_Y, 12));
        Runnable noTargets = discardingOnFailure(player, () -> assertNoTargets(helper, young));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> young.forEach(TargetGameTests::makeHungry))
                .thenExecuteFor(WATCH_TICKS, noTargets)
                .thenExecute(
                        discardingOnFailure(
                                player,
                                () -> {
                                    young.forEach(
                                            animal -> animal.setGrowthFraction(NOT_QUITE_ADULT));
                                    young.forEach(
                                            animal -> assertMayTargetPig(helper, animal, false));
                                }))
                .thenExecuteFor(WATCH_TICKS, noTargets)
                .thenExecute(
                        discardingOnFailure(
                                player,
                                () -> {
                                    tyrannosaurus.discard();
                                    dilophosaurus.discard();
                                    raptor.setGrowthFraction(1);
                                    makeHungry(raptor);
                                    assertMayTargetPig(helper, raptor, true);
                                }))
                .thenWaitUntil(() -> assertTargets(helper, raptor, player))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    /**
     * The hunter leaves a weaker adult of its own species alone. A pig that comes later is hunted,
     * which proves that the hunter was ready to hunt.
     */
    public static void aHungryAdultVelociraptorDoesNotHuntAVelociraptor(GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur hunter = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        Dinosaur other = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS, 1);
        List<Dinosaur> raptors = List.of(hunter, other);
        Pig[] pig = new Pig[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            makeHungry(hunter);
                            other.setHealth(WEAK_HEALTH);
                        })
                .thenExecuteFor(WATCH_TICKS, () -> assertNoTargets(helper, raptors))
                .thenExecute(() -> pig[0] = helper.spawn(EntityTypes.PIG, LATE_PREY_POS))
                .thenWaitUntil(() -> assertTargets(helper, hunter, pig[0]))
                .thenSucceed();
    }

    /**
     * Removes the dinosaurs that earlier tests left near the arena, then sets the clock to the
     * morning. In its sleep window an animal lies down and does not hunt. A Velociraptor sleeps
     * from 6,000 to 8,500, and the clock of the test world goes on from test to test.
     */
    private static void prepareMorning(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING);
    }

    /** An animal with its AI, every value of its growth fraction and full need bars. */
    private static Dinosaur spawnAwake(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            double fraction) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, pos, fraction);
        animal.setNoAi(false);
        return animal;
    }

    private static void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(animal));
    }

    /**
     * A survival player in the world, so the sensors find it. Vanilla's clean-up of a test leaves
     * players in the world, so the time limit takes this one out; the steps of the test do it in
     * every other case ({@link #discardingOnFailure}).
     */
    private static Player joinPlayer(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        player.snapTo(at.x, at.y, at.z, 0F, 0F);
        helper.getLevel().addFreshEntity(player);
        helper.runBeforeTestEnd(player::discard);
        return player;
    }

    private static Runnable discardingOnFailure(Player player, Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                player.discard();
                throw e;
            }
        };
    }

    /** Asks the rule about a pig that is gone before any animal ticks, so no hunt can pick it. */
    private static void assertMayTargetPig(
            GameTestHelper helper, Dinosaur animal, boolean expected) {
        Pig pig = helper.spawn(EntityTypes.PIG, LATE_PREY_POS);
        boolean allowed = animal.canTarget(pig);
        pig.discard();
        helper.assertValueEqual(allowed, expected, "canTarget(pig) of " + name(animal));
    }

    private static void assertTargets(
            GameTestHelper helper, Dinosaur hunter, LivingEntity expected) {
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        helper.assertTrue(
                target == expected,
                name(hunter) + " has the target " + target + ", not " + expected);
    }

    private static void assertNoTargets(GameTestHelper helper, List<Dinosaur> animals) {
        for (Dinosaur animal : animals) {
            LivingEntity target = BrainUtil.getTargetOfEntity(animal);
            helper.assertTrue(target == null, name(animal) + " has the target " + target);
        }
    }

    private static String name(Dinosaur animal) {
        return EntityType.getKey(animal.getType()).getPath();
    }
}
