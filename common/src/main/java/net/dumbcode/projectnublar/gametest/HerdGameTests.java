package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Eat;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GameTests for herds (plan B18 and the herd movement redesign), for the size of an animal at
 * each growth stage and for the species stats an animal takes. On the GameTest server each test
 * has an empty environment of its own ({@code ModGameTestProvider}), so it is its own batch and
 * runs alone, as on 1.20.1. In 26.2, tests in one environment run together 5 blocks apart, so
 * neighbouring herds would merge. A test's animals stay in the world after it ends, so on the
 * GameTest server each herd test first removes the dinosaurs near its arena
 * ({@link #removeLeftoverDinosaurs}); in a normal world it removes nothing.
 * {@code GameTestInit} registers the bodies. Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case:
 * <ul>
 * <li>{@code fivegallimimusformoneherdledbythestrongest}</li>
 * <li>{@code twentygallimimusformoneherdoftwenty}</li>
 * <li>{@code strongernewcomerleadsatonce}</li>
 * <li>{@code deadmemberleavesitsherd}</li>
 * <li>{@code deadmemberleavesitsherdbesidealeftoverherd}</li>
 * <li>{@code twentyformoneherdbesidealeftoverherd}</li>
 * <li>{@code grazingherdholdshardminimum}</li>
 * <li>{@code grazingmembersstayput}</li>
 * <li>{@code smallleadermoveskeepgraze}</li>
 * <li>{@code stackedmembersseparate}</li>
 * <li>{@code herdtravelsalongtrail}</li>
 * <li>{@code herdcrossesforest}</li>
 * <li>{@code herdpassescorridor}</li>
 * <li>{@code memberneverenterslowgap}</li>
 * <li>{@code herdskirtswater}</li>
 * <li>{@code scalefollowsgrowthstage}</li>
 * <li>{@code summoneddinosaurtakesspeciesstats}</li>
 * <li>{@code specieschangereachesalivinganimal}</li>
 * <li>{@code aspecieswithnorecordusesthefallback}</li>
 * <li>{@code spawneggdinosaurstartsatfullhealth}</li>
 * <li>{@code loadeddinosaurkeepsitssavedhealth}</li>
 * <li>{@code summoneddinosaurlivespastdawn}</li>
 * <li>{@code summoneddinosaurlivespastdawnafteralateclock}</li>
 * <li>{@code killedbeforeitsfirsttickstaysdead}</li>
 * <li>{@code eatstopswithoutadiet}</li>
 * <li>{@code eatleavesfoodoutsideitsdiet}</li>
 * </ul>
 * Guarded tests refuse to run outside the GameTest server, including in a {@code runClient}
 * world. They fail before changing that world.
 * <ul>
 * <li>The clock guard ({@link #requireClockChangeAllowed}) covers
 * {@code grazingherdholdshardminimum}, {@code grazingmembersstayput},
 * {@code smallleadermoveskeepgraze}, {@code stackedmembersseparate},
 * {@code herdtravelsalongtrail}, {@code herdcrossesforest}, {@code herdpassescorridor},
 * {@code memberneverenterslowgap}, {@code herdskirtswater}, {@code summoneddinosaurlivespastdawn}
 * and {@code summoneddinosaurlivespastdawnafteralateclock}.</li>
 * <li>{@link LeftoverDinosaurCleanup} guards {@code deadmemberleavesitsherdbesidealeftoverherd}
 * and {@code twentyformoneherdbesidealeftoverherd}.</li>
 * <li>{@link SpeciesRecordSwap} guards {@code specieschangereachesalivinganimal},
 * {@code aspecieswithnorecordusesthefallback} and {@code eatstopswithoutadiet}.</li>
 * </ul>
 * The arenas {@code herd_track}, {@code herd_forest}, {@code herd_shore}, {@code herd_corridor} and
 * {@code herd_lowgap} come from {@code tools/gametest-templates/make_templates.py}. {@code herd_arena} (the
 * 24 x 24 formation arena) does not come from that script. Every herd test first checks that its animals stand
 * on the arena floor.
 * <p>
 * <b>Travel time limits</b> (playtest 1, fix P4; they replace lead decision 18's 1200, 1500 and 2400 and the
 * plan's 2000, which were sized for speeds 3 to 8 times too high). Each travel test's limit is the realistic
 * time from the journey start, times 1.3 or more, rounded up to 100 ticks. The real ground speed is 0.138 x
 * modifier^2 blocks per tick ({@code GroundSpeed}): leader journey 0.8 = 0.088 b/t, catch-up and walk-back 1.2
 * = 0.198 b/t, graze 0.6 = 0.0496 b/t. The figures here and in the test Javadocs use the 1.2-wide
 * Gallimimus box of 1.20.1 (graze spacing 4.2, R = 11.2 for 20); the limits were not re-derived
 * for the 0.8-wide box of the default scale switch (graze spacing 3.8, R about 10.0 for 20). The
 * realistic time adds up, for the leader spawned in the farthest grid cell:
 * <ul>
 * <li>start 90: the first path, and members in the leader's line stepping aside (up to 40 ticks each);</li>
 * <li>walk: the leader's route length / 0.088, stopping 3 short of the goal (arrival distance);</li>
 * <li>re-issues: a vanilla walk runs 150-249 ticks and each restart costs up to 40 ticks: 40 x (walk / 150,
 * rounded down);</li>
 * <li>wait: only followers whose slot is on the trail count (JourneyPolicy.Tally), so a correct herd still
 * waits at the start for front-row followers from the spawn grid (up to 22 blocks from their slots) to catch
 * up at 0.198 b/t: assumed 100 ticks in open ground, with the limit at 1.3 x or more even for the full 200. Where the herd files through a narrowing
 * (shore, forest, corridor), laggards in the file are assumed to use the whole cap: 200, the most a roaming
 * journey waits;</li>
 * <li>settle 100: TRAVEL after the arrival;</li>
 * <li>walk-in: the tail stands at the wedge depth plus 1.1 blocks of lag behind the leader (open spacing 4.2,
 * tight 3.2; 19 followers fill 7 open rows, 29.4 deep, or 60.8 in single file) and walks back inside R = 11.2
 * (20 Gallimimus: 4.2 x sqrt(20 / pi) + 0.6, at the tests' area scale 1, {@link #herdOf}) at 0.198 b/t.
 * Outside R a member walks at that speed with or without a graze spot (FollowFormation.spotWalkSpeed); only
 * the last part to its spot, inside R, is at 0.0496 b/t, and the pass conditions need it inside R (or past a
 * line), not on its spot;</li>
 * <li>stagger 60: the first spot decision comes 0-60 ticks into GRAZE (GrazeSchedule.ENTER_STAGGER_TICKS) and
 * can switch the walk target and restart a path.</li>
 * </ul>
 */
public final class HerdGameTests {

    /**
     * First walkable layer, the top of the floor. On 26.2 the test origin is the template's own corner, so its
     * floor (template y=0) is relative y=0 and animals and goals at y=1 stand on it. (On 1.20.1 the template
     * sat one block above the origin, and this was 2.)
     */
    private static final int FLOOR_Y = 1;
    /** Tick at which every test checks that its animals stand on the floor. */
    private static final int FLOOR_CHECK_TICK = 5;
    /** An animal more than this below {@link #FLOOR_Y} fell through the floor. */
    private static final double FLOOR_TOLERANCE = 0.5D;
    /** Template {@code data/projectnublar/structure/herd_arena.nbt}; public for {@code ModGameTestProvider}. */
    public static final String ARENA = "herd_arena";
    /** Template {@code data/projectnublar/structure/herd_track.nbt}; public for {@code ModGameTestProvider}. */
    public static final String TRACK = "herd_track";
    /** Template {@code data/projectnublar/structure/herd_forest.nbt}; public for {@code ModGameTestProvider}. */
    public static final String FOREST = "herd_forest";
    /** Template {@code data/projectnublar/structure/herd_shore.nbt}; public for {@code ModGameTestProvider}. */
    public static final String SHORE = "herd_shore";
    /** Template {@code data/projectnublar/structure/herd_corridor.nbt}; public for {@code ModGameTestProvider}. */
    public static final String CORRIDOR = "herd_corridor";
    /** Template {@code data/projectnublar/structure/herd_lowgap.nbt}; public for {@code ModGameTestProvider}. */
    public static final String LOWGAP = "herd_lowgap";
    /**
     * Pinned grazing ticks before counting: spots are picked within 60 ticks (GrazeSchedule.ENTER_STAGGER_TICKS).
     * At the graze speed (0.0496 b/t) a member walks only up to 11.9 blocks toward its spot in the other 240,
     * so the tests that use this do not need the walks finished; grazingMembersStayPut waits
     * {@link #STAND_SETTLE_TICKS}.
     */
    private static final int GRAZE_SETTLE_TICKS = 300;
    /**
     * grazingMembersStayPut: pinned grazing ticks before counting standing members, so the first walks to the
     * spots are over. The longest crosses the herd area, 2R = 22.4 blocks at 0.0496 b/t: 60 + 452 = 512 ticks,
     * x 1.3 = 666, so 700 ({@link #GRAZE_SETTLE_TICKS} was sized for 0.275 b/t).
     */
    private static final int STAND_SETTLE_TICKS = 700;
    private static final int COUNTED_TICKS = 1200;
    /** Spec T4: bodies may not stay closer than the hard minimum for more than 1 s. */
    private static final int CLOSE_TICKS_LIMIT = 20;
    /**
     * Spec T1: a member moving slower than this (blocks per tick) stands: the herd's own walking threshold
     * ({@code HerdBodies.WALKING_SPEED}). It must lie under every walking speed: the walk floor (modifier 0.45)
     * moves 0.0279 b/t and the graze walk (0.6) 0.0496 b/t. The old 0.05 counted every graze walk as standing.
     */
    private static final double STILL_SPEED = 0.01D;
    private static final double STILL_FRACTION = 0.7D;
    private static final double STILL_TICK_FRACTION = 0.9D;
    /** A follower may change its spot only after holding it this long (GrazeSchedule.STAY_MIN_TICKS). */
    private static final int SPOT_STAY_MIN_TICKS = 600;
    private static final int LEADER_MOVES = 4;
    private static final int LEADER_MOVE_INTERVAL = 100;
    private static final double LEADER_MOVE_DISTANCE = 5D;
    /**
     * The leader's own graze-move modifier ({@code JourneyPolicy.GRAZE_MOVE_SPEED}): 0.088 b/t, so the 3 blocks
     * {@link #LEADER_MOVE_MIN_FRACTION} asks for take 34 ticks of the 100. The old 0.5 moves 0.0344 b/t and
     * needs 87 ticks for them, too close to the interval.
     */
    private static final float LEADER_MOVE_SPEED = 0.8F;
    /** The leader must get at least this fraction of {@link #LEADER_MOVE_DISTANCE} away from its start before the next order. */
    private static final double LEADER_MOVE_MIN_FRACTION = 0.6D;
    /** At least this fraction of the followers must hold a graze spot on every checked tick. */
    private static final double MIN_SPOT_HOLDER_FRACTION = 0.5D;
    private static final BlockPos STACK_POS = new BlockPos(12, FLOOR_Y, 12);
    /**
     * The middle of the arena to the west on the GameTest grid (arenas 24 wide, 5 apart),
     * relative to this arena: where {@code stackedmembersseparate} leaves its herd. It is inside
     * the herd join scan of an animal at x 8 ({@code JoinGroup}: 24 blocks plus two body widths).
     */
    private static final BlockPos WEST_ARENA_MIDDLE = new BlockPos(-17, FLOOR_Y, 12);
    /**
     * The size of the herd that {@link #leaveAHerdInTheWestArena} leaves: three, as
     * {@code stackedmembersseparate} leaves.
     */
    private static final int LEFTOVER_HERD_SIZE = 3;
    /**
     * Blocks around an arena in which another animal can change a test's herd: more than the herd
     * join scan ({@code JoinGroup}: 24 blocks plus two body widths) and the nearby-dinosaur sensor
     * (the follow range, 35) of an animal inside the arena.
     */
    private static final double LEFTOVER_REACH = 40D;
    /** The failure of a test that sets the clock, outside the GameTest server. */
    private static final String CLOCK_REFUSAL = "This test sets the clock of the whole world,"
            + " which can give every dinosaur there a new day."
            + " It runs only on the GameTest server.";
    /** Spec T5: stacked members separate within this many ticks. */
    private static final int SEPARATE_TICKS = 100;
    private static final double APART_TOLERANCE = 0.05D;
    /** Journey goals: open ground inside each arena (tools/gametest-templates/make_templates.py). */
    private static final BlockPos GOAL = new BlockPos(56, FLOOR_Y, 8);
    /**
     * 16 blocks past the corridor exit (x 44): a herd member without a graze spot stands once inside R - 1 =
     * 10.2 of the centre, and the centre (the leader, within 3 of the goal) is at least x 57.5, so that line
     * (x 47.3 or more) lies outside the corridor. At x 56 it lay inside it and the file could not pass
     * (playtest 1, finding C).
     */
    private static final BlockPos CORRIDOR_GOAL = new BlockPos(60, FLOOR_Y, 11);
    /** Just east of the low-gap wall, behind the trapdoor gap (z 3-7): the herd area then covers the gap. */
    private static final BlockPos LOWGAP_GOAL = new BlockPos(40, FLOOR_Y, 5);
    private static final BlockPos SHORE_GOAL = new BlockPos(56, FLOOR_Y, 6);
    /** Spec herdTravelsAlongTrail: all within R of the new centre this many ticks after the start (arithmetic: the test's Javadoc). */
    private static final int TRAVEL_TICKS = 1700;
    /** Spec herdCrossesForest: back in GRAZE at the goal, all within R, this many ticks after the start (arithmetic: the test's Javadoc). */
    private static final int FOREST_TRAVEL_TICKS = 2400;
    /** Spec herdPassesCorridor: all pass within this many ticks (arithmetic: the test's Javadoc). */
    private static final int CORRIDOR_TICKS = 2500;
    /**
     * memberNeverEntersLowGap (the plan's own limit, not a spec number): all past the wall and together at the
     * goal this many ticks after the start (arithmetic: the test's Javadoc). The test then watches
     * {@link #GRAZE_SETTLE_TICKS} of grazing.
     */
    private static final int LOWGAP_TICKS = 1700;
    /** herdSkirtsWater: back in GRAZE at the goal, all within R, this many ticks after the start (arithmetic: the test's Javadoc). */
    private static final int SHORE_TICKS = 2000;
    /** A journey has reached its goal when the new herd centre is within this many blocks of it. */
    private static final double GOAL_TOLERANCE = 6D;
    /** Spec herdCrossesForest: no member without progress for this many ticks. */
    private static final int NO_PROGRESS_TICKS = 100;
    /**
     * The progress check skips a follower idle for fewer ticks in a row (this tick and the one before): one
     * that just finished eating or resting keeps a stale progress tick until FollowFormation runs again.
     */
    private static final int PROGRESS_IDLE_TICKS = 2;
    /** Spec T7 (2 s) and the lead's wall feedback: no member presses into a wall or trunk longer than this. */
    private static final int WALL_PRESS_TICKS = 40;
    /** Spec herdCrossesForest: at most this many followers start a path (a fallback) in one tick. */
    private static final int MAX_FALLBACKS_PER_TICK = 2;
    /** The corridor ends at x 43; a member beyond this has passed it. */
    private static final double CORRIDOR_END_X = 44D;
    /** The low-gap wall ends at x 31; a member beyond this has passed it. */
    private static final double WALL_END_X = 33D;
    /**
     * Clear height of the tested low gap (make_templates.py): floor top to the bottom of a closed top-half
     * trapdoor, 2 + 13/16. Taller than the Gallimimus hitbox (2.6), lower than its clearance box (3.0).
     */
    private static final double TRAPDOOR_GAP_HEIGHT = 2.8125D;
    /** Clear height of the control gap: floor top to the bottom of a top slab, lower than the hitbox. */
    private static final double SLAB_GAP_HEIGHT = 2.5D;
    private static final double SAME_TARGET = 1.0E-6D;
    /**
     * Herd area scale of every test herd ({@link #herdOf}; playtest fix P9): the arenas were sized for the
     * unscaled radius. The R values in these Javadocs (11.2 for 20 Gallimimus) are for the
     * 1.2-wide box with the scale switch off; with it on (the default) R is about 10.0.
     */
    private static final double ARENA_AREA_SCALE = 1.0D;
    /** scaleFollowsGrowthStage: the T. rex spawned with the scale switch on, and the one with it off. */
    private static final BlockPos SCALE_ON_POS = new BlockPos(6, FLOOR_Y, 12);
    private static final BlockPos SCALE_OFF_POS = new BlockPos(18, FLOOR_Y, 12);
    /**
     * Ticks for a size change to show: the animal's next server tick fixes its scale mode (first tick) or its
     * growth stage, and then sets its size.
     */
    private static final int SCALE_SETTLE_TICKS = 2;
    private static final double SCALE_TOLERANCE = 1.0E-4D;
    private static final double BOX_TOLERANCE = 1.0E-3D;
    private static final int BABY_STAGE = 1;
    private static final int ADULT_STAGE = 4;
    /** The size factor of a {@code SIZE} gene of 0 ({@code Dinosaur.scaleFactor}, F1.5). */
    private static final double GENE_ZERO_SIZE_FACTOR = 1D;
    /** {@code Dinosaur.scaleFactor} of stage 1 relative to the adult: a baby is a quarter of its adult size. */
    private static final float BABY_SIZE_FRACTION = 0.25F;
    /** Vanilla's baby age scale ({@code AgeableMob.getAgeScale}): the switch-off baby factor. */
    private static final float VANILLA_BABY_AGE_SCALE = 0.5F;
    /** Ticks for a new animal's first server tick, which applies its species stats, to have run. */
    private static final int SPECIES_SETTLE_TICKS = 2;
    private static final double HEALTH_TOLERANCE = 1.0E-4D;
    /** The species tests' one animal: the middle of the arena. */
    private static final BlockPos SPECIES_POS = new BlockPos(12, FLOOR_Y, 12);
    /** speciesChangeReachesALivingAnimal: the Velociraptor's first new {@code max_health}. */
    private static final double RAISED_MAX_HEALTH = 60D;
    /** speciesChangeReachesALivingAnimal: its second, below the animal's health. */
    private static final double LOWERED_MAX_HEALTH = 20D;
    /** The {@code max_health} of {@code SpeciesData.FALLBACK}. */
    private static final double FALLBACK_MAX_HEALTH = 200D;
    /** loadedDinosaurKeepsItsSavedHealth: the saved health, below the Velociraptor's 35. */
    private static final float SAVED_HEALTH = 10F;
    /** loadedDinosaurKeepsItsSavedHealth: the saved stamina, above the Velociraptor's energy. */
    private static final float SAVED_STAMINA = 300F;
    /** The save key of a dinosaur's stamina bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String STAMINA_BAR_KEY = "stamina_bar";
    private static final BlockPos SAVED_HEALTH_POS = new BlockPos(8, FLOOR_Y, 12);
    private static final BlockPos NO_SAVED_HEALTH_POS = new BlockPos(16, FLOOR_Y, 12);
    /** summonedDinosaurLivesPastDawn: ticks for the animal's next tick to run the new-day path. */
    private static final int NEW_DAY_TICKS = 2;
    /**
     * summonedDinosaurLivesPastDawnAfterALateClock: a clock that an earlier test can leave, the
     * night of world day 3 (3 x 24 000 + 13 000), later than every hunger and thirst time of a
     * day animal (0 to 12 000).
     */
    private static final long LATE_CLOCK = 85_000L;
    /** {@link #hatch}: a full hunger or thirst bar, as {@code IncubatedEggItem} sets it. */
    private static final float FULL_BAR = 100F;
    /** The save key of a dinosaur's hunger bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String HUNGER_BAR_KEY = "hunger_bar";
    /** summonedDinosaurLivesPastDawn: the hunger that {@code /summon} with data gives. */
    private static final float SUMMONED_HUNGER = 50F;
    /**
     * A filled bar is at least this share of its maximum when the test checks it, in any world.
     * In a world past its first day the first tick runs a new day, which takes one hunger and one
     * thirst tick; a forced new day takes one more, and a time that falls due in the test's few
     * ticks one more. A bar that was not filled stays at 0.
     */
    private static final float FILLED_FRACTION = 0.3F;
    private static final BlockPos SUMMONED_WITH_DATA_POS = new BlockPos(6, FLOOR_Y, 12);
    /** The save keys of a dinosaur's thirst bar ({@code Dinosaur.addAdditionalSaveData}). */
    private static final String THIRST_BAR_KEY = "thirst_bar";
    /** loadedDinosaurKeepsItsSavedHealth: a health above 20, vanilla's default maximum. */
    private static final float GIVEN_HEALTH = 30F;
    /** loadedDinosaurKeepsItsSavedHealth: a health above the Velociraptor's maximum, 35. */
    private static final float OVER_MAX_HEALTH = 500F;
    /** loadedDinosaurKeepsItsSavedHealth: the shipped Velociraptor file's {@code max_health}. */
    private static final double VELOCIRAPTOR_MAX_HEALTH = 35D;
    /** loadedDinosaurKeepsItsSavedHealth: the saved thirst of the starving animal. */
    private static final float STARVING_THIRST = 50F;
    private static final BlockPos GIVEN_HEALTH_POS = new BlockPos(8, FLOOR_Y, 6);
    private static final BlockPos OVER_MAX_HEALTH_POS = new BlockPos(16, FLOOR_Y, 6);
    private static final BlockPos STARVING_POS = new BlockPos(12, FLOOR_Y, 18);
    /**
     * eatStopsWithoutADiet: a hunger below the 75 % line ({@code DinoNeedsUtils.WANTS_FOOD_BELOW}),
     * so the animal wants food, but far from 0: in a world past its first day the need ticks of
     * the test's ticks must not starve it.
     */
    private static final float HUNGRY_BAR = 50F;
    /**
     * eatStopsWithoutADiet and eatLeavesFoodOutsideItsDiet: the delay of the brain's {@code Eat}
     * ({@code Dinosaur}).
     */
    private static final int EAT_DELAY_TICKS = 69;
    /**
     * eatStopsWithoutADiet and eatLeavesFoodOutsideItsDiet: ticks with the food held or the
     * {@code Eat} running, longer than the eat delay.
     */
    private static final int EAT_WATCH_TICKS = 80;

    private HerdGameTests() {
    }

    /**
     * Five animals form one herd, and the strongest leads it.
     */
    public static void fiveGallimimusFormOneHerdLedByTheStrongest(GameTestHelper helper) {
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            animals.add(hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(4 + 4 * i, FLOOR_Y, 5), 0D));
        }
        Dinosaur strongest = hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(12, FLOOR_Y, 18), 50D);
        animals.add(strongest);

        helper.startSequence()
                .thenExecuteAfter(FLOOR_CHECK_TICK, () -> assertOnFloor(helper, animals))
                .thenWaitUntil(() -> {
                    DinoGroup group = GroupManager.groupOf(strongest);
                    helper.assertTrue(group != null, "the strongest animal has no group");
                    for (Dinosaur animal : animals) {
                        helper.assertTrue(GroupManager.groupOf(animal) == group, "an animal is not in the strongest animal's herd");
                    }
                    helper.assertTrue(strongest.isGroupLeader(), "the strongest animal does not lead");
                    helper.assertTrue(animals.stream().filter(Dinosaur::isGroupLeader).count() == 1, "the herd has more than one leader");
                })
                .thenSucceed();
    }

    /**
     * A full herd: the Gallimimus config sets {@code group_size} to 20. Twenty animals end in one herd
     * whatever pairs form first, because any two partial herds fit together and merge.
     */
    public static void twentyGallimimusFormOneHerdOfTwenty(GameTestHelper helper) {
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 5; column++) {
                animals.add(hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(3 + 4 * column, FLOOR_Y, 4 + 5 * row), 0D));
            }
        }

        helper.startSequence()
                .thenExecuteAfter(FLOOR_CHECK_TICK, () -> assertOnFloor(helper, animals))
                .thenWaitUntil(() -> {
                    DinoGroup first = GroupManager.groupOf(animals.get(0));
                    helper.assertTrue(herdOf(animals) != null, "the 20 animals are not one herd of 20 (the first animal's herd has "
                            + (first == null ? 0 : first.size()) + " members)");
                    helper.assertTrue(animals.stream().filter(Dinosaur::isGroupLeader).count() == 1, "the herd does not have exactly one leader");
                })
                .thenSucceed();
    }

    /**
     * A stronger animal that joins a pair leads the herd at once.
     */
    public static void strongerNewcomerLeadsAtOnce(GameTestHelper helper) {
        removeLeftoverDinosaurs(helper);
        Dinosaur first = hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(8, FLOOR_Y, 12), 0D);
        Dinosaur second = hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(14, FLOOR_Y, 12), 0D);
        Dinosaur[] newcomer = new Dinosaur[1];

        helper.startSequence()
                .thenExecuteAfter(FLOOR_CHECK_TICK, () -> assertOnFloor(helper, List.of(first, second)))
                .thenWaitUntil(() -> helper.assertTrue(GroupManager.groupOf(first) != null
                        && GroupManager.groupOf(first) == GroupManager.groupOf(second), "the first two have not paired"))
                .thenExecute(() -> newcomer[0] = hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(11, FLOOR_Y, 18), 50D))
                .thenWaitUntil(() -> {
                    helper.assertTrue(GroupManager.groupOf(newcomer[0]) == GroupManager.groupOf(first), "the newcomer has not joined");
                    helper.assertTrue(newcomer[0].isGroupLeader(), "the stronger newcomer does not lead");
                })
                .thenSucceed();
    }

    /**
     * A member that dies leaves its herd; the survivor stays in a herd of 1.
     */
    public static void deadMemberLeavesItsHerd(GameTestHelper helper) {
        removeLeftoverDinosaurs(helper);
        Dinosaur doomed = hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(8, FLOOR_Y, 12), 0D);
        Dinosaur survivor = hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(14, FLOOR_Y, 12), 0D);

        helper.startSequence()
                .thenExecuteAfter(FLOOR_CHECK_TICK, () -> assertOnFloor(helper, List.of(doomed, survivor)))
                .thenWaitUntil(() -> helper.assertTrue(GroupManager.groupOf(doomed) != null
                        && GroupManager.groupOf(doomed) == GroupManager.groupOf(survivor), "the two have not paired"))
                .thenExecute(() -> helper.kill(doomed))
                .thenWaitUntil(() -> {
                    helper.assertTrue(GroupManager.groupOf(doomed) == null, "the dead animal is still in the herd");
                    DinoGroup group = GroupManager.groupOf(survivor);
                    helper.assertTrue(group != null && group.size() == 1, "the survivor's herd does not have 1 member");
                })
                .thenSucceed();
    }

    /**
     * {@link #deadMemberLeavesItsHerd} beside a herd of three that an earlier test left in the
     * arena to the west ({@link #leaveAHerdInTheWestArena}). Without the clean-up that the herd
     * test does first, its pair joined that herd, and after the kill the survivor's herd kept 4
     * members until the time limit (Task 9). The time limit is that of
     * {@code deadmemberleavesitsherd}.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link LeftoverDinosaurCleanup}).
     */
    public static void deadMemberLeavesItsHerdBesideALeftoverHerd(GameTestHelper helper) {
        LeftoverDinosaurCleanup.require(helper);
        leaveAHerdInTheWestArena(helper);
        deadMemberLeavesItsHerd(helper);
    }

    /**
     * {@link #twentyGallimimusFormOneHerdOfTwenty} beside a herd of three that an earlier test left
     * in the arena to the west ({@link #leaveAHerdInTheWestArena}). Without the clean-up that the
     * herd test does first, 17 of the twenty joined that herd and filled it to 20, so the twenty
     * were not one herd until the time limit (Task 9). The time limit is that of
     * {@code twentygallimimusformoneherdoftwenty}.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link LeftoverDinosaurCleanup}).
     */
    public static void twentyFormOneHerdBesideALeftoverHerd(GameTestHelper helper) {
        LeftoverDinosaurCleanup.require(helper);
        leaveAHerdInTheWestArena(helper);
        twentyGallimimusFormOneHerdOfTwenty(helper);
    }

    /**
     * Puts a herd of {@link #LEFTOVER_HERD_SIZE} Gallimimus where an earlier test on the GameTest
     * grid leaves its animals: the middle of the arena to the west ({@link #WEST_ARENA_MIDDLE}).
     * That spot lies outside the chunks that the test makes tick, so the three never tick; the
     * herd's own join step ({@link JoinGroup}), run once for each, makes them one herd at once. The
     * dinosaurs near the spot go first: a herd with room that an earlier test left there would
     * take the three in. Call it only after {@link LeftoverDinosaurCleanup#require}.
     */
    private static void leaveAHerdInTheWestArena(GameTestHelper helper) {
        removeDinosaursIn(helper.getLevel(),
                new AABB(helper.absolutePos(WEST_ARENA_MIDDLE)).inflate(LEFTOVER_REACH));
        List<Dinosaur> leftover = new ArrayList<>();
        for (int i = 0; i < LEFTOVER_HERD_SIZE; i++) {
            BlockPos pos = WEST_ARENA_MIDDLE.south(i - 1);
            leftover.add(hatch(helper, EntityInit.GALLIMIMUS.get(), pos, 0D));
        }
        ServerLevel level = helper.getLevel();
        for (Dinosaur animal : leftover) {
            new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
        }
        helper.assertTrue(herdOf(leftover) != null,
                "the three left in the arena to the west are not one herd");
    }

    /**
     * On the GameTest server, removes every dinosaur within {@link #LEFTOVER_REACH} of the test's
     * arena. Each herd test calls it first, before it spawns its own animals (Task 9): the
     * GameTest server places the tests of a run 5 blocks apart and leaves each test's animals in
     * the world, and a test's animals join a herd with room that an earlier test left beside the
     * arena. On any other server it removes nothing ({@link LeftoverDinosaurCleanup}): with
     * {@code /test run} in a normal world the animals near the arena are the players' own.
     */
    static void removeLeftoverDinosaurs(GameTestHelper helper) {
        if (!LeftoverDinosaurCleanup.allowedOn(helper.getLevel().getServer().getClass())) {
            return;
        }
        removeDinosaursIn(helper.getLevel(), helper.getBounds().inflate(LEFTOVER_REACH));
    }

    /**
     * Fails the test at once, before it changes anything, when its server is not the GameTest
     * server (the check of {@link SpeciesRecordSwap#allowedOn}). {@link GameTestHelper#setTime}
     * sets the clock of the whole world: with {@code /test run} in a normal world, a jump to a
     * later day gives every dinosaur there a new day and can kill it. Call it as the first
     * statement of a test that sets the clock (this class, {@code DinosaurNeedGameTests},
     * {@code DinosaurSaveGameTests}).
     */
    static void requireClockChangeAllowed(GameTestHelper helper) {
        if (!SpeciesRecordSwap.allowedOn(helper.getLevel().getServer().getClass())) {
            helper.fail(CLOCK_REFUSAL);
        }
    }

    /** Discards every dinosaur in {@code area}: no death, no drops. */
    private static void removeDinosaursIn(ServerLevel level, AABB area) {
        for (Dinosaur dinosaur : level.getEntitiesOfClass(Dinosaur.class, area)) {
            dinosaur.discard();
        }
    }

    /**
     * Spec T4: a pinned grazing herd of 20; no pair stays closer than the hard minimum for more than 20 ticks.
     */
    public static void grazingHerdHoldsHardMinimum(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING_DAY_TIME);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        int[][] close = new int[animals.size()][animals.size()];
        long[] clock = new long[3]; // ticks, pinned ticks, counted ticks
        helper.onEachTick(() -> {
            if (++clock[0] == FLOOR_CHECK_TICK) {
                assertOnFloor(helper, animals);
            }
            DinoGroup group = herdOf(animals);
            if (group == null) {
                return;
            }
            group.pinGraze(true);
            if (clock[1]++ < GRAZE_SETTLE_TICKS) {
                return;
            }
            checkSpacing(helper, animals, close);
            if (++clock[2] >= COUNTED_TICKS) {
                helper.succeed();
            }
        });
    }

    /**
     * Spec T1 and T2: a pinned grazing herd of 20 mostly stands: in 90% of the counted ticks at least 70% of
     * the members move under {@link #STILL_SPEED} (0.01) blocks per tick. On every counted tick no two graze
     * spots are closer than the graze spacing of the members' boxes
     * ({@link #checkSpotSpacing}), and at least half of the followers hold a spot (so the spot check
     * cannot pass with no spots). Counting starts after {@link #STAND_SETTLE_TICKS} of pinned grazing.
     */
    public static void grazingMembersStayPut(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING_DAY_TIME);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        double[][] last = new double[animals.size()][2];
        long[] clock = new long[4]; // ticks, pinned ticks, counted ticks, ticks with enough members standing
        helper.onEachTick(() -> {
            if (++clock[0] == FLOOR_CHECK_TICK) {
                assertOnFloor(helper, animals);
            }
            DinoGroup group = herdOf(animals);
            if (group == null) {
                return;
            }
            group.pinGraze(true);
            int still = 0;
            for (int i = 0; i < animals.size(); i++) {
                Dinosaur animal = animals.get(i);
                double dx = animal.getX() - last[i][0];
                double dz = animal.getZ() - last[i][1];
                if (dx * dx + dz * dz < STILL_SPEED * STILL_SPEED) {
                    still++;
                }
                last[i][0] = animal.getX();
                last[i][1] = animal.getZ();
            }
            if (clock[1]++ < STAND_SETTLE_TICKS) {
                return;
            }
            clock[2]++;
            if (still >= STILL_FRACTION * animals.size()) {
                clock[3]++;
            }
            int holders = checkSpotSpacing(helper, group, animals, GroupManager.leaderOf(group, helper.getLevel()));
            if (holders < MIN_SPOT_HOLDER_FRACTION * (animals.size() - 1)) {
                helper.fail("only " + holders + " of " + (animals.size() - 1) + " followers hold a graze spot");
            }
            if (clock[2] < COUNTED_TICKS) {
                return;
            }
            if (clock[3] < STILL_TICK_FRACTION * clock[2]) {
                helper.fail("enough members stood in only " + clock[3] + " of " + clock[2] + " ticks");
            }
            helper.succeed();
        });
    }

    /**
     * Spec T3 and T6: after {@link #GRAZE_SETTLE_TICKS} of pinned grazing the herd is unpinned, and the leader
     * is ordered to walk 5 blocks toward the herd centre every 100 ticks, 4 times. Unpinned, a leader move that
     * left the herd area would start a journey, so the test fails if the state leaves GRAZE. A real roaming
     * journey cannot start inside the test: the first one is due at least {@code JourneyPolicy.JOURNEY_MIN_TICKS}
     * (2400) ticks after the leader first schedules. Each order must take the leader at least
     * {@link #LEADER_MOVE_MIN_FRACTION} of the 5 blocks away from where it got the order before the next order
     * (the farthest it got, so a graze move back toward the start after the walk does not count against it).
     * <p>
     * No follower that holds a spot changes or loses it before holding it {@link #SPOT_STAY_MIN_TICKS} (the
     * schedule's own minimum stay). Followers without a spot are not checked for changes: random best-of-8
     * sampling cannot always place 19 spots a graze spacing apart inside the 22-wide arena
     * (Review Focus 1). But at least {@link #MIN_SPOT_HOLDER_FRACTION} of the followers must hold a
     * spot on every tick after the moves begin, so the spot check cannot pass with no spots.
     */
    public static void smallLeaderMovesKeepGraze(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING_DAY_TIME);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        double[][] spots = new double[animals.size()][];
        Dinosaur[] ordered = new Dinosaur[1]; // the leader that got the last order
        double[] orderedFrom = new double[3]; // its x and z when it got the order, the farthest it got from there since
        long[] clock = {0L, 0L, -1L, 0L}; // ticks, pinned ticks, tick the leader moves began, leader moves made
        helper.onEachTick(() -> {
            long tick = ++clock[0];
            if (tick == FLOOR_CHECK_TICK) {
                assertOnFloor(helper, animals);
            }
            DinoGroup group = herdOf(animals);
            if (group == null) {
                return;
            }
            boolean movesBegan = clock[2] >= 0;
            group.pinGraze(!movesBegan);
            Dinosaur leader = GroupManager.leaderOf(group, helper.getLevel());
            if (leader == null) {
                return;
            }
            int holders = 0;
            for (int i = 0; i < animals.size(); i++) {
                Dinosaur animal = animals.get(i);
                if (animal == leader) {
                    continue;
                }
                double x = group.spotX(animal.getUUID());
                double z = group.spotZ(animal.getUUID());
                boolean changed = spots[i] != null && (Double.isNaN(x) || spots[i][0] != x || spots[i][1] != z);
                if (changed && movesBegan && tick - spots[i][2] < SPOT_STAY_MIN_TICKS) {
                    helper.fail(Component.literal("a follower changed its graze spot while the leader made small moves"),
                            animal);
                }
                if (Double.isNaN(x)) {
                    spots[i] = null;
                } else {
                    holders++;
                    if (spots[i] == null || changed) {
                        spots[i] = new double[]{x, z, tick};
                    }
                }
            }
            if (movesBegan && holders < MIN_SPOT_HOLDER_FRACTION * (animals.size() - 1)) {
                helper.fail("only " + holders + " of " + (animals.size() - 1) + " followers hold a graze spot");
            }
            if (clock[1]++ < GRAZE_SETTLE_TICKS) {
                return;
            }
            if (clock[2] < 0) {
                clock[2] = tick;
            }
            if (group.state() != HerdState.GRAZE) {
                helper.fail(Component.literal(clock[3] == 0 ? "the herd was not grazing when the leader moves were due"
                        : "a small leader move started a journey"), leader);
            }
            if (clock[3] > 0) {
                trackLeaderWalk(ordered[0], orderedFrom);
            }
            long since = tick - clock[2];
            if (since % LEADER_MOVE_INTERVAL == 0 && clock[3] < LEADER_MOVES) {
                if (clock[3] > 0) {
                    checkLeaderMoved(helper, ordered[0], orderedFrom);
                }
                double direction = leader.getX() > group.centreX() ? -1D : 1D;
                BrainUtil.setMemory(leader, MemoryModuleType.WALK_TARGET, new WalkTarget(
                        new Vec3(leader.getX() + direction * LEADER_MOVE_DISTANCE, leader.getY(), leader.getZ()), LEADER_MOVE_SPEED, 0));
                ordered[0] = leader;
                orderedFrom[0] = leader.getX();
                orderedFrom[1] = leader.getZ();
                orderedFrom[2] = 0D;
                clock[3]++;
            }
            if (clock[3] >= LEADER_MOVES && since >= (LEADER_MOVES + 1L) * LEADER_MOVE_INTERVAL) {
                checkLeaderMoved(helper, ordered[0], orderedFrom);
                helper.succeed();
            }
        });
    }

    /**
     * Spec T5: three animals spawned on one block are all at the hard minimum within 100 ticks of forming a herd.
     * <p>
     * Two deliberate deviations from the spec table ("separate within 5 s"):
     * <ul>
     * <li>The 100 ticks count from the tick the herd forms, not from the spawn. Spacing applies only to herd
     * members ({@code HerdSpacing.applies}), so nothing unstacks the animals before the herd exists, and the
     * time the herd takes to form is not part of T5.</li>
     * <li>A pair counts as apart at {@link #APART_TOLERANCE} under the hard minimum. A separating body stops
     * when it reaches the minimum, and movement and collision can leave the stop a little short of it.</li>
     * </ul>
     */
    public static void stackedMembersSeparate(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING_DAY_TIME);
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            animals.add(hatch(helper, EntityInit.GALLIMIMUS.get(), STACK_POS, 0D));
        }
        long[] clock = {0L, -1L}; // ticks, tick the herd formed
        helper.onEachTick(() -> {
            long tick = ++clock[0];
            if (tick == FLOOR_CHECK_TICK) {
                assertOnFloor(helper, animals);
            }
            if (clock[1] < 0) {
                if (herdOf(animals) != null) {
                    clock[1] = tick;
                }
                return;
            }
            if (allApart(animals)) {
                helper.succeed();
            } else if (tick - clock[1] > SEPARATE_TICKS) {
                helper.fail("stacked members did not reach the hard minimum within " + SEPARATE_TICKS + " ticks of forming a herd");
            }
        });
    }

    /**
     * Spec T4, T6: a journey along the open track to {@link #GOAL}. Passes when the herd grazes again with its
     * centre near the goal and every member within R of it, within {@link #TRAVEL_TICKS} of the start. No pair
     * stays under the hard minimum for more than 20 ticks; no member presses into a wall for over 40 ticks.
     * <p>
     * Limit (class Javadoc): route 51 blocks (cell 3.5, 18.5 to 3 short of the goal); start 90 + walk
     * 51 / 0.088 = 580 + re-issues 3 x 40 = 120 + wait 100 + settle 100 + walk-in (open wedge, tail 30.5
     * behind) (30.5 - 11.2) / 0.198 = 97 + stagger 60; total 1147, x 1.3 = 1491. A full 200-tick wait makes
     * 1247, x 1.3 = 1621, so 1700 (1.48 x the realistic total, 1.36 x with the full wait). The timeout leaves
     * 1500 ticks to form the herd.
     */
    public static void herdTravelsAlongTrail(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        int[][] close = new int[animals.size()][animals.size()];
        boolean[] travelled = new boolean[1];
        runJourney(helper, animals, GOAL, TRAVEL_TICKS,
                "the herd was not together at the goal " + TRAVEL_TICKS + " ticks after the journey started", () -> { },
                (group, sinceStart) -> {
                    checkSpacing(helper, animals, close);
                    return arrivedTogether(helper, group, animals, GOAL, travelled);
                });
    }

    /**
     * Spec T7: a journey through the natural forest to {@link #GOAL} beyond it. Passes when the herd grazes
     * again with its centre near the goal and every member within R of it, within {@link #FOREST_TRAVEL_TICKS}
     * of the start. While the herd travels, no idle follower goes {@link #NO_PROGRESS_TICKS} without progress.
     * On every tick after the start, at most {@link #MAX_FALLBACKS_PER_TICK} followers start a path (seen on
     * their navigation, not on the fallback budget's own count, which the budget caps); no wall press over 40
     * ticks.
     * <p>
     * Limit (class Javadoc): route 51 blocks straight (cell 3.5, 18.5 to 3 short of the goal), x 1.3 for the
     * turns between trunks = 66; start 90 + walk 66 / 0.088 = 750 + re-issues 5 x 40 = 200 + wait 200 + settle
     * 100 + walk-in (single file through the trees, tail 62 behind, x 1.3 for the turns) (62 - 11.2) x 1.3 /
     * 0.198 = 334 + stagger 60; total 1734, x 1.3 = 2254, so 2400 (1.38 x; the forest is the least certain
     * estimate, and the limit is not cut below lead decision 18's 2400). The timeout leaves 1600 ticks to form
     * the herd.
     */
    public static void herdCrossesForest(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        boolean[] travelled = new boolean[1];
        boolean[] pathing = new boolean[animals.size()];
        int[] idleTicks = new int[animals.size()];
        int[] pathStarts = new int[1]; // followers that started a path this tick
        runJourney(helper, animals, GOAL, FOREST_TRAVEL_TICKS,
                "the herd did not cross the forest to the goal within " + FOREST_TRAVEL_TICKS + " ticks",
                () -> {
                    pathStarts[0] = countPathStarts(animals, pathing);
                    countIdleTicks(animals, idleTicks);
                },
                (group, sinceStart) -> {
                    if (group.state() == HerdState.TRAVEL && sinceStart > NO_PROGRESS_TICKS) {
                        checkProgress(helper, animals, idleTicks);
                    }
                    if (pathStarts[0] > MAX_FALLBACKS_PER_TICK) {
                        helper.fail(pathStarts[0] + " followers started a path in one tick (at most " + MAX_FALLBACKS_PER_TICK + ")");
                    }
                    return arrivedTogether(helper, group, animals, GOAL, travelled);
                });
    }

    /**
     * Spec herdPassesCorridor (decision 1: single file where the ground is narrow): a journey to
     * {@link #CORRIDOR_GOAL} through the 3-wide corridor (x 24-43). Passes when every member has been past
     * x {@link #CORRIDOR_END_X} within {@link #CORRIDOR_TICKS} of the start. While the herd travels, no two
     * followers share a target point; no wall press over 40 ticks.
     * <p>
     * Limit (class Javadoc): route 55 blocks (cell 3.5, 3.5 to the corridor mouth: 21.5; corridor: 20; exit to x 57.5:
     * 13.5); start 90 + walk 55 / 0.088 = 625 + re-issues 4 x 40 = 160 + wait 200 + settle 100. At the arrival
     * the tail is 43.5 behind the leader (5 followers in 2 open rows east of the exit, 8 in single file at 3.2
     * through the corridor and 2 blocks either side of it, 6 in 2 open rows west of it, + 1.1 lag), 30 blocks
     * short of x 44: 30 / 0.198 = 152, so 160 with the file ahead of it, + stagger 60; total 1395. Measured
     * (2026-11-30, 8 runs, 6 of them with both GameTest servers running at once): the journey took 1251 to 1857
     * ticks, and one CI run took over 1900; the spread does not follow the load. 1857 x 1.3 = 2414, so 2500
     * (1.79 x the estimate). The timeout leaves 1500 ticks to form the herd.
     */
    public static void herdPassesCorridor(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        boolean[] passed = new boolean[animals.size()];
        runJourney(helper, animals, CORRIDOR_GOAL, CORRIDOR_TICKS,
                "not every member passed the corridor within " + CORRIDOR_TICKS + " ticks", () -> { },
                (group, sinceStart) -> {
                    if (group.state() == HerdState.TRAVEL) {
                        checkDistinctTargets(helper, group, animals);
                    }
                    return allPassed(helper, animals, passed, CORRIDOR_END_X);
                });
    }

    /**
     * Spec T8: no member ever enters a gap its clearance box does not fit. The wall at x 30-31 has a trapdoor
     * gap (z 3-7, {@link #TRAPDOOR_GAP_HEIGHT} = 2.8125 high under closed top-half trapdoors), a slab gap
     * (z 10-14, {@link #SLAB_GAP_HEIGHT} = 2.5 high) and an open passage (z 17-21). The trapdoor gap is the
     * tested case: the Gallimimus hitbox (2.6 tall) fits it, and only the clearance box (3.0 tall) forbids it.
     * The slab gap is a control: it is lower than the hitbox, so collision alone keeps a body out. The test
     * checks both gaps on every tick. Vanilla pathing checks 3 blocks of height for a 2.6-tall mob and may
     * count a closed trapdoor as passable, so a vanilla path (the leader's journey walk, a fallback path) can
     * plan through the trapdoor gap; the guard must then stop the body at it.
     * <p>
     * The journey goes through the open passage to {@link #LOWGAP_GOAL}, just east of the wall behind the
     * trapdoor gap. The herd area (R about 11.2 for 20) then covers the gap and ground west of the wall, which
     * a graze spot can reach only through the trapdoor gap. So the graze reach check must reject such spots,
     * and steering near the gap must refuse it. Passes when every member has been past x {@link #WALL_END_X}
     * and the herd grazes together at the goal ({@link #arrivedTogether}) within {@link #LOWGAP_TICKS} of the
     * start, and then stays in GRAZE for {@link #GRAZE_SETTLE_TICKS} (pinned from the arrival, so a roaming
     * journey cannot start in the meantime); no wall press over 40 ticks.
     * <p>
     * Limit (class Javadoc): route 45 blocks (cell 3.5, 3.5 to the passage 30.5, 19: 31.1; on to 3 short of
     * the goal: 13.8); start 90 + walk 45 / 0.088 = 511 + re-issues 3 x 40 = 120 + wait 100 (open ground; the
     * passage is 2 blocks long) + settle 100 + walk-in (wedge about 32 deep, tail 33 behind along the trail,
     * back through the passage) (33 - 11.2) / 0.198 = 110, + 60 to find it stuck at the wall and get a fallback
     * path = 170 + stagger 60; total 1151, x 1.3 = 1496. A full 200-tick wait makes 1251, x 1.3 = 1626, so
     * 1700 (1.48 x the realistic total, 1.36 x with the full wait). The timeout leaves 1500 ticks to form the
     * herd (after the limit and the 300 ticks of grazing).
     */
    public static void memberNeverEntersLowGap(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        boolean[] passed = new boolean[animals.size()];
        boolean[] travelled = new boolean[1];
        long[] arrived = {-1L}; // ticks after the start when all were past the wall and together at the goal
        AABB trapdoorGap = new AABB(helper.absoluteVec(new Vec3(30D, FLOOR_Y, 3D)),
                helper.absoluteVec(new Vec3(32D, FLOOR_Y + TRAPDOOR_GAP_HEIGHT, 8D)));
        AABB slabGap = new AABB(helper.absoluteVec(new Vec3(30D, FLOOR_Y, 10D)),
                helper.absoluteVec(new Vec3(32D, FLOOR_Y + SLAB_GAP_HEIGHT, 15D)));
        int limitTicks = LOWGAP_TICKS + GRAZE_SETTLE_TICKS;
        runJourney(helper, animals, LOWGAP_GOAL, limitTicks,
                "the herd did not pass the wall and graze " + GRAZE_SETTLE_TICKS + " ticks at the goal within " + limitTicks + " ticks",
                () -> {
                    for (Dinosaur animal : animals) {
                        if (animal.getBoundingBox().intersects(trapdoorGap) || animal.getBoundingBox().intersects(slabGap)) {
                            helper.fail(Component.literal("a herd member entered a gap lower than its clearance box"),
                                    animal);
                        }
                    }
                },
                (group, sinceStart) -> {
                    if (arrived[0] < 0) {
                        boolean allPast = allPassed(helper, animals, passed, WALL_END_X);
                        if (arrivedTogether(helper, group, animals, LOWGAP_GOAL, travelled) && allPast) {
                            arrived[0] = sinceStart;
                            // Pinned from here: a spontaneous roaming journey must not break the GRAZE hold.
                            group.pinGraze(true);
                        } else if (sinceStart > LOWGAP_TICKS) {
                            helper.fail("the herd was not past the wall and together at the goal within " + LOWGAP_TICKS + " ticks");
                        }
                        return false;
                    }
                    if (group.state() != HerdState.GRAZE) {
                        helper.fail("the herd left GRAZE next to the trapdoor gap");
                    }
                    return sinceStart - arrived[0] >= GRAZE_SETTLE_TICKS;
                });
    }

    /**
     * Review Focus 1 of the previous plan: travelling beside water, nobody walks into it. A journey along the
     * channel (z 12-14) to {@link #SHORE_GOAL}. Passes when the herd grazes again with its centre near the goal
     * and every member within R of it, within {@link #SHORE_TICKS} of the start. No member is ever in water;
     * no wall press over 40 ticks.
     * <p>
     * Limit (class Javadoc): route 52 blocks (cell 3.5, 18.5 round the channel's west end at 23.5, 11: 21.4;
     * on to 3 short of the goal: 30.3); start 90 + walk 52 / 0.088 = 591 + re-issues 3 x 40 = 120 + wait 200 +
     * settle 100 + walk-in (the deepest wedge, single file beside the channel, tail 62 behind) (62 - 11.2) /
     * 0.198 = 257 + stagger 60; total 1418, x 1.3 = 1843. The limit is 2000 (1.41 x): it was sized on the 1.20.1
     * law, 2 % slower, where the walk took one re-issue more. The timeout leaves 1400 ticks to form the herd.
     */
    public static void herdSkirtsWater(GameTestHelper helper) {
        requireClockChangeAllowed(helper);
        removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals = hatchTwenty(helper, 3);
        boolean[] travelled = new boolean[1];
        runJourney(helper, animals, SHORE_GOAL, SHORE_TICKS,
                "the herd was not together at the goal " + SHORE_TICKS + " ticks after the journey started",
                () -> {
                    for (Dinosaur animal : animals) {
                        if (animal.isInWater()) {
                            helper.fail(Component.literal("a herd member walked into the water"), animal);
                        }
                    }
                },
                (group, sinceStart) -> arrivedTogether(helper, group, animals, SHORE_GOAL, travelled));
    }

    /**
     * D-g (Review Focus 8, P10): the scale switch {@code size.use_scale_attribute} decides how a dinosaur's size
     * follows its growth stage. With the switch on (the default), the {@code SCALE} attribute holds
     * {@code Dinosaur.scaleFactor} and the box is the species' corrected box times that factor; a baby is a
     * quarter of its adult size. With the switch off, the attribute stays at 1 and the box is the 1.20.1 box:
     * the entity type's size, halved for a baby by {@code getAgeScale()} (ruling P9). Every expected value is a
     * relation against the species values ({@code adultScaleOffset()}, {@code correctedBaseBox()}, the type's
     * size), never a table number. The {@code SIZE} gene is 0, so the factor is the species' offset alone.
     * <p>
     * Steps, {@link #SCALE_SETTLE_TICKS} apart: an adult with the switch on; the same animal as a baby; the
     * switch off and a second adult; that one as a baby. The test changes the switch, so it runs in its own
     * environment, {@code projectnublar:scale_switch}, where no other test spawns animals. The switch goes back
     * to {@code true}, the default (lead, 2026-10-27), on every exit: after the last step, when a step or the
     * set-up fails ({@link #restoringScaleSwitch}), and one tick before the 100-tick limit.
     */
    public static void scaleFollowsGrowthStage(GameTestHelper helper) {
        NublarConfig.USE_SCALE_ATTRIBUTE.set(true);
        helper.runBeforeTestEnd(() -> NublarConfig.USE_SCALE_ATTRIBUTE.set(true));
        restoringScaleSwitch(() -> {
            Dinosaur scaled = sizeZeroTyrannosaurus(helper, SCALE_ON_POS);
            float[] adult = new float[2]; // width, height
            Dinosaur[] unscaled = new Dinosaur[1];
            helper.startSequence()
                    .thenExecuteAfter(SCALE_SETTLE_TICKS, restoringScaleSwitch(() -> {
                        checkScaledAdult(helper, scaled);
                        adult[0] = scaled.getBbWidth();
                        adult[1] = scaled.getBbHeight();
                        scaled.setBaby(true);
                    }))
                    .thenExecuteAfter(SCALE_SETTLE_TICKS, restoringScaleSwitch(() -> {
                        checkScaledBaby(helper, scaled, adult[0], adult[1]);
                        NublarConfig.USE_SCALE_ATTRIBUTE.set(false);
                        unscaled[0] = sizeZeroTyrannosaurus(helper, SCALE_OFF_POS);
                    }))
                    .thenExecuteAfter(SCALE_SETTLE_TICKS, restoringScaleSwitch(() -> {
                        checkUnscaled(helper, unscaled[0], "adult");
                        unscaled[0].setBaby(true);
                    }))
                    .thenExecuteAfter(SCALE_SETTLE_TICKS, restoringScaleSwitch(() -> {
                        assertNear(helper, unscaled[0].getAgeScale(), VANILLA_BABY_AGE_SCALE,
                                SCALE_TOLERANCE, "the baby's age scale (switch off)");
                        checkUnscaled(helper, unscaled[0], "baby");
                        NublarConfig.USE_SCALE_ATTRIBUTE.set(true);
                    }))
                    .thenSucceed();
        }).run();
    }

    /** Switch on, adult: the attribute is the stage-4 factor and the box the corrected box times it. */
    private static void checkScaledAdult(GameTestHelper helper, Dinosaur animal) {
        double factor =
                Dinosaur.scaleFactor(GENE_ZERO_SIZE_FACTOR, ADULT_STAGE, animal.adultScaleOffset());
        assertNear(helper, animal.getAttribute(Attributes.SCALE).getBaseValue(), factor, SCALE_TOLERANCE,
                "the adult's scale attribute (switch on)");
        EntityDimensions box = animal.correctedBaseBox();
        assertNear(helper, animal.getBbWidth(), box.width() * factor, BOX_TOLERANCE,
                "the adult's width (switch on)");
        assertNear(helper, animal.getBbHeight(), box.height() * factor, BOX_TOLERANCE,
                "the adult's height (switch on)");
    }

    /** Switch on, baby: a quarter of the adult box, and the attribute is the stage-1 factor. */
    private static void checkScaledBaby(GameTestHelper helper, Dinosaur animal, float adultWidth,
                                        float adultHeight) {
        assertNear(helper, animal.getBbWidth(), BABY_SIZE_FRACTION * adultWidth, BOX_TOLERANCE,
                "the baby's width (switch on)");
        assertNear(helper, animal.getBbHeight(), BABY_SIZE_FRACTION * adultHeight, BOX_TOLERANCE,
                "the baby's height (switch on)");
        assertNear(helper, animal.getAttribute(Attributes.SCALE).getBaseValue(),
                Dinosaur.scaleFactor(GENE_ZERO_SIZE_FACTOR, BABY_STAGE, animal.adultScaleOffset()),
                SCALE_TOLERANCE, "the baby's scale attribute (switch on)");
    }

    /** Switch off: the attribute stays 1 and the box is the type's size times vanilla's age scale. */
    private static void checkUnscaled(GameTestHelper helper, Dinosaur animal, String stage) {
        assertNear(helper, animal.getAttribute(Attributes.SCALE).getBaseValue(), 1D, SCALE_TOLERANCE,
                "the " + stage + "'s scale attribute (switch off)");
        EntityDimensions box = animal.getType().getDimensions();
        assertNear(helper, animal.getBbWidth(), box.width() * animal.getAgeScale(), BOX_TOLERANCE,
                "the " + stage + "'s width (switch off)");
        assertNear(helper, animal.getBbHeight(), box.height() * animal.getAgeScale(), BOX_TOLERANCE,
                "the " + stage + "'s height (switch off)");
    }

    /**
     * Wraps a scale-test step: when it throws (a failed assertion ends the test), the scale switch goes back
     * to its default first, so a failed run does not leave it off for the tests after it.
     */
    private static Runnable restoringScaleSwitch(Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                NublarConfig.USE_SCALE_ATTRIBUTE.set(true);
                throw e;
            }
        };
    }

    /** An adult T. rex hatched like the herd animals ({@link #hatch}), with its {@code SIZE} gene set to 0. */
    private static Dinosaur sizeZeroTyrannosaurus(GameTestHelper helper, BlockPos pos) {
        Dinosaur animal = hatch(helper, EntityInit.TYRANNOSAURUS_REX.get(), pos, 0D);
        DinoData data = animal.getDinoData().copy();
        data.setGeneValue(GeneInit.SIZE.get(), 0D);
        animal.setDinoData(data);
        return animal;
    }

    private static void assertNear(GameTestHelper helper, double actual, double expected, double tolerance,
                                   String what) {
        helper.assertTrue(Math.abs(actual - expected) <= tolerance,
                what + " is " + actual + ", expected " + expected);
    }

    /** Twenty adult Gallimimus on a 5 x 4 grid at the start of a track (x 3-19, z firstZ to firstZ + 15). */
    private static List<Dinosaur> hatchTwenty(GameTestHelper helper, int firstZ) {
        List<Dinosaur> animals = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 5; column++) {
                animals.add(hatch(helper, EntityInit.GALLIMIMUS.get(), new BlockPos(3 + 4 * column, FLOOR_Y, firstZ + 5 * row), 0D));
            }
        }
        return animals;
    }

    /**
     * The herd of all the animals if they form exactly one herd of their number, else {@code null}. The herd
     * found gets area scale 1 ({@link DinoGroup#setAreaScale}; playtest fix P9): the 64 x 24 arenas and every
     * derived number in these tests (R = 11.2 for 20, R - 1, R + 2, the limits) were sized for that radius,
     * and the default scale (R 27.4 for 20 Gallimimus, 54.9 across; fix P11) does not fit a 22-wide track. Every test
     * gets the herd through here before it pins, moves or starts a journey, so the scale is set first.
     */
    static @Nullable DinoGroup herdOf(List<Dinosaur> animals) {
        DinoGroup group = GroupManager.groupOf(animals.get(0));
        if (group == null || group.size() != animals.size()) {
            return null;
        }
        for (Dinosaur animal : animals) {
            if (GroupManager.groupOf(animal) != group) {
                return null;
            }
        }
        group.setAreaScale(ARENA_AREA_SCALE);
        return group;
    }

    /** Spec: each test first checks that every animal stands on the arena floor. */
    private static void assertOnFloor(GameTestHelper helper, List<Dinosaur> animals) {
        for (Dinosaur animal : animals) {
            if (helper.relativeVec(animal.position()).y < FLOOR_Y - FLOOR_TOLERANCE) {
                helper.fail(Component.literal("spawned below the floor"), animal);
            }
        }
    }

    /**
     * Counts, per pair, the ticks in a row closer than the hard minimum; fails past {@link #CLOSE_TICKS_LIMIT}.
     * A pair with a member that ghosts through its herd mates on a fallback path, or just did
     * ({@link HerdMoveControl#ghostExempt}), is allowed inside the minimum (lead decision, playtest 2 fix P8b)
     * and its count starts over.
     */
    private static void checkSpacing(GameTestHelper helper, List<Dinosaur> animals, int[][] close) {
        for (int i = 0; i < animals.size(); i++) {
            for (int j = i + 1; j < animals.size(); j++) {
                Dinosaur a = animals.get(i);
                Dinosaur b = animals.get(j);
                if (ghostExempt(a) || ghostExempt(b)) {
                    close[i][j] = 0;
                    continue;
                }
                close[i][j] = horizontalDistance(a, b) < HerdSpacing.hardMinimumOf(a, b) ? close[i][j] + 1 : 0;
                if (close[i][j] > CLOSE_TICKS_LIMIT) {
                    helper.fail(Component.literal("two herd members stayed closer than the hard minimum for over "
                            + CLOSE_TICKS_LIMIT + " ticks"), a);
                }
            }
        }
    }

    /**
     * Fails if two reserved graze spots (the leader's included) are closer than the graze spacing
     * (spec T2). The spacing comes from the members' boxes by the herd's own rule
     * ({@link HerdSpacing#grazeSpacingOf}), so it follows the scale switch. A member picks its spot
     * at its own spacing from every other spot, so a pair must keep the smaller of its two spacings.
     *
     * @return the number of followers (animals other than {@code leader}) that hold a spot
     */
    private static int checkSpotSpacing(GameTestHelper helper, DinoGroup group, List<Dinosaur> animals,
                                        @Nullable Dinosaur leader) {
        int holders = 0;
        for (int i = 0; i < animals.size(); i++) {
            double ax = group.spotX(animals.get(i).getUUID());
            if (Double.isNaN(ax)) {
                continue;
            }
            if (animals.get(i) != leader) {
                holders++;
            }
            double az = group.spotZ(animals.get(i).getUUID());
            double spacingA = HerdSpacing.grazeSpacingOf(animals.get(i));
            for (int j = i + 1; j < animals.size(); j++) {
                double bx = group.spotX(animals.get(j).getUUID());
                if (Double.isNaN(bx)) {
                    continue;
                }
                double dx = ax - bx;
                double dz = az - group.spotZ(animals.get(j).getUUID());
                double spacing = Math.min(spacingA, HerdSpacing.grazeSpacingOf(animals.get(j)));
                if (dx * dx + dz * dz < spacing * spacing - 1.0E-6D) {
                    helper.fail(Component.literal("two graze spots are closer than the graze spacing"), animals.get(i));
                }
            }
        }
        return holders;
    }

    /**
     * Records in {@code orderedFrom[2]} the farthest {@code leader} has been from where it got its order
     * ({@code orderedFrom[0]}, {@code orderedFrom[1]}). A graze move back toward the start after the ordered
     * walk then does not undo the walk.
     */
    private static void trackLeaderWalk(Dinosaur leader, double[] orderedFrom) {
        double dx = leader.getX() - orderedFrom[0];
        double dz = leader.getZ() - orderedFrom[1];
        orderedFrom[2] = Math.max(orderedFrom[2], Math.sqrt(dx * dx + dz * dz));
    }

    /**
     * Fails if {@code leader} never got {@link #LEADER_MOVE_MIN_FRACTION} of its ordered move away from where
     * it got the order (the farthest distance that {@link #trackLeaderWalk} recorded).
     */
    private static void checkLeaderMoved(GameTestHelper helper, Dinosaur leader, double[] orderedFrom) {
        double walked = orderedFrom[2];
        if (walked < LEADER_MOVE_MIN_FRACTION * LEADER_MOVE_DISTANCE) {
            helper.fail(Component.literal("the leader walked only " + walked + " of its ordered " + LEADER_MOVE_DISTANCE
                    + " blocks"), leader);
        }
    }

    /** Every pair is at the hard minimum or more (within {@link #APART_TOLERANCE}); ghosting pairs ({@link #ghostExempt}) are skipped. */
    private static boolean allApart(List<Dinosaur> animals) {
        for (int i = 0; i < animals.size(); i++) {
            for (int j = i + 1; j < animals.size(); j++) {
                Dinosaur a = animals.get(i);
                Dinosaur b = animals.get(j);
                if (ghostExempt(a) || ghostExempt(b)) {
                    continue;
                }
                if (horizontalDistance(a, b) < HerdSpacing.hardMinimumOf(a, b) - APART_TOLERANCE) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether the animal ghosts through herd mates on a fallback path, or did within the grace ({@link HerdMoveControl#ghostExempt}). */
    private static boolean ghostExempt(Dinosaur animal) {
        return animal.getMoveControl() instanceof HerdMoveControl control && control.ghostExempt();
    }

    /**
     * Morning day time for the travel tests and the graze and stand tests: each runs at most 4000 ticks, so it ends
     * before the Gallimimus sleep window (day time 16000). In the window a grazing herd lies down (Task 42) and a
     * roaming leader lies down (P13a ruling Q2), so the herd would neither graze nor walk.
     */
    private static final long MORNING_DAY_TIME = 1000L;

    /** The part of a travel test that differs per test: its own checks and its pass condition. */
    @FunctionalInterface
    private interface JourneyCheck {
        /**
         * Runs on every tick after the journey started, after the shared wall check. Fails the test through
         * {@code helper.fail} if one of the test's rules breaks.
         *
         * @param sinceStart ticks since the journey started
         * @return {@code true} when the test's pass condition holds
         */
        boolean passed(DinoGroup group, long sinceStart);
    }

    /**
     * The shared run of a travel test. On every tick: checks the floor at {@link #FLOOR_CHECK_TICK} and runs
     * {@code everyTick}. Once the animals form one herd, starts a roaming journey to {@code goal}. On each
     * later tick: checks the walls ({@link #checkWalls}), also while the herd is split; then, while the
     * animals are one herd, runs {@code check}. Succeeds when {@code check} passes; fails with {@code failure}
     * if it has not passed {@code limitTicks} after the journey started (a split herd included). The day time is
     * set to {@link #MORNING_DAY_TIME} at the start (P13a fix round 1): in its sleep window the leader lies down until
     * the window ends and the journey pauses (ruling Q2), which would time the test out.
     */
    private static void runJourney(GameTestHelper helper, List<Dinosaur> animals, BlockPos goal, int limitTicks,
                                   String failure, Runnable everyTick, JourneyCheck check) {
        helper.setTime(MORNING_DAY_TIME);
        long[] clock = {0L, -1L}; // ticks, tick the journey started
        helper.onEachTick(() -> {
            long tick = ++clock[0];
            if (tick == FLOOR_CHECK_TICK) {
                assertOnFloor(helper, animals);
            }
            everyTick.run();
            DinoGroup group = herdOf(animals);
            if (clock[1] < 0) {
                if (group != null) {
                    startJourney(helper, group, goal);
                    clock[1] = tick;
                }
                return;
            }
            checkWalls(helper, animals);
            if (group != null && check.passed(group, tick - clock[1])) {
                helper.succeed();
            } else if (tick - clock[1] > limitTicks) {
                helper.fail(failure);
            }
        });
    }

    /**
     * Starts a roaming journey of the herd's leader to the goal block's bottom centre. The goal has a height, so
     * the leader walks to it directly, as before playtest fix P11; legs ({@code JourneyPolicy.chooseLeg}) are
     * only for far targets with no height, which these tests do not use.
     */
    private static void startJourney(GameTestHelper helper, DinoGroup group, BlockPos goal) {
        Dinosaur leader = GroupManager.leaderOf(group, helper.getLevel());
        if (leader == null || !LeaderJourney.beginRoam(leader, helper.absoluteVec(Vec3.atBottomCenterOf(goal)))) {
            helper.fail("the herd leader could not start a journey");
        }
    }

    /** Lead feedback: no member presses into a wall or trunk for more than {@link #WALL_PRESS_TICKS}. */
    private static void checkWalls(GameTestHelper helper, List<Dinosaur> animals) {
        for (Dinosaur animal : animals) {
            if (animal.getMoveControl() instanceof HerdMoveControl control && control.wallBlockedTicks() > WALL_PRESS_TICKS) {
                helper.fail(Component.literal("a herd member pressed into a wall or trunk for over " + WALL_PRESS_TICKS
                        + " ticks"), animal);
            }
        }
    }

    /**
     * Spec herdCrossesForest: every idle follower made progress (or waited on purpose) within the last 100
     * ticks. Checks only a follower idle for at least {@link #PROGRESS_IDLE_TICKS} ticks in a row
     * ({@link #countIdleTicks}): one that just finished eating or resting keeps a stale progress tick until
     * FollowFormation runs again.
     */
    private static void checkProgress(GameTestHelper helper, List<Dinosaur> animals, int[] idleTicks) {
        long now = helper.getLevel().getGameTime();
        for (int i = 0; i < animals.size(); i++) {
            Dinosaur animal = animals.get(i);
            if (animal.isGroupLeader() || idleTicks[i] < PROGRESS_IDLE_TICKS
                    || !(animal.getMoveControl() instanceof HerdMoveControl control)) {
                continue;
            }
            if (now - control.lastProgressTick() > NO_PROGRESS_TICKS) {
                helper.fail(Component.literal("a herd member made no progress for " + NO_PROGRESS_TICKS + " ticks"),
                        animal);
            }
        }
    }

    /** Counts, per animal, the ticks in a row it has been idle ({@code Dinosaur.isIdle}). Call once per tick. */
    private static void countIdleTicks(List<Dinosaur> animals, int[] idleTicks) {
        for (int i = 0; i < animals.size(); i++) {
            idleTicks[i] = animals.get(i).isIdle() ? idleTicks[i] + 1 : 0;
        }
    }

    /**
     * Spec herdCrossesForest: the followers (not the leader) whose navigation started a path since the last
     * call, seen as {@code isInProgress} going from false to true. Call once per tick; updates {@code pathing}.
     */
    private static int countPathStarts(List<Dinosaur> animals, boolean[] pathing) {
        int starts = 0;
        for (int i = 0; i < animals.size(); i++) {
            Dinosaur animal = animals.get(i);
            boolean now = animal.getNavigation().isInProgress();
            if (now && !pathing[i] && !animal.isGroupLeader()) {
                starts++;
            }
            pathing[i] = now;
        }
        return starts;
    }

    /** Spec herdPassesCorridor: no two followers share a target point (arc and lane offset). */
    private static void checkDistinctTargets(GameTestHelper helper, DinoGroup group, List<Dinosaur> animals) {
        for (int i = 0; i < animals.size(); i++) {
            double arc = group.targetArcOf(animals.get(i).getUUID());
            if (Double.isNaN(arc)) {
                continue;
            }
            double offset = group.laneOffsetOf(animals.get(i).getUUID());
            for (int j = i + 1; j < animals.size(); j++) {
                double otherArc = group.targetArcOf(animals.get(j).getUUID());
                if (!Double.isNaN(otherArc) && Math.abs(arc - otherArc) < SAME_TARGET
                        && Math.abs(offset - group.laneOffsetOf(animals.get(j).getUUID())) < SAME_TARGET) {
                    helper.fail(Component.literal("two followers share a target point"), animals.get(i));
                }
            }
        }
    }

    /**
     * Pass condition of a journey that ends in GRAZE: the herd travelled, grazes again, its centre lies near
     * {@code goal} ({@link #centreNearGoal}) and every member is within R of the centre. A journey that ends
     * early (a partial path, a walk that was not re-issued) cannot pass.
     *
     * @param travelled set here once the herd is seen in TRAVEL
     */
    private static boolean arrivedTogether(GameTestHelper helper, DinoGroup group, List<Dinosaur> animals,
                                           BlockPos goal, boolean[] travelled) {
        travelled[0] |= group.state() == HerdState.TRAVEL;
        return travelled[0] && group.state() == HerdState.GRAZE && centreNearGoal(helper, group, goal)
                && allWithinHerdArea(group, animals);
    }

    /** Marks each member that is beyond relative x {@code endX}; {@code true} once every member has been. */
    private static boolean allPassed(GameTestHelper helper, List<Dinosaur> animals, boolean[] passed, double endX) {
        boolean all = true;
        for (int i = 0; i < animals.size(); i++) {
            passed[i] |= helper.relativeVec(animals.get(i).position()).x > endX;
            all &= passed[i];
        }
        return all;
    }

    /** The herd centre lies within {@link #GOAL_TOLERANCE} of the goal: the leader arrived there and the area recentred on it. */
    private static boolean centreNearGoal(GameTestHelper helper, DinoGroup group, BlockPos goal) {
        Vec3 centre = helper.relativeVec(new Vec3(group.centreX(), 0D, group.centreZ()));
        double dx = centre.x - (goal.getX() + 0.5D);
        double dz = centre.z - (goal.getZ() + 0.5D);
        return dx * dx + dz * dz <= GOAL_TOLERANCE * GOAL_TOLERANCE;
    }

    /** Every member within the herd radius of the herd's centre. */
    private static boolean allWithinHerdArea(DinoGroup group, List<Dinosaur> animals) {
        double radius = HerdSpacing.herdRadius(group, animals.get(0));
        for (Dinosaur animal : animals) {
            double dx = animal.getX() - group.centreX();
            double dz = animal.getZ() - group.centreZ();
            if (dx * dx + dz * dz > radius * radius) {
                return false;
            }
        }
        return true;
    }

    private static double horizontalDistance(Dinosaur a, Dinosaur b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    /**
     * Spawns an adult the way {@code IncubatedEggItem} hatches one: genetics, then its starting
     * need bars, full hunger and thirst and stamina at the species' {@code energy}. Its first
     * server tick applies its species stats and keeps those bars.
     */
    private static Dinosaur hatch(GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos,
                                  double aggressionGene) {
        Dinosaur dinosaur = helper.spawn(type, pos);
        DinoData data = new DinoData();
        data.setBaseDino(type);
        data.setBasePercentage(100D);
        data.setGeneValue(GeneInit.GENDER.get(), 1D);
        data.setGeneValue(GeneInit.AGGRESSION.get(), aggressionGene);
        dinosaur.setDinoData(data);
        float energy = (float) dinosaur.getSpeciesData().stats().energy();
        dinosaur.setStartingNeeds(FULL_BAR, FULL_BAR, energy);
        return dinosaur;
    }

    /**
     * A dinosaur spawned through its entity type alone, as {@code /summon} does, takes the stats of
     * its species file on its first server tick and starts at full health (engineering backlog
     * M0.B00 "Species data"). The expected maximum health is the {@code max_health} of each
     * shipped species file. The test reads the loaded records, so it runs in an environment of
     * its own, apart from the tests that replace them.
     */
    public static void summonedDinosaurTakesSpeciesStats(GameTestHelper helper) {
        List<ExpectedMaxHealth> expected = List.of(
                new ExpectedMaxHealth(EntityInit.TYRANNOSAURUS_REX.get(), 155D),
                new ExpectedMaxHealth(EntityInit.VELOCIRAPTOR.get(), 35D),
                new ExpectedMaxHealth(EntityInit.DILOPHOSAURUS.get(), 40D),
                new ExpectedMaxHealth(EntityInit.GALLIMIMUS.get(), 40D),
                new ExpectedMaxHealth(EntityInit.TRICERATOPS.get(), 140D),
                new ExpectedMaxHealth(EntityInit.BRACHIOSAURUS.get(), 300D));
        List<Dinosaur> animals = new ArrayList<>(expected.size());
        for (int i = 0; i < expected.size(); i++) {
            // Two rows of three, 8 blocks apart in the 24 x 24 arena.
            BlockPos pos = new BlockPos(4 + 8 * (i % 3), FLOOR_Y, 6 + 12 * (i / 3));
            animals.add(helper.spawn(expected.get(i).type(), pos));
        }

        helper.startSequence()
                .thenExecuteAfter(SPECIES_SETTLE_TICKS, () -> {
                    for (int i = 0; i < expected.size(); i++) {
                        Dinosaur animal = animals.get(i);
                        String name = EntityType.getKey(animal.getType()).getPath();
                        assertNear(helper, animal.getMaxHealth(), expected.get(i).maxHealth(),
                                HEALTH_TOLERANCE, "the " + name + "'s max health");
                        assertNear(helper, animal.getHealth(), animal.getMaxHealth(),
                                HEALTH_TOLERANCE, "the new " + name + "'s health");
                    }
                })
                .thenSucceed();
    }

    /**
     * A dinosaur spawned from an item that carries entity data (a spawn egg: every 26.2 spawn egg
     * has {@code ENTITY_DATA}) starts at full health. Vanilla saves the fresh animal, merges the
     * item's data in and loads the result, so the animal is loaded with the default health 20;
     * its first tick must still raise it to the species maximum. The item is a plain stick with
     * the component: the mod has no spawn egg yet, and {@code SpawnEggItem} spawns through the
     * same {@code EntityType.spawn} call.
     */
    public static void spawnEggDinosaurStartsAtFullHealth(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        ItemStack egg = new ItemStack(Items.STICK);
        egg.set(DataComponents.ENTITY_DATA, TypedEntityData.of(type, new CompoundTag()));
        Dinosaur animal = type.spawn(helper.getLevel(), egg, null, helper.absolutePos(SPECIES_POS),
                EntitySpawnReason.SPAWN_ITEM_USE, false, false);
        helper.assertTrue(animal != null, "the item spawned no Velociraptor");

        helper.startSequence()
                .thenExecuteAfter(SPECIES_SETTLE_TICKS, () -> assertNear(helper, animal.getHealth(),
                        animal.getMaxHealth(), HEALTH_TOLERANCE, "the spawn-egg animal's health"))
                .thenSucceed();
    }

    /**
     * A dinosaur loaded from saved data with {@code Health} 10 keeps that health, and its saved
     * stamina 300 is cut to the species' {@code energy}, the new maximum; its hunger and thirst,
     * which the data does not hold, start full. One loaded without a saved health starts at full
     * health. A health of 30, above vanilla's default maximum of 20, stays 30; a health of 500
     * becomes the Velociraptor's maximum, 35. A starving animal whose data holds every bar keeps
     * them, its hunger at 0 too. All go through the vanilla load path
     * ({@code EntityType.loadEntityRecursive}), as a chunk load or {@code /summon} with data does.
     */
    public static void loadedDinosaurKeepsItsSavedHealth(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        CompoundTag saved = new CompoundTag();
        saved.putFloat(LivingEntity.TAG_HEALTH, SAVED_HEALTH);
        saved.putFloat(STAMINA_BAR_KEY, SAVED_STAMINA);
        Dinosaur loaded = loadDinosaur(helper, type, saved, SAVED_HEALTH_POS);
        Dinosaur unsaved = loadDinosaur(helper, type, new CompoundTag(), NO_SAVED_HEALTH_POS);
        Dinosaur given = loadDinosaur(helper, type, healthOnly(GIVEN_HEALTH), GIVEN_HEALTH_POS);
        Dinosaur overMax = loadDinosaur(helper, type, healthOnly(OVER_MAX_HEALTH),
                OVER_MAX_HEALTH_POS);
        CompoundTag starvingData = healthOnly(SAVED_HEALTH);
        starvingData.putFloat(HUNGER_BAR_KEY, 0F);
        starvingData.putFloat(THIRST_BAR_KEY, STARVING_THIRST);
        starvingData.putFloat(STAMINA_BAR_KEY, FULL_BAR);
        Dinosaur starving = loadDinosaur(helper, type, starvingData, STARVING_POS);
        double energy = SpeciesRegistry.get(type).stats().energy();

        helper.startSequence()
                .thenExecuteAfter(SPECIES_SETTLE_TICKS, () -> {
                    assertNear(helper, loaded.getHealth(), SAVED_HEALTH, HEALTH_TOLERANCE,
                            "the loaded animal's health");
                    assertNear(helper, DinoNeedsUtils.getCurrentStamina(loaded), energy,
                            HEALTH_TOLERANCE, "the loaded animal's stamina");
                    checkFilled(helper, loaded, "the loaded animal");
                    assertNear(helper, unsaved.getHealth(), unsaved.getMaxHealth(),
                            HEALTH_TOLERANCE, "the health of an animal loaded without one");
                    assertNear(helper, given.getHealth(), GIVEN_HEALTH, HEALTH_TOLERANCE,
                            "the health given above vanilla's default maximum");
                    // The file's value, not getMaxHealth(): a wrong maximum must fail here.
                    assertNear(helper, overMax.getHealth(), VELOCIRAPTOR_MAX_HEALTH,
                            HEALTH_TOLERANCE, "the health given above the species maximum");
                    helper.assertTrue(DinoNeedsUtils.getCurrentHunger(starving) == 0F,
                            "the saved hunger of 0 was filled");
                    helper.assertTrue(DinoNeedsUtils.getCurrentThirst(starving) <= STARVING_THIRST,
                            "the saved thirst was filled");
                })
                .thenSucceed();
    }

    /** Saved data that holds only a health. */
    private static CompoundTag healthOnly(float health) {
        CompoundTag data = new CompoundTag();
        data.putFloat(LivingEntity.TAG_HEALTH, health);
        return data;
    }

    /** The hunger and thirst bars, which the animal's data did not hold, were filled. */
    private static void checkFilled(GameTestHelper helper, Dinosaur animal, String who) {
        float hunger = DinoNeedsUtils.getCurrentHunger(animal);
        float thirst = DinoNeedsUtils.getCurrentThirst(animal);
        helper.assertTrue(hunger >= DinoNeedsUtils.getMaxHunger(animal) * FILLED_FRACTION,
                who + "'s hunger is not full: " + hunger);
        helper.assertTrue(thirst >= DinoNeedsUtils.getMaxThirst(animal) * FILLED_FRACTION,
                who + "'s thirst is not full: " + thirst);
    }

    /** Loads a {@code type} dinosaur from {@code tag} as vanilla loads one, at {@code pos}. */
    static Dinosaur loadDinosaur(GameTestHelper helper, EntityType<? extends Dinosaur> type,
                                 CompoundTag tag, BlockPos pos) {
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        Entity entity = EntityType.loadEntityRecursive(type, tag, helper.getLevel(),
                EntitySpawnReason.LOAD, created -> placed(created, at));
        helper.assertTrue(entity instanceof Dinosaur, "no Velociraptor loaded from " + tag);
        helper.getLevel().addFreshEntity(entity);
        return (Dinosaur) entity;
    }

    private static Entity placed(Entity entity, Vec3 at) {
        entity.snapTo(at.x, at.y, at.z, 0F, 0F);
        return entity;
    }

    /**
     * A dinosaur made as {@code /summon} makes one lives through its next new day (the tester
     * report of rounds 6 and 7: a summoned animal starved at the next dawn). {@code /summon}
     * loads the animal through its entity type alone, from a tag that holds only its id, so no
     * need bar and no species profile is saved, and then runs vanilla's spawn set-up
     * ({@link #summon}). After its first server tick the test runs the new-day path once, which
     * ticks hunger and thirst against the species' days without food and water: the animal must
     * still live, with a diet from its species file and with hunger and thirst above 0.
     *
     * <p>A second Velociraptor comes from {@code /summon} with data, {@code {hunger_bar: 50f}}
     * ({@link #loadDinosaur}): it keeps the hunger it was given and starts with a full thirst
     * bar, which the data does not name. The checks allow the need ticks that a world past its
     * first day runs on the animal's first ticks ({@link #FILLED_FRACTION}).
     *
     * <p>The test sets the clock to {@link #MORNING_DAY_TIME} of world day 0 (Task 9), because an
     * earlier test can leave any time of any day.
     * {@link #summonedDinosaurLivesPastDawnAfterALateClock} runs the same steps on a later day.
     */
    public static void summonedDinosaurLivesPastDawn(GameTestHelper helper) {
        summonedDinosaurLivesPastDawnAt(helper, MORNING_DAY_TIME);
    }

    /**
     * {@link #summonedDinosaurLivesPastDawn} on the evening of world day 3 ({@link #LATE_CLOCK}),
     * a clock that an earlier test can leave: the GameTest server does not reset the clock
     * between tests, and the clock also runs while a test waits for its chunks. On a later day
     * the summoned animal also runs a new day on its first tick, as its day count starts at 0.
     * Each new day takes one thirst tick and drops the day's thirst times that are already past
     * (Task 11). Before that, every time of both new days was due at once, and the need schedule
     * ticked each due time on every tick until it removed it, one a tick: in 4 ticks thirst fell
     * by 16 ticks of 100 / 3 / 5, more than the full bar (Task 9).
     */
    public static void summonedDinosaurLivesPastDawnAfterALateClock(GameTestHelper helper) {
        summonedDinosaurLivesPastDawnAt(helper, LATE_CLOCK);
    }

    /** The steps of {@link #summonedDinosaurLivesPastDawn}, with the clock set to {@code clock}. */
    private static void summonedDinosaurLivesPastDawnAt(GameTestHelper helper, long clock) {
        requireClockChangeAllowed(helper);
        helper.setTime(clock);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur raptor = summon(helper, type, SPECIES_POS);
        CompoundTag hungry = new CompoundTag();
        hungry.putFloat(HUNGER_BAR_KEY, SUMMONED_HUNGER);
        Dinosaur given = loadDinosaur(helper, type, hungry, SUMMONED_WITH_DATA_POS);

        helper.startSequence()
                .thenExecuteAfter(SPECIES_SETTLE_TICKS, () -> {
                    checkGivenBars(helper, given);
                    raptor.isNewDay = true;
                })
                .thenExecuteAfter(NEW_DAY_TICKS, () -> {
                    helper.assertFalse(raptor.isNewDay, "the new-day path did not run");
                    // A starved animal gets health 0, then die(): not alive, in the dying pose.
                    helper.assertTrue(raptor.isAlive() && raptor.getPose() != Pose.DYING,
                            "the summoned Velociraptor died on its new day");
                    helper.assertTrue(raptor.getDinoDiet() != null,
                            "the summoned Velociraptor has no diet");
                    helper.assertTrue(DinoNeedsUtils.getCurrentHunger(raptor) > 0F,
                            "the summoned Velociraptor's hunger is 0");
                    helper.assertTrue(DinoNeedsUtils.getCurrentThirst(raptor) > 0F,
                            "the summoned Velociraptor's thirst is 0");
                })
                .thenSucceed();
    }

    /**
     * summonedDinosaurLivesPastDawn: the animal summoned with {@code hunger_bar} kept that
     * hunger (no higher, and above 0 after any need ticks), and its thirst bar was filled.
     */
    private static void checkGivenBars(GameTestHelper helper, Dinosaur given) {
        float hunger = DinoNeedsUtils.getCurrentHunger(given);
        helper.assertTrue(hunger > 0F && hunger <= SUMMONED_HUNGER,
                "the hunger given to /summon was not kept: " + hunger);
        float thirst = DinoNeedsUtils.getCurrentThirst(given);
        float maxThirst = DinoNeedsUtils.getMaxThirst(given);
        helper.assertTrue(thirst >= maxThirst * FILLED_FRACTION,
                "the thirst that /summon did not name is not full: " + thirst + " of "
                        + maxThirst);
    }

    /**
     * A dinosaur killed before its first server tick stays dead. One is loaded from data that
     * holds {@code Health} 10, as {@code /summon} with {@code {Health:10f}} loads it
     * ({@link #loadDinosaur}); the other is made as {@code /summon} without data makes it
     * ({@link #summon}), a fresh spawn that its first tick sets to full health. Both are killed
     * as {@code /kill} kills them, in the tick they were made in. Their first tick must not set a
     * health: after it, each is not alive and has health 0.
     */
    public static void killedBeforeItsFirstTickStaysDead(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur loaded = loadDinosaur(helper, type, healthOnly(SAVED_HEALTH), SAVED_HEALTH_POS);
        Dinosaur summoned = summon(helper, type, NO_SAVED_HEALTH_POS);
        loaded.kill(helper.getLevel());
        summoned.kill(helper.getLevel());

        helper.startSequence()
                .thenExecuteAfter(SPECIES_SETTLE_TICKS, () -> {
                    checkStaysDead(helper, loaded, "the loaded Velociraptor");
                    checkStaysDead(helper, summoned, "the summoned Velociraptor");
                })
                .thenSucceed();
    }

    /** killedBeforeItsFirstTickStaysDead: the animal is not alive and has health 0. */
    private static void checkStaysDead(GameTestHelper helper, Dinosaur animal, String who) {
        helper.assertFalse(animal.isAlive(), who + " killed before its first tick is alive");
        helper.assertTrue(animal.getHealth() == 0F,
                who + " killed before its first tick has health " + animal.getHealth());
    }

    /**
     * Makes a {@code type} dinosaur at {@code pos} as {@code /summon} without data does
     * ({@code SummonCommand.createEntity}): a load from a tag with no data, then vanilla's spawn
     * set-up, then the add to the level.
     */
    static Dinosaur summon(GameTestHelper helper, EntityType<? extends Dinosaur> type,
                           BlockPos pos) {
        ServerLevel level = helper.getLevel();
        Vec3 at = helper.absoluteVec(Vec3.atBottomCenterOf(pos));
        Entity entity = EntityType.loadEntityRecursive(type, new CompoundTag(), level,
                EntitySpawnReason.COMMAND, created -> placed(created, at));
        helper.assertTrue(entity instanceof Dinosaur, "no dinosaur summoned");
        Dinosaur dinosaur = (Dinosaur) entity;
        dinosaur.finalizeSpawn(level, level.getCurrentDifficultyAt(dinosaur.blockPosition()),
                EntitySpawnReason.COMMAND, null);
        level.addFreshEntity(dinosaur);
        return dinosaur;
    }

    /**
     * A new species record reaches a living animal on its next tick, as after a data pack reload:
     * a Velociraptor's maximum health follows its record up to {@link #RAISED_MAX_HEALTH}, then
     * down to {@link #LOWERED_MAX_HEALTH}, its health is cut to the new maximum, and it lives. The
     * test replaces the static species records, so it runs in an environment of its own, and it
     * puts the loaded records back on every exit: after the last step, when the set-up or a step
     * fails ({@link #restoringSpecies}), and one tick before the time limit.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link SpeciesRecordSwap}).
     */
    public static void speciesChangeReachesALivingAnimal(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        try {
            Dinosaur raptor = helper.spawn(type, SPECIES_POS);
            SpeciesData record = SpeciesRegistry.get(type);
            Map<EntityType<?>, SpeciesData> raised =
                    withRecord(loaded, type, withMaxHealth(record, RAISED_MAX_HEALTH));
            Map<EntityType<?>, SpeciesData> lowered =
                    withRecord(loaded, type, withMaxHealth(record, LOWERED_MAX_HEALTH));
            helper.startSequence()
                    .thenExecuteAfter(SPECIES_SETTLE_TICKS,
                            restoringSpecies(loaded, () -> SpeciesRegistry.replace(raised)))
                    .thenExecuteAfter(1, restoringSpecies(loaded,
                            () -> checkRaisedThenLower(helper, raptor, lowered)))
                    .thenExecuteAfter(1, restoringSpecies(loaded,
                            () -> checkLoweredThenRestore(helper, raptor, loaded)))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /** speciesChangeReachesALivingAnimal: the raise reached the animal; the record goes down. */
    private static void checkRaisedThenLower(GameTestHelper helper, Dinosaur raptor,
                                             Map<EntityType<?>, SpeciesData> lowered) {
        assertNear(helper, raptor.getMaxHealth(), RAISED_MAX_HEALTH, HEALTH_TOLERANCE,
                "the max health after the raise");
        SpeciesRegistry.replace(lowered);
    }

    /** speciesChangeReachesALivingAnimal: the cut reached the animal, which lives; restore. */
    private static void checkLoweredThenRestore(GameTestHelper helper, Dinosaur raptor,
                                                Map<EntityType<?>, SpeciesData> loaded) {
        assertNear(helper, raptor.getMaxHealth(), LOWERED_MAX_HEALTH, HEALTH_TOLERANCE,
                "the max health after the cut");
        assertNear(helper, raptor.getHealth(), LOWERED_MAX_HEALTH, HEALTH_TOLERANCE,
                "the health after the cut");
        helper.assertTrue(raptor.isAlive(), "the Velociraptor died when its max health went down");
        SpeciesRegistry.replace(loaded);
    }

    /**
     * A dinosaur whose species has no record lives on the fallback record: with the Velociraptor
     * record left out, a new Velociraptor is alive after its first ticks with the fallback's
     * maximum health, 200. The test replaces the static species records and puts them back as
     * {@link #speciesChangeReachesALivingAnimal} does.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link SpeciesRecordSwap}).
     */
    public static void aSpeciesWithNoRecordUsesTheFallback(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        try {
            Map<EntityType<?>, SpeciesData> withoutRaptor = new HashMap<>(loaded);
            withoutRaptor.remove(type);
            SpeciesRegistry.replace(withoutRaptor);
            Dinosaur raptor = helper.spawn(type, SPECIES_POS);
            helper.startSequence()
                    .thenExecuteAfter(SPECIES_SETTLE_TICKS, restoringSpecies(loaded,
                            () -> checkFallbackThenRestore(helper, raptor, loaded)))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /** aSpeciesWithNoRecordUsesTheFallback: the animal lives on the fallback; restore. */
    private static void checkFallbackThenRestore(GameTestHelper helper, Dinosaur raptor,
                                                 Map<EntityType<?>, SpeciesData> loaded) {
        helper.assertTrue(raptor.isAlive(), "the Velociraptor without a record died");
        assertNear(helper, raptor.getMaxHealth(), FALLBACK_MAX_HEALTH, HEALTH_TOLERANCE,
                "the max health without a record");
        SpeciesRegistry.replace(loaded);
    }

    /**
     * {@code Eat} on an animal with no diet: a data pack reload can take a live animal's diet
     * away while it still holds a wanted food item. With the Gallimimus record left out, a new
     * Gallimimus has the fallback record, whose diet {@code projectnublar:none} names no diet
     * file. It is hungry and holds the wheat at its feet as its wanted item. {@code Eat}'s own
     * start check ({@code tryStart}, the path the brain runs) returns false and does not throw;
     * without its guard it threw, which in a brain tick is a server crash. The brain then ticks
     * {@link #EAT_WATCH_TICKS} with the memory held, past the eat delay, and the wheat is not
     * eaten. The test replaces the species records and puts them back as
     * {@link #aSpeciesWithNoRecordUsesTheFallback} does.
     *
     * <p>Run with {@code /test run} in a normal world, the test fails at once and changes nothing
     * ({@link SpeciesRecordSwap}).
     */
    public static void eatStopsWithoutADiet(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        try {
            Map<EntityType<?>, SpeciesData> withoutType = new HashMap<>(loaded);
            withoutType.remove(type);
            SpeciesRegistry.replace(withoutType);
            Dinosaur animal = helper.spawn(type, SPECIES_POS);
            animal.setStartingNeeds(HUNGRY_BAR, FULL_BAR, FULL_BAR);
            ItemEntity food = helper.spawnItem(Items.WHEAT, SPECIES_POS);
            boolean[] holdFood = {false};
            // The food-item sensor drops the memory for an animal with no diet; hold it each tick.
            helper.onEachTick(() -> {
                if (holdFood[0] && food.isAlive()) {
                    BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
                }
            });
            helper.startSequence()
                    .thenExecuteAfter(SPECIES_SETTLE_TICKS, restoringSpecies(loaded, () -> {
                        checkEatDoesNotStart(helper, animal, food);
                        holdFood[0] = true;
                    }))
                    .thenExecuteAfter(EAT_WATCH_TICKS, restoringSpecies(loaded,
                            () -> checkFoodLeftThenRestore(helper, animal, food, loaded)))
                    .thenSucceed();
        } catch (RuntimeException e) {
            // An Error skips this restore; runBeforeTestEnd still restores at the time limit.
            SpeciesRegistry.replace(loaded);
            throw e;
        }
    }

    /**
     * eatStopsWithoutADiet: with the wanted food and hunger memories set, {@code Eat}'s start
     * check returns false. A throw fails the test; the wanted food memory goes first, so the
     * brain does not throw the same way in its next tick.
     */
    private static void checkEatDoesNotStart(GameTestHelper helper, Dinosaur animal,
                                             ItemEntity food) {
        helper.assertTrue(animal.getDinoDiet() == null, "the animal without a record has a diet");
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
        ServerLevel level = helper.getLevel();
        boolean started;
        try {
            started = new Eat<Dinosaur>(EAT_DELAY_TICKS).tryStart(level, animal,
                    level.getGameTime());
        } catch (RuntimeException e) {
            BrainUtil.clearMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM);
            helper.fail("Eat's start check threw for an animal with no diet: " + e);
            return;
        }
        helper.assertFalse(started, "Eat started for an animal with no diet");
    }

    /** eatStopsWithoutADiet: the animal lives and the wheat lies there whole; restore. */
    private static void checkFoodLeftThenRestore(GameTestHelper helper, Dinosaur animal,
                                                 ItemEntity food,
                                                 Map<EntityType<?>, SpeciesData> loaded) {
        // A starved animal gets health 0, then die(): not alive, in the dying pose.
        helper.assertTrue(animal.isAlive() && animal.getPose() != Pose.DYING,
                "the Gallimimus without a diet died");
        helper.assertTrue(food.isAlive() && food.getItem().getCount() == 1,
                "the animal without a diet ate the wheat");
        SpeciesRegistry.replace(loaded);
    }

    /**
     * {@code Eat} uses the ground item up only when it feeds the animal. A Gallimimus, whose diet
     * holds wheat but no meat, starts {@code Eat} on the wheat at its feet ({@code tryStart}, the
     * path the brain runs). The item then becomes beef, as a data pack reload can take the food
     * out of the diet during the eat delay. When the delay ends, the beef lies there whole. The
     * test drives an {@code Eat} of its own, each tick, because the brain's {@code Eat} does not
     * start on food outside the diet; a callback shows that the delayed action ran.
     */
    public static void eatLeavesFoodOutsideItsDiet(GameTestHelper helper) {
        Dinosaur animal = helper.spawn(EntityInit.GALLIMIMUS.get(), SPECIES_POS);
        ItemEntity food = helper.spawnItem(Items.WHEAT, SPECIES_POS);
        Eat<Dinosaur> eat = new Eat<>(EAT_DELAY_TICKS);
        boolean[] delayEnded = {false};
        eat.whenActivating(_ -> {
            delayEnded[0] = true;
        });
        ServerLevel level = helper.getLevel();
        helper.onEachTick(() -> {
            if (eat.getStatus() == Behavior.Status.RUNNING) {
                eat.tickOrStop(level, animal, level.getGameTime());
            }
        });
        helper.startSequence()
                .thenExecuteAfter(SPECIES_SETTLE_TICKS,
                        () -> startEatThenMakeTheFoodBeef(helper, animal, food, eat))
                .thenExecuteAfter(EAT_WATCH_TICKS, () -> {
                    helper.assertTrue(delayEnded[0], "Eat's delayed action did not run");
                    helper.assertTrue(food.isAlive() && food.getItem().is(Items.BEEF)
                                    && food.getItem().getCount() == 1,
                            "Eat used up beef, which the Gallimimus does not eat");
                })
                .thenSucceed();
    }

    /**
     * eatLeavesFoodOutsideItsDiet: with the wanted food and hunger memories set, {@code Eat}
     * starts on the wheat, which the diet holds; then the item becomes beef, which it does not.
     */
    private static void startEatThenMakeTheFoodBeef(GameTestHelper helper, Dinosaur animal,
                                                    ItemEntity food, Eat<Dinosaur> eat) {
        helper.assertFalse(DinoNeedsUtils.inDiet(animal.getDinoDiet(),
                Items.BEEF.getDescriptionId()), "the Gallimimus diet holds beef");
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_HUNGRY.get(), true);
        BrainUtil.setMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM, food);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(eat.tryStart(level, animal, level.getGameTime()),
                "Eat did not start on the wheat at the Gallimimus' feet");
        food.setItem(new ItemStack(Items.BEEF));
    }

    /**
     * Wraps a step of a test that replaces the species records: when it throws (a failed assertion
     * ends the test), the loaded records go back first, so a failed run does not leave changed
     * records for the tests after it.
     */
    private static Runnable restoringSpecies(Map<EntityType<?>, SpeciesData> loaded,
                                             Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                // An Error skips this restore (runBeforeTestEnd still runs at the limit). A test
                // stopped from outside (/test stop, a server stop) runs neither restore: the
                // records stay changed until the next data pack reload.
                SpeciesRegistry.replace(loaded);
                throw e;
            }
        };
    }

    /** The loaded records with {@code type}'s record replaced by {@code record}. */
    private static Map<EntityType<?>, SpeciesData> withRecord(
            Map<EntityType<?>, SpeciesData> loaded, EntityType<?> type, SpeciesData record) {
        Map<EntityType<?>, SpeciesData> changed = new HashMap<>(loaded);
        changed.put(type, record);
        return changed;
    }

    /** {@code data} with its {@code stats.max_health} set to {@code maxHealth}. */
    private static SpeciesData withMaxHealth(SpeciesData data, double maxHealth) {
        SpeciesData.Stats stats = data.stats();
        SpeciesData.Stats changed = new SpeciesData.Stats(maxHealth,
                stats.healthRegenTicksPerHalfHeart(), stats.attackDamage(), stats.defense(),
                stats.speed(), stats.energy(), stats.hunger(), stats.thirst());
        return new SpeciesData(data.entityType(), data.clade(), changed, data.group(),
                data.breeding(), data.growth(), data.behaviour(), data.diet(), data.fossil(),
                data.movement(), data.look(), data.carriedOver(), data.body(), data.mouth(),
                data.bodyProfile());
    }

    /**
     * summonedDinosaurTakesSpeciesStats: one species and the {@code max_health} of its shipped
     * file.
     *
     * @param type      the species' entity type
     * @param maxHealth the expected maximum health
     */
    private record ExpectedMaxHealth(EntityType<? extends Dinosaur> type, double maxHealth) {
    }
}
