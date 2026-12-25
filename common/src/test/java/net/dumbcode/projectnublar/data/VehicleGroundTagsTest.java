package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.BlockFamilies;
import net.minecraft.data.BlockFamily;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The shipped tags of the vehicles, opened down to single entries: the ground that a vehicle drives
 * on, and what its hit does to an animal.
 */
class VehicleGroundTagsTest {
    private static final List<String> KINDS =
            List.of("road", "grass", "dirt", "sand", "mud", "ice");

    /** The stones that no slab, no stair and no vanilla tag of the road brings in. */
    private static final List<String> OTHER_STONES =
            List.of(
                    "basalt",
                    "smooth_basalt",
                    "polished_basalt",
                    "calcite",
                    "dripstone_block",
                    "end_stone",
                    "gilded_blackstone",
                    "reinforced_deepslate",
                    "chiseled_deepslate",
                    "chiseled_tuff",
                    "chiseled_tuff_bricks",
                    "chiseled_polished_blackstone",
                    "chiseled_nether_bricks",
                    "chiseled_resin_bricks",
                    "chiseled_sandstone",
                    "chiseled_red_sandstone",
                    "chiseled_sulfur",
                    "chiseled_cinnabar");

    private static final List<String> COLOURS =
            List.of(
                    "white",
                    "orange",
                    "magenta",
                    "light_blue",
                    "yellow",
                    "lime",
                    "pink",
                    "gray",
                    "light_gray",
                    "cyan",
                    "purple",
                    "blue",
                    "brown",
                    "green",
                    "red",
                    "black");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theFullBlockOfEverySlabAndStairOnTheRoadHasAGroundKind() throws IOException {
        Set<String> road = blocks("projectnublar:ground_road");
        Set<String> anyKind = new TreeSet<>();
        for (String kind : KINDS) {
            anyKind.addAll(blocks("projectnublar:ground_" + kind));
        }
        Set<String> shapes = blocks("minecraft:slabs");
        shapes.addAll(blocks("minecraft:stairs"));
        assertEquals(132, shapes.size());
        assertTrue(road.containsAll(shapes), "every slab and stair is road");

        Map<String, String> fullBlocks = fullBlockByShape();
        Set<String> withoutKind = new TreeSet<>();
        for (String shape : shapes) {
            String fullBlock = fullBlocks.get(shape);
            assertNotNull(fullBlock, "no known full block of " + shape);
            if (!anyKind.contains(fullBlock)) {
                withoutKind.add(fullBlock);
            }
        }
        assertEquals(Set.of(), withoutKind);
    }

    /** The full block of each slab and stair, by vanilla's own list of block families. */
    private static Map<String, String> fullBlockByShape() {
        Map<String, String> fullBlocks = new HashMap<>();
        // Vanilla has no family for these two.
        fullBlocks.put("minecraft:smooth_stone_slab", "minecraft:smooth_stone");
        fullBlocks.put("minecraft:petrified_oak_slab", "minecraft:oak_planks");
        BlockFamilies.getAllFamilies()
                .forEach(family -> {
                    String fullBlock = id(family.getBaseBlock());
                    for (BlockFamily.Variant variant :
                            List.of(BlockFamily.Variant.SLAB, BlockFamily.Variant.STAIRS)) {
                        Block shape = family.getVariants().get(variant);
                        if (shape != null) {
                            fullBlocks.put(id(shape), fullBlock);
                        }
                    }
                });
        return fullBlocks;
    }

    @Test
    void theOtherStonesAreRoad() throws IOException {
        Set<String> road = blocks("projectnublar:ground_road");
        List<String> missing =
                OTHER_STONES.stream()
                        .filter(stone -> !road.contains("minecraft:" + stone))
                        .toList();
        assertEquals(List.of(), missing);
    }

    @Test
    void terracottaGlazedTerracottaCopperNetherrackAndThePillarsAreRoad() throws IOException {
        Set<String> expected = new TreeSet<>();
        expected.add("minecraft:terracotta");
        for (String colour : COLOURS) {
            expected.add("minecraft:" + colour + "_terracotta");
            expected.add("minecraft:" + colour + "_glazed_terracotta");
        }
        for (String wax : List.of("", "waxed_")) {
            for (String copper :
                    List.of(
                            "copper_block",
                            "exposed_copper",
                            "weathered_copper",
                            "oxidized_copper")) {
                expected.add("minecraft:" + wax + copper);
            }
        }
        expected.add("minecraft:netherrack");
        expected.add("minecraft:quartz_pillar");
        expected.add("minecraft:purpur_pillar");
        assertEquals(44, expected.size());

        expected.removeAll(blocks("projectnublar:ground_road"));
        assertEquals(Set.of(), expected, "these are not road");
    }

    @Test
    void aVehicleHitIsAPanicCause() throws IOException {
        Set<String> causes = entries("damage_type", "minecraft:panic_causes");
        assertTrue(causes.contains("projectnublar:vehicle_hit"), "panic causes: " + causes);
    }

    @Test
    void noBlockHasTwoGroundKinds() throws IOException {
        Map<String, String> kindByBlock = new TreeMap<>();
        for (String kind : KINDS) {
            for (String block : blocks("projectnublar:ground_" + kind)) {
                String other = kindByBlock.put(block, kind);
                assertNull(other, block + " is " + kind + " and " + other);
            }
        }
    }

    private static Set<String> blocks(String tag) throws IOException {
        return entries("block", tag);
    }

    /** Opens a tag and every tag in it, as the game does. */
    private static Set<String> entries(String registry, String tag) throws IOException {
        Set<String> entries = new TreeSet<>();
        for (JsonElement value : values(registry, tag)) {
            String id =
                    value.isJsonObject()
                            ? value.getAsJsonObject().get("id").getAsString()
                            : value.getAsString();
            if (id.startsWith("#")) {
                entries.addAll(entries(registry, id.substring(1)));
            } else {
                entries.add(id);
            }
        }
        return entries;
    }

    /** The values of every copy of a tag file: the game adds the mod's copy to the vanilla one. */
    private static List<JsonElement> values(String registry, String tag) throws IOException {
        int colon = tag.indexOf(':');
        String path =
                "data/"
                        + tag.substring(0, colon)
                        + "/tags/"
                        + registry
                        + "/"
                        + tag.substring(colon + 1)
                        + ".json";
        List<URL> copies =
                Collections.list(VehicleGroundTagsTest.class.getClassLoader().getResources(path));
        assertFalse(copies.isEmpty(), path + " is missing from the test classpath");
        List<JsonElement> values = new ArrayList<>();
        for (URL copy : copies) {
            try (Reader reader = new InputStreamReader(copy.openStream(), StandardCharsets.UTF_8)) {
                values.addAll(
                        JsonParser.parseReader(reader)
                                .getAsJsonObject()
                                .getAsJsonArray("values")
                                .asList());
            }
        }
        return values;
    }

    private static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString();
    }
}
