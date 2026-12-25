package net.dumbcode.projectnublar.data;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ColourSolve;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.ColourConfig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Tests the {@code colors} values of the server config with the mod's own species files. When one
 * of them cannot give each colour layer its own shade ({@link ColourSolve}), the game uses the
 * defaults of the three shade values ({@link ColourConfig.Shades}), and the log gets one line. So
 * no config value can leave a species of the mod without its file.
 *
 * <p>The test runs at each species load ({@link #testForLoad}) and at each change of the server
 * file ({@link #listen}): at a world start the game loads the data packs before that file. It
 * always reads the values of the file itself, so corrected values count again, and each world gets
 * the answer for its own values.
 *
 * <p>Thread-safe: a species load runs on the server thread, and a change of the file can come from
 * the thread of the file watcher.
 */
public final class ColourConfigCheck {
    private static final ColourConfigCheck game =
            new ColourConfigCheck(
                    NublarConfig.colours(),
                    SpeciesReloadListener::builtInFile,
                    message -> Constants.LOG.warn("{}", message));

    private final ColourConfig colours;
    private final Function<Identifier, Optional<JsonElement>> builtInFiles;
    private final Consumer<String> warningLog;

    /** The shade values of the last test; null before the first one. */
    private ColourConfig.@Nullable Shades tested;

    /**
     * Creates the check of one {@code colors} block; the game has one.
     *
     * @param colours the block; its shade state changes
     * @param builtInFiles the built-in file of a species file id, empty when there is none
     * @param warningLog receives one line for each test after which the game uses the defaults
     */
    ColourConfigCheck(
            ColourConfig colours,
            Function<Identifier, Optional<JsonElement>> builtInFiles,
            Consumer<String> warningLog) {
        this.colours = Objects.requireNonNull(colours, "colours");
        this.builtInFiles = Objects.requireNonNull(builtInFiles, "builtInFiles");
        this.warningLog = Objects.requireNonNull(warningLog, "warningLog");
    }

    /**
     * Tests the values after each change of the rules ({@link RuleReloads#onChange}). The set-up of
     * each loader calls it one time per game.
     */
    public static void listen() {
        RuleReloads.onChange(ColourConfigCheck::rulesChanged);
    }

    /**
     * Tests changed values, then lets a species load that ran before the server file judge its
     * files with them. That load publishes its records, which calls this method again; the values
     * are tested and the load is done by then, so nothing runs twice.
     */
    static void rulesChanged() {
        game.testChangedValues(loadedSpecies());
        SpeciesReloadListener.judgeEarlyLoadAgain();
    }

    /**
     * Tests the values for a species load.
     *
     * @param fileIds the species file ids of the load
     * @return the values that the game uses now, for the checks of the load
     */
    static ColourGates testForLoad(Collection<Identifier> fileIds) {
        game.test(fileIds);
        return game.colours.gates();
    }

    /** The species of the loaded records: a file of the mod has the id of its entity type. */
    private static List<Identifier> loadedSpecies() {
        return SpeciesRegistry.records().values().stream().map(SpeciesData::entityType).toList();
    }

    /**
     * Tests the shade values when they are not those of the last test. A data load changes the
     * rules too, but it has made its test already.
     *
     * @param species the species file ids; with none, before the first load and on the client of a
     *     dedicated server, the game uses the values of the file with no test
     */
    synchronized void testChangedValues(Collection<Identifier> species) {
        var configured = ColourConfig.Shades.of(colours.configured());
        if (species.isEmpty()) {
            tested = null;
            colours.useShades(configured);
        } else if (!configured.equals(tested)) {
            test(species);
        }
    }

    /**
     * Tests the shade values of the config file and publishes the ones that the game uses.
     *
     * @param species the species file ids; one with no built-in file does not count
     */
    synchronized void test(Collection<Identifier> species) {
        ColourGates configured = colours.configured();
        var shades = ColourConfig.Shades.of(configured);
        // The defaults need no test: a unit test holds the shipped files to them.
        Optional<Identifier> unsolved =
                shades.equals(ColourConfig.Shades.DEFAULTS)
                        ? Optional.empty()
                        : species.stream()
                                .sorted()
                                .filter(fileId -> !hasSolutions(fileId, configured))
                                .findFirst();
        tested = shades;
        colours.useShades(unsolved.isPresent() ? ColourConfig.Shades.DEFAULTS : shades);
        unsolved.ifPresent(fileId ->
                warningLog.accept(
                        "The mod's species file "
                                + fileId
                                + " cannot give each color layer its own shade with"
                                + " colors.min_difference "
                                + configured.minDifference()
                                + ", colors.family_hue_span "
                                + configured.familyHueSpan()
                                + " and colors.lightness_step "
                                + configured.lightnessStep()
                                + " of the server config; the game uses the default values"
                                + " of these three keys until you change them"));
    }

    private boolean hasSolutions(Identifier fileId, ColourGates configured) {
        return builtInFiles
                .apply(fileId)
                .flatMap(json -> SpeciesData.CODEC.parse(JsonOps.INSTANCE, json).result())
                .map(data ->
                        hasSolutions(data.entityType(), data.look().withoutRepeats(), configured))
                .orElse(true);
    }

    private static boolean hasSolutions(
            Identifier species, SpeciesData.Look look, ColourGates configured) {
        for (Gender sex : Gender.values()) {
            if (!ColourSolve.hasSolution(species, look, sex, configured)) {
                return false;
            }
        }
        return true;
    }
}
