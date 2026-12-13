package net.dumbcode.projectnublar.api.gene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link DonorEffects}: a donor gives its table value, a percent delta, times its share of the most
 * share that one donor can have. The three large species take no jump from a donor.
 */
class DonorEffectsTest {
    private static final double TOLERANCE = 1e-9;
    private static final int MAX_SHARE = 50;
    private static final String NO_DONOR_JUMP_FILE =
            "/data/projectnublar/tags/entity_type/no_donor_jump.json";

    private static final Genes.Gene HEALTH = number("health", GeneGroup.CORE);
    private static final Genes.Gene SPEED = number("speed", GeneGroup.CORE);
    private static final Genes.Gene IMMUNITY = number("immunity", GeneGroup.BREEDING_SURVIVAL);
    private static final Genes.Gene JUMP = number("jump", GeneGroup.BREEDING_SURVIVAL);

    private static final GeneData TURTLE =
            new GeneData(Map.of(HEALTH, 75.0, IMMUNITY, 125.0, SPEED, -50.0), Map.of());
    private static final GeneData HORSE = new GeneData(Map.of(JUMP, 30.0, SPEED, 15.0), Map.of());
    private static final GeneData FROG = new GeneData(Map.of(JUMP, 43.0), Map.of());

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepTheLoadedAnimals() {
        this.loadedBefore = GeneTable.loaded().animals();
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    private static Genes.Gene number(String name, GeneGroup group) {
        return new Genes.Gene(name, group, GeneKind.NUMBER);
    }

    @Test
    void aTurtleDonorRaisesHealth() {
        assertEquals(75, DonorEffects.percent(HEALTH, TURTLE, 50, MAX_SHARE), TOLERANCE);
    }

    @Test
    void aNeutralDonorAddsZero() {
        GeneData neutral = new GeneData(Map.of(), Map.of("base", List.of()));

        assertEquals(0, DonorEffects.percent(HEALTH, neutral, 50, MAX_SHARE), TOLERANCE);
        assertEquals(0, DonorEffects.percent(JUMP, TURTLE, 50, MAX_SHARE), TOLERANCE);
        assertEquals(0, DonorEffects.percent(HEALTH, null, 50, MAX_SHARE), TOLERANCE);
    }

    @Test
    void aDonorAtTwentyFivePercentGivesHalfItsValue() {
        assertEquals(37.5, DonorEffects.percent(HEALTH, TURTLE, 25, MAX_SHARE), TOLERANCE);
        assertEquals(-25, DonorEffects.percent(SPEED, TURTLE, 25, MAX_SHARE), TOLERANCE);
    }

    @Test
    void aDonorAtFiftyPercentAndAboveGivesItsFullValue() {
        assertEquals(125, DonorEffects.percent(IMMUNITY, TURTLE, 50, MAX_SHARE), TOLERANCE);
        assertEquals(125, DonorEffects.percent(IMMUNITY, TURTLE, 80, MAX_SHARE), TOLERANCE);
    }

    @Test
    void horseOrFrogDnaAddsNoJumpToTheThreeLargeSpecies() throws IOException {
        assertEquals(
                Set.of(
                        "projectnublar:tyrannosaurus_rex",
                        "projectnublar:triceratops",
                        "projectnublar:brachiosaurus"),
                Set.copyOf(noDonorJumpTag()));

        assertEquals(0, DonorEffects.percent(JUMP, HORSE, 50, MAX_SHARE, true), TOLERANCE);
        assertEquals(0, DonorEffects.percent(JUMP, FROG, 50, MAX_SHARE, true), TOLERANCE);
        assertEquals(
                15, DonorEffects.percent(SPEED, HORSE, 50, MAX_SHARE, true), TOLERANCE, "not jump");
    }

    @Test
    void horseDnaAddsJumpToAVelociraptor() throws IOException {
        assertFalse(noDonorJumpTag().contains("projectnublar:velociraptor"));

        assertEquals(30, DonorEffects.percent(JUMP, HORSE, 50, MAX_SHARE, false), TOLERANCE);
        assertEquals(43, DonorEffects.percent(JUMP, FROG, 50, MAX_SHARE, false), TOLERANCE);
    }

    /** The approved mock-up: "Immunity +68%" is Turtle 50 plus the edit 18 (decision 9). */
    @Test
    void anEditAddsToTheDonorValue() {
        GeneTable.publishLoaded(
                Map.of(EntityTypes.TURTLE, new GeneData(Map.of(IMMUNITY, 50.0), Map.of())));
        DinoData genome = new DinoData();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
        assertEquals(50, genome.getGeneValue(IMMUNITY), TOLERANCE);

        genome.setGeneValue(IMMUNITY, 18);

        assertEquals(68, genome.getGeneValue(IMMUNITY), TOLERANCE);
    }

    /**
     * A genome saved before the agility gene (D757) has no agility key, and its donors give none:
     * it reads 0 for agility, with no change to the save.
     */
    @Test
    void anOldGenomeReadsZeroAgility() {
        Genes.Gene agility = Genes.byName("agility");
        assertNotNull(agility);
        GeneTable.publishLoaded(
                Map.of(EntityTypes.PIG, new GeneData(Map.of(SPEED, 10.0), Map.of())));
        DinoData old = new DinoData();
        old.setBaseDino(EntityTypes.COW);
        old.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 50);
        old.setGeneValue(SPEED, 20);
        CompoundTag saved =
                (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, old).getOrThrow();
        assertEquals(Set.of("speed"), saved.getCompoundOrEmpty("genes").keySet());

        DinoData loaded = DinoData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();

        assertEquals(0, loaded.getGeneValue(agility), TOLERANCE);
        assertEquals(30, loaded.getGeneValue(SPEED), TOLERANCE, "the old values stay");
    }

    /** The item tooltip shows the same value as the animal: donor value plus edit. */
    @Test
    void theTooltipValueIsTheDonorValuePlusTheEdit() {
        GeneTable.publishLoaded(
                Map.of(EntityTypes.TURTLE, new GeneData(Map.of(IMMUNITY, 50.0), Map.of())));
        DinoData genome = new DinoData();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 50);
        genome.setGeneValue(IMMUNITY, 18);

        assertEquals(68, genome.getFinalGeneValue(IMMUNITY), TOLERANCE);

        genome.finalizeGenes();

        assertEquals(68, genome.getFinalGeneValue(IMMUNITY), TOLERANCE);
    }

    /** A genome reads {@code editing.donor_max_share} of the loaded server file. */
    @Test
    void aGenomeTakesTheMostShareOfTheServerFile() {
        GeneTable.publishLoaded(Map.of(EntityTypes.TURTLE, TURTLE));
        DinoData genome = new DinoData();
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.TURTLE, null), 25);
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        file.set("editing.donor_max_share", 25);

        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        try {
            assertEquals(75, genome.getGeneValue(HEALTH), TOLERANCE);
        } finally {
            NublarConfig.SERVER_SPEC.acceptConfig(null);
        }
        assertEquals(37.5, genome.getGeneValue(HEALTH), TOLERANCE, "the default, 50 %");
    }

    private static List<String> noDonorJumpTag() throws IOException {
        InputStream stream = DonorEffectsTest.class.getResourceAsStream(NO_DONOR_JUMP_FILE);
        assertNotNull(stream, NO_DONOR_JUMP_FILE + " is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject tag = JsonParser.parseReader(reader).getAsJsonObject();
            List<String> ids = new ArrayList<>();
            for (JsonElement id : tag.getAsJsonArray("values")) {
                ids.add(id.getAsString());
            }
            return ids;
        }
    }
}
