package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFence;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.BiteAttack;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.BreakFenceBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.OwnedAttackWalk;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.At;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.SteppedRaptor;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.Stroller;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.registry.SBLMemoryTypes;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the attack target of the animals (F2.1): who hunts, and whom a young animal leaves
 * alone. Run a test with {@code /test run projectnublar:<name>}, where the name is the method name
 * in lower case.
 *
 * <p>The animals have their AI. Each test needs an environment of its own: an animal sees 35 blocks
 * far, so it could find the animals of a test that runs beside it. That environment is of the type
 * {@code growth_clock} for a test that sets the day time ({@link #prepareMorning}). A test of a
 * hunter that starves does not need that ({@link #loadStarvingToday}).
 */
public final class TargetGameTests {
    /** First walkable layer of the arena. */
    private static final int FLOOR_Y = 1;

    /** The morning of day 0: outside the sleep windows of all seven species for each whole test. */
    private static final long MORNING = 1_000L;

    static final BlockPos HUNTER_POS = new BlockPos(8, FLOOR_Y, 12);

    /** 6 blocks from the hunter. */
    private static final BlockPos PREY_POS = new BlockPos(14, FLOOR_Y, 12);

    private static final BlockPos LATE_PREY_POS = new BlockPos(12, FLOOR_Y, 17);

    /** The middle of an electric fence that runs from north to south. */
    static final BlockPos WIRE_POS = new BlockPos(13, FLOOR_Y, 12);

    private static final long DAY_TICKS = 24_000L;

    /** Longer than each test of a hunter that starves on the day of the world. */
    private static final int LONGEST_HUNT_TICKS = 600;

    /** The ticks from one look of the sensors to the next. */
    private static final int SCAN_TICKS = 20;

    /** Hungry (below 75 %), and far from starving, which changes the hunt rule. */
    private static final float HUNGRY_SHARE = 0.5F;

    private static final float HUNGRY = 50F;
    private static final float STARVING = 0F;

    /** How long a test watches that no target comes: ten scans of the 20-tick entity sensor. */
    private static final int WATCH_TICKS = 200;

    private static final double HALF_GROWN = 0.5;

    /** Past the two young stages, but not an adult: {@code isChild} is false at this age. */
    private static final double NOT_QUITE_ADULT = 0.7;

    /** Makes an animal weaker than the hunter, so only its species or its family protects it. */
    private static final float WEAK_HEALTH = 10F;

    /** Gives a pig a threat of 282, which only a Tyrannosaurus comes near. */
    private static final float TOUGH_HEALTH = 200F;

    /** The threat score of an adult Velociraptor: more than each vanilla animal has. */
    private static final double VELOCIRAPTOR_THREAT = 71.8;

    private static final double THREAT_TOLERANCE = 0.01;

    /** The lane is 46 blocks long. */
    private static final Vec3 LANE_START = new Vec3(4.5, FLOOR_Y, 12.5);

    /** The ticks in which a sprinting target moves 33.6 blocks. */
    private static final int RUN_TICKS = 120;

    // A hunter that strolls: its way, and a cow that stands 8 blocks beside that.
    private static final BlockPos STROLL_START = new BlockPos(4, FLOOR_Y, 12);
    private static final BlockPos FAR_GOAL = new BlockPos(20, FLOOR_Y, 12);
    private static final BlockPos BESIDE_THE_LANE = new BlockPos(14, FLOOR_Y, 20);

    /** A hunter that got its prey is so far off after these ticks. */
    private static final double RUN_OFF_BLOCKS = 3;

    private static final int RUN_OFF_TICKS = 40;

    // Two hunters that walk to their food, 14 blocks apart.
    private static final BlockPos MEAT_LANE = new BlockPos(3, FLOOR_Y, 5);
    private static final BlockPos SECOND_MEAT_LANE = new BlockPos(3, FLOOR_Y, 19);
    private static final int MEAT_BLOCKS = 8;

    /** More pieces than a meal eats in the time of its test. */
    private static final int MEAT_PIECES = 16;

    /** A meal that goes on gives a bite in each 60 ticks of its clip. */
    private static final int TWO_BITES_TICKS = 130;

    private static final int BITE_TICKS = 20;
    private static final int BITE_COOLDOWN_TICKS = 20;

    /**
     * From the start of one bite to that of the next one: the damage after 20 ticks, the stop in
     * the tick after that, and the cooldown of 20 ticks.
     */
    private static final int BITE_PERIOD_TICKS = BITE_TICKS + 1 + BITE_COOLDOWN_TICKS;

    /** The effect level at which no bite hurts the prey. */
    private static final int PREY_RESISTANCE = 4;

    /** The place of a still cow from the hunter: the reach is 2.2 blocks. */
    private static final double STILL_BLOCKS = 1.5;

    private TargetGameTests() {
        throw new AssertionError("No TargetGameTests instances");
    }

    // What is possible prey.

    /**
     * Each vanilla living entity type is possible prey or never prey, as its line in {@link
     * PreyKindTable} says. A living type of a new game version fails the test until it has a line.
     */
    public static void everyVanillaLivingTypeHasItsPreyKind(GameTestHelper helper) {
        List<String> faults = new ArrayList<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            Identifier id = EntityType.getKey(type);
            if (!id.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
                    || !(create(helper, type) instanceof LivingEntity living)) {
                continue;
            }
            @Nullable Boolean expected = PreyKindTable.IS_PREY.get(id);
            boolean isPrey = CarnivoreDinosaur.isPreyKind(living);
            if (expected == null) {
                faults.add(id + " has no line");
            } else if (expected != isPrey) {
                faults.add(id + " is prey: " + isPrey);
            }
        }
        helper.assertTrue(faults.isEmpty(), "the prey kinds: " + faults);
        helper.succeed();
    }

    /** Null for a type that the feature flags of the world turn off. */
    private static @Nullable Entity create(GameTestHelper helper, EntityType<?> type) {
        // Vanilla's factory of the player type gives null.
        return type == EntityTypes.PLAYER
                ? helper.makeMockPlayer(GameType.SURVIVAL)
                : type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
    }

    // The threat.

    /**
     * Each animal has the values of its spawn: a horse and a llama roll a health of 15 to 30 there,
     * and hold 53 before it.
     */
    public static void noVanillaAnimalIsTooStrongForAVelociraptor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(PREY_POS);
        List<String> tooStrong = new ArrayList<>();
        PreyKindTable.IS_PREY.forEach((id, isPrey) -> {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            if (!isPrey || !(create(helper, type) instanceof Mob animal)) {
                return;
            }
            animal.snapTo(pos, 0F, 0F);
            animal.finalizeSpawn(
                    level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.COMMAND, null);
            // Vanilla cuts the health to the rolled maximum in the first tick of the animal.
            animal.setHealth(animal.getMaxHealth());
            float threat = DinoNeedsUtils.getThreatScore(animal);
            if (threat > VELOCIRAPTOR_THREAT) {
                tooStrong.add(id + " " + threat);
            }
        });
        helper.assertTrue(tooStrong.isEmpty(), "too strong: " + tooStrong);

        Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, PREY_POS);
        wolf.setTame(true, true);
        assertThreat(helper, wolf, 64);
        assertThreat(helper, helper.spawnWithNoFreeWill(EntityTypes.POLAR_BEAR, LATE_PREY_POS), 54);
        helper.succeed();
    }

    public static void
            aPlayerInFullDiamondArmourWithADiamondSwordIsTooStrongForAVelociraptorThatDoesNotStarve(
                    GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        Player player = joinArmouredPlayer(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        discardingOnFailure(
                                player,
                                () -> {
                                    makeHungry(hunter);
                                    assertThreat(helper, player, 76.03);
                                    assertThreat(helper, hunter, VELOCIRAPTOR_THREAT);
                                    helper.assertFalse(
                                            hunter.canTarget(player),
                                            "the hunter may attack the armoured player");
                                }))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    public static void aPlayerInFullDiamondArmourWithADiamondSwordIsHuntedByAStarvingOne(
            GameTestHelper helper) {
        prepareMorning(helper);
        Player player = joinArmouredPlayer(helper);
        Dinosaur hunter = loadHunter(helper, EntityInit.VELOCIRAPTOR.get(), STARVING);
        helper.startSequence()
                .thenWaitUntil(() -> assertTargets(helper, hunter, player))
                .thenExecute(player::discard)
                .thenSucceed();
    }

    private static Player joinArmouredPlayer(GameTestHelper helper) {
        Player player = joinPlayer(helper, PREY_POS);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        return player;
    }

    /**
     * The golem is weaker than the hunter, so only its kind protects it, also from a starving one.
     */
    public static void anIronGolemIsNeverHuntedByATyrannosaurus(GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.TYRANNOSAURUS_REX.get(), HUNTER_POS, 1);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, PREY_POS);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, LATE_PREY_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            makeHungry(hunter);
                            assertThreat(helper, golem, 170);
                            helper.assertTrue(
                                    hunter.isStrongEnoughFor(golem), "the golem is too strong");
                            helper.assertTrue(hunter.canTarget(cow), "the hunter spares a cow");
                            helper.assertFalse(
                                    hunter.canTarget(golem), "a hungry hunter may hunt a golem");
                            DinoNeedsUtils.setCurrentHunger(hunter, STARVING);
                            helper.assertFalse(
                                    hunter.canTarget(golem), "a starving hunter may hunt a golem");
                        })
                .thenSucceed();
    }

    private static void assertThreat(GameTestHelper helper, LivingEntity entity, double expected) {
        GrowthGameTests.assertNear(
                helper,
                DinoNeedsUtils.getThreatScore(entity),
                expected,
                THREAT_TOLERANCE,
                "the threat of " + entity);
    }

    // Live hunts.

    public static void aHungryVelociraptorHuntsAPig(GameTestHelper helper) {
        checkHunts(helper, EntityInit.VELOCIRAPTOR.get(), EntityTypes.PIG);
    }

    public static void aHungryVelociraptorHuntsACow(GameTestHelper helper) {
        checkHunts(helper, EntityInit.VELOCIRAPTOR.get(), EntityTypes.COW);
    }

    public static void aHungryVelociraptorHuntsASheep(GameTestHelper helper) {
        checkHunts(helper, EntityInit.VELOCIRAPTOR.get(), EntityTypes.SHEEP);
    }

    public static void aHungryVelociraptorHuntsARabbit(GameTestHelper helper) {
        checkHunts(helper, EntityInit.VELOCIRAPTOR.get(), EntityTypes.RABBIT);
    }

    public static void aHungryVelociraptorHuntsAVillager(GameTestHelper helper) {
        checkHunts(helper, EntityInit.VELOCIRAPTOR.get(), EntityTypes.VILLAGER);
    }

    public static void aHungryDilophosaurusHuntsAPig(GameTestHelper helper) {
        checkHunts(helper, EntityInit.DILOPHOSAURUS.get(), EntityTypes.PIG);
    }

    public static void aHungryDilophosaurusHuntsAChicken(GameTestHelper helper) {
        checkHunts(helper, EntityInit.DILOPHOSAURUS.get(), EntityTypes.CHICKEN);
    }

    public static void aHungryDilophosaurusHuntsAGoat(GameTestHelper helper) {
        checkHunts(helper, EntityInit.DILOPHOSAURUS.get(), EntityTypes.GOAT);
    }

    public static void aHungryDilophosaurusHuntsAVillager(GameTestHelper helper) {
        checkHunts(helper, EntityInit.DILOPHOSAURUS.get(), EntityTypes.VILLAGER);
    }

    public static void aHungryTyrannosaurusHuntsAHorse(GameTestHelper helper) {
        checkHunts(helper, EntityInit.TYRANNOSAURUS_REX.get(), EntityTypes.HORSE);
    }

    /** The adult picks the prey as its target, runs to it and bites it. The prey has its AI. */
    private static void checkHunts(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> hunterType,
            EntityType<? extends Mob> preyType) {
        prepareMorning(helper);
        Dinosaur hunter = spawnAwake(helper, hunterType, HUNTER_POS, 1);
        Mob prey = helper.spawn(preyType, PREY_POS);
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(hunter))
                .thenWaitUntil(() -> assertTargets(helper, hunter, prey))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                prey.getLastHurtByMob() == hunter,
                                name(hunter) + " has not bitten " + prey))
                .thenSucceed();
    }

    /** A pig that comes later is hunted, which proves that the hunter was ready to hunt. */
    public static void aHungryVelociraptorNextToAZombieASnowGolemAndAnArmourStandGetsNoAttackTarget(
            GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur hunter = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, PREY_POS);
        // It does not burn in the morning.
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.SNOW_GOLEM, HUNTER_POS.north(6));
        ArmorStand stand = helper.spawn(EntityTypes.ARMOR_STAND, HUNTER_POS.south(6));
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(hunter))
                        .thenExecuteFor(
                                WATCH_TICKS,
                                () -> {
                                    assertNoTargets(helper, List.of(hunter));
                                    helper.assertTrue(
                                            zombie.isAlive() && golem.isAlive() && stand.isAlive(),
                                            "one of the three is gone, so this proves nothing");
                                });
        thenHuntsALatePig(helper, sequence, hunter).thenSucceed();
    }

    private static GameTestSequence thenHuntsALatePig(
            GameTestHelper helper, GameTestSequence sequence, Dinosaur hunter) {
        Pig[] pig = new Pig[1];
        return sequence.thenExecute(() -> pig[0] = helper.spawn(EntityTypes.PIG, LATE_PREY_POS))
                .thenWaitUntil(() -> assertTargets(helper, hunter, pig[0]));
    }

    // Species and age.

    public static void aHungryHerbivoreNextToAPigGetsNoAttackTarget(GameTestHelper helper) {
        prepareMorning(helper);
        List<EntityType<? extends Dinosaur>> types =
                List.of(
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get(),
                        EntityInit.PARASAUROLOPHUS.get());
        List<Dinosaur> herbivores = new ArrayList<>(types.size());
        List<Pig> pigs = new ArrayList<>(types.size());
        for (int i = 0; i < types.size(); i++) {
            BlockPos pos = new BlockPos(3 + 6 * i, FLOOR_Y, 9);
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
                        EntityInit.BRACHIOSAURUS.get(),
                        EntityInit.PARASAUROLOPHUS.get());
        List<Dinosaur> young = new ArrayList<>(types.size());
        for (int i = 0; i < types.size(); i++) {
            BlockPos pos = new BlockPos(4 + 5 * (i % 4), FLOOR_Y, 6 + 11 * (i / 4));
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
     * The hunter leaves a weaker adult of its own species alone, hungry and starving. A pig that
     * comes later is hunted, which proves that the hunter was ready to hunt.
     */
    public static void aHungryAdultVelociraptorDoesNotHuntAVelociraptorAlsoWhenItStarves(
            GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur hunter = loadHunter(helper, EntityInit.VELOCIRAPTOR.get(), HUNGRY);
        Dinosaur other = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS, 1);
        List<Dinosaur> raptors = List.of(hunter, other);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                GrowthGameTests.SETTLE_TICKS, () -> other.setHealth(WEAK_HEALTH))
                        .thenExecuteFor(WATCH_TICKS, () -> assertNoTargets(helper, raptors))
                        .thenExecute(() -> DinoNeedsUtils.setCurrentHunger(hunter, STARVING))
                        .thenExecuteFor(WATCH_TICKS, () -> assertNoTargets(helper, raptors));
        thenHuntsALatePig(helper, sequence, hunter).thenSucceed();
    }

    /**
     * The one of its family is the weaker one, so the hunter would pick it first. No genome of the
     * three names a species.
     */
    public static void aStarvingTyrannosaurusHuntsAnotherTyrannosaurusAndNotItsFamily(
            GameTestHelper helper) {
        prepareMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur hunter = loadHunter(helper, type, HUNGRY);
        // It joins no group. In one group with the stranger it would spare the stranger too.
        hunter.setAlone(true);
        Dinosaur sister = WalkScenes.summon(helper, type, HUNTER_POS.north(6));
        sister.setNoAi(true);
        Dinosaur stranger = WalkScenes.summon(helper, type, PREY_POS);
        stranger.setNoAi(true);
        UUID family = UUID.randomUUID();
        hunter.setDinoFamilyUuid(family);
        sister.setDinoFamilyUuid(family);
        stranger.setDinoFamilyUuid(UUID.randomUUID());
        helper.onEachTick(() ->
                helper.assertFalse(
                        BrainUtil.getTargetOfEntity(hunter) == sister, "it hunts its family"));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            sister.setHealth(WEAK_HEALTH);
                            DinoNeedsUtils.setCurrentHunger(hunter, STARVING);
                        })
                .thenWaitUntil(() -> assertTargets(helper, hunter, stranger))
                .thenSucceed();
    }

    /** Neither genome names a species, so the genomes cannot tell the two apart. */
    public static void aHungrySummonedTyrannosaurusHuntsASummonedTriceratops(
            GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur hunter = WalkScenes.summon(helper, EntityInit.TYRANNOSAURUS_REX.get(), HUNTER_POS);
        Dinosaur prey = WalkScenes.summon(helper, EntityInit.TRICERATOPS.get(), PREY_POS);
        prey.setNoAi(true);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            assertGenomeNamesASpecies(helper, hunter, false);
                            assertGenomeNamesASpecies(helper, prey, false);
                            makeHungry(hunter);
                        })
                .thenWaitUntil(() -> assertTargets(helper, hunter, prey))
                .thenSucceed();
    }

    /** Only the genome of the hunter names its species. The two are one species all the same. */
    public static void aHungryHatchedVelociraptorDoesNotHuntASummonedVelociraptor(
            GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur hunter = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        Dinosaur other = WalkScenes.summon(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                GrowthGameTests.SETTLE_TICKS,
                                () -> {
                                    assertGenomeNamesASpecies(helper, hunter, true);
                                    assertGenomeNamesASpecies(helper, other, false);
                                    makeHungry(hunter);
                                    other.setHealth(WEAK_HEALTH);
                                })
                        .thenExecuteFor(
                                WATCH_TICKS, () -> assertNoTargets(helper, List.of(hunter, other)));
        thenHuntsALatePig(helper, sequence, hunter).thenSucceed();
    }

    private static void assertGenomeNamesASpecies(
            GameTestHelper helper, Dinosaur animal, boolean expected) {
        helper.assertTrue(
                (animal.getDinoData().getBaseDino() != null) == expected,
                "the genome of "
                        + name(animal)
                        + " has the species "
                        + animal.getDinoData().getBaseDino());
    }

    // The bite on a runner.

    /**
     * A cow that flees along a flat lane 0.28 blocks per tick, as fast as a sprinting player, from
     * one block beyond the reach of the hunter. Each hunter is only a little faster, and it stops
     * for its bite. The Dilophosaurus has the least room, so it comes first.
     */
    public static void aBiteLandsOnATargetThatMovesAwayAtSprintSpeed(GameTestHelper helper) {
        prepareMorning(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.VELOCIRAPTOR.get())) {
            PathTurnGameTests.Chase chase =
                    new PathTurnGameTests.Chase(helper, type, LANE_START, 0, 1, RUN_TICKS);
            // The hunt starts in the same step: a hunter with no target would begin a stroll.
            sequence.thenExecute(chase::start)
                    .thenExecute(chase::hunt)
                    .thenIdle(LandPathGameTests.STAND_TICKS)
                    .thenWaitUntil(chase::assertBitten)
                    .thenExecute(chase::end);
        }
        sequence.thenSucceed();
    }

    /**
     * The same flight from 6 blocks beyond the bite. The hunter gets to the end of its path before
     * the prey is 2 blocks farther. It must plan the next path before that ({@code ChaseWalk}): a
     * hunter that stops there each time bites too late. The two other hunters are too little faster
     * than the prey to win 6 blocks in this time.
     */
    public static void aVelociraptorCatchesARunnerWithALeadOfSixBlocks(GameTestHelper helper) {
        prepareMorning(helper);
        PathTurnGameTests.Chase chase =
                new PathTurnGameTests.Chase(
                        helper, EntityInit.VELOCIRAPTOR.get(), LANE_START, 0, 6, RUN_TICKS);
        helper.startSequence()
                .thenExecute(chase::start)
                .thenExecute(chase::hunt)
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(chase::assertBitten)
                .thenExecute(chase::end)
                .thenSucceed();
    }

    public static void aStartedBiteLandsOnATargetHalfABlockBeyondItsReach(GameTestHelper helper) {
        prepareMorning(helper);
        Bite bite = new Bite(helper);
        bite.untilItsDamage(() -> bite.holdPreyBeyondTheReach(0.5))
                .thenExecute(bite::assertHurt)
                .thenSucceed();
    }

    public static void aStartedBiteMissesATargetTwoBlocksBeyondItsReach(GameTestHelper helper) {
        prepareMorning(helper);
        Bite bite = new Bite(helper);
        bite.untilItsDamage(() -> bite.holdPreyBeyondTheReach(2))
                .thenExecute(bite::assertUnhurt)
                .thenWaitUntil(() -> bite.assertCoolsDown(true))
                .thenExecuteFor(
                        BITE_COOLDOWN_TICKS,
                        () -> {
                            bite.assertCoolsDown(true);
                            bite.assertUnhurt();
                            bite.placePrey(STILL_BLOCKS);
                        })
                .thenExecute(() -> bite.assertCoolsDown(false))
                .thenSucceed();
    }

    /** The cow is as near as before, but behind the hunter, which turns to it too slowly. */
    public static void aBiteAtPreyThatSteppedBehindItMisses(GameTestHelper helper) {
        prepareMorning(helper);
        Bite bite = new Bite(helper);
        bite.untilItsDamage(bite::holdPreyBehind).thenExecute(bite::assertUnhurt).thenSucceed();
    }

    public static void aBiteStillTakesTwentyTicks(GameTestHelper helper) {
        prepareMorning(helper);
        Bite bite = new Bite(helper);
        bite.untilItsDamage(() -> {}).thenExecute(bite::assertHurt).thenSucceed();
    }

    /** One bite of an adult Velociraptor at a cow, which stands in its reach when it starts. */
    private static final class Bite {
        private final GameTestHelper helper;
        private final Dinosaur hunter;
        private final Mob prey;
        private int tick;

        Bite(GameTestHelper helper) {
            this.helper = helper;
            this.hunter = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
            WalkScenes.face(this.hunter, Direction.EAST.toYRot());
            this.prey = helper.spawnWithNoFreeWill(EntityTypes.COW, PREY_POS);
            this.prey.setNoAi(true);
            this.placePrey(STILL_BLOCKS);
        }

        /**
         * Starts the bite and goes on until the tick of its damage. The cow must be unhurt in each
         * tick before.
         *
         * @param secondHalf what happens to the cow from tick 10 of the bite on
         */
        GameTestSequence untilItsDamage(Runnable secondHalf) {
            return this.untilItsStart()
                    .thenExecuteFor(
                            BITE_TICKS,
                            () -> {
                                this.assertUnhurt();
                                if (this.tick >= BITE_TICKS / 2) {
                                    secondHalf.run();
                                }
                                this.tick++;
                            });
        }

        /** Starts the bite. */
        GameTestSequence untilItsStart() {
            return this.helper
                    .startSequence()
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> BrainUtil.setTargetOfEntity(this.hunter, this.prey))
                    .thenWaitUntil(
                            () -> this.helper.assertTrue(this.hunter.isAttacking(), "no bite yet"));
        }

        void placePrey(double distance) {
            this.prey.setPos(this.hunter.position().add(distance, 0, 0));
        }

        /** The hunter runs at the cow in its next tick, but it bites before it moves. */
        void holdPreyBeyondTheReach(double blocks) {
            double ownReach = 3 * this.hunter.bodyBox().width();
            this.placePrey(Math.sqrt(ownReach * ownReach + this.prey.getBbWidth()) + blocks);
        }

        /** In the reach of the bite, and away from the way that the body faces. */
        void holdPreyBehind() {
            Vec3 facing = Vec3.directionFromRotation(0, this.hunter.yBodyRot);
            this.prey.setPos(this.hunter.position().subtract(facing.scale(STILL_BLOCKS)));
            this.helper.assertTrue(
                    this.hunter.isWithinBiteReach(this.prey, 0), "the cow is out of reach");
        }

        void assertUnhurt() {
            this.helper.assertTrue(
                    this.prey.getHealth() == this.prey.getMaxHealth(),
                    "the cow is hurt after " + this.tick + " ticks of the bite");
        }

        void assertHurt() {
            this.helper.assertTrue(
                    this.prey.getHealth() < this.prey.getMaxHealth(), "the bite missed the cow");
        }

        void assertCoolsDown(boolean expected) {
            this.helper.assertTrue(
                    BrainUtil.hasMemory(this.hunter, MemoryModuleType.ATTACK_COOLING_DOWN)
                            == expected,
                    "the bite cools down: " + !expected);
        }
    }

    // Whose the walk, the look and the pose of a fight are.

    /** It roars in the middle of its bite, as no animal does by itself yet. */
    public static void theStopOfABiteLeavesARoarPoseThatAnotherBehaviourSet(GameTestHelper helper) {
        prepareMorning(helper);
        Bite bite = new Bite(helper);
        Dinosaur hunter = bite.hunter;
        helper.startSequence()
                // A roar needs a living body in sight.
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(
                                        hunter, MemoryModuleType.NEAREST_LIVING_ENTITIES),
                                "it sees nobody"))
                .thenExecute(() -> BrainUtil.setTargetOfEntity(hunter, bite.prey))
                .thenWaitUntil(() -> helper.assertTrue(hunter.isAttacking(), "no bite yet"))
                .thenExecute(() ->
                        BrainUtil.setMemory(hunter, MemoryModuleTypeInit.IS_ROARING.get(), true))
                .thenExecuteAfter(
                        2,
                        () ->
                                helper.assertTrue(
                                        hunter.isAttacking() && hunter.isRoaring(),
                                        "it does not roar in its bite"))
                .thenWaitUntil(() -> helper.assertFalse(hunter.isAttacking(), "the bite goes on"))
                .thenExecute(() ->
                        helper.assertTrue(hunter.isRoaring(), "the stop of the bite ends the roar"))
                .thenWaitUntil(() -> helper.assertFalse(hunter.isRoaring(), "the roar goes on"))
                .thenSucceed();
    }

    /**
     * A hunter runs at a cow: the walk and the look are those of its attack walk. Then the test
     * starts the attack walk of a second hunter, which has no AI.
     */
    public static void theAttackWalkOwnsWhatItWroteAndErasesNoWalkOfAnother(GameTestHelper helper) {
        prepareMorning(helper);
        Dinosaur runner = spawnAwake(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS.west(4), 1);
        Mob cow = spawnStillCow(helper, PREY_POS);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> BrainUtil.setTargetOfEntity(runner, cow))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                ChaseWalk.follows(runner, cow) && !runner.stoodInLastTick(),
                                "it does not run at the cow"))
                .thenExecute(() -> {
                    Owner walker = runner.ledger().ownerOf(Slot.WALK, walkOf(runner));
                    helper.assertTrue(
                            walker != null
                                    && walker.kind() == Kind.FIGHT
                                    && walker.home().equals(Activity.FIGHT),
                            "its walk is not that of a fight");
                    helper.assertTrue(
                            runner.ledger().ownerOf(Slot.LOOK, lookOf(runner)) == walker,
                            "its look is not that of the same walk");
                    runner.discard();
                    cow.discard();
                })
                .thenExecute(() -> assertEndsItsOwnWalkOnly(helper))
                .thenSucceed();
    }

    /** The prey stands 6 blocks before the hunter, and then in the reach of its bite. */
    private static void assertEndsItsOwnWalkOnly(GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        WalkScenes.face(hunter, Direction.EAST.toYRot());
        Mob prey = spawnStillCow(helper, PREY_POS);
        Owner owner = new Owner(Activity.FIGHT, Kind.FIGHT);
        OwnedAttackWalk act = new OwnedAttackWalk(owner);
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        WalkTarget other = new WalkTarget(helper.absolutePos(LATE_PREY_POS), 1, 1);
        BrainUtil.setMemory(hunter, MemoryModuleType.WALK_TARGET, other);

        helper.assertFalse(act.tryStart(level, hunter, now), "it starts with no target");
        helper.assertTrue(walkOf(hunter) == other, "with no target it takes a walk away");

        BrainUtil.setTargetOfEntity(hunter, prey);
        helper.assertTrue(act.tryStart(level, hunter, now), "it does not start");
        helper.assertTrue(ChaseWalk.follows(hunter, prey), "it does not walk to its prey");
        helper.assertTrue(
                hunter.ledger().owns(Slot.WALK, owner, walkOf(hunter))
                        && hunter.ledger().owns(Slot.LOOK, owner, lookOf(hunter)),
                "its walk or its look is not its own");

        prey.setPos(hunter.position().add(STILL_BLOCKS, 0, 0));
        helper.assertTrue(hunter.isWithinMeleeAttackRange(prey), "the prey is out of its reach");
        act.tryStart(level, hunter, now);
        helper.assertTrue(walkOf(hunter) == null, "beside its prey its own walk goes on");

        BrainUtil.setMemory(hunter, MemoryModuleType.WALK_TARGET, other);
        act.tryStart(level, hunter, now);
        helper.assertTrue(walkOf(hunter) == other, "beside its prey it takes a walk away");
        helper.assertTrue(
                hunter.ledger().ownerOf(Slot.WALK, other) == null, "it owns the walk of another");
    }

    /**
     * A hunter bites a cow that nothing hurts, and then again after the time of today. The test
     * runs the bite and the fence break of a second hunter, which has no AI.
     */
    public static void
            theBiteOwnsItsAttackPoseFromItsStartAndItsStopLeavesAPoseThatTheFenceBreakTook(
                    GameTestHelper helper) {
        prepareMorning(helper);
        Bite bite = new Bite(helper);
        bite.prey.addEffect(
                new MobEffectInstance(
                        MobEffects.RESISTANCE,
                        MobEffectInstance.INFINITE_DURATION,
                        PREY_RESISTANCE));
        long[] start = new long[1];
        bite.untilItsStart()
                .thenExecute(() -> {
                    start[0] = helper.getTick();
                    Owner biter = bite.hunter.ledger().ownerOf(Slot.ATTACKING, null);
                    helper.assertTrue(
                            biter != null && biter.kind() == Kind.FIGHT, "nobody owns the pose");
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(bite.hunter.isAttacking(), "the bite goes on"))
                .thenWaitUntil(
                        () -> helper.assertTrue(bite.hunter.isAttacking(), "no second bite yet"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            (int) (helper.getTick() - start[0]),
                            BITE_PERIOD_TICKS,
                            "the ticks from one bite to the next");
                    bite.hunter.discard();
                    bite.prey.discard();
                    assertLeavesThePoseOfTheFenceBreak(helper);
                })
                .thenSucceed();
    }

    /** The hunter stands at the wires, and its prey stands beside it, before its mouth. */
    private static void assertLeavesThePoseOfTheFenceBreak(GameTestHelper helper) {
        placeElectricFence(helper);
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        hunter.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(WIRE_POS)).add(-1.1, 0, 0));
        WalkScenes.face(hunter, Direction.WEST.toYRot());
        Mob cow = spawnStillCow(helper, HUNTER_POS);
        cow.setPos(hunter.position().add(-STILL_BLOCKS, 0, 0));
        Owner biter = new Owner(Activity.FIGHT, Kind.FIGHT);
        Owner breaker = new Owner(Activity.FIGHT, Kind.FIGHT);
        BiteAttack bite = new BiteAttack(BITE_TICKS, biter);
        BreakFenceBehaviour<Dinosaur> fenceBreak = new BreakFenceBehaviour<>(BITE_TICKS, breaker);
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();

        sendAtWire(helper, hunter, cow);
        helper.assertTrue(bite.tryStart(level, hunter, now), "the bite does not start");
        assertPoseOf(helper, hunter, biter);
        helper.assertTrue(fenceBreak.tryStart(level, hunter, now), "it breaks no fence");
        assertPoseOf(helper, hunter, breaker);
        bite.doStop(level, hunter, now);
        assertPoseOf(helper, hunter, breaker);
        fenceBreak.doStop(level, hunter, now);
        helper.assertFalse(hunter.isAttacking(), "the pose stays after the fence break");

        BrainUtil.clearMemory(hunter, MemoryModuleType.ATTACK_COOLING_DOWN);
        helper.assertTrue(bite.tryStart(level, hunter, now), "the second bite does not start");
        assertPoseOf(helper, hunter, biter);
        bite.doStop(level, hunter, now);
        helper.assertFalse(hunter.isAttacking(), "the pose stays after the bite");
    }

    private static void assertPoseOf(GameTestHelper helper, Dinosaur animal, Owner expected) {
        helper.assertTrue(animal.isAttacking(), "it has no attack pose");
        helper.assertTrue(
                animal.ledger().ownerOf(Slot.ATTACKING, null) == expected,
                "the attack pose is not that of the last one that took it");
    }

    private static @Nullable WalkTarget walkOf(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
    }

    private static @Nullable PositionTracker lookOf(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET);
    }

    // A fight that starts lets go of what the hunter did.

    /** The walker of its stroll stops in the tick in which the fight sets its walk. */
    public static void theChaseWalkThatStartsInTickNPlus1IsStillThereInNPlus2AndTheAnimalRunsOnIt(
            GameTestHelper helper) {
        strollsAndThenRunsAt(helper, FAR_GOAL, BESIDE_THE_LANE);
    }

    /** The cow stands on the block to which the hunter strolls. */
    public static void aNewWalkToTheSameBlockAsTheOldOneSurvivesToo(GameTestHelper helper) {
        strollsAndThenRunsAt(helper, FAR_GOAL, FAR_GOAL);
    }

    private static void strollsAndThenRunsAt(
            GameTestHelper helper, BlockPos goal, BlockPos preyPlace) {
        SteppedRaptor.prepare(helper);
        Stroller stroller = new Stroller(helper, STROLL_START, goal);
        Dinosaur hunter = stroller.animal;
        Mob cow = spawnStillCow(helper, preyPlace);
        Vec3[] start = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, stroller::strolls)
                .thenWaitUntil(stroller::assertStrolls)
                .thenExecute(() -> {
                    start[0] = hunter.position();
                    BrainUtil.setTargetOfEntity(hunter, cow);
                })
                // Tick N: its brain leaves the stroll.
                .thenExecuteAfter(
                        1, () -> helper.assertTrue(walkOf(hunter) == null, "its stroll goes on"))
                // N + 1: the fight sets its walk, and the walker of the stroll stops after that.
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertTrue(
                                        ChaseWalk.follows(hunter, cow),
                                        "the walk of the fight is gone: " + walkOf(hunter)))
                // N + 2: the walker begins that walk.
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertTrue(
                                        ChaseWalk.follows(hunter, cow)
                                                && hunter.getNavigation().isInProgress(),
                                        "it has no path to its prey"))
                .thenExecuteAfter(RUN_OFF_TICKS - 2, () -> assertRanOff(helper, hunter, start[0]))
                .thenSucceed();
    }

    private static void assertRanOff(GameTestHelper helper, Dinosaur hunter, Vec3 start) {
        double blocks = hunter.position().distanceTo(start);
        helper.assertTrue(blocks >= RUN_OFF_BLOCKS, "it ran only " + blocks + " blocks");
    }

    /**
     * Two hungry hunters eat from a stack of meat. One of them gets a prey after its first bite.
     * The other one goes on with its meal.
     */
    public static void aFightThatStartsInAMealLeavesNoEatingPoseAndGivesNoBiteAfterIt(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        MeatEater hunter = new MeatEater(helper, MEAT_LANE);
        MeatEater control = new MeatEater(helper, SECOND_MEAT_LANE);
        Vec3[] start = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(hunter::assertHasWalked)
                .thenWaitUntil(() -> {
                    hunter.assertHasBitten();
                    control.assertHasBitten();
                })
                .thenExecute(() -> {
                    Mob cow = spawnStillCow(helper, PREY_POS);
                    cow.addEffect(
                            new MobEffectInstance(
                                    MobEffects.RESISTANCE,
                                    MobEffectInstance.INFINITE_DURATION,
                                    PREY_RESISTANCE));
                    hunter.animal.inNextTick(
                            At.BRAIN, () -> BrainUtil.setTargetOfEntity(hunter.animal, cow));
                    hunter.animal.inNextTick(
                            At.MOVE,
                            () -> {
                                helper.assertTrue(
                                        hunter.animal.getBrain().isActive(Activity.FIGHT),
                                        "its brain is in no fight");
                                helper.assertTrue(
                                        walkOf(hunter.animal) == null,
                                        "its meal still holds its place");
                                hunter.notesItsMeal();
                                hunter.assertEatsNoMore();
                            });
                    control.notesItsMeal();
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.animal.assertSteps(helper);
                            start[0] = hunter.animal.position();
                        })
                .thenExecuteFor(TWO_BITES_TICKS, hunter::assertEatsNoMore)
                .thenExecute(() -> {
                    assertRanOff(helper, hunter.animal, start[0]);
                    helper.assertTrue(
                            control.pieces() < control.notedPieces,
                            "the meal of the control gave no bite");
                })
                .thenSucceed();
    }

    /**
     * A hungry Velociraptor that walks to a stack of meat 8 blocks before it, and eats. Chicken has
     * the fewest points of its foods: five bites fill the bar.
     */
    private static final class MeatEater {
        private final GameTestHelper helper;
        private final SteppedRaptor animal;
        private final ItemEntity meat;
        private int walkedTicks;
        private int notedPieces;
        private float notedHunger;

        MeatEater(GameTestHelper helper, BlockPos start) {
            this.helper = helper;
            CompoundTag needs = DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT);
            needs.putFloat(MealGameTests.HUNGER_BAR_KEY, HUNGRY);
            this.animal = SteppedRaptor.spawn(helper, needs, start);
            Vec3 place = Vec3.atBottomCenterOf(start.east(MEAT_BLOCKS));
            this.meat = helper.spawnItem(Items.CHICKEN, place);
            this.meat.setItem(new ItemStack(Items.CHICKEN, MEAT_PIECES));
            this.meat.setDeltaMovement(Vec3.ZERO);
            // Spares the wait for the sensor, in which a hungry hunter looks for prey.
            BrainUtil.setMemory(
                    this.animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, this.meat);
            helper.onEachTick(this::watch);
        }

        /** One tick, after the tick of the animal. */
        private void watch() {
            WalkTarget walk = walkOf(this.animal);
            boolean walksToMeat =
                    walk != null
                            && walk.getTarget()
                                    .currentBlockPosition()
                                    .equals(this.meat.blockPosition())
                            && this.animal.getNavigation().isInProgress()
                            && this.animal.ownMoveControl().isWalking();
            this.walkedTicks += walksToMeat ? 1 : 0;
        }

        private int pieces() {
            return this.meat.getItem().getCount();
        }

        private void notesItsMeal() {
            this.notedPieces = this.pieces();
            this.notedHunger = DinoNeedsUtils.getCurrentHunger(this.animal);
        }

        void assertHasWalked() {
            this.helper.assertTrue(
                    this.walkedTicks >= DrinkGameTests.WALKED_TICKS,
                    "it walked only " + this.walkedTicks + " ticks to its food");
        }

        void assertHasBitten() {
            this.helper.assertTrue(
                    this.animal.isEating() && this.pieces() < MEAT_PIECES, "it has not bitten yet");
        }

        /** No pose, no meal in its brain, and no bite since {@link #notesItsMeal}. */
        void assertEatsNoMore() {
            this.helper.assertFalse(this.animal.isEating(), "it still has its eating pose");
            this.helper.assertFalse(
                    BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_EATING.get()),
                    "its brain still eats");
            this.helper.assertValueEqual(
                    this.pieces(), this.notedPieces, "the pieces of its meat that are left");
            this.helper.assertTrue(
                    DinoNeedsUtils.getCurrentHunger(this.animal) <= this.notedHunger,
                    "its hunger bar rose after its meal");
        }
    }

    // The fence and the scan.

    /**
     * Only the walk along the line to the target asks for the place of the target, so the count of
     * these calls is the count of the walks. The hunter does not tick between the calls.
     */
    public static void aHunterAsksForTheFenceLast(GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        CountingRaptor raptor = new CountingRaptor(helper.getLevel());
        CountingPig pig = new CountingPig(helper.getLevel());
        Vec3 place = helper.absoluteVec(Vec3.atBottomCenterOf(PREY_POS));
        raptor.setPos(place);
        pig.setPos(place);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            makeHungry(hunter);
                            int before = raptor.placeCalls;
                            helper.assertFalse(
                                    hunter.canTarget(raptor), "it may hunt its own species");
                            helper.assertValueEqual(
                                    raptor.placeCalls - before, 0, "walks to its own species");

                            pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TOUGH_HEALTH);
                            pig.setHealth(TOUGH_HEALTH);
                            assertWalks(helper, hunter, pig, false, 0);
                            pig.setHealth(WEAK_HEALTH);
                            assertWalks(helper, hunter, pig, true, 1);
                            DinoNeedsUtils.setCurrentHunger(hunter, STARVING);
                            assertWalks(helper, hunter, pig, true, 1);
                        })
                .thenSucceed();
    }

    private static void assertWalks(
            GameTestHelper helper, Dinosaur hunter, CountingPig pig, boolean isPrey, int walks) {
        int before = pig.placeCalls;
        helper.assertValueEqual(hunter.canTarget(pig), isPrey, "canTarget of a pig");
        helper.assertValueEqual(
                pig.placeCalls - before, walks, "walks to a pig of health " + pig.getHealth());
    }

    /**
     * The entity sensor makes a new list every 20 ticks, and the hunter judges the pig behind the
     * post once for each list. The pig is a target soon after the post is gone.
     */
    public static void aHunterJudgesEachScanOnce(GameTestHelper helper) {
        prepareMorning(helper);
        CountingRaptor hunter = new CountingRaptor(helper.getLevel());
        GrowthGameTests.place(
                helper, hunter, HUNTER_POS, DefaultBase.cleanGenome(hunter.getType()), 1);
        hunter.setNoAi(false);
        Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, HUNTER_POS.east(8));
        pig.setNoAi(true);
        BlockPos post = HUNTER_POS.east(4);
        helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        int[] before = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                            makeHungry(hunter);
                            before[0] = hunter.targetCalls;
                        })
                .thenExecuteFor(100, () -> assertNoTargets(helper, List.of(hunter)))
                .thenExecute(() -> {
                    int calls = hunter.targetCalls - before[0];
                    helper.assertTrue(calls >= 4 && calls <= 6, calls + " calls in 100 ticks");
                    helper.setBlock(post, Blocks.AIR);
                })
                .thenExecuteAfter(21, () -> assertTargets(helper, hunter, pig))
                .thenSucceed();
    }

    /**
     * The prey is 5.9 and 6.6 blocks away, to the east, to the west and at a slant. Steps on that
     * line, as many as it has whole blocks, would go over the block of the post.
     */
    public static void aPostBetweenHunterAndPreyIsSeenAtEachDistance(GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        Mob cow = spawnStillCow(helper, PREY_POS);
        checkPost(helper, hunter, cow, new Vec3(5.9, 0, 0), HUNTER_POS.east(3));
        checkPost(helper, hunter, cow, new Vec3(-5.9, 0, 0), HUNTER_POS.west(3));
        checkPost(helper, hunter, cow, new Vec3(6, 0, 2.8), HUNTER_POS.offset(3, 0, 2));
        hunter.discard();
        cow.discard();
        helper.succeed();
    }

    /** The prey is outside only while the post stands. */
    private static void checkPost(
            GameTestHelper helper, Dinosaur hunter, Mob prey, Vec3 way, BlockPos post) {
        prey.setPos(hunter.position().add(way));
        assertInside(helper, hunter, prey, true);
        helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        assertInside(helper, hunter, prey, false);
        helper.setBlock(post, Blocks.AIR);
        assertInside(helper, hunter, prey, true);
    }

    private static void assertInside(
            GameTestHelper helper, Dinosaur hunter, Mob prey, boolean expected) {
        helper.assertValueEqual(
                DinoNeedsUtils.isTargetInsideEnclosure(prey, hunter),
                expected,
                "no fence on the way of " + prey.position().subtract(hunter.position()));
    }

    /**
     * One pig is not in the world: its place is over the nearest land that is not loaded. What
     * stands on the way to it is not known, so it counts as behind a fence. The cow stands on
     * loaded land with no fence on the way.
     */
    public static void anEnclosureLineIntoLandThatIsNotLoadedLoadsNoChunk(GameTestHelper helper) {
        Dinosaur hunter =
                GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), HUNTER_POS, 1);
        Mob cow = spawnStillCow(helper, PREY_POS);
        Pig pig = new Pig(EntityTypes.PIG, helper.getLevel());
        pig.setPos(LeafGameTests.placeOverUnloadedLand(helper, hunter.position()));
        ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertInside(helper, hunter, cow, true);
                            assertInside(helper, hunter, pig, false);
                            watch.assertNoLoads();
                        })
                .thenSucceed();
    }

    /**
     * The hunter stands at the wires, with a cow behind them. Nothing in the game gives an animal
     * the wish to break a fence, so the test gives it. The cow goes away in the middle of the
     * attack on the fence: the attack pose ends with it, and the fence stays whole.
     */
    public static void aHunterThatLosesItsPreyAtAFenceEndsItsAttackPose(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeElectricFence(helper);
        Mob cow = spawnStillCow(helper, WIRE_POS.east(5));
        Dinosaur[] hunter = new Dinosaur[1];
        CompoundTag[] whole = new CompoundTag[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertDayGoesOn(helper))
                .thenExecute(() -> {
                    hunter[0] = loadStarvingToday(helper, HUNTER_POS);
                    Vec3 wire = helper.absoluteVec(Vec3.atBottomCenterOf(WIRE_POS));
                    hunter[0].setPos(wire.add(-1.1, 0, 0));
                })
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> stopWalking(hunter[0]))
                .thenWaitUntil(() -> {
                    if (!hunter[0].isAttacking()) {
                        sendAtWire(helper, hunter[0], cow);
                        helper.fail("it does not attack the fence");
                    }
                })
                .thenExecuteAfter(
                        5,
                        () -> {
                            whole[0] = saveWire(helper);
                            cow.discard();
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertNoTargets(helper, List.of(hunter[0]));
                            helper.assertFalse(hunter[0].isAttacking(), "it keeps its attack pose");
                        })
                .thenExecuteAfter(
                        25,
                        () ->
                                helper.assertTrue(
                                        saveWire(helper).equals(whole[0]), "the fence is broken"))
                .thenSucceed();
    }

    /** Gives the hunter its prey, the wish to break a fence and the place of one wire. */
    private static void sendAtWire(GameTestHelper helper, Dinosaur hunter, Mob prey) {
        BrainUtil.setTargetOfEntity(hunter, prey);
        BrainUtil.setMemory(hunter, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get(), true);
        BrainUtil.setMemory(
                hunter,
                SBLMemoryTypes.NEARBY_BLOCKS.get(),
                List.of(new BlockInWorld(helper.getLevel(), helper.absolutePos(WIRE_POS), true)));
    }

    /**
     * Meat falls after the last look of the sensors, so the hunter picks its prey and then sees the
     * meat: no hunt starts. With the meat gone the hunt starts. Neither gives a hunter that starves
     * beside a fence the wish to break it.
     */
    public static void aHuntThatDoesNotStartLeavesNoWishToBreakAFence(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeElectricFence(helper);
        Mob cow = spawnStillCow(helper, HUNTER_POS.east(3));
        Dinosaur[] hunter = new Dinosaur[1];
        ItemEntity[] beef = new ItemEntity[1];
        NearestVisibleLivingEntities[] lastSeen = new NearestVisibleLivingEntities[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertDayGoesOn(helper))
                .thenExecute(() -> {
                    hunter[0] = loadStarvingToday(helper, HUNTER_POS);
                    // Holds the hunt back until the meat lies there.
                    BrainUtil.setMemory(hunter[0], MemoryModuleType.NEAREST_ATTACKABLE, cow);
                })
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> stopWalking(hunter[0]))
                .thenWaitUntil(() -> assertSeesAnew(helper, hunter[0], cow, lastSeen))
                .thenExecute(() -> {
                    Vec3 place = Vec3.atBottomCenterOf(HUNTER_POS.south(4));
                    beef[0] = helper.spawnItem(Items.BEEF, place);
                    BrainUtil.clearMemory(hunter[0], MemoryModuleType.NEAREST_ATTACKABLE);
                })
                .thenExecuteFor(
                        SCAN_TICKS / 2,
                        () -> {
                            assertNoTargets(helper, List.of(hunter[0]));
                            assertNoWishToBreakAFence(helper, hunter[0]);
                        })
                .thenExecute(() -> beef[0].discard())
                .thenWaitUntil(() -> assertTargets(helper, hunter[0], cow))
                .thenExecute(() -> assertNoWishToBreakAFence(helper, hunter[0]))
                .thenSucceed();
    }

    /** Whether the entity sensor made a new list since the last call, with the prey in it. */
    private static void assertSeesAnew(
            GameTestHelper helper,
            Dinosaur hunter,
            Mob prey,
            NearestVisibleLivingEntities[] lastSeen) {
        NearestVisibleLivingEntities seen =
                BrainUtil.getMemory(hunter, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
        boolean isNew = lastSeen[0] != null && seen != lastSeen[0];
        lastSeen[0] = seen;
        helper.assertTrue(isNew && seen != null && seen.contains(prey), "no new list with " + prey);
    }

    static void assertNoWishToBreakAFence(GameTestHelper helper, Dinosaur hunter) {
        helper.assertFalse(
                BrainUtil.hasMemory(hunter, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get()),
                "it wants to break a fence");
    }

    /** Two posts and the wires between them, as a player makes them. */
    static void placeElectricFence(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        List<BlockPos> posts = List.of(WIRE_POS.north(3), WIRE_POS.south(3));
        for (BlockPos post : posts) {
            helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        }
        for (BlockPos post : posts) {
            BlockPos place = helper.absolutePos(post);
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
        helper.assertBlockPresent(BlockInit.ELECTRIC_FENCE.get(), WIRE_POS);
    }

    /** The save of the wires in one block, which says of each whether it is broken. */
    static CompoundTag saveWire(GameTestHelper helper) {
        return helper.getBlockEntity(WIRE_POS, BlockEntityElectricFence.class)
                .saveCustomOnly(helper.getLevel().registryAccess());
    }

    static void stopWalking(Dinosaur animal) {
        animal.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
    }

    /** A cow with no AI, so it stays in its place. */
    private static Mob spawnStillCow(GameTestHelper helper, BlockPos pos) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, pos);
        cow.setNoAi(true);
        return cow;
    }

    /** Counts how often it judges a target, and how often its place is asked for. */
    private static final class CountingRaptor extends CarnivoreDinosaur {
        private int targetCalls;
        private int placeCalls;

        CountingRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 0);
        }

        @Override
        public boolean canTarget(LivingEntity target) {
            this.targetCalls++;
            return super.canTarget(target);
        }

        @Override
        public Vec3 position() {
            this.placeCalls++;
            return super.position();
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

    /** Counts how often its place is asked for. */
    private static final class CountingPig extends Pig {
        private int placeCalls;

        CountingPig(Level level) {
            super(EntityTypes.PIG, level);
        }

        @Override
        public Vec3 position() {
            this.placeCalls++;
            return super.position();
        }
    }

    // Set-up and checks.

    /**
     * Removes the dinosaurs that earlier tests left near the arena, then sets the clock to the
     * morning. In its sleep window an animal lies down and does not hunt. A Velociraptor sleeps
     * from 6,000 to 8,500, and the clock of the test world goes on from test to test.
     */
    private static void prepareMorning(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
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

    /**
     * An adult with its AI and this hunger in percent, loaded from save data with no hunger tick
     * left on its day. Its genome names no species.
     */
    private static Dinosaur loadHunter(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, float hunger) {
        return load(helper, type, hunger, 0, HUNTER_POS);
    }

    /**
     * An adult Velociraptor with its AI and an empty hunger bar, loaded with no hunger tick left on
     * the day that the world has. The test needs no change of the clock: an animal that starves
     * does not sleep. Wait for {@link #assertDayGoesOn} first.
     */
    static Dinosaur loadStarvingToday(GameTestHelper helper, BlockPos pos) {
        int today = (int) (helper.getLevel().getOverworldClockTime() / DAY_TICKS);
        return load(helper, EntityInit.VELOCIRAPTOR.get(), STARVING, today, pos);
    }

    /**
     * Fails near the end of a day, so that no new day changes the needs in a hunt. A test waits
     * with it, so its time limit has room for {@link #LONGEST_HUNT_TICKS} more.
     */
    static void assertDayGoesOn(GameTestHelper helper) {
        long left = DAY_TICKS - helper.getLevel().getOverworldClockTime() % DAY_TICKS;
        helper.assertTrue(left > LONGEST_HUNT_TICKS, "the day ends in " + left + " ticks");
    }

    private static Dinosaur load(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            float hunger,
            int day,
            BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("hunger_bar", hunger);
        tag.putInt("day_count", day);
        DinosaurSaveGameTests.putTimes(tag, "hunger_times", List.of());
        DinosaurSaveGameTests.putTimes(tag, "thirst_times", List.of());
        return WalkScenes.loadDinosaur(helper, type, tag, pos);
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
