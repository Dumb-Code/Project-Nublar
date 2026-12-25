package net.dumbcode.projectnublar.config;

import java.util.Arrays;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The keys for the look of a dinosaur (F2.4). The client file ({@link NublarConfig#CLIENT_FILE})
 * holds the sections {@code render}, {@code detail} and {@code debug}: what a player's own game
 * spends on drawing. The server file ({@link NublarConfig#SERVER_FILE}) holds the sections {@code
 * pigment} and {@code look}: what hatches. {@link NublarConfig#appearance()} gives the one
 * instance.
 *
 * <p>Each getter reads the loaded value, so a reload reaches the next call. While its file is not
 * loaded, and for a value that is not a number, it returns the default of its key. All defaults are
 * start values, tuned in game.
 *
 * <p>Thread-safe: it holds no changing state of its own, and the server thread and the client
 * thread only read the values that the loader's thread loads.
 */
public final class AppearanceConfig {
    private static final String TUNED = "Start value, tuned in game.";
    private static final int MAX_DAYS = 1000;

    private final ClientKeys client;
    private final ServerKeys server;

    /** Joins the keys of the two files. {@link NublarConfig} calls it once. */
    AppearanceConfig(ClientKeys client, ServerKeys server) {
        this.client = client;
        this.server = server;
    }

    /**
     * Returns how many baked skins the game keeps ({@code render.bake_cache_size} in the client
     * file), 1 to 512.
     */
    public int bakeCacheSize() {
        return read(NublarConfig.CLIENT_SPEC, client.bakeCacheSize);
    }

    /**
     * Returns the number of baked skins up to which the cache grows for animals with edited colours
     * or a pigment condition ({@code render.bake_edited_ceiling} in the client file), 1 to 512. It
     * is never below {@link #bakeCacheSize()}.
     */
    public int bakeEditedCeiling() {
        return Math.max(bakeCacheSize(), read(NublarConfig.CLIENT_SPEC, client.bakeEditedCeiling));
    }

    /**
     * Returns how far in blocks past a distance line an animal must be before its detail changes
     * ({@code detail.added_gap_blocks} in the client file), 0 to 16.
     */
    public double addedGapBlocks() {
        return read(NublarConfig.CLIENT_SPEC, client.addedGapBlocks);
    }

    /**
     * Returns whether the log gets the number of dinosaurs that the game draws ({@code
     * debug.render_counts} in the client file).
     */
    public boolean renderCounts() {
        ModConfigSpec.BooleanValue setting = client.renderCounts;
        return NublarConfig.CLIENT_SPEC.isLoaded() ? setting.getAsBoolean() : setting.getDefault();
    }

    /**
     * Returns the values of the {@code pigment} section of the server file as one immutable value,
     * for the pure pigment rolls. Make it once per roll, not per frame.
     */
    public PigmentRates pigmentRates() {
        return server.pigment.read();
    }

    /**
     * Returns the chance that a lab clone of a Triceratops hatches with yellow horn tips ({@code
     * look.yellow_tip_chance} in the server file), 0 to 1.
     */
    public double yellowTipChance() {
        return read(NublarConfig.SERVER_SPEC, server.yellowTipChance);
    }

    private static int read(ModConfigSpec file, ModConfigSpec.IntValue setting) {
        return file.isLoaded() ? setting.getAsInt() : setting.getDefault();
    }

    /** The loader's range correction leaves NaN in the file, so this read gives the default. */
    private static double read(ModConfigSpec file, ModConfigSpec.DoubleValue setting) {
        if (!file.isLoaded()) {
            return setting.getDefault();
        }
        double value = setting.getAsDouble();
        return Double.isNaN(value) ? setting.getDefault() : value;
    }

    /** Defines a chance or another share from 0 to 1. */
    private static ModConfigSpec.DoubleValue defineShare(
            ModConfigSpec.Builder builder, String key, double defaultShare, String... meaning) {
        return builder.comment(tuned(meaning)).defineInRange(key, defaultShare, 0.0, 1.0);
    }

    /** Defines a number of whole in-game days. */
    private static ModConfigSpec.IntValue defineDays(
            ModConfigSpec.Builder builder, String key, int defaultDays, String... meaning) {
        return builder.comment(tuned(meaning)).defineInRange(key, defaultDays, 1, MAX_DAYS);
    }

    /** Returns the comment lines of a key with {@link #TUNED} as the last one. */
    private static String[] tuned(String... meaning) {
        String[] lines = Arrays.copyOf(meaning, meaning.length + 1);
        lines[meaning.length] = TUNED;
        return lines;
    }

    /** The keys of the client file. */
    static final class ClientKeys {
        private static final int MAX_BAKED_SKINS = 512;

        private final ModConfigSpec.IntValue bakeCacheSize;
        private final ModConfigSpec.IntValue bakeEditedCeiling;
        private final ModConfigSpec.DoubleValue addedGapBlocks;
        private final ModConfigSpec.BooleanValue renderCounts;

        /** Defines the keys. The client holder of {@link NublarConfig} calls it once. */
        ClientKeys(ModConfigSpec.Builder builder) {
            builder.push("render");
            bakeCacheSize =
                    builder.comment(
                                    "How many finished dinosaur skins the game keeps. When more",
                                    "different dinosaurs are in view, some show the plain colors",
                                    "of their kind. A higher value uses more video memory.",
                                    TUNED)
                            .defineInRange("bake_cache_size", 32, 1, MAX_BAKED_SKINS);
            bakeEditedCeiling =
                    builder.comment(
                                    "How far that number can grow for dinosaurs with colors that a",
                                    "player chose or with a pigment condition such as albino. A",
                                    "value below bake_cache_size counts as bake_cache_size.",
                                    TUNED)
                            .defineInRange("bake_edited_ceiling", 128, 1, MAX_BAKED_SKINS);
            builder.pop();
            builder.push("detail");
            addedGapBlocks =
                    builder.comment(
                                    "A far dinosaur moves in fewer frames. This is how far in",
                                    "blocks it must be past the distance of such a change, in each",
                                    "direction, so that it does not switch to and fro. " + TUNED)
                            .defineInRange("added_gap_blocks", 4.0, 0.0, 16.0);
            builder.pop();
            builder.push("debug");
            renderCounts =
                    builder.comment(
                                    "Log how many dinosaurs the game draws, and how many it draws",
                                    "more than once in a frame, every 600 frames.")
                            .define("render_counts", false);
            builder.pop();
        }
    }

    /** The keys of the server file. */
    static final class ServerKeys {
        private final PigmentKeys pigment;
        private final ModConfigSpec.DoubleValue yellowTipChance;

        /** Defines the keys. The server holder of {@link NublarConfig} calls it once. */
        ServerKeys(ModConfigSpec.Builder builder) {
            pigment = new PigmentKeys(builder, PigmentRates.DEFAULTS);
            builder.push("look");
            yellowTipChance =
                    defineShare(
                            builder,
                            "yellow_tip_chance",
                            0.1,
                            "The chance, 0 to 1, that a cloned Triceratops hatches with yellow",
                            "horn tips.");
            builder.pop();
        }
    }

    /** The {@code pigment} keys; {@link PigmentRates} says what each one does. */
    private static final class PigmentKeys {
        private final TierKeys common;
        private final TierKeys uncommon;
        private final TierKeys rare;
        private final TierKeys veryRare;
        private final ModConfigSpec.DoubleValue biomePull;
        private final ModConfigSpec.DoubleValue comboChance;
        private final ModConfigSpec.DoubleValue strengthMin;
        private final ModConfigSpec.DoubleValue strengthMax;
        private final ModConfigSpec.DoubleValue abundantGrowthMin;
        private final ModConfigSpec.DoubleValue abundantGrowthMax;
        private final VitiligoKeys vitiligo;
        private final ModConfigSpec.DoubleValue chimeraChance;
        private final ModConfigSpec.DoubleValue chimeraPatchworkChance;
        private final DonorKeys donors;

        private PigmentKeys(ModConfigSpec.Builder builder, PigmentRates rates) {
            builder.push("pigment");
            common =
                    TierKeys.define(
                            builder,
                            "common",
                            rates.commonShowChance(),
                            rates.commonCarrierChance());
            uncommon =
                    TierKeys.define(
                            builder,
                            "uncommon",
                            rates.uncommonShowChance(),
                            rates.uncommonCarrierChance());
            rare =
                    TierKeys.define(
                            builder, "rare", rates.rareShowChance(), rates.rareCarrierChance());
            veryRare =
                    TierKeys.define(
                            builder,
                            "very_rare",
                            rates.veryRareShowChance(),
                            rates.veryRareCarrierChance());
            biomePull =
                    builder.comment(
                                    "How much fossils of one kind of biome raise the pigment",
                                    "conditions that fit it: 0.5 makes them half as likely again",
                                    "when all DNA is from there; 0 turns it off. " + TUNED)
                            .defineInRange("biome_pull", rates.biomePull(), 0.0, 10.0);
            comboChance =
                    defineShare(
                            builder,
                            "combo_chance",
                            rates.comboChance(),
                            "The share, 0 to 1, of unedited lab clones that show two pigment",
                            "conditions or more.");
            strengthMin =
                    defineShare(
                            builder,
                            "strength_min",
                            rates.strengthMin(),
                            "The weakest look of a pigment condition, 0 to 1; at 1 its color",
                            "shows in full. When strength_max is below it, both take this value.");
            strengthMax =
                    defineShare(
                            builder,
                            "strength_max",
                            rates.strengthMax(),
                            "The strongest look of a pigment condition, 0 to 1.");
            abundantGrowthMin =
                    defineShare(
                            builder,
                            "abundant_growth_min",
                            rates.abundantGrowthMin(),
                            "How far, 0 to 1, the pattern of an abundant dinosaur grows at least.",
                            "When abundant_growth_max is below it, both take this value.");
            abundantGrowthMax =
                    defineShare(
                            builder,
                            "abundant_growth_max",
                            rates.abundantGrowthMax(),
                            "How far, 0 to 1, the pattern of an abundant dinosaur grows at most.");
            vitiligo = new VitiligoKeys(builder, rates);
            chimeraChance =
                    defineShare(
                            builder,
                            "chimera_chance",
                            rates.chimeraChance(),
                            "The chance, 0 to 1, that a dinosaur hatches as a chimera, with two",
                            "looks on one body.");
            chimeraPatchworkChance =
                    defineShare(
                            builder,
                            "chimera_patchwork_chance",
                            rates.chimeraPatchworkChance(),
                            "The chance, 0 to 1, that a chimera is a patchwork and not two",
                            "halves.");
            donors = new DonorKeys(builder, rates);
            builder.pop();
        }

        private PigmentRates read() {
            return new PigmentRates(
                    readServer(common.showChance),
                    readServer(common.carrierChance),
                    readServer(uncommon.showChance),
                    readServer(uncommon.carrierChance),
                    readServer(rare.showChance),
                    readServer(rare.carrierChance),
                    readServer(veryRare.showChance),
                    readServer(veryRare.carrierChance),
                    readServer(biomePull),
                    readServer(comboChance),
                    readServer(strengthMin),
                    readServer(strengthMax),
                    readServer(abundantGrowthMin),
                    readServer(abundantGrowthMax),
                    readServer(vitiligo.adultChance),
                    readServer(vitiligo.windowDays),
                    readServer(vitiligo.stressFactor),
                    readServer(vitiligo.spreadDaysMin),
                    readServer(vitiligo.spreadDaysMax),
                    readServer(vitiligo.stopChance),
                    readServer(chimeraChance),
                    readServer(chimeraPatchworkChance),
                    readServer(donors.axolotl),
                    readServer(donors.blackCat),
                    readServer(donors.blueParrot),
                    readServer(donors.horse),
                    readServer(donors.calicoCat));
        }

        private static double readServer(ModConfigSpec.DoubleValue setting) {
            return AppearanceConfig.read(NublarConfig.SERVER_SPEC, setting);
        }

        private static int readServer(ModConfigSpec.IntValue setting) {
            return AppearanceConfig.read(NublarConfig.SERVER_SPEC, setting);
        }
    }

    /** The two chances of the conditions of one rarity. */
    private record TierKeys(
            ModConfigSpec.DoubleValue showChance, ModConfigSpec.DoubleValue carrierChance) {
        private static TierKeys define(
                ModConfigSpec.Builder builder,
                String tier,
                double defaultShowChance,
                double defaultCarrierChance) {
            String name = tier.replace('_', ' ');
            return new TierKeys(
                    defineShare(
                            builder,
                            tier + ".show_chance",
                            defaultShowChance,
                            "The chance, 0 to 1, that a lab clone shows one given " + name,
                            "pigment condition."),
                    defineShare(
                            builder,
                            tier + ".carrier_chance",
                            defaultCarrierChance,
                            "The chance, 0 to 1, that a lab clone carries one given " + name,
                            "pigment condition that does not show. Its young can show it."));
        }
    }

    /** The {@code pigment.vitiligo_*} keys. */
    private static final class VitiligoKeys {
        private final ModConfigSpec.DoubleValue adultChance;
        private final ModConfigSpec.IntValue windowDays;
        private final ModConfigSpec.DoubleValue stressFactor;
        private final ModConfigSpec.IntValue spreadDaysMin;
        private final ModConfigSpec.IntValue spreadDaysMax;
        private final ModConfigSpec.DoubleValue stopChance;

        private VitiligoKeys(ModConfigSpec.Builder builder, PigmentRates rates) {
            adultChance =
                    defineShare(
                            builder,
                            "vitiligo_adult_chance",
                            rates.vitiligoAdultChance(),
                            "The chance, 0 to 1, that a dinosaur gets vitiligo (white patches that",
                            "spread) in its first vitiligo_window_days days as an adult.");
            windowDays =
                    defineDays(
                            builder,
                            "vitiligo_window_days",
                            rates.vitiligoWindowDays(),
                            "The number of in-game days, from the day that a dinosaur is an adult,",
                            "on which vitiligo can start.");
            stressFactor =
                    builder.comment(
                                    "How many times more likely vitiligo starts on a day on which",
                                    "the dinosaur is stressed. It has no effect until dinosaurs",
                                    "have stress. " + TUNED)
                            .defineInRange(
                                    "vitiligo_stress_factor",
                                    rates.vitiligoStressFactor(),
                                    1.0,
                                    10.0);
            spreadDaysMin =
                    defineDays(
                            builder,
                            "vitiligo_spread_days_min",
                            rates.vitiligoSpreadDaysMin(),
                            "The least in-game days that vitiligo takes to spread. When",
                            "vitiligo_spread_days_max is below it, both take this value.");
            spreadDaysMax =
                    defineDays(
                            builder,
                            "vitiligo_spread_days_max",
                            rates.vitiligoSpreadDaysMax(),
                            "The most in-game days that vitiligo takes to spread.");
            stopChance =
                    defineShare(
                            builder,
                            "vitiligo_stop_chance",
                            rates.vitiligoStopChance(),
                            "The chance, 0 to 1, that vitiligo stops before it has spread in",
                            "full.");
        }
    }

    /** The {@code pigment.donor_chance.*} keys. */
    private static final class DonorKeys {
        private final ModConfigSpec.DoubleValue axolotl;
        private final ModConfigSpec.DoubleValue blackCat;
        private final ModConfigSpec.DoubleValue blueParrot;
        private final ModConfigSpec.DoubleValue horse;
        private final ModConfigSpec.DoubleValue calicoCat;

        private DonorKeys(ModConfigSpec.Builder builder, PigmentRates rates) {
            axolotl =
                    defineShare(
                            builder,
                            "donor_chance.axolotl",
                            rates.donorChanceAxolotl(),
                            "The leucistic (pale) chance, 0 to 1, that pink axolotl DNA adds at a",
                            "full donor share (editing.donor_max_share).");
            blackCat =
                    defineShare(
                            builder,
                            "donor_chance.black_cat",
                            rates.donorChanceBlackCat(),
                            "The melanistic (black) chance, 0 to 1, that black cat DNA adds at a",
                            "full donor share.");
            blueParrot =
                    defineShare(
                            builder,
                            "donor_chance.blue_parrot",
                            rates.donorChanceBlueParrot(),
                            "The axanthic (no yellow) chance, 0 to 1, that blue parrot DNA adds",
                            "at a full donor share.");
            horse =
                    defineShare(
                            builder,
                            "donor_chance.horse",
                            rates.donorChanceHorse(),
                            "What horse DNA adds to vitiligo_adult_chance at a full donor share,",
                            "0 to 1.");
            calicoCat =
                    defineShare(
                            builder,
                            "donor_chance.calico_cat",
                            rates.donorChanceCalicoCat(),
                            "What calico cat DNA adds to chimera_chance at a full donor share, 0",
                            "to 1.");
        }
    }
}
