package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.DilophosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.BrachiosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.ParasaurolophusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.dumbcode.projectnublar.entity.dinosaur.omnivore.GallimimusEntity;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The species pages, {@code docs/species/<species>.md} (F2.1): each species file has a page, each
 * page has the stat box of {@code _template.md}, and its numbers are those of the species file and
 * of the species class. A number that changes there without its page fails here.
 */
class SpeciesPagesTest {
    private static final Path PAGES = Path.of("docs", "species");
    private static final String TEMPLATE = "_template";
    private static final String PAGE_END = ".md";
    private static final String DATA = "/data/projectnublar/species/";
    private static final String HEADER = "| Value | Number | Source |";

    private static final String BODY_FENCE = "Fence height that its body needs";
    private static final String JUMP_FENCE = "Fence height that its jump needs";
    private static final String BREAKS = "Unpowered fences that it breaks";
    private static final String ADULT_STEP = "adult_step_height_blocks";

    private static final Map<String, Class<? extends Dinosaur>> SPECIES =
            Map.of(
                    "tyrannosaurus_rex", TyrannosaurusRexEntity.class,
                    "velociraptor", VelociraptorEntity.class,
                    "dilophosaurus", DilophosaurusEntity.class,
                    "gallimimus", GallimimusEntity.class,
                    "triceratops", TriceratopsEntity.class,
                    "brachiosaurus", BrachiosaurusEntity.class,
                    "parasaurolophus", ParasaurolophusEntity.class);

    /** Reading a species class loads {@link Dinosaur}, whose superclasses need the registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachSpeciesHasAPageWithEveryRowOfTheTemplate() throws IOException {
        assertEquals(
                new TreeSet<>(SPECIES.keySet()),
                namesIn(
                        RepositoryFiles.resolve(
                                Path.of("common/src/main/resources/data/projectnublar/species")),
                        ".json"),
                "the species files and the species of this test");
        TreeSet<String> pages = namesIn(RepositoryFiles.resolve(PAGES), PAGE_END);
        assertTrue(pages.remove(TEMPLATE), "no template");
        assertEquals(new TreeSet<>(SPECIES.keySet()), pages, "the species pages");

        List<String> rows = List.copyOf(statBox(TEMPLATE).keySet());
        for (String species : SPECIES.keySet()) {
            Map<String, String> box = statBox(species);
            assertEquals(rows, List.copyOf(box.keySet()), species);
            box.forEach((row, value) ->
                    assertFalse(
                            value.isEmpty() || value.contains("<"),
                            species + " has no value for " + row));
        }
    }

    @Test
    void theNumbersOfEachPageEqualItsSpeciesFile()
            throws ReflectiveOperationException, IOException {
        for (Map.Entry<String, Class<? extends Dinosaur>> entry : SPECIES.entrySet()) {
            String species = entry.getKey();
            JsonObject file = file(species);
            JsonObject stats = file.getAsJsonObject("stats");
            JsonObject movement = file.getAsJsonObject("movement");
            JsonObject group = file.getAsJsonObject("group");
            Map<String, String> box = statBox(species);

            double health = stats.get("max_health").getAsDouble();
            double attack = stats.get("attack_damage").getAsDouble();
            assertRow(species, box, "Health", hearts(health));
            assertRow(species, box, "Attack damage", hearts(attack));
            assertRow(
                    species,
                    box,
                    "Hitbox (width × height)",
                    number(boxSide(entry.getValue(), "BOX_WIDTH"))
                            + " × "
                            + number(boxSide(entry.getValue(), "BOX_HEIGHT"))
                            + " blocks");
            assertRow(species, box, "Walk speed", speed(movement, "walk_speed"));
            assertRow(species, box, "Run speed", speed(movement, "run_speed"));
            assertRow(
                    species,
                    box,
                    "Group size",
                    group.get("group_size_min").getAsInt()
                            + " to "
                            + group.get("group_size_max").getAsInt()
                            + " animals");
            assertRow(
                    species,
                    box,
                    "Growth",
                    file.getAsJsonObject("growth").get("growth_days").getAsInt() + " in-game days");
            assertRow(
                    species,
                    box,
                    "Adult mass",
                    String.format(
                            Locale.ROOT,
                            "%,d kg",
                            file.getAsJsonObject("body").get("adult_mass_kg").getAsLong()));
        }
    }

    /**
     * The step height, the two-block jump of D754 and the fences of D536. The step comes from the
     * species file, or from the movement box of a species with none there.
     */
    @Test
    void theFenceRowsFollowD536() throws ReflectiveOperationException, IOException {
        Map<String, String> breaks =
                Map.of(
                        "tyrannosaurus_rex", "Low Security and High Security",
                        "velociraptor", "Low Security only",
                        "dilophosaurus", "Low Security only",
                        "gallimimus", "none",
                        "triceratops", "Low Security and High Security",
                        "brachiosaurus", "Low Security and High Security",
                        "parasaurolophus", "Low Security and High Security");
        for (Map.Entry<String, Class<? extends Dinosaur>> entry : SPECIES.entrySet()) {
            String species = entry.getKey();
            Map<String, String> box = statBox(species);
            assertRow(species, box, BREAKS, breaks.get(species));

            double step = species.equals("brachiosaurus") ? 2.5 : 1;
            JsonObject movement = file(species).getAsJsonObject("movement");
            double boxHeight = boxSide(entry.getValue(), "MOVEMENT_BOX_HEIGHT");
            assertEquals(
                    step,
                    movement.has(ADULT_STEP)
                            ? MassRules.speciesStepHeight(movement.get(ADULT_STEP).getAsDouble(), 1)
                            : MassRules.stepHeight(boxHeight),
                    species + ": the step height of the code");
            assertRow(
                    species,
                    box,
                    BODY_FENCE,
                    "above " + number(step) + (step == 1 ? " block" : " blocks"));

            boolean jumps = GsonHelper.getAsBoolean(movement, "two_block_jump", false);
            assertEquals(
                    species.equals("velociraptor") || species.equals("gallimimus"),
                    jumps,
                    species + ": two_block_jump of the file");
            assertRow(species, box, JUMP_FENCE, jumps ? "above 2 blocks" : "no jump");
        }
    }

    private static void assertRow(
            String species, Map<String, String> box, String row, String expected) {
        assertEquals(expected, box.get(row), species + ": " + row);
    }

    // The numbers as a page writes them.

    private static String hearts(double points) {
        return number(points) + " (" + number(points / 2) + " hearts)";
    }

    private static String speed(JsonObject movement, String key) {
        return number(movement.get(key).getAsDouble()) + " blocks per second";
    }

    private static String number(double value) {
        return value == Math.rint(value) ? Long.toString((long) value) : Double.toString(value);
    }

    /** An adult box is made of two constants; an animal, which has the method, needs a level. */
    private static double boxSide(Class<? extends Dinosaur> type, String constant)
            throws ReflectiveOperationException {
        var side = type.getDeclaredField(constant);
        side.setAccessible(true);
        // By its decimal text: a float of 0.67 is not the double 0.67.
        return Double.parseDouble(Float.toString(side.getFloat(null)));
    }

    // The files.

    private static JsonObject file(String species) throws IOException {
        InputStream stream = SpeciesPagesTest.class.getResourceAsStream(DATA + species + ".json");
        assertNotNull(stream, "no species file of " + species);
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }

    private static TreeSet<String> namesIn(Path folder, String end) throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(file -> file.getFileName().toString())
                    .filter(name -> name.endsWith(end))
                    .map(name -> name.substring(0, name.length() - end.length()))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    /** The stat box of a page: its rows in order, each name with its number. */
    private static Map<String, String> statBox(String page) throws IOException {
        List<String> lines =
                Files.readAllLines(
                        RepositoryFiles.resolve(PAGES.resolve(page + PAGE_END)),
                        StandardCharsets.UTF_8);
        int header = lines.indexOf(HEADER);
        assertTrue(header >= 0, page + " has no stat box");
        Map<String, String> box = new LinkedHashMap<>();
        // The line after the header is the separator; the box ends at the first other line.
        for (int i = header + 2; i < lines.size() && lines.get(i).startsWith("|"); i++) {
            String[] cells = lines.get(i).split("\\|");
            assertEquals(4, cells.length, page + ": " + lines.get(i));
            String row = cells[1].trim();
            assertFalse(box.containsKey(row), page + " has two rows " + row);
            box.put(row, cells[2].trim());
        }
        return box;
    }
}
