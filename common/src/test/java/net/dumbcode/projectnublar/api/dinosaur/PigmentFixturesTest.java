package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.IntBinaryOperator;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.Test;

/**
 * The approved pigment looks: the game gives the texels of the reference tool, {@code
 * tools/pigment/step.py}, for every skin. {@code tools/pigment/make_fixtures.py} writes the files.
 */
class PigmentFixturesTest {
    private static final Path FIXTURES = Path.of("common/src/test/resources/pigment/fixtures");
    private static final Path TABLES =
            Path.of("common/src/main/resources/assets/projectnublar/pigment");

    /** One file per skin and sex of the art manifest. */
    private static final int FILES = 22;

    private static final int LEVEL_TOLERANCE = 1;
    private static final double SHIFT_TOLERANCE = 1e-5;

    @Test
    void everyTexelIsTheOneOfTheReferenceTool() throws IOException {
        List<Path> files;
        try (Stream<Path> found = Files.list(RepositoryFiles.resolve(FIXTURES))) {
            files = found.filter(file -> file.toString().endsWith(".json")).sorted().toList();
        }
        assertEquals(FILES, files.size(), "fixture files");

        List<String> faults = new ArrayList<>();
        for (Path file : files) {
            checkFile(file, faults);
        }
        assertTrue(
                faults.isEmpty(),
                () ->
                        faults.size()
                                + " faults, the first: "
                                + String.join(
                                        "\n", faults.subList(0, Math.min(20, faults.size()))));
    }

    private static void checkFile(Path file, List<String> faults) throws IOException {
        JsonObject fixture = read(file).getAsJsonObject();
        Path tableFile = TABLES.resolve(fixture.get("species").getAsString() + ".json");
        PigmentTable table =
                PigmentTable.CODEC
                        .parse(JsonOps.INSTANCE, read(RepositoryFiles.resolve(tableFile)))
                        .getOrThrow();
        Gender sex = Gender.CODEC.byName(fixture.get("sex").getAsString());
        PigmentTable.Skin skin =
                withPatchOnEveryLayer(
                        table.skin(fixture.get("set").getAsString(), sex).orElseThrow());

        var cases = fixture.getAsJsonArray("cases");
        assertTrue(!cases.isEmpty(), () -> "no case in " + file);
        for (JsonElement element : cases) {
            checkCase(file.getFileName().toString(), skin, element.getAsJsonObject(), faults);
        }
    }

    /**
     * The patch function of the reference tool does not read {@code no_patch}: its caller chooses
     * the layers. {@link PigmentTintTest} holds the rule of {@code no_patch}.
     */
    private static PigmentTable.Skin withPatchOnEveryLayer(PigmentTable.Skin skin) {
        return new PigmentTable.Skin(
                skin.set(),
                skin.sex(),
                skin.layers(),
                skin.looks(),
                skin.abundantLayers(),
                List.of(),
                skin.limits());
    }

    private static void checkCase(
            String file, PigmentTable.Skin skin, JsonObject values, List<String> faults) {
        String layer = values.get("layer").getAsString();
        List<PigmentCondition> shown = new ArrayList<>();
        boolean vitiligo = false;
        for (JsonElement look : values.getAsJsonArray("shown")) {
            if (look.getAsString().equals(PigmentTable.VITILIGO)) {
                vitiligo = true;
            } else {
                shown.add(PigmentCondition.valueOf(look.getAsString().toUpperCase(Locale.ROOT)));
            }
        }
        int packed = LayerTint.NONE;
        if (values.has("packed")) {
            packed = Integer.parseUnsignedInt(values.get("packed").getAsString(), 16);
            assertEquals(
                    values.get("shift").getAsDouble(),
                    PigmentTint.coatShift(skin, layer, packed),
                    SHIFT_TOLERANCE,
                    () -> file + " " + values);
        }
        int patch = values.has("patch") ? values.get("patch").getAsInt() : 0;
        IntBinaryOperator tint =
                PigmentTint.forLayer(
                        skin,
                        layer,
                        packed,
                        shown,
                        vitiligo,
                        values.get("strength").getAsDouble(),
                        1,
                        values.get("own").getAsDouble());

        String[] before = values.get("before").getAsString().split(" ");
        String[] after = values.get("after").getAsString().split(" ");
        assertEquals(before.length, after.length, () -> file + " " + values);
        for (int texel = 0; texel < before.length; texel++) {
            int drawn = tint.applyAsInt(opaque(before[texel]), patch);
            if (difference(opaque(after[texel]), drawn) > LEVEL_TOLERANCE) {
                faults.add(
                        file
                                + " "
                                + layer
                                + " "
                                + values.get("shown")
                                + " "
                                + before[texel]
                                + ": expected "
                                + after[texel]
                                + " but was "
                                + Integer.toHexString(drawn));
            }
        }
    }

    private static JsonElement read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file));
    }

    private static int opaque(String rgb) {
        return ARGB.opaque(Integer.parseInt(rgb, 16));
    }

    /** The largest difference of a channel; the alpha is one too. */
    private static int difference(int expected, int actual) {
        int colour =
                Math.max(
                        Math.abs(ARGB.red(expected) - ARGB.red(actual)),
                        Math.max(
                                Math.abs(ARGB.green(expected) - ARGB.green(actual)),
                                Math.abs(ARGB.blue(expected) - ARGB.blue(actual))));
        return Math.max(colour, Math.abs(ARGB.alpha(expected) - ARGB.alpha(actual)));
    }
}
