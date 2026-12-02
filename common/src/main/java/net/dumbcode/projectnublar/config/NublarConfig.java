package net.dumbcode.projectnublar.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.FossilPieces;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's three TOML config files and typed access to their keys.
 *
 * <ul>
 *   <li>{@link #COMMON_SPEC}, type COMMON: the feature switch, the fossil generation settings, the
 *       Team Reborn Energy bridge, the size mode and the worldgen switches. Both sides load it at
 *       game start; the server does not send it to clients.</li>
 *   <li>{@link #SERVER_SPEC}, type SERVER: the fence sensor scan interval and the Processor run
 *       time. The loader loads it when a server starts, before the levels load, and unloads it
 *       when the server stops. The server sends it to each client that joins.</li>
 *   <li>{@link #CLIENT_SPEC}, type CLIENT: the machine renderer, hover box and status display
 *       settings. Only the physical client loads this file.</li>
 * </ul>
 *
 * <p>Every getter reads the loaded value through {@code ModConfigSpec}'s own per-value cache, so a
 * reload of the file reaches the next call. A getter of the common file throws
 * {@link IllegalStateException} before the loader loads that file; a getter of the server file
 * throws it while no server runs, except {@link #processorBaseRunTimeTicks()}, which returns the
 * default. The fossil getters also run on worldgen threads, as they did before this class.
 *
 * <p>A value outside its range is clamped to the nearest end of the range when the loader loads
 * the file; a value of the wrong type takes the default.
 *
 * <p>The fossil values are the defaults of the {@code fossils-1.20.1} branch and are not tuned yet.
 *
 * <p>The common power keys set the framework's base draw
 * ({@code power.machine_base_draw_fe_per_tick}, 20 FE per working tick by default, 0 to 10,000)
 * and the upgrade run-cost factors ({@code power.run_cost_factor}, defaults
 * {@code [1.05, 1.10, 1.15]}). The factor list must have exactly three numbers from 1.0 to 2.0,
 * one for each tier from 1 to 3. An invalid list takes the full default list on load.
 */
public final class NublarConfig {

    /** The file name of {@link #COMMON_SPEC}, in the {@code config} folder. */
    public static final String COMMON_FILE = "projectnublar-common.toml";

    /**
     * The file name of {@link #SERVER_SPEC}, in the {@code config} folder; a copy in a world's
     * {@code serverconfig} folder overrides it for that world.
     */
    public static final String SERVER_FILE = "projectnublar-server.toml";

    /**
     * The fossil ore switch, {@code worldgen.fossil_ore}: the name that
     * {@link #worldgenSwitch} takes and that the fossil vein placed features name.
     */
    public static final String FOSSIL_ORE_SWITCH = "fossil_ore";

    /**
     * The default of {@code processor.base_run_time_ticks}, 4 minutes; an {@code int}, so the
     * getter's fallback in the tick path does not box.
     */
    private static final int PROCESSOR_BASE_RUN_TIME_TICKS_DEFAULT = 4800;

    /** The spec of the common file ({@link #COMMON_FILE}), registered as type COMMON. */
    public static final ModConfigSpec COMMON_SPEC;

    /** The spec of the server file ({@link #SERVER_FILE}), registered as type SERVER. */
    public static final ModConfigSpec SERVER_SPEC;

    /**
     * The file name of {@link #CLIENT_SPEC}, in the {@code config} folder of each player's game.
     */
    public static final String CLIENT_FILE = "projectnublar-client.toml";

    /**
     * The spec of the client file ({@link #CLIENT_FILE}), registered as type CLIENT on the
     * physical client only: each player's own view settings, which no server reads or sends.
     */
    public static final ModConfigSpec CLIENT_SPEC;

    /**
     * {@code size.use_scale_attribute}: whether the scale attribute sets dinosaur size. Public so
     * that a GameTest can set it.
     */
    public static final ModConfigSpec.BooleanValue USE_SCALE_ATTRIBUTE;

    private static final Common common;
    private static final Server server;
    private static final Client client;

    private static final Consumer<String> UNKNOWN_SWITCH_LOG =
            message -> Constants.LOG.warn("{}", message);
    /** The unknown switch names already logged; concurrent, as worldgen threads ask in parallel. */
    private static final Set<String> reportedUnknownSwitches = ConcurrentHashMap.newKeySet();

    static {
        Pair<Common, ModConfigSpec> commonPair = new ModConfigSpec.Builder().configure(Common::new);
        common = commonPair.getLeft();
        COMMON_SPEC = commonPair.getRight();
        Pair<Server, ModConfigSpec> serverPair = new ModConfigSpec.Builder().configure(Server::new);
        server = serverPair.getLeft();
        SERVER_SPEC = serverPair.getRight();
        USE_SCALE_ATTRIBUTE = common.useScaleAttribute;
        Pair<Client, ModConfigSpec> clientPair = new ModConfigSpec.Builder().configure(Client::new);
        client = clientPair.getLeft();
        CLIENT_SPEC = clientPair.getRight();
    }

    private NublarConfig() {
        throw new AssertionError("No instances");
    }

    /**
     * The file value of {@code features.breeding}: whether the breeding feature is on.
     *
     * @return the value in the common file
     */
    public static boolean breedingEnabledInFile() {
        return common.breeding.getAsBoolean();
    }

    /** The configured species, keyed by entity type id, in file order; an unmodifiable view. */
    public static Map<Identifier, SpeciesFossils> getFossils() {
        return common.fossils;
    }

    /**
     * The piece set with this name.
     *
     * @param setName the set name, for example {@code biped}
     * @return the set, or {@code null} when no set has this name
     */
    public static @Nullable PieceSet getSet(String setName) {
        return common.sets.get(setName);
    }

    /**
     * The weight and DNA yield of a fossil quality.
     *
     * @param quality the quality name, for example {@code pristine}
     * @return the quality's values, or {@code null} when no quality has this name
     */
    public static @Nullable QualityWeights getQuality(String quality) {
        return common.qualities.get(quality);
    }

    /** The first period whose depth band holds this y, in file order, or {@code "unknown"}. */
    public static String getPeriod(int y) {
        for (Map.Entry<String, PeriodDepth> entry : common.periods.entrySet()) {
            PeriodDepth depth = entry.getValue();
            if (y >= depth.minY().getAsInt() && y <= depth.maxY().getAsInt()) {
                return entry.getKey();
            }
        }
        return "unknown";
    }

    /** The placement chance of a vein in this period; 0 for an unknown period. */
    public static double rarityModifier(String period) {
        PeriodDepth depth = common.periods.get(period);
        return depth == null ? 0.0 : depth.rarityModifier().getAsDouble();
    }

    /** The lowest y of this period; -64 for an unknown period. */
    public static int minY(String period) {
        PeriodDepth depth = common.periods.get(period);
        return depth == null ? -64 : depth.minY().getAsInt();
    }

    /** The highest y of this period; 64 for an unknown period. */
    public static int maxY(String period) {
        PeriodDepth depth = common.periods.get(period);
        return depth == null ? 64 : depth.maxY().getAsInt();
    }

    /**
     * Whether Nublar blocks exchange energy with Team Reborn Energy
     * ({@code power.team_reborn_energy_bridge}); read by Fabric only. When {@code false}, the
     * bridge is off in both directions: Nublar blocks offer an empty storage to Team Reborn Energy
     * consumers, and the generator does not push energy into Team Reborn Energy blocks.
     */
    public static boolean teamRebornEnergyBridge() {
        return common.teamRebornEnergyBridge.getAsBoolean();
    }

    /**
     * The run-cost factor of an upgrade tier ({@code power.run_cost_factor}). The draw of a faster
     * chip or bulb tier is multiplied by it, so with the defaults each run costs 5, 10 or 15 %
     * more energy (D141). Tier 0, the base tier, does not read the file.
     *
     * @param tier the highest upgrade tier that raises the run cost; 0 for none
     * @return 1.0 for tier 0; the file value of tiers 1 to 3, 1.0 to 2.0; the tier 3 value for a
     *         higher tier
     * @throws IllegalArgumentException if {@code tier} is below 0
     */
    public static double runCostFactor(int tier) {
        if (tier < 0) {
            throw new IllegalArgumentException("upgrade tier " + tier + " is below 0");
        }
        if (tier == 0) {
            return 1.0;
        }
        // The load-time correction keeps exactly 3 factors (Common.isRunCostFactorList).
        return common.runCostFactor.get().get(Math.min(tier, Common.RUN_COST_TIERS) - 1)
                .doubleValue();
    }

    /**
     * The energy that a framework machine draws per working tick at its base tier
     * ({@code power.machine_base_draw_fe_per_tick}), unless its package sets its own draw. A
     * machine cuts its whole draw to its energy buffer's size, because it pays each tick from
     * the buffer ({@code MachineBlockEntity.powerDraw}).
     *
     * @return the draw in FE per tick, 0 to 10,000
     */
    public static int machineBaseDrawFePerTick() {
        return common.machineBaseDrawFePerTick.getAsInt();
    }

    /**
     * How far from a working machine its block entity renderer moves its model
     * ({@code machines.renderer_view_distance} in the client file), measured from the centre of
     * its master cell. A farther working or dark machine draws its model in its rest pose, with
     * no moving parts; an idle machine draws through its block model at any distance. Call it on
     * the client only: the renderer reads it each frame for each working machine.
     *
     * @return the distance in blocks, 16 to 128
     */
    public static int machineRendererViewDistance() {
        return client.rendererViewDistance.getAsInt();
    }

    /**
     * Whether the hover box shows near the crosshair when the player looks at a machine or a
     * generator ({@code hover_box.enabled} in the client file). Call it on the client only.
     */
    public static boolean hoverBoxEnabled() {
        return client.hoverBoxEnabled.getAsBoolean();
    }

    /**
     * How far right of the screen centre the hover box text starts
     * ({@code hover_box.offset_x} in the client file); a negative value moves it left. Call it on
     * the client only.
     *
     * @return the offset in GUI pixels, -200 to 200
     */
    public static int hoverBoxOffsetX() {
        return client.hoverBoxOffsetX.getAsInt();
    }

    /**
     * How far below the screen centre the hover box text starts
     * ({@code hover_box.offset_y} in the client file); a negative value moves it up. Call it on
     * the client only.
     *
     * @return the offset in GUI pixels, -200 to 200
     */
    public static int hoverBoxOffsetY() {
        return client.hoverBoxOffsetY.getAsInt();
    }

    /**
     * Whether the status panels show above the machines near the player
     * ({@code status_display.enabled} in the client file). Call it on the client only: the
     * machine renderer reads it each frame for each machine.
     */
    public static boolean statusDisplayEnabled() {
        return client.statusDisplayEnabled.getAsBoolean();
    }

    /**
     * How far from the camera a machine shows its status panel ({@code status_display.range} in
     * the client file), measured from the centre of its master cell. Call it on the client only.
     *
     * @return the range in blocks, 1 to 32
     */
    public static int statusDisplayRange() {
        return client.statusDisplayRange.getAsInt();
    }

    /**
     * Flips {@code status_display.enabled} in the client file and saves the file: the status
     * display key's action. Call it on the client thread, after the client file has loaded.
     *
     * @return the new value
     * @throws IllegalStateException if the client file has not loaded
     */
    public static boolean toggleStatusDisplay() {
        boolean enabled = !client.statusDisplayEnabled.getAsBoolean();
        client.statusDisplayEnabled.set(enabled);
        client.statusDisplayEnabled.save();
        return enabled;
    }

    /** Whether the scale attribute sets dinosaur size; read once when an animal joins the level. */
    public static boolean useScaleAttribute() {
        return USE_SCALE_ATTRIBUTE.getAsBoolean();
    }

    /**
     * The ticks one Processor run takes with no computer chip
     * ({@code processor.base_run_time_ticks} in the server file). A chip sets its own run time
     * instead.
     *
     * <p>The server sends its server file to each client that joins, so a client's progress arrow
     * and time left use the server's value. The Processor ticks on both sides: while the server
     * file is not loaded ({@code SERVER_SPEC.isLoaded()} is {@code false}), this returns the key's
     * default, 4800, and does not throw.
     *
     * <p>The top of the range is 32767 because the Processor screen gets the run time and the
     * progress through {@code ContainerData}, which 26.2 sends as a signed 16-bit short
     * ({@code ClientboundContainerSetDataPacket}). A larger value arrives wrong, so the progress
     * arrow and the time left would be wrong for the whole run.
     *
     * @return the server file's run time in ticks, 1 to 32767; the default while that file is not
     *         loaded
     */
    public static int processorBaseRunTimeTicks() {
        if (!SERVER_SPEC.isLoaded()) {
            return PROCESSOR_BASE_RUN_TIME_TICKS_DEFAULT;
        }
        return server.processorBaseRunTimeTicks.getAsInt();
    }

    /**
     * Whether a worldgen switch under {@code worldgen} is on. A name that has no key logs one
     * warning, the first time it is asked for. Thread-safe: worldgen asks on worker threads, once
     * for each chunk.
     *
     * @param name the key under {@code worldgen}, for example {@link #FOSSIL_ORE_SWITCH}
     * @return the file value; {@code true} for a name that has no key, so an unknown switch never
     *         turns worldgen off
     * @throws NullPointerException if {@code name} is null
     */
    public static boolean worldgenSwitch(String name) {
        return worldgenSwitch(name, UNKNOWN_SWITCH_LOG);
    }

    /**
     * Returns the switch as {@link #worldgenSwitch(String)} does, and sends the one line for an
     * unknown name to {@code unknownLog} instead of the log. Package-private for tests.
     */
    static boolean worldgenSwitch(String name, Consumer<String> unknownLog) {
        Objects.requireNonNull(name, "name");
        ModConfigSpec.BooleanValue value = common.worldgenSwitches.get(name);
        if (value != null) {
            return value.getAsBoolean();
        }
        // contains first: a lock-free read, so a repeat ask for a known typo takes no bin lock.
        if (!reportedUnknownSwitches.contains(name) && reportedUnknownSwitches.add(name)) {
            unknownLog.accept("Worldgen switch " + name + " has no key under worldgen in "
                    + COMMON_FILE + "; it stays on");
        }
        return true;
    }

    /**
     * The lowest y of the fossil column ({@code fossils.column_bottom_y}), which
     * {@code FossilDepthBands} splits into one band per period.
     *
     * @return the y, -64 to 319
     */
    public static int fossilColumnBottomY() {
        return common.columnBottomY.getAsInt();
    }

    /**
     * The highest y of the fossil column ({@code fossils.column_top_y}).
     *
     * @return the y, -64 to 319; a value below {@link #fossilColumnBottomY()} is not corrected
     */
    public static int fossilColumnTopY() {
        return common.columnTopY.getAsInt();
    }

    /**
     * The length of each period in million years ({@code fossils.periods.<name>.length_my}),
     * oldest first: its share of the fossil column.
     *
     * @return each period's name and length, 1 to 1000; unmodifiable
     */
    public static List<Map.Entry<String, Integer>> periodLengthsOldestFirst() {
        List<Map.Entry<String, Integer>> lengths = new ArrayList<>(common.periods.size());
        for (Map.Entry<String, PeriodDepth> entry : common.periods.entrySet()) {
            lengths.add(Map.entry(entry.getKey(), entry.getValue().lengthMy().getAsInt()));
        }
        return List.copyOf(lengths);
    }

    /**
     * The ticks between two scans of a dinosaur's electric fence sensor
     * ({@code scan.fence_sensor_interval_ticks} in the server file). Call it only while a server
     * runs: the sensor reads it at each scan, in the server brain tick.
     *
     * @return the interval in ticks, 1 to 200
     */
    public static int fenceSensorScanIntervalTicks() {
        return server.fenceSensorScanIntervalTicks.getAsInt();
    }

    /** The values of the common file; the static block builds the one instance. */
    private static final class Common {
        /** The upgrade tiers with a factor in {@code power.run_cost_factor}, 1 to 3. */
        private static final int RUN_COST_TIERS = 3;
        private static final double RUN_COST_FACTOR_MIN = 1.0;
        private static final double RUN_COST_FACTOR_MAX = 2.0;

        private final ModConfigSpec.BooleanValue breeding;
        private final Map<Identifier, SpeciesFossils> fossils;
        private final Map<String, PieceSet> sets;
        private final ModConfigSpec.IntValue columnBottomY;
        private final ModConfigSpec.IntValue columnTopY;
        /**
         * Oldest first, the order {@link NublarConfig#periodLengthsOldestFirst} keeps. Also the
         * order in which {@link NublarConfig#getPeriod} tests the bands: the first match wins.
         */
        private final Map<String, PeriodDepth> periods;
        private final Map<String, QualityWeights> qualities;
        private final ModConfigSpec.BooleanValue teamRebornEnergyBridge;
        /** Numbers, not doubles: TOML reads a whole number such as {@code 2} as an integer. */
        private final ModConfigSpec.ConfigValue<List<? extends Number>> runCostFactor;
        private final ModConfigSpec.IntValue machineBaseDrawFePerTick;
        private final ModConfigSpec.BooleanValue useScaleAttribute;
        private final Map<String, ModConfigSpec.BooleanValue> worldgenSwitches;

        private Common(ModConfigSpec.Builder builder) {
            builder.push("features");
            breeding = builder.comment("Whether the breeding feature is on.")
                    .define("breeding", true);
            builder.pop();

            builder.push("fossils");
            columnBottomY = builder
                    .comment("The lowest y of the fossil column. The column splits into one",
                            "depth band per period, by period length (length_my), the",
                            "youngest on top. A species file with no depth pair of its own",
                            "takes its period's band. Read at each data pack load. No",
                            "worldgen reads the bands yet: the veins use min_y and max_y.")
                    .defineInRange("column_bottom_y", -20, -64, 319);
            columnTopY = builder.comment("The highest y of the fossil column.")
                    .defineInRange("column_top_y", 75, -64, 319);
            fossils = defineSpecies(builder);
            sets = defineSets(builder);
            periods = definePeriods(builder);
            qualities = defineQualities(builder);
            builder.pop();

            builder.push("power");
            teamRebornEnergyBridge = builder
                    .comment("Fabric only. When false, Nublar blocks exchange no energy",
                            "with Team Reborn Energy in either direction: they offer an",
                            "empty storage to Team Reborn Energy consumers, and the",
                            "generator does not push energy into Team Reborn Energy",
                            "blocks. NeoForge ignores this key.")
                    .define("team_reborn_energy_bridge", true);
            runCostFactor = builder
                    .comment("The run-cost factor of upgrade tiers 1, 2 and 3. A chip or bulb",
                            "tier that makes a machine faster draws base draw x speed x",
                            "factor FE per tick, so each run costs this much more energy.",
                            "Three numbers, each 1.0 to 2.0; a list that breaks this rule",
                            "takes the default.")
                    .<List<? extends Number>>define("run_cost_factor", List.of(1.05, 1.10, 1.15),
                            Common::isRunCostFactorList);
            machineBaseDrawFePerTick = builder
                    .comment("The energy in FE that a lab machine draws per working tick at",
                            "its base tier, unless the machine sets its own draw. An idle",
                            "machine draws nothing. A draw above a machine's energy buffer",
                            "size is cut to that size.")
                    .defineInRange("machine_base_draw_fe_per_tick", 20, 0, 10_000);
            builder.pop();

            builder.push("size");
            useScaleAttribute = builder
                    .comment("When true, the scale attribute sets each dinosaur's model and",
                            "hitbox size from its size gene and growth stage, with the",
                            "corrected base hitboxes. On by default (lead, 2026-10-27).",
                            "Read once when the animal is added to the level.")
                    .define("use_scale_attribute", true);
            builder.pop();

            builder.push("worldgen");
            worldgenSwitches = Map.of(FOSSIL_ORE_SWITCH, builder
                    .comment("Whether fossil ore generates in new chunks. Chunks that",
                            "generated before keep their fossil ore.")
                    .define(FOSSIL_ORE_SWITCH, true));
            builder.pop();
        }

        private static Map<Identifier, SpeciesFossils> defineSpecies(
                ModConfigSpec.Builder builder) {
            Map<Identifier, SpeciesFossils> species = new LinkedHashMap<>();
            builder.comment("defines the configured information for each type of fossil")
                    .push("species");
            builder.push("tyrannosaurus_rex");
            species.put(Constants.modLoc("tyrannosaurus_rex"), new SpeciesFossils(builder, "biped",
                    List.of(FossilPieces.TYRANNOSAURUS_SKULL.name(),
                            FossilPieces.TYRANNOSAURUS_FOOT.name(),
                            FossilPieces.TYRANNOSAURUS_HAND.name(),
                            FossilPieces.TYRANNOSAURUS_PELVIS.name()),
                    List.of(1, 2, 2, 1),
                    1, List.of("cretaceous"),
                    List.of(Biomes.DESERT.identifier(), Biomes.FOREST.identifier())));
            builder.pop();
            builder.pop();
            return Collections.unmodifiableMap(species);
        }

        private static Map<String, PieceSet> defineSets(ModConfigSpec.Builder builder) {
            Map<String, PieceSet> sets = new HashMap<>();
            builder.comment("Fossil Piece Sets").push("sets");
            builder.push("biped");
            sets.put("biped", new PieceSet(
                    builder.defineListAllowEmpty("pieces",
                            List.of("ribcage", "bipedal_arm", "bipedal_leg", "tail", "neck"),
                            s -> s instanceof String st && FossilPieces.byName(st) != null),
                    builder.defineListAllowEmpty("weights", List.of(1, 2, 2, 1, 1),
                            o -> o instanceof Integer)));
            builder.pop();
            builder.pop();
            return Collections.unmodifiableMap(sets);
        }

        private static Map<String, PeriodDepth> definePeriods(ModConfigSpec.Builder builder) {
            Map<String, PeriodDepth> periods = new LinkedHashMap<>();
            builder.comment("defines the depths of each time period for generation, this",
                            "list is incomplete and the values are examples, DC team to",
                            "populate a full list once the systems are in place to do so")
                    .push("periods");
            // Oldest first: the fossil column split puts the first period at the bottom.
            periods.put("carboniferous", definePeriod(builder, "carboniferous",
                    new PeriodDefaults(2, 20, 0.5, 60)));
            periods.put("jurassic", definePeriod(builder, "jurassic",
                    new PeriodDefaults(-12, 10, 0.4, 56)));
            periods.put("cretaceous", definePeriod(builder, "cretaceous",
                    new PeriodDefaults(40, 56, 0.4, 79)));
            builder.pop();
            return Collections.unmodifiableMap(periods);
        }

        private static PeriodDepth definePeriod(ModConfigSpec.Builder builder, String period,
                                                PeriodDefaults defaults) {
            builder.push(period);
            PeriodDepth depth = new PeriodDepth(
                    builder.comment("the min y level that this period generates in")
                            .defineInRange("min_y", defaults.minY(), -64, 255),
                    builder.comment("the max y level that this period generates in")
                            .defineInRange("max_y", defaults.maxY(), -64, 255),
                    builder.comment("the rarity modifier to apply to the \"will generate\" method",
                                    "of this vein")
                            .defineInRange("rarity_mod", defaults.rarity(), 0.0, 1.0),
                    builder.comment("The length of this period in million years: its share",
                                    "of the fossil column.")
                            .defineInRange("length_my", defaults.lengthMy(), 1, 1000));
            builder.pop();
            return depth;
        }

        /** The defaults of one period's keys under {@code fossils.periods.<name>}. */
        private record PeriodDefaults(int minY, int maxY, double rarity, int lengthMy) {
        }

        private static Map<String, QualityWeights> defineQualities(ModConfigSpec.Builder builder) {
            Map<String, QualityWeights> qualities = new HashMap<>();
            builder.comment("define the weights of each fossil quality, (weight / total",
                            "weights) = percentage chance this quality will generate and",
                            "how much dna they will yield as a percentage of a full genome.")
                    .push("qualities");
            qualities.put("fragmented", defineQuality(builder, "fragmented", 40, 5.0));
            qualities.put("poor", defineQuality(builder, "poor", 20, 7.5));
            qualities.put("common", defineQuality(builder, "common", 15, 10.0));
            qualities.put("pristine", defineQuality(builder, "pristine", 4, 30.0));
            builder.pop();
            return Collections.unmodifiableMap(qualities);
        }

        private static QualityWeights defineQuality(ModConfigSpec.Builder builder, String quality,
                                                    int weight, double dnaYield) {
            builder.push(quality);
            QualityWeights weights = new QualityWeights(
                    builder.defineInRange("weight", weight, 0, Integer.MAX_VALUE),
                    builder.defineInRange("dna_yield", dnaYield, 0, 100));
            builder.pop();
            return weights;
        }

        /**
         * Whether a {@code power.run_cost_factor} value holds one factor from 1.0 to 2.0 for each
         * of the tiers 1 to 3. One test of the whole list, not {@code defineList}: the list test
         * of {@code defineList} does not check the size, so a short list passes at every load
         * and is never corrected, and tier 3 then has no factor. Here a bad list takes the
         * default.
         */
        private static boolean isRunCostFactorList(Object saved) {
            if (!(saved instanceof List<?> factors) || factors.size() != RUN_COST_TIERS) {
                return false;
            }
            for (Object factor : factors) {
                if (!(factor instanceof Number number)) {
                    return false;
                }
                double value = number.doubleValue();
                // Written as "not inside" so that NaN fails too.
                if (!(value >= RUN_COST_FACTOR_MIN && value <= RUN_COST_FACTOR_MAX)) {
                    return false;
                }
            }
            return true;
        }
    }

    /** The values of the server file; the static block builds the one instance. */
    private static final class Server {
        private final ModConfigSpec.IntValue fenceSensorScanIntervalTicks;
        private final ModConfigSpec.IntValue processorBaseRunTimeTicks;

        private Server(ModConfigSpec.Builder builder) {
            builder.push("scan");
            fenceSensorScanIntervalTicks = builder
                    .comment("The ticks between two scans of a dinosaur's electric fence",
                            "sensor (20 = once a second). The sensor looks for electric",
                            "fences within 10 blocks while the animal is starving. A lower",
                            "value reacts sooner and costs more server time.")
                    .defineInRange("fence_sensor_interval_ticks", 20, 1, 200);
            builder.pop();

            builder.push("processor");
            processorBaseRunTimeTicks = builder
                    .comment("The ticks one Processor run takes with no computer chip",
                            "(4800 = 4 minutes). A computer chip sets its own run time.",
                            "At most 32767: the screen gets the value as a 16-bit number.")
                    .defineInRange("base_run_time_ticks", PROCESSOR_BASE_RUN_TIME_TICKS_DEFAULT, 1,
                            Short.MAX_VALUE);
            builder.pop();
        }
    }

    /** The values of the client file; the static block builds the one instance. */
    private static final class Client {
        private final ModConfigSpec.IntValue rendererViewDistance;
        private final ModConfigSpec.BooleanValue hoverBoxEnabled;
        private final ModConfigSpec.IntValue hoverBoxOffsetX;
        private final ModConfigSpec.IntValue hoverBoxOffsetY;
        private final ModConfigSpec.BooleanValue statusDisplayEnabled;
        private final ModConfigSpec.IntValue statusDisplayRange;

        private Client(ModConfigSpec.Builder builder) {
            builder.push("machines");
            rendererViewDistance = builder
                    .comment("How far away, in blocks, a working lab machine moves its",
                            "parts. A working machine farther away is drawn still, in its",
                            "rest pose. An idle machine draws as a normal block at any",
                            "distance. A lower value costs less frame time where many",
                            "machines work.")
                    .defineInRange("renderer_view_distance", 48, 16, 128);
            builder.pop();
            builder.push("hover_box");
            hoverBoxEnabled = builder
                    .comment("Show the hover box: the state of a machine or a generator near",
                            "the crosshair after you look at it for 5 ticks.")
                    .define("enabled", true);
            hoverBoxOffsetX = builder
                    .comment("How far right of the screen centre, in GUI pixels, the hover box",
                            "text starts. A negative value moves it left.")
                    .defineInRange("offset_x", 8, -200, 200);
            hoverBoxOffsetY = builder
                    .comment("How far below the screen centre, in GUI pixels, the hover box",
                            "text starts. A negative value moves it up.")
                    .defineInRange("offset_y", 8, -200, 200);
            builder.pop();
            builder.push("status_display");
            statusDisplayEnabled = builder
                    .comment("Show a status panel above each finished lab machine near you:",
                            "the power dot, the progress of each task and the top fault. The",
                            "status display key switches it and saves this value.")
                    .define("enabled", true);
            statusDisplayRange = builder
                    .comment("How far away, in blocks, a lab machine shows its status panel.")
                    .defineInRange("range", 8, 1, 32);
            builder.pop();
        }
    }

    /** The fossil settings of one species, under {@code fossils.species.<entity path>}. */
    public static final class SpeciesFossils {
        private final ModConfigSpec.ConfigValue<String> pieces;
        private final ModConfigSpec.ConfigValue<List<? extends String>> specialPieces;
        private final ModConfigSpec.ConfigValue<List<? extends Integer>> specialWeights;
        private final ModConfigSpec.IntValue weight;
        private final ModConfigSpec.ConfigValue<List<? extends String>> periods;
        private final ModConfigSpec.ConfigValue<List<? extends String>> biomes;

        private SpeciesFossils(ModConfigSpec.Builder builder, String setName,
                               List<String> specialPieces, List<Integer> specialWeights, int weight,
                               List<String> periods, List<Identifier> biomes) {
            this.pieces = builder.comment("The pieces that make up this fossil")
                    .define("pieces", setName);
            this.specialPieces = builder
                    .comment("optional field to include if a species has a special",
                            "identifiable fossil type")
                    .defineListAllowEmpty("special_pieces", specialPieces,
                            o -> o instanceof String s && FossilPieces.byName(s) != null);
            this.specialWeights = builder.comment("The weights of the special pieces")
                    .defineListAllowEmpty("special_weights", specialWeights,
                            o -> o instanceof Integer);
            this.weight = builder
                    .comment("the lower the number the more rare the fossil; (weight /",
                            "total weights) = percentage chance this fossil type generating")
                    .defineInRange("weight", weight, 0, Integer.MAX_VALUE);
            this.periods = builder.comment("The time period that this fossil type belongs to")
                    .defineListAllowEmpty("periods", periods, o -> o instanceof String);
            this.biomes = builder.comment("all acceptable biomes for this fossil to generate in")
                    .defineListAllowEmpty("biomes",
                            biomes.stream().map(Identifier::toString).toList(),
                            o -> o instanceof String);
        }

        /** The name of the piece set of this species. */
        public ModConfigSpec.ConfigValue<String> getPieces() {
            return pieces;
        }

        /** The species' own pieces, which generate next to the pieces of its set. */
        public ModConfigSpec.ConfigValue<List<? extends String>> getSpecialPieces() {
            return specialPieces;
        }

        /** The weights of the special pieces, in the same order. */
        public ModConfigSpec.ConfigValue<List<? extends Integer>> getSpecialWeights() {
            return specialWeights;
        }

        /** The weight of this species among the species of a period. */
        public ModConfigSpec.IntValue getWeight() {
            return weight;
        }

        /** The periods this species generates in. */
        public ModConfigSpec.ConfigValue<List<? extends String>> getPeriods() {
            return periods;
        }

        /** The biomes of this species; stored, not read. */
        public ModConfigSpec.ConfigValue<List<? extends String>> getBiomes() {
            return biomes;
        }
    }

    /**
     * A shared piece set and the weight of each piece, under {@code fossils.sets.<name>}.
     *
     * @param pieces  the piece names
     * @param weights the weight of each piece, in the same order
     */
    public record PieceSet(ModConfigSpec.ConfigValue<List<? extends String>> pieces,
                           ModConfigSpec.ConfigValue<List<? extends Integer>> weights) {
    }

    /**
     * The depth band, rarity and length of one period, under {@code fossils.periods.<name>}.
     *
     * @param minY           the lowest y of the band
     * @param maxY           the highest y of the band
     * @param rarityModifier the chance that a vein of this period is placed
     * @param lengthMy       the length of the period in million years, its share of the fossil
     *                       column
     */
    public record PeriodDepth(ModConfigSpec.IntValue minY, ModConfigSpec.IntValue maxY,
                              ModConfigSpec.DoubleValue rarityModifier,
                              ModConfigSpec.IntValue lengthMy) {
    }

    /**
     * The generation weight and DNA yield of one quality, under {@code fossils.qualities.<name>}.
     *
     * @param weight   the generation weight of the quality
     * @param dnaYield the DNA yield, as a percentage of a full genome
     */
    public record QualityWeights(ModConfigSpec.IntValue weight,
                                 ModConfigSpec.DoubleValue dnaYield) {
    }
}
