package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
 * codec has a row, and every row names who reads the key. The keys come from the codecs, so a new
 * key without a row fails here.
 */
class SpeciesKeyTableTest {
    /** The {@code common} test task runs in {@code common/build/test-run} (common/build.gradle). */
    private static final Path PROJECT_DIR = Path.of("..", "..");
    private static final Path TABLE = PROJECT_DIR.resolve(
            Path.of("..", "docs", "species-data-reference.md"));
    private static final String HEADER = "| Key | Block | Type | Rule | Read by |";
    private static final String ROOT_BLOCK = "root";
    /** A key cell: the key alone, in backticks. */
    private static final Pattern QUOTED_KEY = Pattern.compile("`([a-z0-9_]+)`");
    private static final int COLUMNS = 5;
    private static final int KEY_COLUMN = 0;
    private static final int BLOCK_COLUMN = 1;
    private static final int READ_BY_COLUMN = 4;

    /** The trimmed cells of each row of the key table, in file order. */
    private static List<List<String>> rows() throws IOException {
        assertTrue(Files.isRegularFile(TABLE), "no key table at " + TABLE.toAbsolutePath());
        List<String> lines = Files.readAllLines(TABLE, StandardCharsets.UTF_8);
        int header = lines.indexOf(HEADER);
        assertTrue(header >= 0, "the key table has no header line " + HEADER);
        List<List<String>> rows = new ArrayList<>();
        // The line after the header is the separator; the table ends at the first non-row line.
        for (int i = header + 2; i < lines.size() && lines.get(i).startsWith("|"); i++) {
            List<String> cells = cells(lines.get(i));
            assertEquals(COLUMNS, cells.size(), "row " + (i + 1) + ": " + lines.get(i));
            rows.add(cells);
        }
        return rows;
    }

    private static List<String> cells(String row) {
        String[] parts = row.split("\\|", -1);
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
        assertEquals(Set.of(), missing, "codec keys with no row in " + TABLE);
    }

    @Test
    void everyRowNamesAReader() throws IOException {
        List<List<String>> rows = rows();
        assertFalse(rows.isEmpty(), "the key table has no row");
        for (List<String> row : rows) {
            assertFalse(row.get(READ_BY_COLUMN).replace("`", "").isBlank(),
                    row.get(BLOCK_COLUMN) + " " + row.get(KEY_COLUMN) + " names no reader");
        }
    }
}
