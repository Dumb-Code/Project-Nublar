package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** When the eyes of an animal shine, and how the glow is drawn. */
class DinoGlowLayerTest {
    private static final int FEET = 64;
    private static final int MIDDLE = 67;
    private static final int HEAD = 70;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /** GeckoLib asks for the system and takes a type of its own on Windows. */
    @Test
    void theGlowTypeIsVanillasEyesTypeWithNoQuestionAboutTheSystem() throws IOException {
        Path file =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/java/net/dumbcode/projectnublar/client/renderer",
                                "DinoGlowLayer.java"));
        String source = Files.readString(file);

        assertTrue(source.contains("RenderTypes.eyes(mask.texture())"));
        assertEquals(1, source.split("RenderTypes\\.\\w+\\(", -1).length - 1, "one render type");
        for (String question :
                new String[] {"SystemUtils", "os.name", "getPlatform", "AutoGlowing", "Emissive"}) {
            assertFalse(source.contains(question), question);
        }
    }

    @Test
    void eyeshineAtLightSixAndNoneAtSeven() {
        assertTrue(DinoGlowLayer.eyesShine(1, false, false, 0));
        assertTrue(DinoGlowLayer.eyesShine(1, false, false, 6));
        assertFalse(DinoGlowLayer.eyesShine(1, false, false, 7));
        assertFalse(DinoGlowLayer.eyesShine(1, false, false, 15));
    }

    @Test
    void noEyeshineAtRestOrInDeath() {
        assertFalse(DinoGlowLayer.eyesShine(1, true, false, 0));
        assertFalse(DinoGlowLayer.eyesShine(1, false, true, 0));
        assertFalse(DinoGlowLayer.eyesShine(-1, false, false, 0), "an animal of a screen");
        assertTrue(DinoGlowLayer.eyesShine(0, false, false, 0));
    }

    @Test
    void aHeadInASolidBlockReadsTheBrightestOfThreePoints() {
        // By day, with the head in the stone over a passage.
        assertEquals(12, lightAtHead(12, 9, 0, Blocks.STONE.defaultBlockState()));
        assertEquals(11, lightAtHead(4, 11, 0, Blocks.STONE.defaultBlockState()));
        assertEquals(3, lightAtHead(3, 2, 0, Blocks.STONE.defaultBlockState()));

        // In air, and in leaves, the light at the head alone counts.
        assertEquals(2, lightAtHead(12, 9, 2, Blocks.AIR.defaultBlockState()));
        assertEquals(5, lightAtHead(12, 9, 5, Blocks.OAK_LEAVES.defaultBlockState()));
    }

    @Test
    void everySpeciesHasEyeshine() throws IOException {
        GlowRig rig = new GlowRig();
        for (String species :
                List.of(
                        "tyrannosaurus_rex",
                        "velociraptor",
                        "dilophosaurus",
                        "gallimimus",
                        "triceratops",
                        "brachiosaurus",
                        "parasaurolophus")) {
            for (Gender sex : Gender.values()) {
                boolean isMaleRex = species.equals("tyrannosaurus_rex") && sex == Gender.MALE;
                String model = isMaleRex ? "tyrannosaurus_rex_male" : species;
                GlowMasks.Pass eyes =
                        rig.shippedEyeshine(species, model, sex, shippedShine(species));

                assertNotNull(eyes, species + ", " + sex);
                assertFalse(eyes.bones().isBad(), species + ", " + sex);
            }
        }
    }

    private static SpeciesData.@Nullable Eyeshine shippedShine(String species) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (InputStream stream = DinoGlowLayerTest.class.getResourceAsStream(path)) {
            JsonObject file =
                    JsonParser.parseReader(
                                    new InputStreamReader(
                                            Objects.requireNonNull(stream, path),
                                            StandardCharsets.UTF_8))
                            .getAsJsonObject();
            return SpeciesData.CODEC
                    .parse(JsonOps.INSTANCE, file)
                    .getOrThrow()
                    .eyeshine()
                    .orElse(null);
        }
    }

    /** The light at the head of an animal at x 5, z -3 in a level with these lights. */
    private static int lightAtHead(int feet, int middle, int head, BlockState atHead) {
        Map<BlockPos, Integer> lights = new HashMap<>();
        lights.put(new BlockPos(5, FEET, -3), feet);
        lights.put(new BlockPos(5, MIDDLE, -3), middle);
        lights.put(new BlockPos(5, HEAD, -3), head);
        LevelReader level =
                (LevelReader)
                        Proxy.newProxyInstance(
                                DinoGlowLayerTest.class.getClassLoader(),
                                new Class<?>[] {LevelReader.class},
                                (_, method, arguments) -> {
                                    BlockPos at = ((BlockPos) arguments[0]).immutable();
                                    return switch (method.getName()) {
                                        case "getMaxLocalRawBrightness" ->
                                                Objects.requireNonNull(lights.get(at));
                                        case "getBlockState" -> {
                                            assertEquals(HEAD, at.getY());
                                            yield atHead;
                                        }
                                        default -> throw new AssertionError(method);
                                    };
                                });
        BlockPos.MutableBlockPos column = new BlockPos.MutableBlockPos(5, 0, -3);
        return DinoGlowLayer.lightAtHead(level, column, FEET, MIDDLE, HEAD);
    }
}
