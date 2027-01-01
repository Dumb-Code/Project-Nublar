package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.RiskBehaviour;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.NeedState;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.BiteAttack;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.BreakFenceBehaviour;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ThreatDisplay;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.gametest.GrowthGameTests.RecordChange;
import net.dumbcode.projectnublar.gametest.RecordingRaptor.SoundPlayed;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.tslat.smartbrainlib.registry.SBLMemoryTypes;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the rules that every dinosaur body has (F2.1): its turn rate, berry bushes, its
 * sounds, its need values, the two status bytes and its death. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>A test with a hunt, a roar or a rest runs the real AI. So it has an environment of its own,
 * and it sets the clock to the morning, when no species sleeps: the clock of the test world goes on
 * from test to test. The other animals have no AI, or are not in the world at all: the test moves
 * such an animal itself.
 */
public final class BodyRuleGameTests {
    /** First walkable layer of the arena and of the track. */
    private static final int FLOOR_Y = 1;

    private static final BlockPos MIDDLE = GrowthGameTests.MIDDLE;
    private static final BlockPos PREY_POS = new BlockPos(6, FLOOR_Y, 12);
    private static final BlockPos LATE_PREY_POS = new BlockPos(12, FLOOR_Y, 18);

    /** The ages of the walk through the bushes. */
    private static final double[] WALK_FRACTIONS = {0, 0.25, 0.5, 0.75, 1};

    private static final int WALK_TICKS = 100;

    /** The lane of the track: the walk starts near its west end and goes east. */
    private static final BlockPos LANE_START = new BlockPos(6, FLOOR_Y, 12);

    private static final int LANE_LENGTH = 52;
    private static final float EAST_YAW = -90F;

    /** The part of the walk on open ground by which the walk through the bushes may differ. */
    private static final double WALK_TOLERANCE = 0.05;

    /** The part by which a sound may differ from its middle value. */
    private static final double SOUND_TOLERANCE = 0.05;

    /** Room for the rounding of a float in a compare at the exact limit. */
    private static final double FLOAT_ROUNDING = 1.0E-5;

    /** The sounds that a sound test plays, so that a wrong random part shows. */
    private static final int SOUND_SAMPLES = 100;

    private static final double AGILITY_EDIT = 30;

    /** More damage than any animal has health. */
    private static final float DEADLY_DAMAGE = 10_000F;

    private static final float SMALL_DAMAGE = 4F;

    /** The health of the prey in the tests of a bite: it lives through the first bites. */
    private static final double TOUGH_PREY_HEALTH = 30;

    /** The bite lands 20 ticks after its start; the hunter dies 5 ticks before. */
    private static final int TICKS_BEFORE_THE_DEATH = 15;

    private static final int TICKS_AFTER_THE_DEATH = 40;

    private static final int WATCH_TICKS = 200;

    /** The part of the maximum: hungry (below 75 %), and far from starving. */
    private static final float HUNGRY_SHARE = 0.5F;

    // The walk to and fro: 7 blocks north and south of the start, a new goal every 30 ticks.
    private static final int TO_AND_FRO_BLOCKS = 7;

    private static final int TO_AND_FRO_TICKS = 30;

    /** The length of the chase: a hunter at its top speed does not reach the end of it. */
    private static final int CHASE_BLOCKS = 30;

    /** The ticks in which a hunter gets to its run speed. */
    private static final int SPEED_UP_TICKS = 20;

    private static final int RUN_TICKS = 40;

    /** The part by which a ground speed may differ. */
    private static final double SPEED_TOLERANCE = 0.05;

    /** The start and the walk of the prey that goes away from its hunter. */
    private static final int WALKING_PREY_LEAD_BLOCKS = 8;

    private static final double WALKING_PREY_STEP = 0.14;

    private static final int HIT_TICKS = 300;

    /** A wounded hunter gives its prey up within this time. */
    private static final int GIVE_UP_TICKS = 5;

    /** Three scans of the sensor for living entities. */
    private static final int NO_NEW_HUNT_TICKS = 60;

    /** The place of a feeder, 8 blocks from the hunter in the middle. */
    private static final BlockPos FEEDER_POS = new BlockPos(20, FLOOR_Y, 12);

    // The strolls that are interrupted: two lanes 12 blocks apart, and the cow between them.
    private static final BlockPos HUNTER_LANE = new BlockPos(4, FLOOR_Y, 6);

    private static final BlockPos CONTROL_LANE = new BlockPos(4, FLOOR_Y, 18);
    private static final BlockPos STROLL_COW = new BlockPos(20, FLOOR_Y, 12);
    private static final int STROLL_BLOCKS = 16;

    /** How far a walk leads that takes the place of a stroll. */
    private static final int WALK_ON_BLOCKS = 10;

    /** Two steps at one speed differ by no more. A tick of the brake takes 0.039 blocks away. */
    private static final double SAME_STEP_BLOCKS = 0.005;

    private static final List<Need> NEEDS =
            List.of(
                    new Need("hunger_bar", NeedState::getHunger, NeedState::setHunger),
                    new Need("thirst_bar", NeedState::getThirst, NeedState::setThirst),
                    new Need("stamina_bar", NeedState::getStamina, NeedState::setStamina),
                    new Need("social_bar", NeedState::getSocial, NeedState::setSocial),
                    new Need(
                            "trust_threshold",
                            NeedState::getTamingScore,
                            NeedState::setTamingScore),
                    new Need("dino_vision", NeedState::getVision, NeedState::setVision),
                    new Need("dino_aggression", NeedState::getAggression, NeedState::setAggression),
                    new Need("dino_fertility", NeedState::getFertility, NeedState::setFertility),
                    new Need(
                            "dino_domesticity",
                            NeedState::getDomesticity,
                            NeedState::setDomesticity),
                    new Need("dino_size", NeedState::getSize, NeedState::setSize),
                    new Need(
                            "dino_intelligence",
                            NeedState::getIntelligence,
                            NeedState::setIntelligence),
                    new Need("dino_immunity", NeedState::getImmunity, NeedState::setImmunity));

    private BodyRuleGameTests() {
        throw new AssertionError("No BodyRuleGameTests instances");
    }

    // The turn rate.

    /** The three values follow the growth; the agility gene is at 0. */
    public static void aVelociraptorHatchlingTurnsAt20AndAnAdultAt10(GameTestHelper helper) {
        checkTopTurn(helper, 0, 20);
        checkTopTurn(helper, 0.5, 15);
        checkTopTurn(helper, 1, 10);
        helper.succeed();
    }

    private static void checkTopTurn(GameTestHelper helper, double fraction, double expected) {
        Dinosaur raptor = raptor(helper, fraction);
        GrowthGameTests.assertNear(
                helper,
                raptor.maxTurnDegrees(),
                expected,
                GrowthGameTests.TOLERANCE,
                "the top turn of a Velociraptor grown to " + fraction);
    }

    /**
     * Two calls per tick, as for an animal on a lead: vanilla turns it once for the lead and once
     * in the move control. The two do not add up.
     */
    public static void aCalmHalfTurnTakesAHatchling14TicksAndAnAdult28(GameTestHelper helper) {
        Dinosaur hatchling = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 0);
        Dinosaur adult = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS, 1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    ticksToTurn(hatchling, 180), 14, "a hatchling's half turn");
                            helper.assertValueEqual(
                                    ticksToTurn(adult, 180), 28, "an adult's half turn");
                        })
                .thenSucceed();
    }

    public static void
            aVelociraptorWithAgilityPlus30FinishesA120DegreeTurnInFewerTicksThanOneWithMinus30(
                    GameTestHelper helper) {
        Dinosaur agile = spawnWithAgility(helper, MIDDLE, AGILITY_EDIT);
        Dinosaur clumsy = spawnWithAgility(helper, PREY_POS, -AGILITY_EDIT);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            int agileTicks = ticksToTurn(agile, 120);
                            int clumsyTicks = ticksToTurn(clumsy, 120);
                            helper.assertTrue(
                                    agileTicks < clumsyTicks,
                                    "a turn of 120 degrees takes "
                                            + agileTicks
                                            + " ticks with +30 % and "
                                            + clumsyTicks
                                            + " with -30 %");
                        })
                .thenSucceed();
    }

    private static Dinosaur spawnWithAgility(GameTestHelper helper, BlockPos pos, double percent) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        DinoData genome = DefaultBase.cleanGenome(type);
        genome.setGeneValue(GeneInit.AGILITY.get(), percent);
        return GrowthGameTests.place(helper, GrowthGameTests.create(helper, type), pos, genome, 1);
    }

    /**
     * The hatch gave one Velociraptor the highest agility and one the lowest, 8 % each way. Both
     * turn 10 degrees in a tick, as their species does. One with an edit turns faster.
     */
    public static void twoUneditedAnimalsWithOppositeDrawsTurnAtTheSameRate(GameTestHelper helper) {
        for (double draw : new double[] {1.08, 0.92}) {
            Dinosaur raptor = adultRaptor(helper, 0, draw);
            double factor = raptor.geneFactors().factor(GeneInit.AGILITY.get());
            assertNear(helper, factor, draw, "the agility factor of the draw");
            assertNear(helper, raptor.maxTurnDegrees(), 10, "the top turn with the draw " + draw);
        }
        double edited = adultRaptor(helper, AGILITY_EDIT, 1).maxTurnDegrees();
        assertNear(helper, edited, 10.9, "the top turn with the edit");
        helper.succeed();
    }

    /** A +30 % agility edit under a spread of 0.3, then 0.6, and 0.3 again. */
    public static void theTurnRateFollowsAChangedSpreadInTheSameTick(GameTestHelper helper) {
        Dinosaur raptor = adultRaptor(helper, AGILITY_EDIT, 1);
        assertNear(helper, raptor.maxTurnDegrees(), 10.9, "the top turn");
        ModConfigSpec.DoubleValue spread =
                NublarConfig.SERVER_SPEC.getValues().get("genes.agility.turn_rate_spread");
        double before = spread.getAsDouble();
        GeneFactors oldFactors = raptor.geneFactors();
        spread.set(0.6);
        RuleReloads.changed();
        try {
            assertNear(helper, raptor.maxTurnDegrees(), 11.8, "the top turn after the change");
            helper.assertTrue(
                    raptor.geneFactors() != oldFactors, "the read did not rebuild the genes");
        } finally {
            spread.set(before);
            RuleReloads.changed();
        }
        assertNear(helper, raptor.maxTurnDegrees(), 10.9, "the top turn at the old spread");
        helper.succeed();
    }

    /** An adult Velociraptor that is not in the world, with an agility edit and an agility draw. */
    private static Dinosaur adultRaptor(GameTestHelper helper, double percent, double draw) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        CloneVariation variation =
                new CloneVariation(
                        Map.of(GeneInit.AGILITY.get(), draw),
                        1,
                        Optional.empty(),
                        RiskBehaviour.NONE,
                        Map.of(),
                        Map.of());
        DinoData genome = DefaultBase.cleanGenome(type).withVariation(variation);
        genome.setGeneValue(GeneInit.AGILITY.get(), percent);
        Dinosaur raptor = GrowthGameTests.create(helper, type);
        raptor.prepareSpawn(genome, 1);
        return raptor;
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        GrowthGameTests.assertNear(helper, actual, expected, GrowthGameTests.TOLERANCE, what);
    }

    /**
     * Returns the ticks of a calm turn at its full bend, on a circle on which the animal is not too
     * slow for it.
     */
    private static int ticksToTurn(Dinosaur animal, float degrees) {
        double rate = Math.toDegrees(animal.ownMoveControl().limits().calmRate());
        return Mth.ceil(degrees / rate - GrowthGameTests.TOLERANCE);
    }

    /**
     * Two animals with no behaviours walk to and fro. The test reads the yaw, and not the drawn
     * body, which may turn faster to catch up. The largest step shows that the animals did turn.
     */
    public static void aWalkingAnimalNeverTurnsFasterThanItsTopTurn(GameTestHelper helper) {
        TurnWatch adult = new TurnWatch(helper, new BlockPos(7, FLOOR_Y, 12), 1);
        TurnWatch hatchling = new TurnWatch(helper, new BlockPos(17, FLOOR_Y, 12), 0);
        helper.onEachTick(() -> {
            adult.check();
            hatchling.check();
        });
        GameTestSequence sequence = helper.startSequence().thenIdle(LandPathGameTests.STAND_TICKS);
        for (int blocksSouth :
                new int[] {-TO_AND_FRO_BLOCKS, TO_AND_FRO_BLOCKS, -TO_AND_FRO_BLOCKS}) {
            sequence.thenExecute(
                            () -> {
                                adult.walkTo(blocksSouth);
                                hatchling.walkTo(blocksSouth);
                            })
                    .thenIdle(TO_AND_FRO_TICKS);
        }
        sequence.thenExecute(
                        () -> {
                            adult.assertTurned(3);
                            hatchling.assertTurned(6);
                        })
                .thenSucceed();
    }

    /** A Velociraptor that goes only where the test sends it, and its yaw of the tick before. */
    private static final class TurnWatch {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final Vec3 start;
        private float lastYaw;
        private double largestStep;

        TurnWatch(GameTestHelper helper, BlockPos pos, double fraction) {
            this.helper = helper;
            this.animal =
                    LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), pos, fraction);
            this.start = this.animal.position();
            this.lastYaw = this.animal.getYRot();
        }

        void walkTo(int blocksSouth) {
            this.animal.getNavigation().stop();
            this.helper.assertTrue(
                    this.animal
                            .getNavigation()
                            .moveTo(this.start.x, this.start.y, this.start.z + blocksSouth, 1),
                    "no path to the goal");
        }

        void check() {
            float yaw = this.animal.getYRot();
            double step = Math.abs(Mth.wrapDegrees(yaw - this.lastYaw));
            this.lastYaw = yaw;
            this.largestStep = Math.max(this.largestStep, step);
            this.helper.assertTrue(
                    step <= this.animal.maxTurnDegrees() + GrowthGameTests.TOLERANCE,
                    "a turn of " + step + " degrees in one tick, " + this.who());
        }

        void assertTurned(double degrees) {
            this.helper.assertTrue(
                    this.largestStep >= degrees,
                    "the largest turn in one tick is " + this.largestStep + ", " + this.who());
        }

        private String who() {
            return "for a Velociraptor grown to " + this.animal.getGrowthFraction();
        }
    }

    // The berry bush and other blocks that hurt.

    /** Each animal walks the lane twice, on open ground first. The animals are not in the world. */
    public static void eachSpeciesAtFiveAgesWalksThroughBerryBushesUnhurtAndAtItsOpenGroundSpeed(
            GameTestHelper helper) {
        List<Dinosaur> animals = new ArrayList<>();
        List<Double> openWalks = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : allSpecies()) {
            for (double fraction : WALK_FRACTIONS) {
                Dinosaur animal = outsideTheWorld(helper, type, fraction);
                animals.add(animal);
                openWalks.add(walk(helper, animal));
            }
        }
        plantLane(helper);
        for (int i = 0; i < animals.size(); i++) {
            Dinosaur animal = animals.get(i);
            float health = animal.getHealth();
            double open = openWalks.get(i);
            double throughBushes = walk(helper, animal);
            String who = name(animal) + " grown to " + animal.getGrowthFraction();
            helper.assertTrue(open > 0.5, who + " walked only " + open + " blocks on open ground");
            GrowthGameTests.assertNear(
                    helper,
                    throughBushes,
                    open,
                    open * WALK_TOLERANCE,
                    "the walk through the bushes of " + who);
            helper.assertValueEqual(animal.getHealth(), health, "the health of " + who);
        }
        helper.succeed();
    }

    /** The bushes of the test above do hurt and slow an animal of vanilla. */
    public static void aPigOnTheSamePathIsHurtAndSlower(GameTestHelper helper) {
        Pig pig = EntityTypes.PIG.create(helper.getLevel(), EntitySpawnReason.EVENT);
        helper.assertTrue(pig != null, "no pig");
        double open = walk(helper, pig);
        helper.assertValueEqual(pig.getHealth(), pig.getMaxHealth(), "the health on open ground");
        plantLane(helper);
        double throughBushes = walk(helper, pig);
        helper.assertTrue(
                throughBushes < open * (1 - WALK_TOLERANCE),
                "the pig walked " + throughBushes + " blocks in the bushes and " + open + " open");
        helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the bushes did not hurt the pig");
        helper.succeed();
    }

    /** Walks east from the start of the lane, by vanilla's own steps of one tick, with no AI. */
    private static double walk(GameTestHelper helper, LivingEntity animal) {
        Vec3 start = helper.absoluteVec(Vec3.atBottomCenterOf(LANE_START));
        animal.snapTo(start.x, start.y, start.z, EAST_YAW, 0F);
        animal.setDeltaMovement(Vec3.ZERO);
        if (animal instanceof Dinosaur dinosaur) {
            // Its second walk begins from rest too.
            dinosaur.ownMoveControl().halt();
            dinosaur.getMoveControl().tick();
        }
        float speed = (float) animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int tick = 0; tick < WALK_TICKS; tick++) {
            animal.setOldPosAndRot();
            Vec3 from = animal.position();
            if (animal instanceof Dinosaur dinosaur) {
                // The order of a server tick: the way, the control, the move.
                dinosaur.getMoveControl()
                        .setWantedPosition(animal.getX() + 8, animal.getY(), animal.getZ(), 1);
                dinosaur.getNavigation().tick();
                dinosaur.getMoveControl().tick();
                animal.travel(Vec3.ZERO);
            } else {
                animal.setSpeed(speed);
                // The move control of a walking mob sets the same forward input.
                animal.travel(new Vec3(0, 0, speed));
            }
            animal.applyEffectsFromBlocks(from, animal.position());
        }
        return animal.getX() - start.x;
    }

    private static void plantLane(GameTestHelper helper) {
        for (int x = 0; x < LANE_LENGTH; x++) {
            helper.setBlock(LANE_START.offset(x - 2, 0, 0), ripeBush());
        }
    }

    private static BlockState ripeBush() {
        return Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3);
    }

    public static void cactusFireAndLavaStillHurtEachSpecies(GameTestHelper helper) {
        var sources = helper.getLevel().damageSources();
        for (EntityType<? extends Dinosaur> type : allSpecies()) {
            for (DamageSource source :
                    List.of(sources.cactus(), sources.inFire(), sources.lava())) {
                Dinosaur animal = outsideTheWorld(helper, type, 1);
                float health = animal.getHealth();
                animal.hurtServer(helper.getLevel(), source, SMALL_DAMAGE);
                helper.assertTrue(
                        animal.getHealth() < health,
                        source.getMsgId() + " does not hurt " + name(animal));
            }
        }
        helper.succeed();
    }

    /** The animal falls into the bush, and lands in it in the next tick. */
    public static void aFallIntoABushStillResetsTheFallDistance(GameTestHelper helper) {
        helper.setBlock(MIDDLE, ripeBush());
        Dinosaur raptor = outsideTheWorld(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        float health = raptor.getHealth();
        Vec3 bush = helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE));
        raptor.snapTo(bush.x, bush.y + 1.3, bush.z, 0F, 0F);
        raptor.fallDistance = 10;
        fall(raptor, 0.6);
        helper.assertFalse(raptor.onGround(), "the raptor landed before the bush broke its fall");
        GrowthGameTests.assertNear(
                helper,
                raptor.fallDistance,
                0,
                GrowthGameTests.TOLERANCE,
                "the fall distance in the bush");
        fall(raptor, 1);
        helper.assertTrue(raptor.onGround(), "the raptor did not land");
        helper.assertValueEqual(raptor.getHealth(), health, "the health after the fall");
        helper.succeed();
    }

    private static void fall(Dinosaur animal, double blocks) {
        Vec3 from = animal.position();
        animal.move(MoverType.SELF, new Vec3(0, -blocks, 0));
        animal.applyEffectsFromBlocks(from, animal.position());
    }

    // The sounds.

    public static void aHatchlingVoiceHasVolume0Point2AndAnAdult1Point0(GameTestHelper helper) {
        for (SoundPlayed voice : voices(helper, 0)) {
            GrowthGameTests.assertNear(
                    helper, voice.volume(), 0.2, 0.05, "the volume of a hatchling's voice");
        }
        for (SoundPlayed voice : voices(helper, 1)) {
            GrowthGameTests.assertNear(
                    helper,
                    voice.volume(),
                    1,
                    0.05 + FLOAT_ROUNDING,
                    "the volume of an adult's voice");
        }
        helper.succeed();
    }

    public static void aHalfGrownAnimalHasAVoiceBetweenYoungAndAdult(GameTestHelper helper) {
        double sum = 0;
        for (SoundPlayed voice : voices(helper, 0.5)) {
            GrowthGameTests.assertNear(
                    helper,
                    voice.pitch(),
                    1.25,
                    0.2 + FLOAT_ROUNDING,
                    "the pitch of a half-grown animal's voice");
            sum += voice.pitch();
        }
        GrowthGameTests.assertNear(
                helper, sum / SOUND_SAMPLES, 1.25, 0.05, "the mean pitch of 100 voices");
        helper.succeed();
    }

    /** Vanilla's own path of an idle sound, which asks the animal for its volume and its pitch. */
    private static List<SoundPlayed> voices(GameTestHelper helper, double fraction) {
        RecordingRaptor raptor = recording(helper, fraction);
        for (int i = 0; i < SOUND_SAMPLES; i++) {
            raptor.playAmbientSound();
        }
        helper.assertValueEqual(raptor.sounds().size(), SOUND_SAMPLES, "voices");
        return raptor.sounds();
    }

    /** The roar runs through the animal's own brain. */
    public static void aHatchlingRoarIsAFifthAsLoudAsAnAdultRoar(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        RecordingRaptor hatchling = spawnRecording(helper, MIDDLE, 0);
        RecordingRaptor adult = spawnRecording(helper, PREY_POS, 1);
        // The roar needs another living body in sight.
        helper.spawn(EntityTypes.ARMOR_STAND, LATE_PREY_POS);
        helper.startSequence()
                .thenWaitUntil(() -> checkRoar(helper, hatchling, 2))
                .thenWaitUntil(() -> checkRoar(helper, adult, 10))
                .thenSucceed();
    }

    private static void checkRoar(GameTestHelper helper, RecordingRaptor raptor, double expected) {
        SoundEvent roar = SoundInit.TYRANNOSAUR_ROAR.get();
        SoundPlayed played = null;
        for (SoundPlayed sound : raptor.sounds()) {
            if (sound.sound() == roar) {
                played = sound;
            }
        }
        if (played == null) {
            BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_ROARING.get(), true);
        }
        helper.assertTrue(played != null, "no roar yet");
        GrowthGameTests.assertNear(
                helper,
                played.volume(),
                expected,
                expected * SOUND_TOLERANCE,
                "the volume of the roar");
    }

    public static void aHatchlingStepHasPitchTwoAndAnAdultStepOne(GameTestHelper helper) {
        checkSteps(helper, 0, SoundPlayed::pitch, stonePitch() * 2, "the pitch of a hatchling's");
        checkSteps(helper, 1, SoundPlayed::pitch, stonePitch(), "the pitch of an adult's");
        helper.succeed();
    }

    /** The step of a hatchling, against the volume that vanilla gives a step. */
    public static void isATenthAsLoud(GameTestHelper helper) {
        double vanilla = Blocks.STONE.defaultBlockState().getSoundType().getVolume() * 0.15;
        checkSteps(helper, 0, SoundPlayed::volume, vanilla / 10, "the volume of a hatchling's");
        checkSteps(helper, 1, SoundPlayed::volume, vanilla, "the volume of an adult's");
        helper.succeed();
    }

    private static double stonePitch() {
        return Blocks.STONE.defaultBlockState().getSoundType().getPitch();
    }

    private static void checkSteps(
            GameTestHelper helper,
            double fraction,
            ToDoubleFunction<SoundPlayed> value,
            double expected,
            String what) {
        RecordingRaptor raptor = recording(helper, fraction);
        BlockState stone = Blocks.STONE.defaultBlockState();
        for (int i = 0; i < SOUND_SAMPLES; i++) {
            raptor.playFootfall(stone);
        }
        helper.assertValueEqual(raptor.sounds().size(), SOUND_SAMPLES, "steps");
        for (SoundPlayed step : raptor.sounds()) {
            helper.assertTrue(
                    step.sound() == stone.getSoundType().getStepSound(),
                    "a step on stone sounds like " + step.sound().location());
            GrowthGameTests.assertNear(
                    helper,
                    value.applyAsDouble(step),
                    expected,
                    expected * SOUND_TOLERANCE + FLOAT_ROUNDING,
                    what + " step");
        }
    }

    // The need values and the status bytes.

    /** A change of a need value writes no synced value, so no client gets it. */
    public static void theTwelveNeedAccessorsAreGone(GameTestHelper helper) {
        RecordingRaptor raptor = recording(helper, 1);
        raptor.forgetWrites();
        for (Need need : NEEDS) {
            need.setter().set(raptor.needs(), 37);
            helper.assertValueEqual(
                    need.getter().applyAsDouble(raptor.needs()), 37D, need.saveKey());
        }
        helper.assertValueEqual(raptor.syncedWrites(), 0, "synced writes of the 12 need values");
        raptor.setCustomNameVisible(true);
        helper.assertValueEqual(raptor.syncedWrites(), 1, "synced writes of the name's flag");
        helper.succeed();
    }

    /** Each value has its own number, so two swapped keys show. */
    public static void theNeedValuesSaveAndLoadUnderTheirOldKeys(GameTestHelper helper) {
        Dinosaur raptor = raptor(helper, 1);
        for (int i = 0; i < NEEDS.size(); i++) {
            NEEDS.get(i).setter().set(raptor.needs(), 21 + i);
        }
        CompoundTag saved = GrowthGameTests.save(helper, raptor);
        Dinosaur loaded = GrowthGameTests.load(helper, EntityInit.VELOCIRAPTOR.get(), saved);
        for (int i = 0; i < NEEDS.size(); i++) {
            Need need = NEEDS.get(i);
            helper.assertValueEqual(saved.getFloatOr(need.saveKey(), -1F), 21F + i, need.saveKey());
            helper.assertValueEqual(
                    need.getter().applyAsDouble(loaded.needs()),
                    21D + i,
                    need.saveKey() + " after the load");
        }
        helper.succeed();
    }

    /**
     * The tired animal has a need, which writes a status byte, and it goes from the idle rung into
     * the rest rung, which writes another one. Then it rests on.
     */
    public static void theStatusBytesChangeOnlyWhenTheStatusChanges(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        RecordingRaptor raptor = spawnRecording(helper, MIDDLE, 1);
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeTired(raptor))
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest yet"))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            raptor.getEntityData().get(Dinosaur.ACTIVITY),
                            DinoActivity.REST.id(),
                            "the activity of a resting animal");
                    helper.assertTrue(raptor.statusWrites() > 0, "its need wrote no status byte");
                    raptor.forgetWrites();
                })
                .thenIdle(WATCH_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(raptor.isResting(), "the rest ended too early");
                    helper.assertValueEqual(
                            raptor.statusWrites(), 0, "status writes of a resting animal");
                })
                .thenSucceed();
    }

    // The hunt.

    /** No bite can hurt an armour stand, which is a living entity, or the invulnerable pig. */
    public static void aHungryVelociraptorIgnoresAnArmourStandAndTakesThePig(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur hunter = spawnHungryHunter(helper);
        helper.spawn(EntityTypes.ARMOR_STAND, PREY_POS);
        helper.spawnWithNoFreeWill(EntityTypes.PIG, PREY_POS.south(2)).setInvulnerable(true);
        Pig[] pig = new Pig[1];
        helper.startSequence()
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
                            helper.assertTrue(
                                    target == null, "the hunter has the target " + target);
                        })
                .thenExecute(() -> pig[0] = helper.spawn(EntityTypes.PIG, LATE_PREY_POS))
                .thenWaitUntil(() -> assertHunts(helper, hunter, pig[0]))
                .thenSucceed();
    }

    /**
     * A wound makes the hunter the weaker one of the two, while it runs at the pig. It gives the
     * pig up, and it does not run on to it. The test wounds it again in each tick, because the
     * animal heals.
     */
    public static void aHunterThatFallsBelowThePreysThreatGivesUp(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur hunter = spawnHungryHunter(helper);
        Pig pig = spawnToughPig(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertHunts(helper, hunter, pig);
                    helper.assertTrue(runsAt(hunter, pig), "no run at the pig yet");
                })
                .thenExecute(() -> hunter.setHealth(1))
                .thenExecuteAfter(
                        GIVE_UP_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        pig.getHealth(),
                                        pig.getMaxHealth(),
                                        "the health of the pig"))
                .thenExecuteFor(
                        NO_NEW_HUNT_TICKS,
                        () -> {
                            hunter.setHealth(1);
                            LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
                            helper.assertTrue(
                                    target == null, "the weak hunter has the target " + target);
                            helper.assertFalse(
                                    runsAt(hunter, pig), "the weak hunter still runs to the pig");
                        })
                .thenSucceed();
    }

    /**
     * A like wound: ten times the threat of a hunter that starves is still enough. It has a point
     * of health to spare, because its empty bar can cost one in the 20 ticks.
     */
    public static void aStarvingWoundedHunterHuntsOn(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur hunter = loadStarvingHunter(helper);
        Pig pig = spawnToughPig(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertHunts(helper, hunter, pig))
                .thenExecute(() -> hunter.setHealth(2))
                .thenExecuteFor(20, () -> assertHunts(helper, hunter, pig))
                .thenSucceed();
    }

    // The chase.

    public static void eachAdultHunterRunsToItsPreyAtItsRunSpeed(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        GameTestSequence sequence = helper.startSequence();
        runs(helper, sequence, () -> onLane(helper, EntityInit.TYRANNOSAURUS_REX.get(), 1), 0.325);
        runs(helper, sequence, () -> onLane(helper, EntityInit.VELOCIRAPTOR.get(), 1), 0.375);
        runs(helper, sequence, () -> onLane(helper, EntityInit.DILOPHOSAURUS.get(), 1), 0.315);
        sequence.thenSucceed();
    }

    public static void aTyrannosaurusOfEightTenthsGrownRunsSlower(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        GameTestSequence sequence = helper.startSequence();
        runs(
                helper,
                sequence,
                () -> onLane(helper, EntityInit.TYRANNOSAURUS_REX.get(), 0.8),
                0.299);
        sequence.thenSucceed();
    }

    /** The gene moves the ground speed by its own factor, 1.1. */
    public static void aVelociraptorWithAFastGeneRunsFaster(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        DinoData genome = DefaultBase.cleanGenome(type);
        genome.setGeneValue(GeneInit.SPEED.get(), 10);
        GameTestSequence sequence = helper.startSequence();
        runs(
                helper,
                sequence,
                () ->
                        GrowthGameTests.place(
                                helper,
                                GrowthGameTests.create(helper, type),
                                LANE_START,
                                genome,
                                1),
                0.4125);
        sequence.thenSucceed();
    }

    /** A hunter at the start of the lane, which it runs along to the east. */
    private static Dinosaur onLane(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction) {
        return GrowthGameTests.spawn(helper, type, LANE_START, fraction);
    }

    /** Hunts a cow that stands at the end of the chase, and measures the way of 40 ticks. */
    private static void runs(
            GameTestHelper helper,
            GameTestSequence sequence,
            Supplier<Dinosaur> spawn,
            double blocksPerTick) {
        Chase chase = new Chase(helper);
        Vec3[] from = new Vec3[1];
        sequence.thenExecute(() -> chase.spawn(spawn.get(), EntityTypes.COW, CHASE_BLOCKS))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, chase::start)
                .thenExecuteAfter(SPEED_UP_TICKS, () -> from[0] = chase.hunter.position())
                .thenExecuteFor(
                        RUN_TICKS,
                        () ->
                                helper.assertTrue(
                                        chase.hunter.sprints(),
                                        name(chase.hunter) + " does not sprint"))
                .thenExecute(() -> {
                    double way = chase.hunter.position().subtract(from[0]).horizontalDistance();
                    GrowthGameTests.assertNear(
                            helper,
                            way / RUN_TICKS,
                            blocksPerTick,
                            blocksPerTick * SPEED_TOLERANCE,
                            "the run speed of " + name(chase.hunter));
                    chase.end();
                });
    }

    /** With no speeds in its record, a species keeps the modifier of every run before F2.1. */
    public static void aSpeciesWithNoRunSpeedRunsWithTheOldModifier(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        RecordChange record = new RecordChange(helper, type);
        Dinosaur[] hunter = new Dinosaur[1];
        helper.startSequence()
                .thenExecute(
                        record.step(() -> {
                            record.removeSpeeds();
                            hunter[0] = spawnFighter(helper, type, spawnToughPig(helper));
                        }))
                .thenWaitUntil(() -> walkModifier(helper, hunter[0]))
                .thenExecute(
                        record.lastStep(() ->
                                GrowthGameTests.assertNear(
                                        helper,
                                        walkModifier(helper, hunter[0]),
                                        1.5,
                                        GrowthGameTests.TOLERANCE,
                                        "the modifier of the run")))
                .thenSucceed();
    }

    /** The end of the turf war sets the attack target alone: the rival is no prey. */
    public static void aFightOfTwoTyrannosaurusAlsoRunsAtTheRunModifier(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TYRANNOSAURUS_REX.get();
        Dinosaur rival = GrowthGameTests.spawn(helper, type, PREY_POS, 1);
        Dinosaur host = spawnFighter(helper, type, rival);
        helper.startSequence()
                .thenWaitUntil(() -> walkModifier(helper, host))
                .thenExecute(() -> {
                    helper.assertTrue(host.huntTarget() == null, "the rival is a hunt target");
                    GrowthGameTests.assertNear(
                            helper,
                            walkModifier(helper, host),
                            1.7189,
                            GrowthGameTests.TOLERANCE,
                            "the modifier of the run in a fight");
                })
                .thenSucceed();
    }

    /**
     * The hatch of the feeder is open, and the hunger comes after the sight of it: a hunter then
     * goes to the feeder and starts no hunt. The walk of its behaviour is a stroll.
     */
    public static void aHuntersWalkToItsFeederKeepsTheModifierOfItsBehaviour(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        PlacedBlocks feeder = new PlacedBlocks(helper).meatFeeder(FEEDER_POS);
        helper.getBlockEntity(FEEDER_POS, DinosaurFeederBlockEntity.class).dispenseFood();
        Meal meal = new Meal(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE);
        meal.start();
        BlockPos place = helper.absolutePos(FEEDER_POS);
        feeder.startSequence()
                .thenWaitUntil(meal::assertKnowsFeeder)
                .thenExecute(meal::makeHungry)
                .thenWaitUntil(() -> {
                    BlockPos goal =
                            walkTarget(helper, meal.animal()).getTarget().currentBlockPosition();
                    helper.assertTrue(
                            goal.closerThan(place, 2), "it does not walk to the feeder yet");
                })
                .thenExecute(() ->
                        GrowthGameTests.assertNear(
                                helper,
                                walkModifier(helper, meal.animal()),
                                meal.animal().paceModifier(Dinosaur.STROLL),
                                GrowthGameTests.TOLERANCE,
                                "the modifier of the walk to the feeder"))
                .thenSucceed();
    }

    private static double walkModifier(GameTestHelper helper, Dinosaur animal) {
        return walkTarget(helper, animal).getSpeedModifier();
    }

    /** The walk target of the animal's brain; it fails for an animal with none. */
    private static WalkTarget walkTarget(GameTestHelper helper, Dinosaur animal) {
        WalkTarget target = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        helper.assertTrue(target != null, name(animal) + " has no walk target yet");
        return target;
    }

    /** The prey does not stand still for the 20 ticks of the bite. */
    public static void theBiteLandsOnPreyThatWalksAway(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Chase chase = new Chase(helper);
            int[] ticks = new int[1];
            sequence.thenExecute(() ->
                            chase.spawn(
                                    onLane(helper, type, 1),
                                    EntityInit.GALLIMIMUS.get(),
                                    WALKING_PREY_LEAD_BLOCKS))
                    .thenExecuteAfter(LandPathGameTests.STAND_TICKS, chase::start)
                    .thenWaitUntil(() -> {
                        Vec3 at = chase.prey.position();
                        chase.prey.setPos(at.x + WALKING_PREY_STEP, at.y, at.z);
                        if (ticks[0]++ > HIT_TICKS) {
                            helper.fail(type + " did not hit in " + HIT_TICKS + " ticks");
                        }
                        helper.assertTrue(
                                chase.prey.getHealth() < chase.prey.getMaxHealth(), "no hit yet");
                    })
                    .thenExecute(chase::end);
        }
        sequence.thenSucceed();
    }

    /** The reach is the square root of (3 x 0.67) x (3 x 0.67) + 0.6: 2.154 blocks. */
    public static void theBiteStartsAndStopsTheChaseAtTodaysReach(GameTestHelper helper) {
        Dinosaur raptor = raptor(helper, 1);
        Villager target = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, MIDDLE);
        GrowthGameTests.assertNear(
                helper, target.getBbWidth(), 0.6, FLOAT_ROUNDING, "the width of the target");
        raptor.setYBodyRot(EAST_YAW);
        raptor.setPos(target.position().subtract(2.15, 0, 0));
        helper.assertTrue(raptor.isWithinMeleeAttackRange(target), "2.15 blocks are too far");
        helper.assertTrue(raptor.isWithinBiteReach(target, 0), "2.15 blocks are too far to bite");
        raptor.setPos(target.position().subtract(2.16, 0, 0));
        helper.assertFalse(raptor.isWithinMeleeAttackRange(target), "2.16 blocks are in reach");
        helper.assertFalse(raptor.isWithinBiteReach(target, 0), "a bite reaches 2.16 blocks");
        raptor.setPos(target.position().subtract(3.15, 0, 0));
        helper.assertTrue(raptor.isWithinBiteReach(target, 1), "3.15 blocks are too far");
        raptor.setPos(target.position().subtract(3.16, 0, 0));
        helper.assertFalse(raptor.isWithinBiteReach(target, 1), "a bite reaches 3.16 blocks");
        helper.succeed();
    }

    /** One hunter with its AI at the start of the lane, and its prey, which has none. */
    private static final class Chase {
        private final GameTestHelper helper;
        private Dinosaur hunter;
        private Mob prey;

        Chase(GameTestHelper helper) {
            this.helper = helper;
        }

        /** The hunter faces its prey, which is so many blocks to the east. */
        void spawn(Dinosaur newHunter, EntityType<? extends Mob> preyType, int blocks) {
            this.hunter = newHunter;
            this.hunter.setYRot(EAST_YAW);
            this.hunter.setNoAi(false);
            this.prey = this.helper.spawn(preyType, LANE_START.east(blocks));
            this.prey.setNoAi(true);
        }

        void start() {
            BrainUtil.setTargetOfEntity(this.hunter, this.prey);
            this.hunter.setHuntTarget(this.prey);
        }

        void end() {
            this.hunter.discard();
            this.prey.discard();
        }
    }

    // An act that comes a while after its start, on a brain that does not run in every tick.

    /** The ticks between two runs of a brain: 1 for one that skips none. */
    private static final int[] BRAIN_STRIDES = {1, 2, 3, 7, 20};

    /** A stride that has neither the tick of the blow nor that of the end of a roar. */
    private static final int ODD_STRIDE = 7;

    /** The ticks from the start of a bite, or of the blow at a fence, to its damage. */
    private static final int BLOW_TICKS = 20;

    private static final int ROAR_TICKS = 34;

    /** Longer than each of these acts. */
    private static final int ACT_LIMIT_TICKS = 100;

    /** From the feet of the hunter to those of the pig: in its reach, and far out of it. */
    private static final double BITE_BLOCKS = 1.1;

    private static final double NO_BITE_BLOCKS = 5;

    /** From the middle of a wire to an animal beside it: near enough to break the wire. */
    private static final double BESIDE_WIRE = 1.1;

    /** On each stride the pig loses what one bite on a brain of every tick takes. */
    public static void aBiteOnASkippingBrainLandsOnce(GameTestHelper helper) {
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Pig pig = spawnToughPig(helper);
        float oneBite = healthLostToABite(helper, hunter, pig, 1, BITE_BLOCKS);
        helper.assertTrue(oneBite > 0, "a bite on a brain of every tick misses");
        for (int stride : BRAIN_STRIDES) {
            helper.assertValueEqual(
                    healthLostToABite(helper, hunter, pig, stride, BITE_BLOCKS),
                    oneBite,
                    "the health that a bite takes, a brain run each " + stride + " ticks");
        }
        helper.succeed();
    }

    /** The pig is in reach at the start of each bite. Where it stays there, one bite hurts it. */
    public static void aBiteAtPreyThatLeftItsReachInTheDelayDoesNoDamage(GameTestHelper helper) {
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Pig pig = spawnToughPig(helper);
        float oneBite = healthLostToABite(helper, hunter, pig, 1, BITE_BLOCKS);
        helper.assertTrue(oneBite > 0, "a bite on a brain of every tick misses");
        for (int stride : BRAIN_STRIDES) {
            String who = ", a brain run each " + stride + " ticks";
            helper.assertValueEqual(
                    healthLostToABite(helper, hunter, pig, stride, NO_BITE_BLOCKS),
                    0F,
                    "the health of a pig that went away" + who);
            helper.assertValueEqual(
                    healthLostToABite(helper, hunter, pig, stride, BITE_BLOCKS),
                    oneBite,
                    "the health of a pig that stayed" + who);
        }
        helper.succeed();
    }

    /**
     * Returns the health that the pig loses to one bite. It stands before the mouth at the start.
     *
     * @param stride the ticks between two runs of the brain of the hunter
     * @param blocksInTheDelay how far away the pig is from the start of the bite on
     */
    private static float healthLostToABite(
            GameTestHelper helper, Dinosaur hunter, Pig pig, int stride, double blocksInTheDelay) {
        pig.setHealth(pig.getMaxHealth());
        pig.setPos(hunter.position().add(BITE_BLOCKS, 0, 0));
        BrainUtil.setTargetOfEntity(hunter, pig);
        BrainUtil.clearMemory(hunter, MemoryModuleType.ATTACK_COOLING_DOWN);
        SkippingBrain brain = new SkippingBrain(helper, hunter, new BiteAttack(BLOW_TICKS), stride);
        pig.setPos(hunter.position().add(blocksInTheDelay, 0, 0));
        while (brain.isBusy()) {
            // Without this a second bite in the same tick of the server would not hurt.
            pig.invulnerableTime = 0;
            brain.run();
            helper.assertTrue(
                    brain.ticks >= BLOW_TICKS || pig.getHealth() == pig.getMaxHealth(),
                    "the bite lands after " + brain.ticks + " ticks");
        }
        return pig.getMaxHealth() - pig.getHealth();
    }

    /** The hunter stands at the wires, and the test gives it the wish to break them. */
    public static void aFenceBreakOnASkippingBrainBreaksOnce(GameTestHelper helper) {
        BlockPos wire = TargetGameTests.WIRE_POS;
        TargetGameTests.placeElectricFence(helper);
        CompoundTag whole = TargetGameTests.saveWire(helper);
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        hunter.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(wire)).add(-BESIDE_WIRE, 0, 0));
        BrainUtil.setMemory(hunter, MemoryModuleTypeInit.WANTS_TO_BREAK_FENCE.get(), true);
        BrainUtil.setMemory(
                hunter,
                SBLMemoryTypes.NEARBY_BLOCKS.get(),
                List.of(new BlockInWorld(helper.getLevel(), helper.absolutePos(wire), true)));
        CountedFenceBreak act = new CountedFenceBreak();
        SkippingBrain brain = new SkippingBrain(helper, hunter, act, ODD_STRIDE);
        while (brain.isBusy()) {
            brain.run();
            boolean isWhole =
                    helper.getBlockState(wire).is(BlockInit.ELECTRIC_FENCE.get())
                            && TargetGameTests.saveWire(helper).equals(whole);
            helper.assertValueEqual(
                    isWhole,
                    brain.ticks < BLOW_TICKS,
                    "the fence is whole after " + brain.ticks + " ticks");
        }
        helper.assertValueEqual(act.blows, 1, "the blows at the fence");
        helper.succeed();
    }

    /** Counts its blows: the second one at a broken fence would change nothing that shows. */
    private static final class CountedFenceBreak extends BreakFenceBehaviour<Dinosaur> {
        private int blows;

        CountedFenceBreak() {
            super(BLOW_TICKS);
        }

        @Override
        protected void actOnce(Dinosaur hunter) {
            this.blows++;
            super.actOnce(hunter);
        }
    }

    /** Something cuts the first roar in its middle. The second one ends by itself. */
    public static void aCutRoarLeavesNoPoseAndNoMemory(GameTestHelper helper) {
        RecordingRaptor raptor = recording(helper, 1);
        SkippingBrain cut = startRoar(helper, raptor);
        while (cut.ticks < ROAR_TICKS / 2) {
            cut.run();
        }
        assertRoars(helper, raptor, true, "before the cut");
        cut.cut();
        assertRoars(helper, raptor, false, "after the cut");

        SkippingBrain whole = startRoar(helper, raptor);
        while (whole.ticks + ODD_STRIDE < ROAR_TICKS) {
            whole.run();
            assertRoars(helper, raptor, true, "after " + whole.ticks + " ticks");
        }
        whole.run();
        assertRoars(helper, raptor, false, "after " + whole.ticks + " ticks");
        helper.succeed();
    }

    private static SkippingBrain startRoar(GameTestHelper helper, Dinosaur animal) {
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_ROARING.get(), true);
        // A roar needs a living body in sight. Who it is does not count.
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_LIVING_ENTITIES, List.of(animal));
        return new SkippingBrain(helper, animal, new ThreatDisplay<>(ROAR_TICKS), ODD_STRIDE);
    }

    private static void assertRoars(
            GameTestHelper helper, Dinosaur animal, boolean expected, String when) {
        helper.assertValueEqual(animal.isRoaring(), expected, "the roar pose " + when);
        helper.assertValueEqual(
                BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_ROARING.get()),
                expected,
                "the wish to roar " + when);
    }

    /**
     * A brain with one behaviour, which it runs in each so many ticks. The test gives it the time,
     * so a whole act fits into one tick of the server. The animal has no AI, so its own brain does
     * nothing.
     */
    private static final class SkippingBrain {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BehaviorControl<? super Dinosaur> act;
        private final int stride;
        private final long start;

        /** The ticks since the start of the act. */
        private int ticks;

        /** Starts the act. */
        SkippingBrain(
                GameTestHelper helper,
                Dinosaur animal,
                BehaviorControl<? super Dinosaur> act,
                int stride) {
            this.helper = helper;
            this.animal = animal;
            this.act = act;
            this.stride = stride;
            this.start = helper.getLevel().getGameTime();
            helper.assertTrue(
                    act.tryStart(helper.getLevel(), animal, this.start), act + " does not start");
        }

        boolean isBusy() {
            return this.act.getStatus() == Behavior.Status.RUNNING;
        }

        /** The next run of the brain. */
        void run() {
            this.ticks += this.stride;
            this.helper.assertTrue(
                    this.ticks <= ACT_LIMIT_TICKS + this.stride, this.act + " does not end");
            this.act.tickOrStop(this.helper.getLevel(), this.animal, this.start + this.ticks);
        }

        /** As when the animal leaves the activity of the act. */
        void cut() {
            this.act.doStop(this.helper.getLevel(), this.animal, this.start + this.ticks);
        }
    }

    // A body that stands.

    /** Ticks in which a body that turned after its head or after a hit would turn far. */
    private static final int STAND_STILL_TICKS = 40;

    /** How far the prey is off the way of the hunter that bites it, in degrees. */
    private static final float PREY_OFF_ITS_WAY = 15F;

    /** Two yaws this near are the same, in degrees. */
    private static final double SAME_YAW = 0.001;

    /** Each hunter stands beside prey that is not straight ahead, and bites it. */
    public static void aBiteDoesNotTurnTheHunter(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        float yaw = EAST_YAW + PREY_OFF_ITS_WAY;
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : LandPathGameTests.hunters()) {
            Dinosaur[] hunter = new Dinosaur[1];
            Pig[] pig = new Pig[1];
            sequence.thenExecute(
                            () -> {
                                hunter[0] = onLane(helper, type, 1);
                                hunter[0].setYRot(yaw);
                                hunter[0].setNoAi(false);
                                MoveMetrics.noStandingTurn(helper, hunter[0]);
                                pig[0] = spawnToughPig(helper);
                                pig[0].setNoAi(true);
                                double bodies = hunter[0].getBbWidth() + pig[0].getBbWidth();
                                Vec3 beside = hunter[0].position().add(bodies / 2 + 0.3, 0, 0);
                                pig[0].setPos(beside);
                            })
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> BrainUtil.setTargetOfEntity(hunter[0], pig[0]))
                    .thenWaitUntil(() ->
                            helper.assertTrue(
                                    pig[0].getHealth() < pig[0].getMaxHealth(), "no bite yet"))
                    .thenExecuteFor(
                            STAND_STILL_TICKS, () -> assertStillFaces(helper, hunter[0], yaw))
                    .thenExecute(() -> {
                        hunter[0].discard();
                        pig[0].discard();
                    });
        }
        sequence.thenSucceed();
    }

    /** A player at its side hits it again and again. The knockback may push it, but not turn it. */
    public static void aHitDoesNotTurnTheAnimal(GameTestHelper helper) {
        eachStandsBesideAPlayer(
                helper,
                (animal, player) -> {
                    DamageSource hit = helper.getLevel().damageSources().playerAttack(player);
                    animal.hurtServer(helper.getLevel(), hit, 1);
                },
                animal ->
                        helper.assertTrue(
                                animal.getHealth() < animal.getMaxHealth(),
                                "no hit landed on " + name(animal)));
    }

    /** It looks at a player at its side: the head goes to its limit, and the body stays. */
    public static void aLookAtAPlayerDoesNotTurnTheBody(GameTestHelper helper) {
        eachStandsBesideAPlayer(
                helper,
                (animal, player) -> {
                    animal.getLookControl().setLookAt(player);
                    animal.lookAt(player, 90, 90);
                },
                animal -> {
                    float head = Mth.degreesDifference(animal.yBodyRot, animal.getYHeadRot());
                    helper.assertTrue(
                            head < -1 && head >= -animal.getMaxHeadYRot() - SAME_YAW,
                            "the head of " + name(animal) + " is at " + head + " degrees");
                });
    }

    /**
     * Each adult stands for some time, one after the other. It looks to the south and has no
     * behaviours, and the player is to the east of it.
     *
     * @param eachTick what the player does to it, or it does, in each tick
     * @param atTheEnd what must be so then
     */
    private static void eachStandsBesideAPlayer(
            GameTestHelper helper,
            BiConsumer<Dinosaur, Player> eachTick,
            Consumer<Dinosaur> atTheEnd) {
        BabyGameTests.prepare(helper);
        Player player = playerWith(helper, ItemStack.EMPTY);
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : allSpecies()) {
            Dinosaur[] animal = new Dinosaur[1];
            sequence.thenExecute(
                            () -> {
                                animal[0] = LandPathGameTests.walker(helper, type, MIDDLE, 1);
                                animal[0].setYRot(0);
                                player.setPos(animal[0].position().add(5, 0, 0));
                            })
                    .thenIdle(LandPathGameTests.STAND_TICKS)
                    .thenExecuteFor(
                            STAND_STILL_TICKS,
                            () -> {
                                eachTick.accept(animal[0], player);
                                assertStillFaces(helper, animal[0], 0);
                            })
                    .thenExecute(() -> {
                        atTheEnd.accept(animal[0]);
                        animal[0].discard();
                    });
        }
        sequence.thenSucceed();
    }

    private static void assertStillFaces(GameTestHelper helper, Dinosaur animal, float yaw) {
        helper.assertTrue(
                Mth.degreesDifferenceAbs(animal.getYRot(), yaw) < SAME_YAW
                        && Mth.degreesDifferenceAbs(animal.yBodyRot, yaw) < SAME_YAW,
                name(animal)
                        + " turned from "
                        + yaw
                        + " to "
                        + animal.getYRot()
                        + ", its body to "
                        + animal.yBodyRot);
    }

    // The death.

    /** In the order of the species list; the orbs of each animal go before the next one dies. */
    public static void aPlayerKillOfEachAdultGivesItsExperience(GameTestHelper helper) {
        int[] expected = {500, 233, 350, 223, 409, 500, 450};
        List<EntityType<? extends Dinosaur>> species = allSpecies();
        for (int i = 0; i < expected.length; i++) {
            Dinosaur adult = GrowthGameTests.spawn(helper, species.get(i), 1);
            killBy(helper, adult, playerWith(helper, ItemStack.EMPTY));
            helper.assertValueEqual(
                    takeExperience(helper, adult), expected[i], "the experience of " + name(adult));
            adult.discard();
        }
        helper.succeed();
    }

    public static void aKillByFallDamageWithNoPlayerHitGivesNone(GameTestHelper helper) {
        Dinosaur adult = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        kill(helper, adult, helper.getLevel().damageSources().fall());
        helper.assertValueEqual(takeExperience(helper, adult), 0, "experience of a fall");
        helper.succeed();
    }

    /**
     * The formula alone gives 0 points at a growth of 0, but about 13 at 0.2: there only the rule
     * for the first stage takes them away.
     */
    public static void aNewbornGivesNone(GameTestHelper helper) {
        for (double fraction : new double[] {0, 0.2}) {
            Dinosaur young = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), fraction);
            killBy(helper, young, playerWith(helper, ItemStack.EMPTY));
            helper.assertValueEqual(
                    takeExperience(helper, young), 0, "experience at a growth of " + fraction);
            young.discard();
        }
        helper.succeed();
    }

    /**
     * The ticks are those of the death clip of the Velociraptor (35) and of the Triceratops (45)
     * and 8 more, so that a client sees the end of the fall: 5 for the blend into the clip and 3
     * for its delay. Vanilla's 20 for the Gallimimus, which has no death clip. The clip alone lays
     * the animal down: it never has vanilla's sleeping pose, which turns the body onto its side.
     */
    public static void aDeadAnimalBecomesACarcassAtTheEndOfItsDeathClip(GameTestHelper helper) {
        Map<Dinosaur, Integer> deathTicks =
                Map.of(
                        GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), PREY_POS, 1),
                        43,
                        GrowthGameTests.spawn(helper, EntityInit.TRICERATOPS.get(), 1),
                        53,
                        GrowthGameTests.spawn(
                                helper, EntityInit.GALLIMIMUS.get(), LATE_PREY_POS, 1),
                        20);
        long[] deathTime = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            deathTime[0] = helper.getLevel().getGameTime();
                            deathTicks.keySet().forEach(a -> kill(helper, a));
                        })
                .thenExecuteFor(
                        58,
                        () -> {
                            long ticks = helper.getLevel().getGameTime() - deathTime[0];
                            deathTicks.forEach((animal, end) -> {
                                helper.assertValueEqual(
                                        animal.isRemoved(),
                                        ticks >= end,
                                        name(animal) + " gone after " + ticks);
                                assertNoSleepingPose(helper, animal);
                            });
                        })
                .thenExecute(
                        () -> helper.assertValueEqual(carcasses(helper).size(), 3, "carcasses"))
                .thenSucceed();
    }

    /**
     * A tired Velociraptor sits down and rests by its own behaviour, and dies at rest. From the
     * first tick to the last it never has vanilla's sleeping pose.
     */
    public static void aRestingDinosaurIsNeverInVanillasSleepingPose(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        raptor.setNoAi(false);
        helper.onEachTick(() -> assertNoSleepingPose(helper, raptor));
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeTired(raptor))
                .thenWaitUntil(() -> helper.assertTrue(raptor.isResting(), "it does not rest yet"))
                .thenExecuteFor(
                        100, () -> helper.assertTrue(raptor.isResting(), "the rest ended early"))
                .thenExecute(() -> kill(helper, raptor))
                .thenWaitUntil(() -> helper.assertTrue(raptor.isRemoved(), "still dying"))
                .thenExecute(() -> CarcassGameTests.clear(helper))
                .thenSucceed();
    }

    /**
     * Three hunters rest from no stamina at all, by their own behaviour. Each recovery adds 10
     * points, and no maximum is a multiple of 10: the bar stops at the maximum, and there the rest
     * ends.
     */
    public static void aRestEndsExactlyAtTheMaximumOfTheStamina(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        List<FullRest> rests =
                List.of(
                        new FullRest(helper, EntityInit.TYRANNOSAURUS_REX.get(), 19, 203),
                        new FullRest(helper, EntityInit.VELOCIRAPTOR.get(), 12, 149),
                        new FullRest(helper, EntityInit.DILOPHOSAURUS.get(), 5, 135));
        helper.onEachTick(() -> rests.forEach(FullRest::watch));
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS, () -> rests.forEach(FullRest::begin))
                .thenWaitUntil(() ->
                        rests.forEach(rest ->
                                helper.assertTrue(
                                        rest.animal.isRemoved(),
                                        name(rest.animal) + " still rests")))
                .thenSucceed();
    }

    /** One hunter that rests until its stamina is full; then the test takes it away. */
    private static final class FullRest {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final float maximum;
        private boolean hasRested;

        FullRest(GameTestHelper helper, EntityType<? extends Dinosaur> type, int x, float maximum) {
            this.helper = helper;
            this.animal = GrowthGameTests.spawn(helper, type, new BlockPos(x, FLOOR_Y, 12), 1);
            this.animal.setNoAi(false);
            this.maximum = maximum;
        }

        void begin() {
            makeTired(this.animal);
            DinoNeedsUtils.setCurrentStamina(this.animal, 0);
        }

        /** Each tick: never above the maximum, and exactly there when the animal gets up. */
        void watch() {
            if (this.animal.isRemoved()) {
                return;
            }
            float stamina = DinoNeedsUtils.getCurrentStamina(this.animal);
            if (this.animal.isResting()) {
                this.hasRested = true;
                this.helper.assertTrue(
                        stamina <= this.maximum,
                        name(this.animal) + " has " + stamina + " of " + this.maximum);
            } else if (this.hasRested) {
                this.helper.assertValueEqual(
                        stamina, this.maximum, "the rested stamina of " + name(this.animal));
                this.animal.discard();
            }
        }
    }

    private static void makeTired(Dinosaur animal) {
        DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal) * 0.1F);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
    }

    private static void assertNoSleepingPose(GameTestHelper helper, Dinosaur animal) {
        helper.assertFalse(
                animal.hasPose(Pose.SLEEPING) || animal.getSleepingPos().isPresent(),
                name(animal) + " has vanilla's sleeping pose");
    }

    private static List<CarcassEntity> carcasses(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(CarcassEntity.class, helper.getBounds());
    }

    public static void aDinosaurThatDiedOnFireIsMarkedCooked(GameTestHelper helper) {
        Dinosaur burning = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        burning.igniteForSeconds(5);
        kill(helper, burning);
        helper.assertTrue(burning.diedCooked(), "a burning animal did not die cooked");
        helper.succeed();
    }

    /** The animal does not burn: the sword alone cooks it. */
    public static void oneKilledWithFireAspect(GameTestHelper helper) {
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        killBy(helper, raptor, playerWith(helper, fireAspectSword(helper)));
        helper.assertFalse(raptor.isOnFire(), "the animal burns");
        helper.assertTrue(raptor.diedCooked(), "Fire Aspect did not cook the animal");
        helper.succeed();
    }

    public static void oneKilledWithAPlainSwordIsNot(GameTestHelper helper) {
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        killBy(helper, raptor, playerWith(helper, new ItemStack(Items.IRON_SWORD)));
        helper.assertFalse(raptor.diedCooked(), "a plain sword cooked the animal");
        helper.succeed();
    }

    /** The save is from the middle of the death clip, which the loaded animal plays to its end. */
    public static void aSaveBetweenAFireAspectKillAndTheCarcassKeepsTheFlag(GameTestHelper helper) {
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> killBy(helper, raptor, playerWith(helper, fireAspectSword(helper))))
                .thenExecuteAfter(
                        10,
                        () -> {
                            helper.assertTrue(raptor.deathTime > 0, "the animal is not dying");
                            CompoundTag saved = GrowthGameTests.save(helper, raptor);
                            raptor.discard();
                            Dinosaur loaded =
                                    GrowthGameTests.load(
                                            helper, EntityInit.VELOCIRAPTOR.get(), saved);
                            helper.assertTrue(loaded.diedCooked(), "the load lost the flag");
                        })
                .thenWaitUntil(() -> {
                    List<CarcassEntity> carcasses = carcasses(helper);
                    helper.assertValueEqual(carcasses.size(), 1, "carcasses");
                    helper.assertTrue(carcasses.getFirst().isCooked(), "the carcass is not cooked");
                })
                .thenSucceed();
    }

    /** The first bite lands, so the hunter does reach the pig; it dies in the second one. */
    public static void aVelociraptorKilledFiveTicksBeforeItsBiteDoesNoDamage(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur hunter = spawnHungryHunter(helper);
        Pig pig = spawnToughPig(helper);
        float[] health = new float[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "no bite yet"))
                .thenWaitUntil(() -> helper.assertFalse(hunter.isAttacking(), "still biting"))
                .thenWaitUntil(() -> helper.assertTrue(hunter.isAttacking(), "no second bite yet"))
                .thenExecuteAfter(
                        TICKS_BEFORE_THE_DEATH,
                        () -> {
                            helper.assertTrue(hunter.isAttacking(), "the bite is over");
                            health[0] = pig.getHealth();
                            kill(helper, hunter);
                        })
                .thenExecuteFor(
                        TICKS_AFTER_THE_DEATH,
                        () ->
                                helper.assertValueEqual(
                                        pig.getHealth(), health[0], "the health of the pig"))
                .thenSucceed();
    }

    /** The hunter dies on its way to the pig. */
    public static void aDyingAnimalHasNoPathAndNoRunningBehaviourInTheNextTick(
            GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        Dinosaur hunter = spawnHungryHunter(helper);
        helper.spawnWithNoFreeWill(EntityTypes.PIG, PREY_POS);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(hunter.getNavigation().getPath() != null, "no path yet");
                    helper.assertFalse(
                            hunter.getBrain().getRunningBehaviors().isEmpty(),
                            "no behaviour runs yet");
                })
                .thenExecute(() -> kill(helper, hunter))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    hunter.getNavigation().getPath() == null,
                                    "the dying animal has a path");
                            helper.assertTrue(
                                    hunter.getBrain().getRunningBehaviors().isEmpty(),
                                    "the dying animal still runs "
                                            + hunter.getBrain().getRunningBehaviors());
                        })
                .thenSucceed();
    }

    /**
     * No behaviour walks this path, so the end of the behaviours does not end it. The animal dies
     * in the tick in which the path starts, so it does not matter whether it sleeps.
     */
    public static void aDyingAnimalDropsAPathThatNoBehaviourStarted(GameTestHelper helper) {
        Dinosaur walker = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        walker.setNoAi(false);
        Vec3 goal = helper.absoluteVec(Vec3.atBottomCenterOf(PREY_POS));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                walker.getNavigation().moveTo(goal.x, goal.y, goal.z, 1),
                                "no path yet"))
                .thenExecute(() -> kill(helper, walker))
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertTrue(
                                        walker.getNavigation().getPath() == null,
                                        "the dying animal has a path"))
                .thenSucceed();
    }

    // The push.

    /**
     * Vanilla's push of a sleeping body does nothing, so only the villager's own tick parts the
     * two. An awake villager shows that the contact is one that pushes.
     */
    public static void aDinosaursTickDoesNotPushASleepingVillager(GameTestHelper helper) {
        RecordingRaptor raptor = recording(helper, 1);
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, MIDDLE);
        Vec3 at = villager.position();
        raptor.snapTo(at.x + 0.3, at.y, at.z, 0F, 0F);
        villager.startSleeping(villager.blockPosition());
        villager.snapTo(at.x, at.y, at.z, 0F, 0F);
        villager.setDeltaMovement(Vec3.ZERO);
        raptor.doPush(villager);
        helper.assertValueEqual(
                villager.getDeltaMovement(), Vec3.ZERO, "the push of a sleeping villager");
        villager.stopSleeping();
        villager.snapTo(at.x, at.y, at.z, 0F, 0F);
        raptor.doPush(villager);
        helper.assertTrue(
                villager.getDeltaMovement().horizontalDistance() > 0,
                "the push of an awake villager does nothing");
        helper.succeed();
    }

    // An interruption lets go before the next step.

    /** The body brakes in the tick in which the cow becomes its prey. */
    public static void aFightThatStartsInAStrollDropsTheStepOfThatTick(GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        scene.untilBothStroll()
                .thenExecute(() -> {
                    hunter.step(At.BRAIN, scene::hunterGetsItsPrey);
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWalksTo(null);
                                hunter.assertMovementEnded();
                            });
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertDroppedItsStep();
                            scene.control.assertMadeItsStep();
                        })
                .thenSucceed();
    }

    /** Both hunters get a prey. Only one of them gets a new walk after its behaviours ran. */
    public static void aNewWalkThatWasSetBeforeTheReleaseSurvives(GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        Stroller control = scene.control;
        scene.untilBothStroll()
                .thenExecute(() -> {
                    WalkTarget other = hunter.walkOn();
                    hunter.step(At.BRAIN, scene::hunterGetsItsPrey);
                    hunter.step(At.PICK, () -> hunter.animal.setWalk(newOwnerOfCore(), other));
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWalksTo(other);
                                hunter.assertMovementEnded();
                            });
                    control.step(
                            At.BRAIN, () -> BrainUtil.setTargetOfEntity(control.animal, scene.cow));
                    control.step(
                            At.MOVE,
                            () -> {
                                control.assertFights();
                                control.assertWalksTo(null);
                            });
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertDroppedItsStep();
                            control.assertDroppedItsStep();
                        })
                .thenSucceed();
    }

    /**
     * A writer can set its walk again for the same block. Its order still has the old one then. The
     * hunter also waits for a path.
     */
    public static void
            aWalkWhoseTargetItsWriterSetAgainInTheTickOfTheSwitchEndsWithItsOrderAndItsStep(
                    GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        scene.untilBothStroll()
                .thenExecute(() -> {
                    WalkTarget old = hunter.stroll;
                    hunter.step(
                            At.BRAIN,
                            () -> {
                                hunter.waitsForAPathTo(hunter.goal);
                                hunter.setsItsWalk();
                                scene.hunterGetsItsPrey();
                            });
                    hunter.step(
                            At.PICK,
                            () -> {
                                hunter.assertWalksTo(hunter.stroll);
                                hunter.assertHasOrderOf(old);
                                hunter.assertWaits();
                            });
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWalksTo(null);
                                hunter.assertMovementEnded();
                            });
                    scene.control.step(At.BRAIN, scene.control::setsItsWalk);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertDroppedItsStep();
                            scene.control.assertMadeItsStep();
                        })
                .thenSucceed();
    }

    /** As when a sensor finds the water dried up. The walk of both ends before the brain runs. */
    public static void aWalkThatWasErasedInTheTickOfTheSwitchStillLosesItsOrderAndItsStep(
            GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        scene.untilBothStroll()
                .thenExecute(() -> {
                    hunter.step(
                            At.BRAIN,
                            () -> {
                                hunter.waitsForAPathTo(hunter.goal);
                                hunter.losesItsWalk();
                                scene.hunterGetsItsPrey();
                            });
                    hunter.step(
                            At.PICK,
                            () -> {
                                hunter.assertWalksTo(null);
                                hunter.assertHasOrderOf(hunter.stroll);
                                hunter.assertWaits();
                            });
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertMovementEnded();
                            });
                    scene.control.step(At.BRAIN, scene.control::losesItsWalk);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertDroppedItsStep();
                            scene.control.assertMadeItsStep();
                        })
                .thenSucceed();
    }

    /** The walker plans the way to the new goal in this tick. The step is still one to the old. */
    public static void
            aReplacementToAnotherGoalInTheTickOfTheSwitchKeepsItsWalkAndTheOldStepIsDropped(
                    GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        Stroller control = scene.control;
        Path[] planned = new Path[1];
        scene.untilBothStroll()
                .thenExecute(() -> {
                    WalkTarget other = hunter.walkOn();
                    int oldOrder = hunter.order().order();
                    hunter.step(
                            At.BRAIN,
                            () -> {
                                hunter.animal.setWalk(newOwnerOfCore(), other);
                                scene.hunterGetsItsPrey();
                            });
                    hunter.step(
                            At.PICK,
                            () -> {
                                planned[0] = hunter.path();
                                hunter.assertPathLeadsTo(other);
                            });
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWalksTo(other);
                                hunter.assertHasOrderOf(other);
                                helper.assertTrue(
                                        hunter.order().order() != oldOrder,
                                        "the old order goes on");
                                helper.assertTrue(
                                        hunter.path() == planned[0],
                                        "its path to the new goal is gone");
                            });
                    WalkTarget same = control.walkOn();
                    control.step(At.BRAIN, () -> control.animal.setWalk(newOwnerOfCore(), same));
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertDroppedItsStep();
                            control.assertMadeItsStep();
                        })
                .thenSucceed();
    }

    /**
     * No search is left in this tick, so the way to the new goal waits for its turn. The old path
     * ends all the same, and the animal keeps its new walk and its place in the line. The control
     * goes on along its old path while it waits.
     */
    public static void aReplacementWhoseSearchIsRefusedInTheTickOfTheSwitchKeepsItsPlaceInTheLine(
            GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        Stroller control = scene.control;
        scene.untilBothStroll()
                .thenExecute(() -> {
                    WalkTarget other = hunter.walkOn();
                    int oldOrder = hunter.order().order();
                    hunter.step(
                            At.BRAIN,
                            () -> {
                                hunter.takesAllSearches();
                                hunter.animal.setWalk(newOwnerOfCore(), other);
                                scene.hunterGetsItsPrey();
                            });
                    hunter.step(
                            At.PICK,
                            () -> {
                                hunter.assertHasOrderOf(other);
                                hunter.assertPathLeadsTo(hunter.stroll);
                                hunter.assertWaits();
                            });
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWalksTo(other);
                                hunter.assertHasOrderOf(other);
                                helper.assertTrue(
                                        hunter.order().order() != oldOrder,
                                        "the old order goes on");
                                helper.assertTrue(
                                        hunter.path() == null, "it still has its old path");
                                hunter.assertWaits();
                            });
                    WalkTarget same = control.walkOn();
                    control.step(
                            At.BRAIN,
                            () -> {
                                control.takesAllSearches();
                                control.animal.setWalk(newOwnerOfCore(), same);
                            });
                    control.step(
                            At.MOVE,
                            () -> {
                                control.assertHasOrderOf(same);
                                control.assertPathLeadsTo(control.stroll);
                                control.assertWaits();
                            });
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertDroppedItsStep();
                            control.assertMadeItsStep();
                        })
                .thenSucceed();
    }

    /** Both get the new walk one tick before the hunter gets its prey. */
    public static void aReplacementThatHasTakenOverIsNotTouched(GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        Stroller control = scene.control;
        WalkTarget[] other = new WalkTarget[1];
        scene.untilBothStroll()
                .thenExecute(() -> {
                    other[0] = hunter.walkOn();
                    WalkTarget same = control.walkOn();
                    hunter.step(At.BRAIN, () -> hunter.animal.setWalk(newOwnerOfCore(), other[0]));
                    control.step(At.BRAIN, () -> control.animal.setWalk(newOwnerOfCore(), same));
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.animal.assertSteps(helper);
                            hunter.assertHasOrderOf(other[0]);
                            hunter.assertPathLeadsTo(other[0]);
                            int order = hunter.order().order();
                            Path path = hunter.path();
                            hunter.step(At.BRAIN, scene::hunterGetsItsPrey);
                            hunter.step(
                                    At.MOVE,
                                    () -> {
                                        hunter.assertFights();
                                        hunter.assertWalksTo(other[0]);
                                        hunter.assertKeeps(other[0], order, path);
                                    });
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertMadeItsStep();
                            control.assertMadeItsStep();
                        })
                .thenSucceed();
    }

    /** The path and the step lead to the block of the new walk too. */
    public static void aReplacementAtTheSameBlockInTheTickOfTheSwitchKeepsItsOrderItsPathAndItsStep(
            GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        WalkTarget[] other = new WalkTarget[1];
        int[] order = new int[1];
        scene.untilBothStroll()
                .thenExecute(() -> {
                    other[0] = hunter.walkTo(hunter.goal);
                    order[0] = hunter.order().order();
                    Path path = hunter.path();
                    hunter.step(
                            At.BRAIN,
                            () -> {
                                hunter.animal.setWalk(newOwnerOfCore(), other[0]);
                                scene.hunterGetsItsPrey();
                            });
                    hunter.step(
                            At.MOVE,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWalksTo(other[0]);
                                hunter.assertKeeps(hunter.stroll, order[0], path);
                            });
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            hunter.assertMadeItsStep();
                            scene.control.assertMadeItsStep();
                            hunter.assertHasOrderOf(other[0]);
                            helper.assertValueEqual(
                                    hunter.order().order(), order[0], "the number of its order");
                        })
                .thenSucceed();
    }

    /** The prey is gone when its hunter lets go, and the hunter waits for a path to it. */
    public static void aHuntThatEndsTakesItsRequestForAPathAlongInThatTick(GameTestHelper helper) {
        TwoStrolls scene = new TwoStrolls(helper);
        Stroller hunter = scene.hunter;
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, scene::hunterGetsItsPrey)
                .thenWaitUntil(() -> {
                    hunter.assertHasWalked();
                    hunter.assertFights();
                    helper.assertTrue(runsAt(hunter.animal, scene.cow), "it does not run at it");
                })
                .thenExecute(() -> {
                    hunter.step(
                            At.BRAIN,
                            () -> {
                                hunter.waitsForAPathTo(STROLL_COW);
                                BrainUtil.setTargetOfEntity(hunter.animal, null);
                            });
                    hunter.step(
                            At.PICK,
                            () -> {
                                hunter.assertFights();
                                hunter.assertWaits();
                            });
                    hunter.step(
                            At.MOVE,
                            () -> {
                                helper.assertTrue(
                                        hunter.animal.getBrain().isActive(Activity.IDLE),
                                        "its brain is still in its fight");
                                hunter.assertWalksTo(null);
                                hunter.assertMovementEnded();
                            });
                })
                .thenExecuteAfter(1, hunter::assertDroppedItsStep)
                .thenSucceed();
    }

    /**
     * The writer of a walk of the core, as that of a calf to its parent. No activity takes it along
     * when it is left.
     */
    static Owner newOwnerOfCore() {
        return new Owner(Activity.CORE, Kind.FOLLOW);
    }

    /**
     * Two Velociraptors that stroll side by side, 12 blocks apart, and a cow far from both. The
     * hunter is interrupted, and the control shows what that tick is without it.
     */
    private static final class TwoStrolls {
        private final Stroller hunter;
        private final Stroller control;
        private final Mob cow;
        private final GameTestHelper helper;

        TwoStrolls(GameTestHelper helper) {
            this.helper = helper;
            SteppedRaptor.prepare(helper);
            this.hunter = new Stroller(helper, HUNTER_LANE, HUNTER_LANE.east(STROLL_BLOCKS));
            this.control = new Stroller(helper, CONTROL_LANE, CONTROL_LANE.east(STROLL_BLOCKS));
            this.cow = helper.spawnWithNoFreeWill(EntityTypes.COW, STROLL_COW);
            this.cow.setNoAi(true);
        }

        /** Both go at full speed then, and the next tick is the one of the interruption. */
        GameTestSequence untilBothStroll() {
            return this.helper
                    .startSequence()
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> {
                                this.hunter.strolls();
                                this.control.strolls();
                            })
                    .thenWaitUntil(() -> {
                        this.hunter.assertStrolls();
                        this.control.assertStrolls();
                    });
        }

        void hunterGetsItsPrey() {
            BrainUtil.setTargetOfEntity(this.hunter.animal, this.cow);
        }
    }

    /** A Velociraptor on a stroll that the test gave it, straight along a lane to the east. */
    static final class Stroller {
        /** At the speed of a stroll the body brakes by 0.039 blocks per tick in a tick. */
        private static final double BRAKE_BLOCKS = 0.02;

        final SteppedRaptor animal;
        private final GameTestHelper helper;
        private final BlockPos goal;
        private final Owner owner;
        private @Nullable WalkTarget stroll;
        private Vec3 last;
        private int walkedTicks;

        /** How far it came in the last tick, and in the one before. */
        private double blocks;

        private double blocksBefore;

        Stroller(GameTestHelper helper, BlockPos start, BlockPos goal) {
            this(helper, start, goal, new Owner(Activity.IDLE, Kind.STROLL));
        }

        /** One whose walk at the pace of a stroll is that of another writer. */
        Stroller(GameTestHelper helper, BlockPos start, BlockPos goal, Owner owner) {
            this.helper = helper;
            this.goal = goal;
            this.owner = owner;
            this.animal =
                    SteppedRaptor.spawn(
                            helper, DrinkGameTests.savedNeeds(DrinkGameTests.FULL_PERCENT), start);
            this.last = this.animal.position();
            helper.onEachTick(this::watch);
        }

        /** One tick, after the tick of the animal. */
        private void watch() {
            Vec3 now = this.animal.position();
            this.blocksBefore = this.blocks;
            this.blocks = now.subtract(this.last).horizontalDistance();
            this.last = now;
            boolean walks =
                    this.animal.ownMoveControl().isWalking()
                            && this.animal.getNavigation().isInProgress();
            this.walkedTicks = walks ? this.walkedTicks + 1 : 0;
        }

        void strolls() {
            this.owner.begin();
            this.setsItsWalk();
        }

        /** Each call makes a new walk to the same block. */
        private void setsItsWalk() {
            this.stroll = this.walkTo(this.goal);
            this.animal.setWalk(this.owner, this.stroll);
        }

        private void losesItsWalk() {
            BrainUtil.clearMemory(this.animal, MemoryModuleType.WALK_TARGET);
        }

        /** A walk at the pace of a stroll to a place of the test. */
        private WalkTarget walkTo(BlockPos place) {
            return this.walkToBlock(this.helper.absolutePos(place));
        }

        /**
         * A walk 10 blocks straight on. That is short of the goal of its stroll. It is reckoned in
         * the world: the game's {@code relativePos} mirrors a block when the test is not turned.
         */
        private WalkTarget walkOn() {
            return this.walkToBlock(this.animal.blockPosition().east(WALK_ON_BLOCKS));
        }

        private WalkTarget walkToBlock(BlockPos goal) {
            return new WalkTarget(goal, this.animal.paceModifier(Dinosaur.STROLL), 0);
        }

        /** With no place left for a path search in this tick, its request has to wait. */
        private void waitsForAPathTo(BlockPos goal) {
            this.takesAllSearches();
            BlockPos place = this.helper.absolutePos(goal);
            this.animal.ownNavigation().searchAvoiding(place, place.north(2));
        }

        /** Takes all places for a path search in this tick, as many other animals would. */
        private void takesAllSearches() {
            ServerLevel level = this.helper.getLevel();
            SearchAdmission gate = SearchAdmission.of(level, TravelKeys.pathBudgetPerTick());
            UUID other = UUID.randomUUID();
            boolean isOpen = true;
            while (isOpen) {
                isOpen = gate.admit(other, level.getGameTime());
            }
            gate.withdraw(other);
        }

        private void step(At at, Runnable step) {
            this.animal.inNextTick(at, step);
        }

        private OrderProgress order() {
            return this.animal.orderProgress();
        }

        private @Nullable Path path() {
            return this.animal.getNavigation().getPath();
        }

        private void assertHasWalked() {
            this.helper.assertTrue(
                    this.walkedTicks >= DrinkGameTests.WALKED_TICKS,
                    "it has walked for only " + this.walkedTicks + " ticks");
        }

        /**
         * Its next step ends in the same block of its lane, and the one after it in the next block,
         * with a tenth of a step to spare.
         */
        void assertIsTwoStepsBeforeABlockEdge() {
            double x = this.animal.getX();
            this.helper.assertTrue(
                    Mth.floor(x + 1.05 * this.blocks) == Mth.floor(x)
                            && Mth.floor(x + 1.9 * this.blocks) > Mth.floor(x),
                    "its step after the next one does not end in the next block");
        }

        /** It is on its way, and its speed does not change any more. */
        void assertStrolls() {
            this.assertHasWalked();
            this.assertWalksTo(this.stroll);
            this.assertHasOrderOf(this.stroll);
            this.assertPathLeadsTo(this.stroll);
            GrowthGameTests.assertNear(
                    this.helper,
                    this.blocks,
                    this.blocksBefore,
                    SAME_STEP_BLOCKS,
                    "the blocks of a tick of its stroll");
        }

        private void assertFights() {
            this.helper.assertTrue(
                    this.animal.getBrain().isActive(Activity.FIGHT), "its brain is in no fight");
        }

        private void assertWalksTo(@Nullable WalkTarget expected) {
            WalkTarget walk = BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
            this.helper.assertTrue(
                    walk == expected, "its walk is " + walk + " and not " + expected);
        }

        private void assertHasOrderOf(WalkTarget walk) {
            this.helper.assertTrue(
                    this.order().isRunning() && this.order().owner() == walk,
                    "its order is not that of " + walk);
        }

        private void assertPathLeadsTo(WalkTarget walk) {
            Path path = this.path();
            BlockPos goal = walk.getTarget().currentBlockPosition();
            this.helper.assertTrue(
                    path != null && !path.isDone() && path.getTarget().distChessboard(goal) <= 1,
                    "its path " + path + " does not lead to " + goal);
        }

        private void assertWaits() {
            this.helper.assertTrue(
                    this.animal.ownNavigation().isWaitingForSearch(), "it waits for no path");
        }

        /** Nothing leads it on: no order, no path, and no request for one. */
        private void assertMovementEnded() {
            this.helper.assertFalse(this.order().isRunning(), "its order goes on");
            this.helper.assertTrue(this.path() == null, "it still has its path");
            this.helper.assertFalse(
                    this.animal.ownNavigation().isWaitingForSearch(), "it still waits for a path");
        }

        private void assertKeeps(WalkTarget orderedWalk, int order, Path path) {
            this.assertHasOrderOf(orderedWalk);
            this.helper.assertValueEqual(this.order().order(), order, "the number of its order");
            this.helper.assertTrue(this.path() == path, "its path is another one");
        }

        private void assertDroppedItsStep() {
            this.animal.assertSteps(this.helper);
            this.helper.assertFalse(
                    this.animal.ownMoveControl().isWalking(), "it makes the step of its old walk");
            this.helper.assertTrue(
                    this.blocks <= this.blocksBefore - BRAKE_BLOCKS,
                    "it does not brake: %.3f blocks after %.3f"
                            .formatted(this.blocks, this.blocksBefore));
        }

        private void assertMadeItsStep() {
            this.animal.assertSteps(this.helper);
            this.helper.assertTrue(
                    this.animal.ownMoveControl().isWalking(), "it makes no step of its walk");
            GrowthGameTests.assertNear(
                    this.helper,
                    this.blocks,
                    this.blocksBefore,
                    SAME_STEP_BLOCKS,
                    "the blocks of its step");
        }
    }

    /** Where a step of a test comes in the tick of a {@link SteppedRaptor}. */
    enum At {
        /** The navigation has asked for the step of this tick, and the brain has not run yet. */
        BRAIN,
        /** The behaviours of this tick have run. The brain now picks its activity. */
        PICK,
        /** The activity that was left has let go, and the body has not moved yet. */
        MOVE
    }

    /**
     * An adult Velociraptor whose tick a test can step into. What a step asserts comes out in
     * {@link #assertSteps}: thrown in the tick of an entity it would stop the server. {@link
     * TestRungs} is one whose rungs a test fills.
     */
    static class SteppedRaptor extends CarnivoreDinosaur {
        private final Map<At, Runnable> steps = new EnumMap<>(At.class);
        private boolean hasPicked;
        private @Nullable GameTestAssertException failure;

        SteppedRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 1);
        }

        /** An empty arena on the morning that {@link DrinkGameTests#savedNeeds} is for. */
        static void prepare(GameTestHelper helper) {
            WalkScenes.requireClockChangeAllowed(helper);
            WalkScenes.removeLeftoverDinosaurs(helper);
            helper.setTime(DrinkGameTests.MORNING);
        }

        /**
         * Loads one with its AI, which looks east.
         *
         * @param saved its save data, as that of {@link DrinkGameTests#savedNeeds}
         */
        static SteppedRaptor spawn(GameTestHelper helper, CompoundTag saved, BlockPos pos) {
            ServerLevel level = helper.getLevel();
            SteppedRaptor raptor = new SteppedRaptor(level);
            raptor.load(
                    TagValueInput.create(
                            ProblemReporter.DISCARDING, level.registryAccess(), saved));
            raptor.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(pos)));
            WalkScenes.face(raptor, EAST_YAW);
            level.addFreshEntity(raptor);
            return raptor;
        }

        /** Runs a step once, in its next tick. */
        void inNextTick(At at, Runnable step) {
            this.steps.put(at, step);
        }

        /** Fails when a step has not run, or with what the first failed step asserted. */
        void assertSteps(GameTestHelper helper) {
            if (this.failure != null) {
                throw this.failure;
            }
            helper.assertTrue(this.steps.isEmpty(), "it had no tick for " + this.steps.keySet());
        }

        private void run(At at) {
            Runnable step = this.steps.remove(at);
            if (step == null || this.failure != null) {
                return;
            }
            try {
                step.run();
            } catch (GameTestAssertException thrown) {
                this.failure = thrown;
            }
        }

        @Override
        protected void customServerAiStep(ServerLevel level) {
            this.hasPicked = false;
            super.customServerAiStep(level);
            this.run(At.BRAIN);
        }

        @Override
        public Optional<Activity> getCurrentRelevantActivity(Predicate<Activity> canRunActivity) {
            this.run(At.PICK);
            this.hasPicked = true;
            return super.getCurrentRelevantActivity(canRunActivity);
        }

        /** The move control asks for it first, right after the activity that was left let go. */
        @Override
        public double swimFactor() {
            if (this.hasPicked) {
                this.hasPicked = false;
                this.run(At.MOVE);
            }
            return super.swimFactor();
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

    // Set-up.

    /** The species in the order of the plan's value lists, and then the Parasaurolophus. */
    private static List<EntityType<? extends Dinosaur>> allSpecies() {
        return List.of(
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.VELOCIRAPTOR.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.GALLIMIMUS.get(),
                EntityInit.TRICERATOPS.get(),
                EntityInit.BRACHIOSAURUS.get(),
                EntityInit.PARASAUROLOPHUS.get());
    }

    /** A Velociraptor that is not in the world, with the values of its growth. */
    private static Dinosaur raptor(GameTestHelper helper, double fraction) {
        return outsideTheWorld(helper, EntityInit.VELOCIRAPTOR.get(), fraction);
    }

    private static Dinosaur outsideTheWorld(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction) {
        Dinosaur animal = GrowthGameTests.create(helper, type);
        animal.prepareSpawn(DefaultBase.cleanGenome(type), fraction);
        return animal;
    }

    /** A recording Velociraptor that is not in the world. */
    private static RecordingRaptor recording(GameTestHelper helper, double fraction) {
        RecordingRaptor raptor = new RecordingRaptor(helper.getLevel());
        raptor.prepareSpawn(DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()), fraction);
        return raptor;
    }

    /** A recording Velociraptor in the world, with its AI. */
    private static RecordingRaptor spawnRecording(
            GameTestHelper helper, BlockPos pos, double fraction) {
        RecordingRaptor raptor = new RecordingRaptor(helper.getLevel());
        GrowthGameTests.place(
                helper,
                raptor,
                pos,
                DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()),
                fraction);
        raptor.setNoAi(false);
        return raptor;
    }

    /** An adult Velociraptor with its AI that wants food from its first tick. */
    private static Dinosaur spawnHungryHunter(GameTestHelper helper) {
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        hunter.setNoAi(false);
        DinoNeedsUtils.setCurrentHunger(hunter, HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(hunter));
        return hunter;
    }

    /**
     * An adult Velociraptor that starves, with its AI. It is loaded with no hunger or thirst time
     * left on its day.
     */
    private static Dinosaur loadStarvingHunter(GameTestHelper helper) {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("hunger_bar", 0F);
        tag.putInt("day_count", 0);
        DinosaurSaveGameTests.putTimes(tag, "hunger_times", List.of());
        DinosaurSaveGameTests.putTimes(tag, "thirst_times", List.of());
        return WalkScenes.loadDinosaur(helper, EntityInit.VELOCIRAPTOR.get(), tag, MIDDLE);
    }

    /** An adult with its AI in the middle of the arena, which runs at a target. */
    private static Dinosaur spawnFighter(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, LivingEntity target) {
        Dinosaur fighter = GrowthGameTests.spawn(helper, type, 1);
        fighter.setNoAi(false);
        BrainUtil.setTargetOfEntity(fighter, target);
        return fighter;
    }

    /** A pig that stays in its place and lives through a few bites. */
    private static Pig spawnToughPig(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, PREY_POS);
        var health = pig.getAttribute(Attributes.MAX_HEALTH);
        helper.assertTrue(health != null, "a pig has no health");
        health.setBaseValue(TOUGH_PREY_HEALTH);
        pig.setHealth(pig.getMaxHealth());
        return pig;
    }

    private static Player playerWith(GameTestHelper helper, ItemStack weapon) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        return player;
    }

    private static ItemStack fireAspectSword(GameTestHelper helper) {
        Holder<Enchantment> fireAspect =
                helper.getLevel()
                        .registryAccess()
                        .lookupOrThrow(Registries.ENCHANTMENT)
                        .getOrThrow(Enchantments.FIRE_ASPECT);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(fireAspect, 1);
        return sword;
    }

    private static void killBy(GameTestHelper helper, Dinosaur animal, Player player) {
        kill(helper, animal, helper.getLevel().damageSources().playerAttack(player));
    }

    private static void kill(GameTestHelper helper, Dinosaur animal) {
        kill(helper, animal, helper.getLevel().damageSources().generic());
    }

    private static void kill(GameTestHelper helper, Dinosaur animal, DamageSource source) {
        animal.hurtServer(helper.getLevel(), source, DEADLY_DAMAGE);
        helper.assertTrue(animal.isDeadOrDying(), name(animal) + " lives on");
    }

    /** Takes the orbs round a dead animal out of the world and returns their experience. */
    private static int takeExperience(GameTestHelper helper, Dinosaur dead) {
        int total = 0;
        for (ExperienceOrb orb :
                helper.getLevel()
                        .getEntitiesOfClass(
                                ExperienceOrb.class, dead.getBoundingBox().inflate(2))) {
            TagValueOutput output =
                    TagValueOutput.createWithContext(
                            ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
            orb.saveWithoutId(output);
            // One orb stands for a number of equal ones that came together.
            total += orb.getValue() * output.buildResult().getIntOr("Count", 1);
            orb.discard();
        }
        return total;
    }

    /** Whether the walk target of the hunter follows the prey. */
    private static boolean runsAt(Dinosaur hunter, LivingEntity prey) {
        WalkTarget walk = BrainUtil.getMemory(hunter, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget() instanceof EntityTracker tracker
                && tracker.getEntity() == prey;
    }

    private static void assertHunts(GameTestHelper helper, Dinosaur hunter, LivingEntity prey) {
        LivingEntity target = BrainUtil.getTargetOfEntity(hunter);
        helper.assertTrue(target == prey, "the hunter has the target " + target + ", not " + prey);
    }

    private static String name(Dinosaur animal) {
        return EntityType.getKey(animal.getType()).getPath();
    }

    /** One of the 12 need values, with the key that it had in the saves before F2.1. */
    private record Need(String saveKey, ToDoubleFunction<NeedState> getter, NeedSetter setter) {}

    @FunctionalInterface
    private interface NeedSetter {
        void set(NeedState needs, float value);
    }
}
