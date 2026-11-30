package net.dumbcode.projectnublar.config;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.FossilPieces;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's two TOML config files and a typed getter for each key. Each loader registers both
 * specs under the file names {@link #COMMON_FILE} and {@link #SERVER_FILE}.
 *
 * <ul>
 *   <li>{@link #COMMON_SPEC}, type COMMON: the feature switch, the fossil generation settings, the
 *       Team Reborn Energy bridge, the size mode, the Processor run time and the worldgen switches.
 *       Both sides load it at game start; the server does not send it to clients.</li>
 *   <li>{@link #SERVER_SPEC}, type SERVER: the fence sensor scan interval. The loader loads it
 *       when a server starts, before the levels load, and unloads it when the server stops.</li>
 * </ul>
 *
 * <p>Every getter reads the loaded value through {@code ModConfigSpec}'s own per-value cache, so a
 * reload of the file reaches the next call. A getter of the common file throws
 * {@link IllegalStateException} before the loader loads that file; a getter of the server file
 * throws it while no server runs. The fossil getters also run on worldgen threads, as they did
 * before this class.
 *
 * <p>A value outside its range is clamped to the nearest end of the range when the loader loads
 * the file; a value of the wrong type takes the default.
 *
 * <p>The fossil values are the defaults of the {@code fossils-1.20.1} branch and are not tuned yet.
 */
public final class NublarConfig {

    /** The file name of {@link #COMMON_SPEC}, in the {@code config} folder. */
    public static final String COMMON_FILE = "projectnublar-common.toml";

    /**
     * The file name of {@link #SERVER_SPEC}, in the {@code config} folder; a copy in a world's
     * {@code serverconfig} folder overrides it for that world.
     */
    public static final String SERVER_FILE = "projectnublar-server.toml";

    /** The spec of the common file ({@link #COMMON_FILE}), registered as type COMMON. */
    public static final ModConfigSpec COMMON_SPEC;

    /** The spec of the server file ({@link #SERVER_FILE}), registered as type SERVER. */
    public static final ModConfigSpec SERVER_SPEC;

    /**
     * {@code size.use_scale_attribute}: whether the scale attribute sets dinosaur size. Public so
     * that a GameTest can set it.
     */
    public static final ModConfigSpec.BooleanValue USE_SCALE_ATTRIBUTE;

    private static final Common common;
    private static final Server server;

    static {
        Pair<Common, ModConfigSpec> commonPair = new ModConfigSpec.Builder().configure(Common::new);
        common = commonPair.getLeft();
        COMMON_SPEC = commonPair.getRight();
        Pair<Server, ModConfigSpec> serverPair = new ModConfigSpec.Builder().configure(Server::new);
        server = serverPair.getLeft();
        SERVER_SPEC = serverPair.getRight();
        USE_SCALE_ATTRIBUTE = common.useScaleAttribute;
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

    /** Whether the scale attribute sets dinosaur size; read once when an animal joins the level. */
    public static boolean useScaleAttribute() {
        return USE_SCALE_ATTRIBUTE.getAsBoolean();
    }

    /**
     * The ticks one Processor run takes with no computer chip
     * ({@code processor.base_run_time_ticks}). A chip sets its own run time instead.
     *
     * @return the run time in ticks, 1 to 72000
     */
    public static int processorBaseRunTimeTicks() {
        return common.processorBaseRunTimeTicks.getAsInt();
    }

    /**
     * Whether a worldgen switch under {@code worldgen} is on.
     *
     * @param name the key under {@code worldgen}, for example {@code fossil_ore}
     * @return the file value; {@code true} for a name that has no key, so an unknown switch never
     *         turns worldgen off
     */
    public static boolean worldgenSwitch(String name) {
        ModConfigSpec.BooleanValue value = common.worldgenSwitches.get(name);
        return value == null || value.getAsBoolean();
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
        private final ModConfigSpec.BooleanValue breeding;
        private final Map<Identifier, SpeciesFossils> fossils;
        private final Map<String, PieceSet> sets;
        /** In the order {@link NublarConfig#getPeriod} tests the bands: the first match wins. */
        private final Map<String, PeriodDepth> periods;
        private final Map<String, QualityWeights> qualities;
        private final ModConfigSpec.BooleanValue teamRebornEnergyBridge;
        private final ModConfigSpec.BooleanValue useScaleAttribute;
        private final ModConfigSpec.IntValue processorBaseRunTimeTicks;
        private final Map<String, ModConfigSpec.BooleanValue> worldgenSwitches;

        private Common(ModConfigSpec.Builder builder) {
            builder.push("features");
            breeding = builder.comment("Whether the breeding feature is on.")
                    .define("breeding", true);
            builder.pop();

            builder.push("fossils");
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
            builder.pop();

            builder.push("size");
            useScaleAttribute = builder
                    .comment("When true, the scale attribute sets each dinosaur's model and",
                            "hitbox size from its size gene and growth stage, with the",
                            "corrected base hitboxes. On by default (lead, 2026-10-27).",
                            "Read once when the animal is added to the level.")
                    .define("use_scale_attribute", true);
            builder.pop();

            builder.push("processor");
            processorBaseRunTimeTicks = builder
                    .comment("The ticks one Processor run takes with no computer chip",
                            "(4800 = 4 minutes). A computer chip sets its own run time.")
                    .defineInRange("base_run_time_ticks", 4800, 1, 72_000);
            builder.pop();

            builder.push("worldgen");
            worldgenSwitches = Map.of("fossil_ore", builder
                    .comment("Whether fossil ore generates in new chunks.")
                    .define("fossil_ore", true));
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
            periods.put("carboniferous", definePeriod(builder, "carboniferous", 2, 20, 0.5));
            periods.put("jurassic", definePeriod(builder, "jurassic", -12, 10, 0.4));
            periods.put("cretaceous", definePeriod(builder, "cretaceous", 40, 56, 0.4));
            builder.pop();
            return Collections.unmodifiableMap(periods);
        }

        private static PeriodDepth definePeriod(ModConfigSpec.Builder builder, String period,
                                                int minY, int maxY, double rarity) {
            builder.push(period);
            PeriodDepth depth = new PeriodDepth(
                    builder.comment("the min y level that this period generates in")
                            .defineInRange("min_y", minY, -64, 255),
                    builder.comment("the max y level that this period generates in")
                            .defineInRange("max_y", maxY, -64, 255),
                    builder.comment("the rarity modifier to apply to the \"will generate\" method",
                                    "of this vein")
                            .defineInRange("rarity_mod", rarity, 0.0, 1.0));
            builder.pop();
            return depth;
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
    }

    /** The values of the server file; the static block builds the one instance. */
    private static final class Server {
        private final ModConfigSpec.IntValue fenceSensorScanIntervalTicks;

        private Server(ModConfigSpec.Builder builder) {
            builder.push("scan");
            fenceSensorScanIntervalTicks = builder
                    .comment("The ticks between two scans of a dinosaur's electric fence",
                            "sensor (20 = once a second). The sensor looks for electric",
                            "fences within 10 blocks while the animal is starving. A lower",
                            "value reacts sooner and costs more server time.")
                    .defineInRange("fence_sensor_interval_ticks", 20, 1, 200);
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
     * The depth band and rarity of one period, under {@code fossils.periods.<name>}.
     *
     * @param minY           the lowest y of the band
     * @param maxY           the highest y of the band
     * @param rarityModifier the chance that a vein of this period is placed
     */
    public record PeriodDepth(ModConfigSpec.IntValue minY, ModConfigSpec.IntValue maxY,
                              ModConfigSpec.DoubleValue rarityModifier) {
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
