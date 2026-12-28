package net.dumbcode.projectnublar.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.printer.rule.PrintRules;
import net.dumbcode.projectnublar.processor.rule.DnaRounding;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisRun;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;

/**
 * The mod's three TOML config files and typed access to their keys.
 *
 * <ul>
 *   <li>{@link #COMMON_SPEC}, type COMMON: the feature switch, the fossil generation settings, the
 *       Team Reborn Energy bridge, the Sequencer's run times, tanks and use per run, the size
 *       mode and the worldgen switches. Both sides load it at game start; the server does not
 *       send it to clients.</li>
 *   <li>{@link #SERVER_SPEC}, type SERVER: fossil DNA yields, the fence sensor scan interval, the
 *       lab speed, Incubator settings, Processor settings and how the vehicles drive. The loader
 *       loads it before the server levels load and unloads it when the server stops. The server
 *       sends it to each client that joins.</li>
 *   <li>{@link #CLIENT_SPEC}, type CLIENT: the machine renderer, hover box and status display
 *       settings, the species name form, the motion and contrast of machine screens, how dinosaurs
 *       are drawn, and the looks of the vehicles. Only the physical client loads this file.</li>
 * </ul>
 *
 * <p>Every getter reads the loaded value through {@code ModConfigSpec}'s own per-value cache, so a
 * reload of the file reaches the next call. A getter of the common file throws
 * {@link IllegalStateException} before the loader loads that file; a getter of the server file
 * throws it while no server runs, except the lab speed, Incubator, Processor, fossil yield,
 * {@link #species()}, {@link #appearance()} and {@link #vehicles()} getters, which return their
 * defaults. Worldgen
 * workers also read the fossil generation settings.
 *
 * <p>A value outside its range is clamped to the nearest end of the range when the loader loads
 * the file; a value of the wrong type takes the default.
 *
 * <p>The ore rarity and vein size defaults are starting values for the M1 playtest.
 *
 * <p>The common power keys set the framework's base draw
 * ({@code power.machine_base_draw_fe_per_tick}, 20 FE per working tick by default, 0 to 10,000)
 * and the upgrade run-cost factors ({@code power.run_cost_factor}, defaults
 * {@code [1.05, 1.10, 1.15]}). The factor list must have exactly three numbers from 1.0 to 2.0,
 * one for each tier from 1 to 3. An invalid list takes the full default list on load. The lab
 * power keys set the Basic Generator's output and buffer, the Advanced Generator's multipliers
 * and buffer, the overload trip and how long a machine runs on its own charge.
 */
public final class NublarConfig {

    /** The current version of each of the three settings files. */
    public static final int CONFIG_VERSION = 4;

    static final String VERSION_KEY = "config_version";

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

    /** The name of the worldgen switch for amber ore in new chunks. */
    public static final String AMBER_ORE_SWITCH = "amber_ore";

    private static final double LAB_SPEED_DEFAULT = 1.0;

    /**
     * The default of {@code processor.base_run_time_ticks}, 4 minutes; an {@code int}, so the
     * getter's fallback in the tick path does not box.
     */
    private static final int PROCESSOR_BASE_RUN_TIME_TICKS_DEFAULT = 4800;
    private static final int IRON_RUN_TIME_TICKS_DEFAULT = 3600;
    private static final int GOLD_RUN_TIME_TICKS_DEFAULT = 2400;
    private static final int DIAMOND_RUN_TIME_TICKS_DEFAULT = 1200;
    private static final int WATER_PER_RUN_MB_DEFAULT = 250;
    private static final int MB_PER_BUCKET = 1000;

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

    /** The translation key of {@code names.full_species_names}, for a config screen. */
    public static final String FULL_SPECIES_NAMES_TRANSLATION =
            Constants.MODID + ".configuration.full_species_names";

    /**
     * {@code size.use_scale_attribute}: whether the scale attribute sets dinosaur size. Public so
     * that a GameTest can set it.
     */
    public static final ModConfigSpec.BooleanValue USE_SCALE_ATTRIBUTE;

    private static final Common common;
    private static final Server server;
    private static final Client client;
    private static final AppearanceConfig appearance;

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
        appearance = new AppearanceConfig(client.appearance, server.appearance);
    }

    private NublarConfig() {
        throw new AssertionError("No instances");
    }

    private static void defineVersion(ModConfigSpec.Builder builder) {
        builder.comment("Nublar uses this number to update your settings. Do not change it.")
                .define(VERSION_KEY, CONFIG_VERSION, Integer.valueOf(CONFIG_VERSION)::equals);
    }

    /**
     * The file value of {@code features.breeding}: whether the breeding feature is on.
     *
     * @return the value in the common file
     */
    public static boolean breedingEnabledInFile() {
        return common.breeding.getAsBoolean();
    }

    /**
     * The weight and DNA yield of a fossil quality.
     *
     * @param quality the quality name, for example {@code pristine}
     * @return the quality's values, or {@code null} when no quality has this name
     */
    public static @Nullable QualityWeights getQuality(String quality) {
        return server.qualities.get(quality);
    }

    /** Chance to exceed a skeleton piece's maximum count. */
    public static double fossilOverMaxChance() {
        return common.fossilOverMaxChance.getAsDouble();
    }

    /**
     * The chance that a buried fossil vein moves to a cave wall
     * ({@code fossils.exposed_vein_chance}, D591), 0 to 1.
     */
    public static double fossilExposedVeinChance() {
        return common.fossilExposedVeinChance.getAsDouble();
    }

    /** Weight for keeping the vein's base quality. */
    public static double qualitySpreadSame() {
        return common.qualitySpreadSame.getAsDouble();
    }

    /** Weight for raising the vein's base quality by one tier. */
    public static double qualitySpreadUp() {
        return common.qualitySpreadUp.getAsDouble();
    }

    /** Weight for lowering the vein's base quality by one tier. */
    public static double qualitySpreadDown() {
        return common.qualitySpreadDown.getAsDouble();
    }

    /** DNA yield multiplier for a special fossil piece. */
    public static double specialPieceYieldMultiplier() {
        return serverYield(server.specialPieceYieldMultiplier);
    }

    private static double serverYield(ModConfigSpec.DoubleValue value) {
        return SERVER_SPEC.isLoaded() ? value.getAsDouble() : value.getDefault();
    }

    /** Maximum DNA yield from amber, as a percentage of a genome. */
    public static double amberMaxYieldPercent() {
        return common.amberMaxYieldPercent.getAsDouble();
    }

    /** Chance per Fortune level to raise fossil quality by one tier. */
    public static double fortuneTierUpChancePerLevel() {
        return common.fortuneTierUpChancePerLevel.getAsDouble();
    }

    /** Returns the period's multiplier on veins per chunk, or zero for an unknown period. */
    public static double periodRarity(String period) {
        ModConfigSpec.DoubleValue rarity = common.periodRarities.get(period);
        return rarity == null ? 0.0 : rarity.getAsDouble();
    }

    /** Returns veins per chunk before period and biome scaling, or zero for an unknown key. */
    public static double oreRarity(String key) {
        OreSettings ore = common.ores.get(key);
        return ore == null ? 0.0 : ore.rarity().getAsDouble();
    }

    /** Returns the vein size in blocks, or zero for an unknown key. Zero places nothing. */
    public static int veinSize(String key) {
        OreSettings ore = common.ores.get(key);
        return ore == null ? 0 : ore.size().getAsInt();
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
     * The energy that the Sequencer draws per working tick while it sequences a sample on a Hard
     * Drive ({@code power.machine_draw.sequencer.sequence}). A faster drive draws more through
     * the run-cost rule ({@code SequenceRun.drawFePerTick}).
     *
     * @return the draw in FE per tick, 0 to 10,000
     */
    public static int sequencerSequenceDrawFePerTick() {
        return common.sequencerSequenceDrawFePerTick.getAsInt();
    }

    /**
     * The seconds that one sequencing run takes on a drive
     * ({@code sequencer.drive_seconds.<drive>}).
     *
     * @param drive the drive name: {@code hard_drive} or {@code ssd}
     * @return the run time in seconds, 1 to 3,600
     * @throws IllegalArgumentException if no drive has this name
     */
    public static int sequencerDriveSeconds(String drive) {
        ModConfigSpec.IntValue seconds = common.sequencerDriveSeconds.get(drive);
        if (seconds == null) {
            throw new IllegalArgumentException("no key sequencer.drive_seconds." + drive + " in "
                    + COMMON_FILE);
        }
        return seconds.getAsInt();
    }

    /**
     * The minutes that one synthesis run takes ({@code sequencer.synthesis_minutes.<chip>}).
     *
     * @param chipTier the tier of the computer chip; 0 for no chip, and a tier above 3 reads tier 3
     * @return the run time in minutes, 1 to 27
     * @throws IndexOutOfBoundsException if {@code chipTier} is below 0
     */
    public static int sequencerSynthesisMinutes(int chipTier) {
        return tierValue(common.sequencerSynthesisMinutes, chipTier).getAsInt();
    }

    /**
     * The water that one synthesis run takes ({@code sequencer.ingredients_per_run.water}), at
     * most the base tank's limit. So it never depends on the tank upgrade.
     *
     * @return the use in mB, at least 1
     */
    public static int sequencerWaterPerRunMb() {
        return SynthesisRun.cost(
                common.sequencerWaterPerRunMb.getAsInt(), sequencerTankWaterMb(0));
    }

    /**
     * The sugar that one synthesis run takes ({@code sequencer.ingredients_per_run.sugar}), at
     * most the base tank's limit.
     *
     * @return the use in units, at least 1
     */
    public static int sequencerSugarPerRun() {
        return matterPerRun(common.sequencerSugarPerRun);
    }

    /**
     * The bone matter that one synthesis run takes
     * ({@code sequencer.ingredients_per_run.bone_matter}), at most the base tank's limit.
     *
     * @return the use in units, at least 1
     */
    public static int sequencerBoneMatterPerRun() {
        return matterPerRun(common.sequencerBoneMatterPerRun);
    }

    /**
     * The plant matter that one synthesis run takes
     * ({@code sequencer.ingredients_per_run.plant_matter}), at most the base tank's limit.
     *
     * @return the use in units, at least 1
     */
    public static int sequencerPlantMatterPerRun() {
        return matterPerRun(common.sequencerPlantMatterPerRun);
    }

    private static int matterPerRun(ModConfigSpec.IntValue configuredUse) {
        return SynthesisRun.cost(configuredUse.getAsInt(), sequencerTankMatter(0));
    }

    /**
     * The water that the Sequencer holds ({@code sequencer.tank_buckets.<tank>}), from buckets to
     * the nearest whole mB.
     *
     * @param tankTier the tier of the tank upgrade; 0 for none, and a tier above 4 reads tier 4
     * @return the limit in mB, 500 to 32,000
     * @throws IndexOutOfBoundsException if {@code tankTier} is below 0
     */
    public static int sequencerTankWaterMb(int tankTier) {
        double buckets = tierValue(common.sequencerTankBuckets, tankTier).getAsDouble();
        return (int) Math.round(buckets * MB_PER_BUCKET);
    }

    /**
     * The units that the Sequencer holds of sugar, of bone matter and of plant matter, each
     * ({@code sequencer.tank_matter.<tank>}).
     *
     * @param tankTier the tier of the tank upgrade; 0 for none, and a tier above 4 reads tier 4
     * @return the limit of each matter in units, 1 to 99
     * @throws IndexOutOfBoundsException if {@code tankTier} is below 0
     */
    public static int sequencerTankMatter(int tankTier) {
        return tierValue(common.sequencerTankMatter, tankTier).getAsInt();
    }

    /**
     * The energy that the Sequencer draws per working tick while it synthesizes
     * ({@code power.machine_draw.sequencer.synthesis.<chip>}). Each chip has its own key, so the
     * run-cost rule does not change this draw.
     *
     * @param chipTier the tier of the computer chip; 0 for no chip, and a tier above 3 reads tier 3
     * @return the draw in FE per tick, 0 to 10,000
     * @throws IndexOutOfBoundsException if {@code chipTier} is below 0
     */
    public static int sequencerSynthesisDrawFePerTick(int chipTier) {
        return tierValue(common.sequencerSynthesisDrawFePerTick, chipTier).getAsInt();
    }

    /**
     * Returns the minutes for one print. Tiers above diamond use the diamond key.
     *
     * @param chipTier the chip tier, from 0 for no chip
     * @throws IndexOutOfBoundsException if the tier is negative
     */
    public static int printerMinutes(int chipTier) {
        return tierValue(common.printerMinutes, chipTier).getAsInt();
    }

    /** Returns the chance that an egg breaks without a Leveling Sensor, from 0 to 1. */
    public static double printerBreakChance() {
        return common.printerBreakChance.getAsDouble();
    }

    /** Returns the bone meal that a successful print takes from the gauge. */
    public static int printerBoneMealPerEgg() {
        return common.printerBoneMealPerEgg.getAsInt();
    }

    /**
     * Returns the FE per working tick of a print. Tiers above diamond use the diamond key.
     *
     * @param chipTier the chip tier, from 0 for no chip
     * @throws IndexOutOfBoundsException if the tier is negative
     */
    public static int printerDrawFePerTick(int chipTier) {
        return tierValue(common.printerDrawFePerTick, chipTier).getAsInt();
    }

    /**
     * Returns the FE per working tick of the Incubator. Tiers above the hot lamp use its key.
     *
     * @param lampTier the bulb tier, from 0 for the base lamp
     * @throws IndexOutOfBoundsException if the tier is negative
     */
    public static int incubatorDrawFePerTick(int lampTier) {
        return tierValue(common.incubatorDrawFePerTick, lampTier).getAsInt();
    }

    /** Returns the value of an upgrade tier; a tier above the last one reads the last one. */
    private static <T> T tierValue(List<T> valuesByTier, int tier) {
        return valuesByTier.get(Math.min(tier, valuesByTier.size() - 1));
    }

    /**
     * The damage in health points that one syringe draw deals ({@code sequencer.syringe_damage}).
     *
     * @return the damage, 0 to 1,024; 0 deals nothing
     */
    public static double syringeDamage() {
        return common.syringeDamage.getAsDouble();
    }

    /**
     * The energy that a Basic Generator makes per tick while it burns
     * ({@code power.basic_output_fe_per_tick}). It is also the energy of one fuel tick
     * ({@code FuelBurn.energyFor}).
     *
     * @return the output in FE per tick, 1 to 100,000
     */
    public static int basicOutputFePerTick() {
        return common.basicOutputFePerTick.getAsInt();
    }

    /**
     * The size of a Basic Generator's energy buffer ({@code power.basic_buffer_fe}).
     *
     * @return the size in FE, 0 to 10,000,000
     */
    public static int basicBufferFe() {
        return common.basicBufferFe.getAsInt();
    }

    /** Returns the Basic Generator's output times {@code power.advanced_output_multiplier}. */
    public static int advancedOutputFePerTick() {
        return basicOutputFePerTick() * common.advancedOutputMultiplier.getAsInt();
    }

    /** Returns the factor applied to furnace burn times in a Advanced Generator. */
    public static int advancedFuelMultiplier() {
        return common.advancedFuelMultiplier.getAsInt();
    }

    /** Returns the Advanced Generator's buffer capacity in FE, including zero for no storage. */
    public static int advancedBufferFe() {
        return common.advancedBufferFe.getAsInt();
    }

    /**
     * Whether a network whose demand is more than its burning supply trips every generator on it
     * ({@code power.overload_trips}). When {@code false}, nothing trips and the running consumers
     * share the supply.
     */
    public static boolean overloadTrips() {
        return common.overloadTrips.getAsBoolean();
    }

    /** Returns the loss of one copper Power Cable in ten-thousandths. */
    public static int copperConduitLoss() {
        return common.copperConduitLoss.getAsInt();
    }

    /** Returns the loss of one Gold Power Cable in ten-thousandths. */
    public static int goldConduitLoss() {
        return common.goldConduitLoss.getAsInt();
    }

    /** Returns the maximum total loss of a line in ten-thousandths. */
    public static int conduitLossCap() {
        return common.conduitLossCap.getAsInt();
    }

    /**
     * The working ticks a machine runs on its own charge while no energy comes in
     * ({@code power.unpowered_run_ticks}). It then stops with "No power", whatever charge it
     * holds.
     *
     * @return the ticks, 0 to 1,200; 0 runs a machine only while it is fed
     */
    public static int unpoweredRunTicks() {
        return common.unpoweredRunTicks.getAsInt();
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

    /**
     * Whether species names show in full, such as "Tyrannosaurus Rex", instead of the genus only,
     * such as "Tyrannosaurus" ({@code names.full_species_names} in the client file). Call it on
     * the client only: the client reads it each time it loads its language.
     *
     * @return the file value; the default, {@code false}, while the client file is not loaded
     */
    public static boolean fullSpeciesNames() {
        ModConfigSpec.BooleanValue value = client.fullSpeciesNames;
        return CLIENT_SPEC.isLoaded() ? value.getAsBoolean() : value.getDefault();
    }

    /**
     * Whether machine screens use reduced motion ({@code screen.reduced_motion} in the client
     * file). Call it on the client only.
     */
    public static boolean screenReducedMotion() {
        return client.screenReducedMotion.getAsBoolean();
    }

    /**
     * The contrast level of machine screens ({@code screen.contrast} in the client file). Call it
     * on the client only.
     *
     * @return {@code standard}, {@code medium} or {@code high}
     */
    public static String screenContrast() {
        return client.screenContrast.get();
    }

    /** Whether the scale attribute sets dinosaur size; read once when an animal joins the level. */
    public static boolean useScaleAttribute() {
        return USE_SCALE_ATTRIBUTE.getAsBoolean();
    }

    /** Returns the lab speed factor, or 1.0 before the server file loads. */
    public static double labSpeed() {
        return SERVER_SPEC.isLoaded() ? server.labSpeed.getAsDouble() : LAB_SPEED_DEFAULT;
    }

    /**
     * The ticks one Processor run takes at normal lab speed with no computer chip
     * ({@code processor.base_run_time_ticks} in the server file). A chip sets its own run time
     * instead.
     *
     * <p>The server sends its server file to each client that joins, so a client's progress arrow
     * and time left use the server's value. While the server file is not loaded
     * ({@code SERVER_SPEC.isLoaded()} is {@code false}), this returns the key's default, 4800,
     * and does not throw.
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

    /** Returns the rounding mode for extracted DNA fractions. */
    public static DnaRounding processorRounding() {
        return SERVER_SPEC.isLoaded() ? server.rounding.get() : server.rounding.getDefault();
    }

    /**
     * Returns the run time in ticks for the installed chip, with tier zero for the base machine.
     *
     * @throws IndexOutOfBoundsException if the chip tier is outside 0 to 3
     */
    public static int processorRunTimeTicks(int chipTier) {
        return chipTier == 0 ? processorBaseRunTimeTicks()
                : server.chipRunTimes.get(chipTier - 1).read();
    }

    /**
     * Returns the tank capacity in millibuckets, with tier zero for the base tank.
     *
     * @throws IndexOutOfBoundsException if the tank tier is outside 0 to 4
     */
    public static int processorTankMb(int tankTier) {
        return server.tankBuckets.get(tankTier).read() * MB_PER_BUCKET;
    }

    /**
     * Returns the yield boost of a filter of the given tier, at any wear.
     *
     * @throws IndexOutOfBoundsException if the filter tier is outside 1 to 3
     */
    public static double processorFilterBoost(int filterTier) {
        return serverYield(server.filterBoosts.get(filterTier - 1));
    }

    /**
     * Returns the number of runs a filter of the given tier lasts.
     *
     * @throws IndexOutOfBoundsException if the filter tier is outside 1 to 3
     */
    public static int processorFilterDurability(int filterTier) {
        return server.filterDurabilities.get(filterTier - 1).read();
    }

    /** Returns the millibuckets of water consumed per completed run. */
    public static int processorWaterPerRunMb() {
        return server.waterPerRunMb.read();
    }

    /**
     * Returns the weight at a {@link net.dumbcode.projectnublar.processor.rule.ByproductTable}
     * index.
     *
     * @throws IndexOutOfBoundsException if the index is outside 0 to 4
     */
    public static int processorByproductWeight(int index) {
        return server.byproductWeights.get(index).read();
    }

    /** An integer server setting with a primitive fallback for reads before the file loads. */
    private record ServerInt(ModConfigSpec.IntValue setting, int defaultValue) {
        private static ServerInt define(ModConfigSpec.Builder builder, String key, int defaultValue,
                int min, int max) {
            return new ServerInt(builder.defineInRange(key, defaultValue, min, max), defaultValue);
        }

        private int read() {
            return SERVER_SPEC.isLoaded() ? setting.getAsInt() : defaultValue;
        }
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
        for (Map.Entry<String, ModConfigSpec.IntValue> entry : common.periods.entrySet()) {
            lengths.add(Map.entry(entry.getKey(), entry.getValue().getAsInt()));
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

    /** Returns the seconds from egg placement to the first hatch attempt, default 60. */
    public static int hatchSeconds() {
        return server.hatchSeconds.read();
    }

    /** Returns the lower Incubator wobble interval in seconds, default 30. */
    public static int eggWobbleMinSeconds() {
        return server.eggWobbleMinSeconds.read();
    }

    /** Returns the upper Incubator wobble interval in seconds, default 90. */
    public static int eggWobbleMaxSeconds() {
        return server.eggWobbleMaxSeconds.read();
    }

    /** Returns the peak Incubator wobble angle in degrees, default 4. */
    public static float eggWobbleDegrees() {
        ModConfigSpec.DoubleValue value = server.eggWobbleDegrees;
        return (float) (SERVER_SPEC.isLoaded() ? value.getAsDouble() : value.getDefault());
    }

    /** Returns the minutes of one incubation with the base lamp, default 30. */
    public static int incubationMinutes() {
        return server.incubationMinutes.read();
    }

    /**
     * Returns the share of {@link #incubationMinutes()} that an incubation takes. Tiers above the
     * hot lamp use its key.
     *
     * @param lampTier the bulb tier, from 0 for the base lamp
     * @throws IndexOutOfBoundsException if the tier is negative
     */
    public static double incubationBulbScale(int lampTier) {
        return serverYield(tierValue(server.incubationBulbScales, lampTier));
    }

    /**
     * Returns the units of plant matter that the Incubator holds. Tiers above the large container
     * use its key.
     *
     * @param containerTier the container tier, from 0 for no container
     * @throws IndexOutOfBoundsException if the tier is negative
     */
    public static int incubationPlantMatter(int containerTier) {
        return tierValue(server.incubationPlantMatter, containerTier).read();
    }

    /** Returns the plant matter that a working Incubator uses per minute, default 2. */
    public static int incubationPlantMatterPerMinute() {
        return server.incubationPlantMatterPerMinute.read();
    }

    /** Returns the minutes after which a stalled egg dies, default 5. */
    public static int incubationStallDeathMinutes() {
        return server.incubationStallDeathMinutes.read();
    }

    /** Returns the ticks that an egg incubates between two turns by the arm, default 6,000. */
    public static int incubationArmTurnIntervalTicks() {
        return server.incubationArmTurnIntervalTicks.read();
    }

    /**
     * Returns the light level of a finished Incubator that has power. Tiers above the hot lamp use
     * its key.
     *
     * @param lampTier the bulb tier, from 0 for the base lamp
     * @throws IndexOutOfBoundsException if the tier is negative
     */
    public static int incubationLightLevel(int lampTier) {
        return tierValue(server.incubationLightLevels, lampTier).read();
    }

    /** Returns whether to log hatch rolls, off by default. */
    public static boolean hatchTrace() {
        ModConfigSpec.BooleanValue value = server.hatchTrace;
        return SERVER_SPEC.isLoaded() ? value.getAsBoolean() : value.getDefault();
    }

    /**
     * The {@code editing} block of the server file: what a drive allows in the Sequencer's Edit
     * tab, the genome risk and the hatch roll. The server sends the file to each client, so the
     * screen and the server read the same values. Its getters throw while no server file is loaded.
     */
    public static EditingConfig editing() {
        return server.editing;
    }

    /**
     * The {@code colors} block of the server file: how a clone's layers get their colours, and how
     * strongly a donor tints them. The server sends the file to each client, so the Edit tab's
     * preview and the hatch read the same values.
     */
    public static ColourConfig colours() {
        return server.colours;
    }

    /**
     * The keys of the server file for the body of a dinosaur: growth, mass, death, water, path
     * prices, the reverse and the jump. The server sends the file to each client. Its getters
     * return their defaults while no server file is loaded.
     */
    public static SpeciesCoreConfig species() {
        return server.species;
    }

    /**
     * The keys for the look of a dinosaur: in the client file what a player's game spends on
     * drawing, and in the server file the pigment chances and the yellow horn tips. Its getters
     * return their defaults while the file of the key is not loaded.
     */
    public static AppearanceConfig appearance() {
        return appearance;
    }

    /**
     * The {@code vehicles} block of the server file: how each vehicle drives, and what holds for
     * all of them. The server sends the file to each client, so the client that drives uses the
     * server's values. Its getters return their defaults while no server file is loaded.
     */
    public static VehicleConfig vehicles() {
        return server.vehicles;
    }

    /** The {@code vehicles} block of the client file; {@link VehicleConfig#looks()} gives it. */
    static VehicleConfig.Looks vehicleLooks() {
        return client.vehicleLooks;
    }

    private record OreSettings(ModConfigSpec.DoubleValue rarity, ModConfigSpec.IntValue size) {
    }

    /** The values of the common file; the static block builds the one instance. */
    private static final class Common {
        /** The upgrade tiers with a factor in {@code power.run_cost_factor}, 1 to 3. */
        private static final int RUN_COST_TIERS = 3;
        private static final double RUN_COST_FACTOR_MIN = 1.0;
        private static final double RUN_COST_FACTOR_MAX = 2.0;

        private final ModConfigSpec.BooleanValue breeding;
        private final ModConfigSpec.IntValue columnBottomY;
        private final ModConfigSpec.IntValue columnTopY;
        private final ModConfigSpec.DoubleValue fossilOverMaxChance;
        private final ModConfigSpec.DoubleValue fossilExposedVeinChance;
        private final ModConfigSpec.DoubleValue qualitySpreadSame;
        private final ModConfigSpec.DoubleValue qualitySpreadUp;
        private final ModConfigSpec.DoubleValue qualitySpreadDown;
        private final ModConfigSpec.DoubleValue amberMaxYieldPercent;
        private final ModConfigSpec.DoubleValue fortuneTierUpChancePerLevel;
        private final Map<String, ModConfigSpec.DoubleValue> periodRarities;
        private final Map<String, OreSettings> ores;
        /** Period lengths, oldest first. */
        private final Map<String, ModConfigSpec.IntValue> periods;
        private final Map<String, ModConfigSpec.IntValue> qualityWeights;
        private final ModConfigSpec.BooleanValue teamRebornEnergyBridge;
        /** Numbers, not doubles: TOML reads a whole number such as {@code 2} as an integer. */
        private final ModConfigSpec.ConfigValue<List<? extends Number>> runCostFactor;
        private final ModConfigSpec.IntValue machineBaseDrawFePerTick;
        private final ModConfigSpec.IntValue sequencerSequenceDrawFePerTick;
        /** The run time in seconds of each drive, by drive name. */
        private final Map<String, ModConfigSpec.IntValue> sequencerDriveSeconds;
        /** The minutes of a synthesis run, by chip tier from 0. */
        private final List<ModConfigSpec.IntValue> sequencerSynthesisMinutes;
        private final ModConfigSpec.IntValue sequencerWaterPerRunMb;
        private final ModConfigSpec.IntValue sequencerSugarPerRun;
        private final ModConfigSpec.IntValue sequencerBoneMatterPerRun;
        private final ModConfigSpec.IntValue sequencerPlantMatterPerRun;
        /** The water limit in buckets, by tank tier from 0. */
        private final List<ModConfigSpec.DoubleValue> sequencerTankBuckets;
        /** The limit of each matter in units, by tank tier from 0. */
        private final List<ModConfigSpec.IntValue> sequencerTankMatter;
        /** The FE per working tick of synthesis, by chip tier from 0. */
        private final List<ModConfigSpec.IntValue> sequencerSynthesisDrawFePerTick;
        /** The minutes of one print, by chip tier from 0. */
        private final List<ModConfigSpec.IntValue> printerMinutes;
        /** The chance that an egg breaks without a Leveling Sensor. */
        private final ModConfigSpec.DoubleValue printerBreakChance;
        /** The bone meal that a successful print uses. */
        private final ModConfigSpec.IntValue printerBoneMealPerEgg;
        /** The FE per working tick of a print, by chip tier from 0. */
        private final List<ModConfigSpec.IntValue> printerDrawFePerTick;
        /** The FE per working tick of the Incubator, by bulb tier from 0. */
        private final List<ModConfigSpec.IntValue> incubatorDrawFePerTick;
        private final ModConfigSpec.DoubleValue syringeDamage;
        private final ModConfigSpec.IntValue basicOutputFePerTick;
        private final ModConfigSpec.IntValue basicBufferFe;
        private final ModConfigSpec.IntValue advancedOutputMultiplier;
        private final ModConfigSpec.IntValue advancedFuelMultiplier;
        private final ModConfigSpec.IntValue advancedBufferFe;
        private final ModConfigSpec.BooleanValue overloadTrips;
        private final ModConfigSpec.IntValue copperConduitLoss;
        private final ModConfigSpec.IntValue goldConduitLoss;
        private final ModConfigSpec.IntValue conduitLossCap;
        private final ModConfigSpec.IntValue unpoweredRunTicks;
        private final ModConfigSpec.BooleanValue useScaleAttribute;
        private final Map<String, ModConfigSpec.BooleanValue> worldgenSwitches;

        private Common(ModConfigSpec.Builder builder) {
            defineVersion(builder);
            builder.push("features");
            breeding = builder.comment("Whether the breeding feature is on.")
                    .define("breeding", true);
            builder.pop();

            builder.push("fossils");
            columnBottomY = builder
                    .comment("The lowest y of the fossil column. The column splits into one",
                            "depth band per period, by period length (length_my), the",
                            "youngest on top. A species file with no depth pair of its own",
                            "takes its period's band. Read at each data pack load.")
                    .defineInRange("column_bottom_y", -20, -64, 319);
            columnTopY = builder.comment("The highest y of the fossil column.")
                    .defineInRange("column_top_y", 75, -64, 319);
            periods = definePeriods(builder);
            qualityWeights = Map.ofEntries(
                    defineWeight(builder, "fragmented", 40),
                    defineWeight(builder, "poor", 20),
                    defineWeight(builder, "common", 15),
                    defineWeight(builder, "pristine", 4));
            fossilOverMaxChance = builder
                    .comment("Chance to exceed a skeleton piece's maximum count.")
                    .defineInRange("over_max_chance", 0.05, 0.0, 1.0);
            fossilExposedVeinChance = builder
                    .comment("Chance that a fossil vein or an Amber Ore vein moves to a cave",
                            "wall in its own chunk and depth band. Open sky does not count.",
                            "Fossils seek their own biome group. Amber Ore can move to any",
                            "fossil biome group. A vein touching cave air stays in place.",
                            "A vein with no suitable wall stays buried. 0 turns the move off.")
                    .defineInRange("exposed_vein_chance", 0.47, 0.0, 1.0);
            qualitySpreadSame = builder
                    .comment("Weight for keeping the vein's base quality.")
                    .defineInRange("quality_spread.same", 0.70, 0.0, 1.0);
            qualitySpreadUp = builder
                    .comment("Weight for raising the vein's base quality by one tier.")
                    .defineInRange("quality_spread.up", 0.15, 0.0, 1.0);
            qualitySpreadDown = builder
                    .comment("Weight for lowering the vein's base quality by one tier.")
                    .defineInRange("quality_spread.down", 0.15, 0.0, 1.0);
            amberMaxYieldPercent = builder
                    .comment("Maximum DNA yield from amber, as a percentage of a genome.")
                    .defineInRange("amber_max_yield", 80.0, 0.0, 100.0);
            fortuneTierUpChancePerLevel = builder
                    .comment("Chance per Fortune level to raise fossil quality by one tier.")
                    .defineInRange("fortune_tier_up_chance", 0.075, 0.0, 1.0);
            periodRarities = Map.ofEntries(
                    definePeriodRarity(builder, "carboniferous", 0.5),
                    definePeriodRarity(builder, "jurassic", 2.8),
                    definePeriodRarity(builder, "cretaceous", 2.95));
            ores = Map.ofEntries(
                    defineOre(builder, "single_ore", 1.03545, 1),
                    defineOre(builder, "small_cluster", 0.51415, 4),
                    defineOre(builder, "skeleton_cluster", 0.25675, 15),
                    defineOre(builder, "amber", 0.42, 3));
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
            sequencerSequenceDrawFePerTick = builder
                    .comment("The energy in FE that the Sequencer draws per working tick while",
                            "it sequences a sample on a Hard Drive.",
                            "An SSD draws this x (HDD s / SSD s) x the tier 1 run-cost factor.")
                    .defineInRange("machine_draw.sequencer.sequence", 20, 0, 10_000);
            sequencerSynthesisDrawFePerTick = List.of(
                    defineSynthesisDraw(builder, "base", 20),
                    defineSynthesisDraw(builder, "iron", 30),
                    defineSynthesisDraw(builder, "gold", 55),
                    defineSynthesisDraw(builder, "diamond", 115));
            printerDrawFePerTick = List.of(
                    definePrinterDraw(builder, "base", 20),
                    definePrinterDraw(builder, "iron", 26),
                    definePrinterDraw(builder, "gold", 37),
                    definePrinterDraw(builder, "diamond", 58));
            incubatorDrawFePerTick = List.of(
                    defineIncubatorDraw(builder, "base", 20),
                    defineIncubatorDraw(builder, "warm", 25),
                    defineIncubatorDraw(builder, "warmer", 33),
                    defineIncubatorDraw(builder, "hot", 46));
            basicOutputFePerTick = builder
                    .comment("The energy in FE that a Basic Generator makes per tick while it",
                            "burns. It is also the energy of each fuel tick, so one coal",
                            "(1600 ticks) gives 1600 x this value.")
                    .defineInRange("basic_output_fe_per_tick", 200, 1, 100_000);
            basicBufferFe = builder
                    .comment("The energy in FE that a Basic Generator's buffer holds. The",
                            "default is 5 s of full output.")
                    .defineInRange("basic_buffer_fe", 20_000, 0, 10_000_000);
            advancedOutputMultiplier = builder
                    .comment("A Advanced Generator makes the Basic Generator's FE per tick",
                            "times this factor while it burns fuel.")
                    .defineInRange("advanced_output_multiplier", 4, 1, 64);
            advancedFuelMultiplier = builder
                    .comment("Multiply the furnace burn time of each fuel item by this",
                            "factor in a Advanced Generator.")
                    .defineInRange("advanced_fuel_multiplier", 2, 1, 64);
            advancedBufferFe = builder
                    .comment("The energy in FE that a Advanced Generator's buffer holds.",
                            "At zero it burns fuel but stores and supplies no energy.")
                    .defineInRange("advanced_buffer_fe", 80_000, 0, 10_000_000);
            overloadTrips = builder
                    .comment("When true, a network whose demand is more than the supply of",
                            "its burning generators trips every generator on it. When false,",
                            "nothing trips and the running machines share the supply.")
                    .define("overload_trips", true);
            copperConduitLoss = builder
                    .comment("Loss per copper Power Cable in ten-thousandths (25 = 0.25%).")
                    .defineInRange("conduit_loss.copper", 25, 0, 10_000);
            goldConduitLoss = builder
                    .comment("Loss per Gold Power Cable in ten-thousandths (10 = 0.10%).")
                    .defineInRange("conduit_loss.gold", 10, 0, 10_000);
            conduitLossCap = builder
                    .comment("Maximum loss of a whole line in ten-thousandths (5000 = 50%).")
                    .defineInRange("conduit_loss.cap", 5000, 0, 9000);
            unpoweredRunTicks = builder
                    .comment("The ticks a working machine runs on its own charge when no",
                            "energy comes in (100 = 5 s). It then stops with \"No power\",",
                            "whatever charge it holds. 0 runs a machine only while it is fed.")
                    .defineInRange("unpowered_run_ticks", 100, 0, 1200);
            builder.pop();

            builder.push("sequencer");
            sequencerDriveSeconds = Map.of(
                    "hard_drive", builder
                            .comment("The seconds that one sequencing run takes on a Hard Drive.")
                            .defineInRange("drive_seconds.hard_drive", 20, 1, 3600),
                    "ssd", builder
                            .comment("The seconds that one sequencing run takes on an SSD.")
                            .defineInRange("drive_seconds.ssd", 10, 1, 3600));
            sequencerSynthesisMinutes = List.of(
                    defineSynthesisMinutes(builder, "base", 10),
                    defineSynthesisMinutes(builder, "iron", 7),
                    defineSynthesisMinutes(builder, "gold", 4),
                    defineSynthesisMinutes(builder, "diamond", 2));
            sequencerWaterPerRunMb = builder
                    .comment("The water in mB that one synthesis run takes (1000 = 1 bucket).",
                            "A value above the base tank counts as the base tank.")
                    .defineInRange("ingredients_per_run.water", 500, 1, 32_000);
            sequencerSugarPerRun = defineMatterPerRun(builder, "sugar",
                    "The sugar that one synthesis run takes.");
            sequencerBoneMatterPerRun = defineMatterPerRun(builder, "bone_matter",
                    "The bone matter that one synthesis run takes. A bone meal is 1.");
            sequencerPlantMatterPerRun = defineMatterPerRun(builder, "plant_matter",
                    "The plant matter that one synthesis run takes. A plant item is 1.");
            sequencerTankBuckets = List.of(
                    defineSequencerTankBuckets(builder, "base", 1.0),
                    defineSequencerTankBuckets(builder, "iron", 1.5),
                    defineSequencerTankBuckets(builder, "gold", 2.0),
                    defineSequencerTankBuckets(builder, "diamond", 2.5),
                    defineSequencerTankBuckets(builder, "netherite", 3.0));
            sequencerTankMatter = List.of(
                    defineSequencerTankMatter(builder, "base", 16),
                    defineSequencerTankMatter(builder, "iron", 24),
                    defineSequencerTankMatter(builder, "gold", 32),
                    defineSequencerTankMatter(builder, "diamond", 40),
                    defineSequencerTankMatter(builder, "netherite", 48));
            syringeDamage = builder
                    .comment("Damage in health points per DNA draw. Set to 0 to disable damage.")
                    .defineInRange("syringe_damage", 1.0, 0.0, 1024.0);
            builder.pop();

            builder.push("printer");
            printerMinutes = List.of(
                    definePrinterMinutes(builder, "base", 10),
                    definePrinterMinutes(builder, "iron", 8),
                    definePrinterMinutes(builder, "gold", 6),
                    definePrinterMinutes(builder, "diamond", 4));
            printerBreakChance = builder
                    .comment("The chance that an egg breaks without a Leveling Sensor.",
                            "At 0 no egg breaks. At 1 every egg breaks without the sensor.")
                    .defineInRange("break_chance", 0.10, 0.0, 1.0);
            printerBoneMealPerEgg = builder
                    .comment("The bone meal that a successful print takes from the gauge.",
                            "If the egg breaks, the gauge keeps the bone meal.")
                    .defineInRange("bone_meal_per_egg", 16, 1, PrintRules.GAUGE_UNITS);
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
                    .define(FOSSIL_ORE_SWITCH, true), AMBER_ORE_SWITCH, builder
                    .comment("Whether amber ore generates in new chunks.")
                    .define(AMBER_ORE_SWITCH, true));
            builder.pop();
        }

        private static ModConfigSpec.IntValue defineSynthesisDraw(ModConfigSpec.Builder builder,
                String chip, int drawFe) {
            builder.comment("The energy in FE that the Sequencer draws per working tick",
                    "while it synthesizes. Chip: " + chip + " (base = no chip).");
            return defineTierDraw(builder, "sequencer.synthesis", chip, drawFe);
        }

        private static ModConfigSpec.IntValue definePrinterDraw(ModConfigSpec.Builder builder,
                String chip, int drawFe) {
            builder.comment("The energy in FE that the Egg Printer draws per working tick.",
                    "Chip: " + chip + " (base = no chip).");
            return defineTierDraw(builder, "printer", chip, drawFe);
        }

        private static ModConfigSpec.IntValue defineIncubatorDraw(ModConfigSpec.Builder builder,
                String lamp, int drawFe) {
            builder.comment("The energy in FE that the Incubator draws per tick while at least one",
                    "egg incubates. Lamp: " + lamp + " (base = no bulb).");
            return defineTierDraw(builder, "incubator", lamp, drawFe);
        }

        private static ModConfigSpec.IntValue defineTierDraw(ModConfigSpec.Builder builder,
                String job, String tier, int drawFe) {
            return builder.defineInRange("machine_draw." + job + "." + tier, drawFe, 0, 10_000);
        }

        private static ModConfigSpec.IntValue definePrinterMinutes(ModConfigSpec.Builder builder,
                String chip, int minutes) {
            return builder.comment("The minutes that one print takes.",
                            "Chip: " + chip + " (base = no chip).")
                    .defineInRange("minutes." + chip, minutes, 1, 120);
        }

        private static ModConfigSpec.IntValue defineSynthesisMinutes(ModConfigSpec.Builder builder,
                String chip, int minutes) {
            return builder.comment("The minutes that one synthesis run takes.",
                            "Chip: " + chip + " (base = no chip). The lab speed divides this time.")
                    .defineInRange("synthesis_minutes." + chip, minutes, 1, 27);
        }

        private static ModConfigSpec.IntValue defineMatterPerRun(ModConfigSpec.Builder builder,
                String matter, String meaning) {
            return builder.comment(meaning, "A value above the base tank counts as the base tank.")
                    .defineInRange("ingredients_per_run." + matter, 8, 1, 99);
        }

        private static ModConfigSpec.DoubleValue defineSequencerTankBuckets(
                ModConfigSpec.Builder builder, String tank, double buckets) {
            return builder.comment("The water in buckets that the Sequencer holds.",
                            "Tank upgrade: " + tank + " (base = none).")
                    .defineInRange("tank_buckets." + tank, buckets, 0.5, 32.0);
        }

        private static ModConfigSpec.IntValue defineSequencerTankMatter(
                ModConfigSpec.Builder builder, String tank, int units) {
            return builder.comment("The units that the Sequencer holds of sugar, of bone matter",
                            "and of plant matter, each. Tank upgrade: " + tank + " (base = none).")
                    .defineInRange("tank_matter." + tank, units, 1, 99);
        }

        private static Map.Entry<String, ModConfigSpec.DoubleValue> definePeriodRarity(
                ModConfigSpec.Builder builder, String period, double rarity) {
            return Map.entry(period, builder
                    .comment("Multiplier on veins per chunk for this period.")
                    .defineInRange("periods." + period + ".rarity", rarity, 0.0, 100.0));
        }

        private static Map.Entry<String, OreSettings> defineOre(ModConfigSpec.Builder builder,
                String key, double rarity, int size) {
            return Map.entry(key, new OreSettings(
                    builder.comment("Veins per chunk before period rarity and biome percentage.")
                            .defineInRange("ore_rarity." + key, rarity, 0.0, 64.0),
                    builder.comment("Vein size in blocks. Zero places nothing.")
                            .defineInRange("vein_size." + key, size, 0, 64)));
        }

        private static Map<String, ModConfigSpec.IntValue> definePeriods(
                ModConfigSpec.Builder builder) {
            Map<String, ModConfigSpec.IntValue> periods = new LinkedHashMap<>();
            builder.push("periods");
            periods.put("carboniferous", defineLength(builder, "carboniferous", 60));
            periods.put("jurassic", defineLength(builder, "jurassic", 56));
            periods.put("cretaceous", defineLength(builder, "cretaceous", 79));
            builder.pop();
            return Collections.unmodifiableMap(periods);
        }

        private static ModConfigSpec.IntValue defineLength(ModConfigSpec.Builder builder,
                                                           String period, int lengthMy) {
            return builder.comment("Length in million years, used to split the fossil column.")
                    .defineInRange(period + ".length_my", lengthMy, 1, 1000);
        }

        private static Map.Entry<String, ModConfigSpec.IntValue> defineWeight(
                ModConfigSpec.Builder builder, String quality, int weight) {
            return Map.entry(quality, builder.comment("Relative generation weight of this quality.")
                    .defineInRange("qualities." + quality + ".weight", weight, 0,
                            Integer.MAX_VALUE));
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
        private final ModConfigSpec.DoubleValue labSpeed;
        private final Map<String, QualityWeights> qualities;
        private final ModConfigSpec.DoubleValue specialPieceYieldMultiplier;
        private final ModConfigSpec.IntValue fenceSensorScanIntervalTicks;
        private final ServerInt hatchSeconds;
        private final ServerInt eggWobbleMinSeconds;
        private final ServerInt eggWobbleMaxSeconds;
        private final ModConfigSpec.DoubleValue eggWobbleDegrees;
        private final ServerInt incubationMinutes;
        /** The share of the incubation time, by bulb tier from 0. */
        private final List<ModConfigSpec.DoubleValue> incubationBulbScales;
        /** The plant matter limit in units, by container tier from 0. */
        private final List<ServerInt> incubationPlantMatter;
        private final ServerInt incubationPlantMatterPerMinute;
        private final ServerInt incubationStallDeathMinutes;
        private final ServerInt incubationArmTurnIntervalTicks;
        /** The light level of the lamp, by bulb tier from 0. */
        private final List<ServerInt> incubationLightLevels;
        private final ModConfigSpec.BooleanValue hatchTrace;
        private final ModConfigSpec.IntValue processorBaseRunTimeTicks;
        private final ModConfigSpec.EnumValue<DnaRounding> rounding;
        private final List<ServerInt> chipRunTimes;
        private final List<ServerInt> tankBuckets;
        private final List<ModConfigSpec.DoubleValue> filterBoosts;
        private final List<ServerInt> filterDurabilities;
        private final ServerInt waterPerRunMb;
        private final List<ServerInt> byproductWeights;
        private final EditingConfig editing;
        private final ColourConfig colours;
        private final SpeciesCoreConfig species;
        private final AppearanceConfig.ServerKeys appearance;
        private final VehicleConfig vehicles;

        // Common must be built first: each server yield shares its quality's common weight.
        private Server(ModConfigSpec.Builder builder) {
            defineVersion(builder);
            builder.push("machines");
            labSpeed = builder
                    .comment("This factor divides the run time of each lab machine.",
                            "It multiplies the power per tick and the plant matter that the",
                            "Incubator uses per minute. Above 1, the energy buffer grows",
                            "by the same factor. Each tick costs a whole number of FE.",
                            "Below 0.5, a run can cost up to about 20 % more or less.")
                    .defineInRange("speed_factor", LAB_SPEED_DEFAULT, 0.1, 10.0);
            builder.pop();

            builder.push("fossils");
            qualities = Map.ofEntries(
                    defineYield(builder, "fragmented", 5.0),
                    defineYield(builder, "poor", 7.5),
                    defineYield(builder, "common", 10.0),
                    defineYield(builder, "pristine", 30.0));
            specialPieceYieldMultiplier = builder
                    .comment("DNA yield multiplier for a special fossil piece.")
                    .defineInRange("special_piece_yield_multiplier", 1.5, 0.0, 10.0);
            builder.pop();

            builder.push("scan");
            fenceSensorScanIntervalTicks = builder
                    .comment("The ticks between two scans of a dinosaur's electric fence",
                            "sensor (20 = once a second). The sensor looks for electric",
                            "fences within 10 blocks while the animal is starving. A lower",
                            "value reacts sooner and costs more server time.")
                    .defineInRange("fence_sensor_interval_ticks", 20, 1, 200);
            builder.pop();

            builder.push("incubation");
            builder.comment("Seconds from egg placement to the first hatch attempt.");
            hatchSeconds = ServerInt.define(builder, "hatch_seconds", 60, 3, 3600);
            builder.comment("Minimum seconds between egg wobbles in the Incubator.");
            eggWobbleMinSeconds = ServerInt.define(builder, "egg_wobble_interval_min", 30, 1, 3600);
            builder.comment("Maximum seconds between egg wobbles in the Incubator.");
            eggWobbleMaxSeconds = ServerInt.define(builder, "egg_wobble_interval_max", 90, 1, 3600);
            eggWobbleDegrees = builder
                    .comment("Peak egg wobble angle in the Incubator, in degrees.")
                    .defineInRange("egg_wobble_degrees", 4.0, 0.0, 15.0);
            builder.comment("The minutes that one egg incubates with the base lamp.");
            incubationMinutes = ServerInt.define(builder, "minutes", 30, 1, 240);
            incubationBulbScales = List.of(
                    defineBulbScale(builder, "base", 1.0),
                    defineBulbScale(builder, "warm", 25.0 / 30.0),
                    defineBulbScale(builder, "warmer", 20.0 / 30.0),
                    defineBulbScale(builder, "hot", 15.0 / 30.0));
            incubationPlantMatter = List.of(
                    definePlantMatterLimit(builder, "none", 100),
                    definePlantMatterLimit(builder, "small", 150),
                    definePlantMatterLimit(builder, "large", 200));
            builder.comment("The plant matter that one Incubator uses per minute while at least",
                    "one egg incubates. Nine eggs use as much as one.");
            incubationPlantMatterPerMinute =
                    ServerInt.define(builder, "plant_matter_per_minute", 2, 0, 1200);
            builder.comment("An egg that stops incubating for this many minutes dies.");
            incubationStallDeathMinutes =
                    ServerInt.define(builder, "stall_death_minutes", 5, 1, 120);
            builder.comment("The ticks that an egg incubates between two turns by the arm",
                    "(6000 = 5 minutes).");
            incubationArmTurnIntervalTicks =
                    ServerInt.define(builder, "arm_turn_interval_ticks", 6000, 20, 72_000);
            incubationLightLevels = List.of(
                    defineLightLevel(builder, "base", 9),
                    defineLightLevel(builder, "warm", 11),
                    defineLightLevel(builder, "warmer", 13),
                    defineLightLevel(builder, "hot", 15));
            builder.pop();

            builder.push("debug");
            hatchTrace = builder.comment("Log the rolls for each hatch.")
                    .define("hatch_trace", false);
            builder.pop();

            builder.push("processor");
            processorBaseRunTimeTicks = builder
                    .comment("The ticks one Processor run takes with no computer chip",
                            "(4800 = 4 minutes). A computer chip sets its own run time.",
                            "The lab speed divides this time.")
                    .defineInRange("base_run_time_ticks", PROCESSOR_BASE_RUN_TIME_TICKS_DEFAULT, 1,
                            Short.MAX_VALUE);
            rounding = builder
                    .comment("Round extracted DNA to the nearest half or whole percent.",
                            "NONE keeps the exact yield.")
                    .defineEnum("rounding", DnaRounding.WHOLE);
            chipRunTimes = List.of(
                    defineChipTime(builder, "iron", IRON_RUN_TIME_TICKS_DEFAULT),
                    defineChipTime(builder, "gold", GOLD_RUN_TIME_TICKS_DEFAULT),
                    defineChipTime(builder, "diamond", DIAMOND_RUN_TIME_TICKS_DEFAULT));
            tankBuckets = List.of(
                    defineTankBuckets(builder, "base", 2),
                    defineTankBuckets(builder, "iron", 3),
                    defineTankBuckets(builder, "gold", 4),
                    defineTankBuckets(builder, "diamond", 8),
                    defineTankBuckets(builder.comment("Start value for playtesting (G4)."),
                            "netherite", 12));
            filterBoosts = List.of(
                    defineFilterBoost(builder, "iron", 0.15),
                    defineFilterBoost(builder, "gold", 0.20),
                    defineFilterBoost(builder, "diamond", 0.25));
            filterDurabilities = List.of(
                    defineFilterDurability(builder, "iron", 150),
                    defineFilterDurability(builder, "gold", 250),
                    defineFilterDurability(builder, "diamond", 500));
            builder.comment("Water consumed at the end of one Processor run, in millibuckets.");
            waterPerRunMb = ServerInt.define(builder, "water_per_run_mb", WATER_PER_RUN_MB_DEFAULT,
                    0, 32_000);
            byproductWeights = List.of(
                    defineByproductWeight(builder, "sand", 35),
                    defineByproductWeight(builder, "gravel", 35),
                    defineByproductWeight(builder, "iron_nugget", 13),
                    defineByproductWeight(builder, "gold_nugget", 12),
                    defineByproductWeight(builder, "diamond", 1));
            builder.pop();
            editing = new EditingConfig(builder);
            colours = new ColourConfig(builder);
            species = new SpeciesCoreConfig(builder);
            appearance = new AppearanceConfig.ServerKeys(builder);
            vehicles = new VehicleConfig(builder);
        }

        private static ModConfigSpec.DoubleValue defineBulbScale(ModConfigSpec.Builder builder,
                String lamp, double scale) {
            return builder.comment("The incubation time is the key minutes times this number.",
                            "Lamp: " + lamp + " (base = no bulb).")
                    .defineInRange("bulb_scale." + lamp, scale, 0.05, 4.0);
        }

        private static ServerInt definePlantMatterLimit(ModConfigSpec.Builder builder,
                String container, int units) {
            builder.comment("The units of plant matter that the Incubator holds. One item is 1.",
                    "Container: " + container + ".");
            return ServerInt.define(builder, "plant_matter." + container, units, 1, 10_000);
        }

        private static ServerInt defineLightLevel(ModConfigSpec.Builder builder, String lamp,
                int level) {
            builder.comment("The light level of an Incubator that has power.",
                    "Lamp: " + lamp + " (base = no bulb).");
            return ServerInt.define(builder, "light_level." + lamp, level, 0, 15);
        }

        private static ServerInt defineChipTime(ModConfigSpec.Builder builder, String tier,
                int ticks) {
            builder.comment("Ticks per Processor run with the " + tier + " computer chip.",
                    "The lab speed divides this time.");
            return ServerInt.define(builder, "run_time_ticks." + tier, ticks, 1, Short.MAX_VALUE);
        }

        private static ServerInt defineTankBuckets(ModConfigSpec.Builder builder, String tier,
                int buckets) {
            builder.comment("Water capacity of the " + tier + " Processor tank, in buckets.");
            return ServerInt.define(builder, "tank_buckets." + tier, buckets, 1, 32);
        }

        private static ModConfigSpec.DoubleValue defineFilterBoost(ModConfigSpec.Builder builder,
                String tier, double boost) {
            return builder.comment("Fraction of the base DNA yield added by the "
                            + tier + " filter. Wear does not lower it.")
                    .defineInRange("filter_boost." + tier, boost, 0.0, 10.0);
        }

        private static ServerInt defineFilterDurability(ModConfigSpec.Builder builder, String tier,
                int runs) {
            builder.comment("Number of Processor runs a new " + tier + " filter lasts.");
            return ServerInt.define(builder, "filter_durability." + tier, runs, 1, 100_000);
        }

        private static ServerInt defineByproductWeight(ModConfigSpec.Builder builder, String item,
                int weight) {
            builder.comment("Relative weight of " + item.replace('_', ' ')
                    + " in the by-product roll. Zero disables this result.");
            return ServerInt.define(builder, "byproduct_weight." + item, weight, 0, 1_000_000);
        }

        private static Map.Entry<String, QualityWeights> defineYield(ModConfigSpec.Builder builder,
                String quality, double defaultYield) {
            var dnaYield = builder
                    .comment("Base DNA yield for this quality, from 0 to 100 percent of a genome.")
                    .defineInRange("qualities." + quality + ".dna_yield", defaultYield, 0.0, 100.0);
            return Map.entry(quality, new QualityWeights(common.qualityWeights.get(quality),
                    dnaYield));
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
        private final ModConfigSpec.BooleanValue fullSpeciesNames;
        private final ModConfigSpec.BooleanValue screenReducedMotion;
        private final ModConfigSpec.ConfigValue<String> screenContrast;
        private final AppearanceConfig.ClientKeys appearance;
        private final VehicleConfig.Looks vehicleLooks;

        private Client(ModConfigSpec.Builder builder) {
            defineVersion(builder);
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
                    .defineInRange("range", 12, 1, 32);
            builder.pop();
            builder.push("names");
            fullSpeciesNames = builder
                    .comment("Show the full species name, such as Tyrannosaurus Rex, instead of",
                            "the genus only, such as Tyrannosaurus, everywhere a species name",
                            "shows. A change applies at the next resource reload (F3 + T) or",
                            "restart.")
                    .translation(FULL_SPECIES_NAMES_TRANSLATION)
                    .define("full_species_names", false);
            builder.pop();
            builder.push("screen");
            screenReducedMotion = builder
                    .comment("When true, machine screens show their changes with no slide,",
                            "spring or pulse motion.")
                    .define("reduced_motion", false);
            // Arrays.asList, not List.of: the load-time check asks contains(null) for a missing
            // key, and List.of throws on that.
            screenContrast = builder
                    .comment("The contrast of machine screens: standard, medium or high.")
                    .defineInList("contrast", "standard",
                            Arrays.asList("standard", "medium", "high"));
            builder.pop();
            appearance = new AppearanceConfig.ClientKeys(builder);
            vehicleLooks = new VehicleConfig.Looks(builder);
        }
    }

    /** The generation weight and DNA yield under {@code fossils.qualities.<name>}. */
    public static final class QualityWeights {
        private final ModConfigSpec.IntValue weight;
        private final ModConfigSpec.DoubleValue dnaYield;

        private QualityWeights(ModConfigSpec.IntValue weight, ModConfigSpec.DoubleValue dnaYield) {
            this.weight = weight;
            this.dnaYield = dnaYield;
        }

        /** Returns the common config weight for generation. */
        public ModConfigSpec.IntValue weight() {
            return weight;
        }

        /** Returns the synced DNA yield, or its default before the server file loads. */
        public double yieldPercent() {
            return serverYield(dnaYield);
        }
    }
}
