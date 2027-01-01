package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.StringWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesCapabilities.Capability;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.data.SpeciesReloadListener;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener.SharedState;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** What each of the seven shipped species can do, and what its brain goes without. */
class SpeciesCapabilitiesTest {
    private static final List<String> SPECIES =
            List.of(
                    "tyrannosaurus_rex",
                    "triceratops",
                    "brachiosaurus",
                    "gallimimus",
                    "velociraptor",
                    "dilophosaurus",
                    "parasaurolophus");

    private static final int BRAINS = 50;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void gallimimusTriceratopsBrachiosaurusAndParasaurolophusHaveNoHunt() {
        assertEquals(
                List.of("tyrannosaurus_rex", "velociraptor", "dilophosaurus"),
                speciesThatCan(Capability.HUNT));
        for (String species :
                List.of("gallimimus", "triceratops", "brachiosaurus", "parasaurolophus")) {
            assertEquals(
                    List.of(
                            species + ": no SetHunting (needs HUNT)",
                            species + ": no SoloHuntingBehaviour (needs HUNT)",
                            species + ": no SoloHuntRoamBehaviour (needs HUNT)"),
                    SpeciesCapabilities.leftOutLines(Constants.modLoc(species)));
        }
        for (String species : List.of("tyrannosaurus_rex", "velociraptor", "dilophosaurus")) {
            assertEquals(
                    List.of(),
                    SpeciesCapabilities.leftOutLines(Constants.modLoc(species)),
                    species);
        }
    }

    @Test
    void onlyTheDilophosaurusSpits() {
        assertEquals(List.of("dilophosaurus"), speciesThatCan(Capability.SPIT));
    }

    /**
     * The unit tests have vanilla entity types only. A cow can do nothing special, so its species
     * lacks the same behaviours as that of a Gallimimus.
     */
    @Test
    void eachLeftOutEntryIsLoggedOncePerLoadAndNeverPerAnimal(@TempDir Path pack)
            throws IOException {
        Path file = pack.resolve("data/projectnublar/species/cow.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, cowFile().toString());

        List<String> lines =
                logOfLoads(
                        pack,
                        () -> {
                            for (int i = 0; i < BRAINS; i++) {
                                buildBrainOfCow();
                            }
                        });

        List<String> leftOut = lines.stream().filter(line -> line.contains("(needs ")).toList();
        assertEquals(6, leftOut.size(), leftOut::toString);
        for (String behaviour :
                List.of("SetHunting", "SoloHuntingBehaviour", "SoloHuntRoamBehaviour")) {
            String line = "cow: no " + behaviour + " (needs HUNT)";
            assertEquals(2, Collections.frequency(leftOut, line), leftOut::toString);
        }
    }

    /** What the build of a brain asks: one behaviour after the other, each in its rung. */
    private static void buildBrainOfCow() {
        EntityType<?> cow = EntityTypes.COW;
        assertTrue(SpeciesCapabilities.leavesOut(cow, DinoActivity.CORE, "SetHunting"));
        assertTrue(SpeciesCapabilities.leavesOut(cow, DinoActivity.HUNT, "SoloHuntingBehaviour"));
        assertTrue(SpeciesCapabilities.leavesOut(cow, DinoActivity.HUNT, "SoloHuntRoamBehaviour"));
        assertEquals(false, SpeciesCapabilities.leavesOut(cow, DinoActivity.FEED, "Drink"));
    }

    private static JsonObject cowFile() {
        JsonObject cow = SpeciesDataCodecTest.toJson(SpeciesData.FALLBACK);
        cow.addProperty("entity_type", "minecraft:cow");
        return cow;
    }

    /**
     * Returns what the mod logs while it loads the species of a data pack, runs an action and loads
     * them again. The server config is there, so no load keeps its files for a second check.
     */
    private static List<String> logOfLoads(Path pack, Runnable between) {
        Map<EntityType<?>, SpeciesData> before = SpeciesRegistry.records();
        CommentedConfig config = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(config);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(config));
        try {
            return logOf(() -> {
                load(pack);
                between.run();
                load(pack);
            });
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
            SpeciesRegistry.replace(before);
        }
    }

    private static void load(Path pack) {
        PackLocationInfo info =
                new PackLocationInfo(
                        "farm", Component.literal("farm"), PackSource.DEFAULT, Optional.empty());
        try (var packs =
                new MultiPackResourceManager(
                        PackType.SERVER_DATA, List.of(new PathPackResources(info, pack)))) {
            new SpeciesReloadListener()
                    .reload(
                            new SharedState(packs),
                            Runnable::run,
                            CompletableFuture::completedFuture,
                            Runnable::run)
                    .join();
        }
        assertEquals(Set.of(EntityTypes.COW), SpeciesRegistry.records().keySet());
    }

    private static List<String> logOf(Runnable task) {
        StringWriter output = new StringWriter();
        WriterAppender appender =
                WriterAppender.newBuilder().setName("capability-test").setTarget(output).build();
        Logger logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        appender.start();
        logger.addAppender(appender);
        try {
            task.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString().lines().toList();
    }

    /** The key in a species file can only narrow what the table gives. */
    @Test
    void dataCanTakeCorneredDefenceAwayAndNeverAddIt() {
        assertEquals(
                List.of("gallimimus", "parasaurolophus"),
                speciesThatCan(Capability.CORNERED_DEFENCE));
        for (String species : SPECIES) {
            boolean mayHaveIt =
                    SpeciesCapabilities.of(Constants.modLoc(species))
                            .contains(Capability.CORNERED_DEFENCE);
            assertEquals(List.of(), breaks(species, "behaviour", "cornered_defence", false));
            assertEquals(
                    mayHaveIt ? 0 : 1,
                    breaks(species, "behaviour", "cornered_defence", true).size(),
                    species);
        }
    }

    /** The jumpers are no capability of the ladder: a list of their own holds them (D754). */
    @Test
    void theJumpersListIsUnchanged() {
        for (String species : SPECIES) {
            boolean jumps = List.of("velociraptor", "gallimimus").contains(species);
            assertEquals(
                    jumps ? 0 : 1,
                    breaks(species, "movement", "two_block_jump", true).size(),
                    species);
        }
    }

    /** The broken rules of a whole file of a species in which a key has a value. */
    private static List<String> breaks(String species, String block, String key, boolean value) {
        JsonObject json = SpeciesDataCodecTest.toJson(SpeciesDataCodecTest.full());
        json.addProperty("entity_type", Constants.modLoc(species).toString());
        json.getAsJsonObject(block).addProperty(key, value);
        return SpeciesValidation.ruleBreaks(SpeciesDataCodecTest.parse(json).getOrThrow());
    }

    private static List<String> speciesThatCan(Capability capability) {
        return SPECIES.stream()
                .filter(species ->
                        SpeciesCapabilities.of(Constants.modLoc(species)).contains(capability))
                .toList();
    }
}
