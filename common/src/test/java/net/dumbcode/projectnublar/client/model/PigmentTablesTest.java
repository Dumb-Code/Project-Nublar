package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Which pigment tables the client has after the resource packs are read. */
class PigmentTablesTest {
    private static final Identifier REX = id("tyrannosaurus_rex");
    private static final Identifier RAPTOR = id("velociraptor");

    @TempDir private Path folder;

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    @AfterEach
    void forgetTheTables() {
        RenderNotices.clear();
        PigmentTables.install(Map.of());
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    private Path pack(String name, String species, String content) throws IOException {
        Path root = this.folder.resolve(name);
        Path file = root.resolve("assets/projectnublar/pigment/" + species + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
        return root;
    }

    /** The loaded resource packs, the strongest one last. */
    private static MultiPackResourceManager packs(Path... roots) {
        List<PackResources> packs =
                Arrays.stream(roots)
                        .<PackResources>map(root ->
                                new PathPackResources(
                                        new PackLocationInfo(
                                                root.toString(),
                                                Component.empty(),
                                                PackSource.DEFAULT,
                                                Optional.empty()),
                                        root))
                        .toList();
        return new MultiPackResourceManager(PackType.CLIENT_RESOURCES, packs);
    }

    private static String table(String sex) {
        return """
        {"skins": [{"set": "", "sex": "%s", "gamut": "chroma",
          "layers": {"base": {"role": "base", "middle": [0.5, 0, 0]}}}]}
        """
                .formatted(sex);
    }

    @Test
    void everyShippedTableIsFoundByTheIdOfItsSpecies() {
        Path shipped = RepositoryFiles.resolve(Path.of("common/src/main/resources"));

        PigmentTables.install(PigmentTables.read(packs(shipped)));

        for (String species :
                List.of(
                        "brachiosaurus",
                        "dilophosaurus",
                        "gallimimus",
                        "parasaurolophus",
                        "triceratops",
                        "tyrannosaurus_rex",
                        "velociraptor")) {
            PigmentTable table = PigmentTables.of(id(species));
            assertNotNull(table, species);
            assertTrue(table.skin("", Gender.MALE).isPresent(), species);
        }
        assertNull(PigmentTables.of(id("dodo")));
    }

    @Test
    void theTableOfTheStrongestPackCounts() throws IOException {
        Path mod = pack("mod", "velociraptor", table("male"));
        Path other = pack("other", "velociraptor", table("female"));

        Map<Identifier, PigmentTable> read = PigmentTables.read(packs(mod, other));

        assertEquals(Set.of(RAPTOR), read.keySet());
        assertTrue(read.get(RAPTOR).skin("", Gender.FEMALE).isPresent());
        assertTrue(read.get(RAPTOR).skin("", Gender.MALE).isEmpty());
    }

    @Test
    void aFileThatDoesNotDecodeGivesNoTableAndOneNotice() throws IOException {
        Path good = pack("good", "velociraptor", table("male"));
        Path noJson = pack("syntax", "tyrannosaurus_rex", "{\"skins\": [");
        Path noTable = pack("content", "gallimimus", "{\"skins\": [{\"set\": \"\"}]}");

        List<String> lines =
                BakerRig.linesOf(() -> {
                    Map<Identifier, PigmentTable> read =
                            PigmentTables.read(packs(good, noJson, noTable));
                    assertEquals(Set.of(RAPTOR), read.keySet());
                });

        Set<String> starts =
                lines.stream()
                        .map(line -> line.substring(0, line.indexOf(".json") + 5))
                        .collect(Collectors.toSet());
        assertEquals(
                Set.of(
                        "Missing pigment table: projectnublar:pigment/tyrannosaurus_rex.json",
                        "Missing pigment table: projectnublar:pigment/gallimimus.json"),
                starts);
        assertEquals(2, lines.size());
        PigmentTables.install(PigmentTables.read(packs(good)));
        assertNull(PigmentTables.of(REX));
    }
}
