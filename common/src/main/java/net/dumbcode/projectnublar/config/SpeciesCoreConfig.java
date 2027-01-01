package net.dumbcode.projectnublar.config;

import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The keys of the server file ({@link NublarConfig#SERVER_FILE}) for the body of a dinosaur (F2.1
 * part A): growth, mass, death, water, path prices, the reverse and the jump; and for its travel
 * (F2.2): path searches, gates, the stuck rule and the pen check; and for the lines of its need
 * bands, what its genes do to its behaviour, when it hunts and when it sleeps (F2.3). The server
 * sends the file to each client. {@link NublarConfig#species()} gives the one instance.
 *
 * <p>Each getter reads the loaded value, so a reload reaches the next call. While no server file is
 * loaded, and for a value that is not a number, it returns the default of its key. All defaults are
 * start values, tuned in game.
 *
 * <p>The loader holds a value inside the range of its key. It does not test the three path prices,
 * the order of the two knockback masses and the order of the two lines of a need: their getters do,
 * and {@link #logWrongValues()} logs the wrong ones.
 *
 * <p>Thread-safe: it holds no changing state of its own, and the server thread and, in single
 * player, the client thread only read the values that the loader's thread loads.
 */
public final class SpeciesCoreConfig {
    private static final String TUNED = "Start value, tuned in game.";

    private final NeedKeys needs;
    private final GrowthKeys growth;
    private final MovementKeys movement;
    private final BodyKeys body;
    private final GeneKeys genes;
    private final WaterKeys water;
    private final PathKeys path;
    private final AiKeys ai;
    private final RoomKeys room;
    private final BehaviourKeys behaviour;
    private final SleepKeys sleep;

    /**
     * Defines the keys in the server spec. The server holder of {@link NublarConfig} calls it once.
     */
    SpeciesCoreConfig(ModConfigSpec.Builder builder) {
        needs = new NeedKeys(builder);
        growth = new GrowthKeys(builder);
        movement = new MovementKeys(builder);
        body = new BodyKeys(builder);
        genes = new GeneKeys(builder);
        water = new WaterKeys(builder);
        path = new PathKeys(builder);
        ai = new AiKeys(builder);
        room = new RoomKeys(builder);
        behaviour = new BehaviourKeys(builder);
        sleep = new SleepKeys(builder);
    }

    /**
     * Logs one warning for each path price that is not a finite number above 0, and one when the
     * full knockback mass is not above the zero mass. The getters give the defaults of these keys.
     * Logs one also for each need whose urgent line is above its wants line: the getter of the
     * urgent line gives the wants line then. Call it once after each load and each reload of the
     * server file; it does nothing while no file is loaded.
     */
    public void logWrongValues() {
        logWrongValues(message -> Constants.LOG.warn("{}", message));
    }

    /**
     * Does the work of {@link #logWrongValues()} and sends each line to {@code warningLog} instead
     * of the log. Package-private for tests.
     */
    void logWrongValues(Consumer<String> warningLog) {
        Objects.requireNonNull(warningLog, "warningLog");
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return;
        }

        water.swimCost.logIfWrong(warningLog);
        water.wadeCost.logIfWrong(warningLog);
        path.dangerFireCost.logIfWrong(warningLog);

        if (!body.massesInOrder()) {
            warningLog.accept(
                    "body.knockback_mass_full_kg "
                            + read(body.knockbackMassFullKg)
                            + " is not above body.knockback_mass_zero_kg "
                            + read(body.knockbackMassZeroKg)
                            + " in "
                            + NublarConfig.SERVER_FILE
                            + "; the game uses the defaults "
                            + body.knockbackMassFullKg.getDefault()
                            + " and "
                            + body.knockbackMassZeroKg.getDefault());
        }

        logIfUrgentAboveWants(warningLog, needs.hungerUrgent, needs.hungerWants);
        logIfUrgentAboveWants(warningLog, needs.staminaUrgent, needs.staminaWants);
    }

    private static void logIfUrgentAboveWants(
            Consumer<String> warningLog,
            ModConfigSpec.DoubleValue urgent,
            ModConfigSpec.DoubleValue wants) {
        double urgentLine = read(urgent);
        double wantsLine = read(wants);
        if (urgentLine > wantsLine) {
            warningLog.accept(
                    String.join(".", urgent.getPath())
                            + " "
                            + urgentLine
                            + " is above "
                            + String.join(".", wants.getPath())
                            + " "
                            + wantsLine
                            + " in "
                            + NublarConfig.SERVER_FILE
                            + "; the game uses "
                            + wantsLine
                            + " for both");
        }
    }

    /** Returns the ticks that a carcass stays ({@code needs.carcass_ticks}), 20 to 2,400,000. */
    public int carcassTicks() {
        return read(needs.carcassTicks);
    }

    /**
     * Returns the seconds of running that empty a full stamina bar ({@code
     * needs.stamina_run_seconds}), 10 to 600. Until F2.4 only swimming reads it.
     */
    public int staminaRunSeconds() {
        return read(needs.staminaRunSeconds);
    }

    /**
     * Returns the share of full hunger below which an animal wants food ({@code
     * needs.band.hunger.wants}), 0 to 1.
     */
    public double hungerWantsLine() {
        return read(needs.hungerWants);
    }

    /**
     * Returns the share of full hunger below which food is urgent ({@code
     * needs.band.hunger.urgent}), 0 to 1: {@link #hungerWantsLine()} when the key is above it.
     */
    public double hungerUrgentLine() {
        return Math.min(read(needs.hungerUrgent), read(needs.hungerWants));
    }

    /**
     * Returns the share of full thirst below which water is urgent ({@code
     * needs.band.thirst.urgent}), 0 to 1. The line below which an animal wants water is the {@code
     * uncomfortable_threshold} of its species file.
     */
    public double thirstUrgentLine() {
        return read(needs.thirstUrgent);
    }

    /**
     * Returns the share of full stamina below which an animal wants rest ({@code
     * needs.band.stamina.wants}), 0 to 1.
     */
    public double staminaWantsLine() {
        return read(needs.staminaWants);
    }

    /**
     * Returns the share of full stamina below which rest is urgent ({@code
     * needs.band.stamina.urgent}), 0 to 1: {@link #staminaWantsLine()} when the key is above it.
     */
    public double staminaUrgentLine() {
        return Math.min(read(needs.staminaUrgent), read(needs.staminaWants));
    }

    /** Returns whether young animals grow with time ({@code growth.enabled}). */
    public boolean growthEnabled() {
        return read(growth.enabled);
    }

    /**
     * Returns the growth fraction at which an animal has its infant size ({@code
     * growth.infant_fraction}), 0.05 to 0.95.
     */
    public double infantFraction() {
        return read(growth.infantFraction);
    }

    /**
     * Returns the part of the adult's health that a hatchling has ({@code
     * growth.hatchling_health_share}), 0.01 to 1.
     */
    public double hatchlingHealthShare() {
        return read(growth.hatchlingHealthShare);
    }

    /**
     * Returns the part of the adult's attack and armour that a hatchling has ({@code
     * growth.hatchling_attack_share}), 0.01 to 1.
     */
    public double hatchlingAttackShare() {
        return read(growth.hatchlingAttackShare);
    }

    /**
     * Returns the part of the adult's ground speed that a hatchling has ({@code
     * growth.hatchling_speed_share}), 0.01 to 1.
     */
    public double hatchlingSpeedShare() {
        return read(growth.hatchlingSpeedShare);
    }

    /**
     * Returns the mass in kg up to which an animal has no knockback resistance ({@code
     * body.knockback_mass_zero_kg}): the default when the full mass is not above it. For one load
     * of the file it is always below {@link #knockbackMassFullKg()}.
     */
    public double knockbackMassZeroKg() {
        return body.massesInOrder()
                ? read(body.knockbackMassZeroKg)
                : body.knockbackMassZeroKg.getDefault();
    }

    /**
     * Returns the mass in kg from which an animal has the most knockback resistance ({@code
     * body.knockback_mass_full_kg}): the default when it is not above the zero mass. For one load
     * of the file it is always above {@link #knockbackMassZeroKg()}.
     */
    public double knockbackMassFullKg() {
        return body.massesInOrder()
                ? read(body.knockbackMassFullKg)
                : body.knockbackMassFullKg.getDefault();
    }

    /**
     * Returns the most knockback resistance that mass gives ({@code
     * body.knockback_max_resistance}), 0 to 1.
     */
    public double knockbackMaxResistance() {
        return read(body.knockbackMaxResistance);
    }

    /** Returns the most experience that one death gives ({@code body.death_xp_cap}), 0 to 5,000. */
    public int deathXpCap() {
        return read(body.deathXpCap);
    }

    /**
     * Returns the growth fraction above which a carcass leaves bones ({@code
     * body.remains_min_growth}), 0 to 1; at 0 every carcass leaves them.
     */
    public double remainsMinGrowth() {
        return read(body.remainsMinGrowth);
    }

    /**
     * Returns the part by which an agility gene of 100 % changes the turn rate ({@code
     * genes.agility.turn_rate_spread}), 0 to 0.6.
     */
    public double agilityTurnRateSpread() {
        return read(genes.agilityTurnRateSpread);
    }

    /**
     * Returns the percent of aggression from which an animal of a neutral species attacks also when
     * it is fed ({@code genes.aggression.temperament_line}), 0 to 1,000.
     */
    public double temperamentLine() {
        return read(genes.temperamentLine);
    }

    /**
     * Returns the part that an aggression gene of 100 % takes off the time between two warnings
     * ({@code genes.aggression.warning_cooldown_spread}), 0 to 0.9.
     */
    public double warningCooldownSpread() {
        return read(genes.warningCooldownSpread);
    }

    /**
     * Returns the part that an aggression gene of 100 % adds to the range at which an animal
     * notices a player ({@code genes.aggression.notice_range_spread}), 0 to 0.9.
     */
    public double noticeRangeSpread() {
        return read(genes.noticeRangeSpread);
    }

    /**
     * Returns the most hours by which the nocturnal gene moves the bedtime and the waking time
     * ({@code genes.nocturnal.edge_shift_hours_max}), 0 to 6.
     */
    public double nocturnalEdgeShiftHoursMax() {
        return read(genes.nocturnalEdgeShiftHoursMax);
    }

    /**
     * Returns the points that a stress tolerance gene of 100 % adds to the stress threshold ({@code
     * genes.stress_tolerance.threshold_spread}), 0 to 50.
     */
    public double stressThresholdSpread() {
        return read(genes.stressThresholdSpread);
    }

    /**
     * Returns the part that a stress tolerance gene of 100 % adds to the chance to get drowsy
     * ({@code genes.stress_tolerance.drowsy_spread}), 0 to 0.9.
     */
    public double drowsySpread() {
        return read(genes.drowsySpread);
    }

    /**
     * Returns what a stress tolerance gene of 100 % adds to the threat ratio at which an animal
     * retreats ({@code genes.stress_tolerance.retreat_ratio_spread}), 0 to 1.
     */
    public double retreatRatioSpread() {
        return read(genes.retreatRatioSpread);
    }

    /**
     * Returns the part that an energy gene of 100 % takes off the time that a calm animal stands
     * and adds to the time that it strolls ({@code genes.stroll.energy_spread}), 0 to 0.9.
     */
    public double strollEnergySpread() {
        return read(genes.strollEnergySpread);
    }

    /**
     * Returns the part that an aggression gene of 100 % takes off the time that a calm animal
     * stands ({@code genes.stroll.aggression_spread}), 0 to 0.9.
     */
    public double strollAggressionSpread() {
        return read(genes.strollAggressionSpread);
    }

    /**
     * Returns the part that a stress tolerance gene of 100 % adds to the time that a calm animal
     * stands ({@code genes.stroll.stress_tolerance_spread}), 0 to 0.9.
     */
    public double strollStressToleranceSpread() {
        return read(genes.strollStressToleranceSpread);
    }

    /**
     * Returns the part of its land speed that a wading animal has ({@code water.wade_speed_share}),
     * 0.1 to 1.
     */
    public double wadeSpeedShare() {
        return read(water.wadeSpeedShare);
    }

    /**
     * Returns the limit on how stiffly the water lifts a swimmer to its float height ({@code
     * water.omega_cap}), 0.2 to 1.5.
     */
    public double omegaCap() {
        return read(water.omegaCap);
    }

    /**
     * Returns how far below the swim entry depth a swimmer starts to wade, as a part of that depth
     * ({@code water.exit_gap_share}), 0.05 to 0.5.
     */
    public double exitGapShare() {
        return read(water.exitGapShare);
    }

    /**
     * Returns the least gap in blocks between the swim entry depth and the depth at which a swimmer
     * starts to wade ({@code water.exit_gap_min_blocks}), 0 to 1.
     */
    public double exitGapMinBlocks() {
        return read(water.exitGapMinBlocks);
    }

    /**
     * Returns the path cost of each step between land and water ({@code water.bank_toll}), 0 to 32;
     * 0 turns it off.
     */
    public double bankToll() {
        return read(water.bankToll);
    }

    /**
     * Returns the speed factor of a swim sprint against a calm swim ({@code
     * water.swim_sprint_factor}), 1 to 1.5.
     */
    public double swimSprintFactor() {
        return read(water.swimSprintFactor);
    }

    /**
     * Returns the part of the running stamina drain that a calm swim has ({@code
     * water.calm_swim_drain_share}), 0.1 to 0.9.
     */
    public double calmSwimDrainShare() {
        return read(water.calmSwimDrainShare);
    }

    /**
     * Returns how far in blocks a tired swimmer looks for a bank ({@code
     * water.bank_search_radius}), 8 to 64.
     */
    public int bankSearchRadius() {
        return read(water.bankSearchRadius);
    }

    /**
     * Returns the ticks until a tired swimmer that found no bank looks again ({@code
     * water.bank_retry_ticks}), 20 to 2,400.
     */
    public int bankRetryTicks() {
        return read(water.bankRetryTicks);
    }

    /**
     * Returns the part of its stamina at which an animal is no longer tired from a swim ({@code
     * water.bank_resume_share}), 0.34 to 1.
     */
    public double bankResumeShare() {
        return read(water.bankResumeShare);
    }

    /**
     * Returns the path price of water in which the animal swims ({@code water.swim_cost}): finite
     * and above 0.
     */
    public double swimCost() {
        return water.swimCost.read();
    }

    /**
     * Returns the path price of water in which the animal wades ({@code water.wade_cost}): finite
     * and above 0.
     */
    public double wadeCost() {
        return water.wadeCost.read();
    }

    /**
     * Returns the path price of a place beside fire ({@code path.danger_fire_cost}): finite and
     * above 0.
     */
    public double dangerFireCost() {
        return path.dangerFireCost.read();
    }

    /**
     * Returns the least ticks between two jumps of one animal ({@code movement.jump_gap_ticks}), 0
     * to 100.
     */
    public int jumpGapTicks() {
        return read(movement.jumpGapTicks);
    }

    /**
     * Returns the most path searches of all dinosaurs of one level in one tick ({@code
     * ai.path_budget_per_tick}), 1 to 1,000.
     */
    public int pathBudgetPerTick() {
        return read(ai.pathBudgetPerTick);
    }

    /**
     * Returns how near in blocks to the rest of its path a changed block makes an animal ask a new
     * path ({@code ai.path.invalidate_range_blocks}), 0 to 16; 0 turns this off.
     */
    public double pathInvalidateRangeBlocks() {
        return read(ai.pathInvalidateRangeBlocks);
    }

    /**
     * Returns how many path points ahead an animal looks for an open gate ({@code
     * ai.path.gate_lookahead_nodes}), 0 to 16; 0 turns the line-up off.
     */
    public int pathGateLookaheadNodes() {
        return read(ai.pathGateLookaheadNodes);
    }

    /**
     * Returns how far in blocks before an open gate an animal starts to line up with it ({@code
     * ai.path.gate_align_blocks}), 0.5 to 8.
     */
    public double pathGateAlignBlocks() {
        return read(ai.pathGateAlignBlocks);
    }

    /**
     * Returns how far in blocks the last step against being stuck moves an animal to a free place
     * ({@code ai.stuck.snap_reach_blocks}), 0 to 4.
     */
    public double stuckSnapReachBlocks() {
        return read(ai.stuckSnapReachBlocks);
    }

    /**
     * Returns the most blocks of ground that the pen check of one level reads in one tick ({@code
     * room.fill_cells_per_tick}), 16 to 16,384.
     */
    public int roomFillCellsPerTick() {
        return read(room.fillCellsPerTick);
    }

    /**
     * Returns the least ticks between two checks of a pen that changed ({@code
     * room.refill_gap_ticks}), 20 to 2,400.
     */
    public int roomRefillGapTicks() {
        return read(room.refillGapTicks);
    }

    /**
     * Returns the room that each further adult of a herd needs, as a part of the first adult's room
     * ({@code room.share_per_adult}), 0 to 4. Until F2.17 nothing reads it.
     */
    public double roomSharePerAdult() {
        return read(room.sharePerAdult);
    }

    /**
     * Returns the most room that a herd needs, as a multiple of the first adult's room ({@code
     * room.herd_cap_factor}), 1 to 16. Until F2.17 nothing reads it.
     */
    public double roomHerdCapFactor() {
        return read(room.herdCapFactor);
    }

    /**
     * Returns how near in blocks prey must be to get a hungry hunter up from its sleep ({@code
     * behaviour.hunt.sleep_prey_blocks}), 0 to 64. At 0 no prey does.
     */
    public int sleepPreyBlocks() {
        return read(behaviour.sleepPreyBlocks);
    }

    /**
     * Returns the most ticks by which a dinosaur sleeps earlier or later than others of its kind
     * ({@code sleep.offset_max_ticks}), 0 to 6,000.
     */
    public int sleepOffsetMaxTicks() {
        return read(sleep.offsetMaxTicks);
    }

    /** Returns how long the nap of a baby is ({@code sleep.baby_nap_ticks}), 0 to 12,000 ticks. */
    public int babyNapTicks() {
        return read(sleep.babyNapTicks);
    }

    /**
     * Returns how much earlier the longest sleep of a baby starts, and how much later it ends
     * ({@code sleep.baby_night_extra_ticks}), 0 to 6,000 ticks.
     */
    public int babyNightExtraTicks() {
        return read(sleep.babyNightExtraTicks);
    }

    private static int read(ModConfigSpec.IntValue setting) {
        return NublarConfig.SERVER_SPEC.isLoaded() ? setting.getAsInt() : setting.getDefault();
    }

    private static boolean read(ModConfigSpec.BooleanValue setting) {
        return NublarConfig.SERVER_SPEC.isLoaded() ? setting.getAsBoolean() : setting.getDefault();
    }

    /** The loader's range correction leaves NaN in the file, so this read gives the default. */
    private static double read(ModConfigSpec.DoubleValue setting) {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return setting.getDefault();
        }
        double value = setting.getAsDouble();
        return Double.isNaN(value) ? setting.getDefault() : value;
    }

    /** The {@code needs} keys. */
    private static final class NeedKeys {
        private final ModConfigSpec.IntValue carcassTicks;
        private final ModConfigSpec.IntValue staminaRunSeconds;
        private final ModConfigSpec.DoubleValue hungerWants;
        private final ModConfigSpec.DoubleValue hungerUrgent;
        private final ModConfigSpec.DoubleValue thirstUrgent;
        private final ModConfigSpec.DoubleValue staminaWants;
        private final ModConfigSpec.DoubleValue staminaUrgent;

        private NeedKeys(ModConfigSpec.Builder builder) {
            builder.push("needs");
            carcassTicks =
                    builder.comment(
                                    "The ticks that a carcass stays before it decays",
                                    "(24000 = one in-game day) (F2.1). " + TUNED)
                            .defineInRange("carcass_ticks", 24_000, 20, 2_400_000);
            staminaRunSeconds =
                    builder.comment(
                                    "The seconds of running that empty a full stamina bar (D260).",
                                    "Until F2.4 only swimming reads it: a swim sprint drains as",
                                    "running does. " + TUNED)
                            .defineInRange("stamina_run_seconds", 60, 10, 600);
            hungerWants =
                    builder.comment(
                                    "The part of its full hunger below which a dinosaur wants",
                                    "food (F2.3). " + TUNED)
                            .defineInRange("band.hunger.wants", 0.75, 0.0, 1.0);
            hungerUrgent =
                    builder.comment(
                                    "The part of its full hunger below which food is urgent for a",
                                    "dinosaur (F2.3). Above band.hunger.wants it counts as equal",
                                    "to it. " + TUNED)
                            .defineInRange("band.hunger.urgent", 0.25, 0.0, 1.0);
            thirstUrgent =
                    builder.comment(
                                    "The part of its full thirst below which water is urgent for a",
                                    "dinosaur (F2.3). The species file sets when it wants water.",
                                    TUNED)
                            .defineInRange("band.thirst.urgent", 0.25, 0.0, 1.0);
            staminaWants =
                    builder.comment(
                                    "The part of its full stamina below which a dinosaur wants",
                                    "rest (F2.3). " + TUNED)
                            .defineInRange("band.stamina.wants", 0.75, 0.0, 1.0);
            staminaUrgent =
                    builder.comment(
                                    "The part of its full stamina below which rest is urgent for a",
                                    "dinosaur (F2.3). Above band.stamina.wants it counts as equal",
                                    "to it. " + TUNED)
                            .defineInRange("band.stamina.urgent", 0.33, 0.0, 1.0);
            builder.pop();
        }
    }

    /** The {@code growth} keys. */
    private static final class GrowthKeys {
        private static final double MIN_SHARE = 0.01;

        private final ModConfigSpec.BooleanValue enabled;
        private final ModConfigSpec.DoubleValue infantFraction;
        private final ModConfigSpec.DoubleValue hatchlingHealthShare;
        private final ModConfigSpec.DoubleValue hatchlingAttackShare;
        private final ModConfigSpec.DoubleValue hatchlingSpeedShare;

        private GrowthKeys(ModConfigSpec.Builder builder) {
            builder.push("growth");
            enabled =
                    builder.comment(
                                    "Whether young dinosaurs grow with time (F2.1). When false,",
                                    "each animal keeps its age until you turn it on again. "
                                            + TUNED)
                            .define("enabled", true);
            infantFraction =
                    builder.comment(
                                    "The part of its growth time after which an animal has its",
                                    "infant size (D959). " + TUNED)
                            .defineInRange("infant_fraction", 0.25, 0.05, 0.95);
            hatchlingHealthShare =
                    builder.comment(
                                    "The part of the adult's health that a hatchling has. Health",
                                    "grows with the square root of the age (D485). " + TUNED)
                            .defineInRange("hatchling_health_share", 0.08, MIN_SHARE, 1.0);
            hatchlingAttackShare =
                    builder.comment(
                                    "The part of the adult's attack and armor that a hatchling",
                                    "has (D968). " + TUNED)
                            .defineInRange("hatchling_attack_share", 0.08, MIN_SHARE, 1.0);
            hatchlingSpeedShare =
                    builder.comment(
                                    "The part of the adult's ground speed that a hatchling has",
                                    "(D960). " + TUNED)
                            .defineInRange("hatchling_speed_share", 0.6, MIN_SHARE, 1.0);
            builder.pop();
        }
    }

    /** The {@code movement} keys. */
    private static final class MovementKeys {
        private final ModConfigSpec.IntValue jumpGapTicks;

        private MovementKeys(ModConfigSpec.Builder builder) {
            builder.push("movement");
            jumpGapTicks =
                    builder.comment(
                                    "The least ticks between two jumps of one animal (D754).",
                                    TUNED)
                            .defineInRange("jump_gap_ticks", 10, 0, 100);
            builder.pop();
        }
    }

    /** The {@code body} keys: what the mass of an animal does, and its death. */
    private static final class BodyKeys {
        private final ModConfigSpec.DoubleValue knockbackMassZeroKg;
        private final ModConfigSpec.DoubleValue knockbackMassFullKg;
        private final ModConfigSpec.DoubleValue knockbackMaxResistance;
        private final ModConfigSpec.IntValue deathXpCap;
        private final ModConfigSpec.DoubleValue remainsMinGrowth;

        private BodyKeys(ModConfigSpec.Builder builder) {
            builder.push("body");
            knockbackMassZeroKg =
                    builder.comment(
                                    "The mass in kg up to which a hit pushes a dinosaur in full",
                                    "(D741). When knockback_mass_full_kg is not above it, both",
                                    "keys take their defaults. " + TUNED)
                            .defineInRange("knockback_mass_zero_kg", 10.0, 0.1, 10_000.0);
            knockbackMassFullKg =
                    builder.comment(
                                    "The mass in kg from which a dinosaur has",
                                    "knockback_max_resistance (D741). It must be above",
                                    "knockback_mass_zero_kg. " + TUNED)
                            .defineInRange("knockback_mass_full_kg", 3162.0, 1.0, 1_000_000.0);
            knockbackMaxResistance =
                    builder.comment(
                                    "The most knockback resistance that mass gives, 0 to 1; at 1 a",
                                    "heavy dinosaur does not move (D741). " + TUNED)
                            .defineInRange("knockback_max_resistance", 1.0, 0.0, 1.0);
            deathXpCap =
                    builder.comment(
                                    "The most experience that the death of one dinosaur gives",
                                    "(D967). " + TUNED)
                            .defineInRange("death_xp_cap", 500, 0, 5000);
            remainsMinGrowth =
                    builder.comment(
                                    "The growth, 0 to 1, above which a carcass leaves bones; at 0",
                                    "every carcass leaves them, also a newborn's (D961). " + TUNED)
                            .defineInRange("remains_min_growth", 0.75, 0.0, 1.0);
            builder.pop();
        }

        private boolean massesInOrder() {
            return read(knockbackMassFullKg) > read(knockbackMassZeroKg);
        }
    }

    /**
     * The {@code genes} keys: how far a gene of 100 % changes what an animal does. The spread of a
     * factor stays below 1, so that no gene makes the factor 0.
     */
    private static final class GeneKeys {
        private static final double THIRD = 1.0 / 3.0;

        private final ModConfigSpec.DoubleValue agilityTurnRateSpread;
        private final ModConfigSpec.DoubleValue temperamentLine;
        private final ModConfigSpec.DoubleValue warningCooldownSpread;
        private final ModConfigSpec.DoubleValue noticeRangeSpread;
        private final ModConfigSpec.DoubleValue nocturnalEdgeShiftHoursMax;
        private final ModConfigSpec.DoubleValue stressThresholdSpread;
        private final ModConfigSpec.DoubleValue drowsySpread;
        private final ModConfigSpec.DoubleValue retreatRatioSpread;
        private final ModConfigSpec.DoubleValue strollEnergySpread;
        private final ModConfigSpec.DoubleValue strollAggressionSpread;
        private final ModConfigSpec.DoubleValue strollStressToleranceSpread;

        private GeneKeys(ModConfigSpec.Builder builder) {
            builder.push("genes");
            agilityTurnRateSpread =
                    builder.comment(
                                    "How far the agility gene changes the turn rate, up or down:",
                                    "the part of the rate at a gene of 100 % (D757). " + TUNED)
                            .defineInRange("agility.turn_rate_spread", 0.3, 0.0, 0.6);
            temperamentLine =
                    builder.comment(
                                    "From F2.19: the percent of aggression from which a neutral",
                                    "species attacks also when it is fed (D112). " + TUNED)
                            .defineInRange("aggression.temperament_line", 50.0, 0.0, 1000.0);
            warningCooldownSpread =
                    builder.comment(
                                    "From F2.21: the part that an aggression gene of 100 % takes",
                                    "off the time between two warnings (D724). " + TUNED)
                            .defineInRange("aggression.warning_cooldown_spread", THIRD, 0.0, 0.9);
            noticeRangeSpread =
                    builder.comment(
                                    "From F2.21: the part that an aggression gene of 100 % adds to",
                                    "the distance at which players are noticed (D724). " + TUNED)
                            .defineInRange("aggression.notice_range_spread", 0.15, 0.0, 0.9);
            nocturnalEdgeShiftHoursMax =
                    builder.comment(
                                    "The most hours by which the nocturnal gene moves the bedtime",
                                    "and the waking time (D112, D1247). " + TUNED)
                            .defineInRange("nocturnal.edge_shift_hours_max", 2.0, 0.0, 6.0);
            stressThresholdSpread =
                    builder.comment(
                                    "From F2.5: the points that a stress tolerance gene of 100 %",
                                    "adds to the stress threshold (D724). " + TUNED)
                            .defineInRange("stress_tolerance.threshold_spread", 15.0, 0.0, 50.0);
            drowsySpread =
                    builder.comment(
                                    "From F2.5: the part that a stress tolerance gene of 100 %",
                                    "adds to the chance to get drowsy (D722). " + TUNED)
                            .defineInRange("stress_tolerance.drowsy_spread", 0.25, 0.0, 0.9);
            retreatRatioSpread =
                    builder.comment(
                                    "From F2.21: what a stress tolerance gene of 100 % adds to the",
                                    "threat ratio at which a dinosaur retreats (D722). " + TUNED)
                            .defineInRange("stress_tolerance.retreat_ratio_spread", 0.5, 0.0, 1.0);
            strollEnergySpread =
                    builder.comment(
                                    "The part that an energy gene of 100 % takes off the time that",
                                    "a calm dinosaur stands, and adds to the time that it strolls",
                                    "(D1247). " + TUNED)
                            .defineInRange("stroll.energy_spread", THIRD, 0.0, 0.9);
            strollAggressionSpread =
                    builder.comment(
                                    "The part that an aggression gene of 100 % takes off the time",
                                    "that a calm dinosaur stands (D1247). " + TUNED)
                            .defineInRange("stroll.aggression_spread", THIRD, 0.0, 0.9);
            strollStressToleranceSpread =
                    builder.comment(
                                    "The part that a stress tolerance gene of 100 % adds to the",
                                    "time that a calm dinosaur stands (D1247). " + TUNED)
                            .defineInRange("stroll.stress_tolerance_spread", THIRD, 0.0, 0.9);
            builder.pop();
        }
    }

    /** The {@code water} keys. */
    private static final class WaterKeys {
        private final ModConfigSpec.DoubleValue wadeSpeedShare;
        private final ModConfigSpec.DoubleValue omegaCap;
        private final ModConfigSpec.DoubleValue exitGapShare;
        private final ModConfigSpec.DoubleValue exitGapMinBlocks;
        private final ModConfigSpec.DoubleValue bankToll;
        private final ModConfigSpec.DoubleValue swimSprintFactor;
        private final ModConfigSpec.DoubleValue calmSwimDrainShare;
        private final ModConfigSpec.IntValue bankSearchRadius;
        private final ModConfigSpec.IntValue bankRetryTicks;
        private final ModConfigSpec.DoubleValue bankResumeShare;
        private final Price swimCost;
        private final Price wadeCost;

        private WaterKeys(ModConfigSpec.Builder builder) {
            builder.push("water");
            wadeSpeedShare =
                    builder.comment(
                                    "The part of its land speed that a wading dinosaur has (D383).",
                                    TUNED)
                            .defineInRange("wade_speed_share", 0.9, 0.1, 1.0);
            omegaCap =
                    builder.comment(
                                    "The limit on how stiffly the water lifts a swimmer to its",
                                    "float height (D742). A lower value floats softer. " + TUNED)
                            .defineInRange("omega_cap", 1.0, 0.2, 1.5);
            exitGapShare =
                    builder.comment(
                                    "How much shallower than the swim entry depth the water must",
                                    "be before a swimmer wades, as a part of that depth (BD-15).",
                                    TUNED)
                            .defineInRange("exit_gap_share", 0.2, 0.05, 0.5);
            exitGapMinBlocks =
                    builder.comment(
                                    "The least size in blocks of the gap that exit_gap_share gives",
                                    "(BD-15). " + TUNED)
                            .defineInRange("exit_gap_min_blocks", 0.25, 0.0, 1.0);
            bankToll =
                    builder.comment(
                                    "The path cost of each step between land and water; 0 turns it",
                                    "off (D743). " + TUNED)
                            .defineInRange("bank_toll", 4.0, 0.0, 32.0);
            swimSprintFactor =
                    builder.comment("The speed of a swim sprint against a calm swim (D755).", TUNED)
                            .defineInRange("swim_sprint_factor", 1.5, 1.0, 1.5);
            calmSwimDrainShare =
                    builder.comment(
                                    "The part of the running stamina drain that a calm swim has",
                                    "(D755). " + TUNED)
                            .defineInRange("calm_swim_drain_share", 0.5, 0.1, 0.9);
            bankSearchRadius =
                    builder.comment(
                                    "How far in blocks a tired swimmer looks for a bank (D755).",
                                    TUNED)
                            .defineInRange("bank_search_radius", 32, 8, 64);
            bankRetryTicks =
                    builder.comment(
                                    "The ticks until a tired swimmer that found no bank looks",
                                    "again (D755). " + TUNED)
                            .defineInRange("bank_retry_ticks", 200, 20, 2400);
            bankResumeShare =
                    builder.comment(
                                    "The part of its stamina at which an animal is no longer tired",
                                    "from a swim (D755). " + TUNED)
                            .defineInRange("bank_resume_share", 0.67, 0.34, 1.0);
            swimCost =
                    Price.define(
                            builder,
                            "swim_cost",
                            8.0,
                            "The path price of water in which the animal swims (BD-34).");
            wadeCost =
                    Price.define(
                            builder,
                            "wade_cost",
                            1.0,
                            "The path price of water in which the animal wades (D383, BD-34).");
            builder.pop();
        }
    }

    /** The {@code path} keys. */
    private static final class PathKeys {
        private final Price dangerFireCost;

        private PathKeys(ModConfigSpec.Builder builder) {
            builder.push("path");
            dangerFireCost =
                    Price.define(
                            builder,
                            "danger_fire_cost",
                            8.0,
                            "The path price of a place beside fire (BD-34).");
            builder.pop();
        }
    }

    /** The {@code ai} keys: the path searches, the line-up with open gates and the stuck rule. */
    private static final class AiKeys {
        private final ModConfigSpec.IntValue pathBudgetPerTick;
        private final ModConfigSpec.DoubleValue pathInvalidateRangeBlocks;
        private final ModConfigSpec.IntValue pathGateLookaheadNodes;
        private final ModConfigSpec.DoubleValue pathGateAlignBlocks;
        private final ModConfigSpec.DoubleValue stuckSnapReachBlocks;

        private AiKeys(ModConfigSpec.Builder builder) {
            builder.push("ai");
            pathBudgetPerTick =
                    builder.comment(
                                    "The most path searches that all dinosaurs of one dimension",
                                    "start in one tick. A refused dinosaur waits for its turn.",
                                    TUNED)
                            .defineInRange("path_budget_per_tick", 4, 1, 1000);
            pathInvalidateRangeBlocks =
                    builder.comment(
                                    "How near in blocks to the rest of its path a changed block",
                                    "must be to make a dinosaur look for a new path; 0 turns this",
                                    "off. " + TUNED)
                            .defineInRange("path.invalidate_range_blocks", 8.0, 0.0, 16.0);
            pathGateLookaheadNodes =
                    builder.comment(
                                    "How many path points ahead a dinosaur looks for an open gate,",
                                    "to line up with it; 0 turns the line-up off (BD-33).",
                                    TUNED)
                            .defineInRange("path.gate_lookahead_nodes", 4, 0, 16);
            pathGateAlignBlocks =
                    builder.comment(
                                    "How far in blocks before an open gate a dinosaur starts to",
                                    "walk straight at its middle (BD-33). " + TUNED)
                            .defineInRange("path.gate_align_blocks", 3.0, 0.5, 8.0);
            stuckSnapReachBlocks =
                    builder.comment(
                                    "How far in blocks a stuck dinosaur is moved to a free place",
                                    "when all else failed (BD-37), and at most 1.5 blocks up. "
                                            + TUNED)
                            .defineInRange("stuck.snap_reach_blocks", 1.5, 0.0, 4.0);
            builder.pop();
        }
    }

    /** The {@code room} keys: the check of the pen and the room that a herd needs. */
    private static final class RoomKeys {
        private final ModConfigSpec.IntValue fillCellsPerTick;
        private final ModConfigSpec.IntValue refillGapTicks;
        private final ModConfigSpec.DoubleValue sharePerAdult;
        private final ModConfigSpec.DoubleValue herdCapFactor;

        private RoomKeys(ModConfigSpec.Builder builder) {
            builder.push("room");
            fillCellsPerTick =
                    builder.comment(
                                    "The most blocks of ground that the check of the pens of one",
                                    "dimension covers in one tick (BD-25). " + TUNED)
                            .defineInRange("fill_cells_per_tick", 1024, 16, 16_384);
            refillGapTicks =
                    builder.comment(
                                    "The least ticks between two checks of a pen after a block in",
                                    "it changed (BD-25). " + TUNED)
                            .defineInRange("refill_gap_ticks", 200, 20, 2400);
            sharePerAdult =
                    builder.comment(
                                    "The room that each further adult of a herd needs, as a part",
                                    "of the first adult's room (D774). Until F2.17 nothing reads",
                                    "it. " + TUNED)
                            .defineInRange("share_per_adult", 0.25, 0.0, 4.0);
            herdCapFactor =
                    builder.comment(
                                    "The most room that a herd needs, as a multiple of the first",
                                    "adult's room (D774). Until F2.17 nothing reads it. " + TUNED)
                            .defineInRange("herd_cap_factor", 4.0, 1.0, 16.0);
            builder.pop();
        }
    }

    /** The {@code behaviour} keys: what a dinosaur does in the rungs of its day. */
    private static final class BehaviourKeys {
        private final ModConfigSpec.IntValue sleepPreyBlocks;

        private BehaviourKeys(ModConfigSpec.Builder builder) {
            builder.push("behaviour");
            sleepPreyBlocks =
                    builder.comment(
                                    "How near in blocks prey must be for a hungry hunter to get up",
                                    "for it in its sleep hours (F2.3). At 0 no prey gets it up.",
                                    TUNED)
                            .defineInRange("hunt.sleep_prey_blocks", 12, 0, 64);
            builder.pop();
        }
    }

    /** The {@code sleep} keys: when a dinosaur sleeps. */
    private static final class SleepKeys {
        private final ModConfigSpec.IntValue offsetMaxTicks;
        private final ModConfigSpec.IntValue babyNapTicks;
        private final ModConfigSpec.IntValue babyNightExtraTicks;

        private SleepKeys(ModConfigSpec.Builder builder) {
            builder.push("sleep");
            offsetMaxTicks =
                    builder.comment(
                                    "The most ticks by which a dinosaur goes to bed and gets up",
                                    "earlier or later than others of its kind (F2.3, D150). Each",
                                    "one draws its own number once and keeps it. At 0 they all lie",
                                    "down together. " + TUNED)
                            .defineInRange("offset_max_ticks", 500, 0, 6000);
            babyNapTicks =
                    builder.comment(
                                    "How long in ticks a baby dinosaur naps in the middle of its",
                                    "day (F2.3). At 0 it takes no nap. " + TUNED)
                            .defineInRange("baby_nap_ticks", 3000, 0, 12_000);
            babyNightExtraTicks =
                    builder.comment(
                                    "How many ticks earlier the longest sleep of a baby dinosaur",
                                    "starts, and how many ticks later it ends (F2.3). " + TUNED)
                            .defineInRange("baby_night_extra_ticks", 1500, 0, 6000);
            builder.pop();
        }
    }

    /**
     * A path price: a finite number above 0, else its default. The key takes each number and has no
     * range, because the loader corrects a value in silence before the mod can name it in the log.
     */
    private record Price(ModConfigSpec.ConfigValue<Number> setting) {
        /** A number, not a double: TOML reads {@code 8} as a whole number. */
        private static Price define(
                ModConfigSpec.Builder builder, String key, double defaultPrice, String meaning) {
            return new Price(
                    builder.comment(
                                    meaning,
                                    "A value that is not a finite number above 0 takes the",
                                    "default. " + TUNED)
                            .<Number>define(key, defaultPrice, Number.class::isInstance));
        }

        private double read() {
            double defaultPrice = setting.getDefault().doubleValue();
            if (!NublarConfig.SERVER_SPEC.isLoaded()) {
                return defaultPrice;
            }
            double price = setting.get().doubleValue();
            return isPrice(price) ? price : defaultPrice;
        }

        private void logIfWrong(Consumer<String> warningLog) {
            double price = setting.get().doubleValue();
            if (!isPrice(price)) {
                warningLog.accept(
                        String.join(".", setting.getPath())
                                + " in "
                                + NublarConfig.SERVER_FILE
                                + " is "
                                + price
                                + ", not a finite number above 0; the game uses the default "
                                + setting.getDefault());
            }
        }

        private static boolean isPrice(double value) {
            return Double.isFinite(value) && value > 0;
        }
    }
}
