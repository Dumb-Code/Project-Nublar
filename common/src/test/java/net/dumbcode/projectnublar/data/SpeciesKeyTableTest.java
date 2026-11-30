package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import org.junit.jupiter.api.Test;

/**
 * The species key table, {@code docs/species-data-reference.md} (engineering backlog M0.B00: "The
 * package note keeps a table of species keys and the package that reads each"): every key of the
 * codec has a row, every row is a key of the codec, and every row names who reads the key. The
 * keys come from the codecs, so a new or renamed key without its row fails here.
 */
class SpeciesKeyTableTest {
    /** The file at the repository root; the walk up from the working directory stops there. */
    private static final String SETTINGS_FILE = "settings.gradle";
    private static final Path TABLE_IN_REPOSITORY = Path.of("docs", "species-data-reference.md");
    private static final String HEADER = "| Key | Block | Type | Rule | Read by |";
    private static final String ROOT_BLOCK = "root";
    private static final Pattern CELL_SEPARATOR = Pattern.compile("\\|");
    /** A key cell: the key alone, in backticks. */
    private static final Pattern QUOTED_KEY = Pattern.compile("`([a-z0-9_]+)`");
    /** A reader: a class name in backticks, "planned: F<n>.<n>" or "until F<n>.<n>". */
    private static final Pattern READER = Pattern.compile(
            "`[A-Z][A-Za-z0-9]*`|planned: F\\d+\\.\\d+|until F\\d+\\.\\d+");
    private static final int COLUMNS = 5;
    private static final int KEY_COLUMN = 0;
    private static final int BLOCK_COLUMN = 1;
    private static final int READ_BY_COLUMN = 4;

    /** The key table, found from the folder that holds {@value #SETTINGS_FILE}. */
    private static Path table() {
        Path start = Path.of("").toAbsolutePath();
        for (Path folder = start; folder != null; folder = folder.getParent()) {
            if (Files.isRegularFile(folder.resolve(SETTINGS_FILE))) {
                return folder.resolve(TABLE_IN_REPOSITORY);
            }
        }
        return fail("no " + SETTINGS_FILE + " in " + start + " or a folder above it");
    }

    /** The trimmed cells of each row of the key table, in file order. */
    private static List<List<String>> rows() throws IOException {
        Path table = table();
        assertTrue(Files.isRegularFile(table), "no key table at " + table);
        List<String> lines = Files.readAllLines(table, StandardCharsets.UTF_8);
        int header = lines.indexOf(HEADER);
        assertTrue(header >= 0, "the key table has no header line " + HEADER);
        List<List<String>> rows = new ArrayList<>();
        // The line after the header is the separator; the table ends at the first non-row line.
        for (int i = header + 2; i < lines.size() && lines.get(i).startsWith("|"); i++) {
            List<String> cells = cells(lines.get(i));
            assertEquals(COLUMNS, cells.size(), "row " + (i + 1) + ": " + lines.get(i));
            rows.add(cells);
        }
        assertFalse(rows.isEmpty(), "the key table has no row");
        return rows;
    }

    private static List<String> cells(String row) {
        String[] parts = CELL_SEPARATOR.split(row, -1);
        List<String> cells = new ArrayList<>();
        // parts[0] is before the first bar and the last part after the closing bar.
        for (int i = 1; i < parts.length - 1; i++) {
            cells.add(parts[i].trim());
        }
        return cells;
    }

    /** The row's key as {@link #codecKeys} names it; empty when its cell is not in backticks. */
    private static Optional<String> rowKey(List<String> row) {
        Matcher key = QUOTED_KEY.matcher(row.get(KEY_COLUMN));
        if (!key.matches()) {
            return Optional.empty();
        }
        String block = row.get(BLOCK_COLUMN).replace("`", "");
        return Optional.of(ROOT_BLOCK.equals(block) ? key.group(1) : block + "." + key.group(1));
    }

    /** Every key of the codec: root keys bare, block keys as {@code <block>.<key>}. */
    private static Set<String> codecKeys() {
        Set<String> keys = new TreeSet<>();
        for (String key : keysOf(SpeciesData.MAP_CODEC)) {
            if (!SpeciesData.BLOCK_CODECS.containsKey(key)) {
                keys.add(key);
            }
        }
        for (Map.Entry<String, MapCodec<?>> block : SpeciesData.BLOCK_CODECS.entrySet()) {
            for (String key : keysOf(block.getValue())) {
                keys.add(block.getKey() + "." + key);
            }
        }
        return keys;
    }

    private static List<String> keysOf(MapCodec<?> codec) {
        return codec.keys(JsonOps.INSTANCE).map(JsonElement::getAsString).toList();
    }

    @Test
    void everyCodecFieldHasARow() throws IOException {
        Set<String> rowKeys = new TreeSet<>();
        for (List<String> row : rows()) {
            rowKey(row).ifPresent(rowKeys::add);
        }
        Set<String> missing = new TreeSet<>(codecKeys());
        missing.removeAll(rowKeys);
        assertEquals(Set.of(), missing, "codec keys with no row in the key table");
    }

    @Test
    void everyRowIsACodecKey() throws IOException {
        Set<String> codecKeys = codecKeys();
        List<String> unknown = new ArrayList<>();
        for (List<String> row : rows()) {
            String key = rowKey(row).orElse(row.get(KEY_COLUMN) + " (not a key in backticks)");
            if (!codecKeys.contains(key)) {
                unknown.add(key);
            }
        }
        assertEquals(List.of(), unknown, "key table rows that the codec does not know");
    }

    @Test
    void everyRowNamesAReader() throws IOException {
        for (List<String> row : rows()) {
            assertTrue(READER.matcher(row.get(READ_BY_COLUMN)).find(),
                    row.get(BLOCK_COLUMN) + " " + row.get(KEY_COLUMN)
                            + " names no class, planned package or until package");
        }
    }
}
