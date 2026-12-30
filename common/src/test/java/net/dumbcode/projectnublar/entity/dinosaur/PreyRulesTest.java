package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import com.mojang.serialization.Lifecycle;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.CladeResolution;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.PreyRules.Verdict;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link PreyRules} and the warnings of {@link CladeResolution} (F2.1A): what the three prey lists
 * of a species file say about a clade, and which clade names a data load knows. The unit tests have
 * no dinosaur types, so vanilla types stand for them.
 */
class PreyRulesTest {
    private static final String FOLDER = "/data/projectnublar/species/";

    /** The clade of each shipped species; an empty name for one that has none (D963). */
    private static final Map<String, String> SHIPPED_CLADES =
            Map.of(
                    "tyrannosaurus_rex", "tyrannosauridae",
                    "velociraptor", "paraves",
                    "dilophosaurus", "",
                    "gallimimus", "ornithomimosaurid",
                    "triceratops", "ceratopsia",
                    "brachiosaurus", "sauropodomorpha",
                    "parasaurolophus", "hadrosaurid");

    private final SpeciesData hunter =
            species(
                    EntityTypes.COW,
                    null,
                    Map.of("ceratopsia", 0.5),
                    List.of("paraves"),
                    List.of("tyrannosauridae"));
    private final List<String> warnings = new ArrayList<>();
    private Map<EntityType<?>, SpeciesData> before;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void keepRecords() {
        before = SpeciesRegistry.records();
    }

    @AfterEach
    void restoreRecords() {
        SpeciesRegistry.replace(before);
        CladeResolution.rebuild(tags(Map.of()), _ -> {});
    }

    @Test
    void aCladeInNeverAttacksIsNever() {
        assertEquals(Verdict.NEVER, PreyRules.verdict(hunter, "tyrannosauridae"));
    }

    @Test
    void inAvoidsIsAvoid() {
        assertEquals(Verdict.AVOID, PreyRules.verdict(hunter, "paraves"));
    }

    @Test
    void inPreyPreferencesIsPrey() {
        assertEquals(Verdict.PREY, PreyRules.verdict(hunter, "ceratopsia"));
    }

    @Test
    void noCladeIsNone() {
        assertEquals(Verdict.NONE, PreyRules.verdict(hunter, null));
        assertEquals(Verdict.NONE, PreyRules.verdict(hunter, "thyreophora"), "in no list");
    }

    @Test
    void aSpeciesWithNoListGivesNoneForEveryClade() {
        SpeciesData grazer = species(EntityTypes.COW, null, Map.of(), List.of(), List.of());
        for (String clade : CladeResolution.CARD_CLADES) {
            assertEquals(Verdict.NONE, PreyRules.verdict(grazer, clade), clade);
        }
    }

    @Test
    void theShippedTyrannosaurusPrefersCeratopsiaAndAvoidsParavesAndTyrannosauridae()
            throws IOException {
        SpeciesData tyrannosaurus = shipped("tyrannosaurus_rex");
        assertEquals(Verdict.PREY, PreyRules.verdict(tyrannosaurus, "ceratopsia"));
        assertEquals(Verdict.AVOID, PreyRules.verdict(tyrannosaurus, "paraves"));
        assertEquals(Verdict.AVOID, PreyRules.verdict(tyrannosaurus, "tyrannosauridae"));

        SpeciesData.Diet lists = tyrannosaurus.diet();
        assertEquals(0.51, lists.preyPreferences().get("ceratopsia"), 1e-9, "the weight");
        assertEquals(9, lists.preyPreferences().size(), "preferred and neutral clades");
        assertEquals(
                Set.of(
                        "paraves",
                        "tetanurae",
                        "spinosauridae",
                        "allosauroidea",
                        "abelisauroidea",
                        "mosasauria",
                        "tyrannosauridae"),
                Set.copyOf(lists.avoids()));
    }

    @Test
    void noShippedFileHasANeverAttacksEntry() throws IOException {
        for (String name : SHIPPED_CLADES.keySet()) {
            assertEquals(List.of(), shipped(name).diet().neverAttacks(), name);
        }
    }

    @Test
    void eachShippedSpeciesHasItsClade() throws IOException {
        for (Map.Entry<String, String> expected : SHIPPED_CLADES.entrySet()) {
            assertEquals(
                    Optional.of(expected.getValue()).filter(clade -> !clade.isEmpty()),
                    shipped(expected.getKey()).clade(),
                    expected.getKey());
        }
    }

    @Test
    void noShippedPreyListNamesTheDilophosaurusClade() throws IOException {
        for (String name : SHIPPED_CLADES.keySet()) {
            assertEquals(Verdict.NONE, PreyRules.verdict(shipped(name), "dilophosauridae"), name);
        }
    }

    @Test
    void aMisspelledPreyCladeIsNamed() {
        String misspelled = "ceratopsai";
        List<SpeciesData> hunters =
                List.of(
                        species(
                                EntityTypes.COW,
                                null,
                                Map.of(misspelled, 0.5, "ceratopsia", 0.5),
                                List.of(),
                                List.of()),
                        species(
                                EntityTypes.COW,
                                null,
                                Map.of(),
                                List.of("paraves", misspelled),
                                List.of()),
                        species(
                                EntityTypes.COW,
                                null,
                                Map.of(),
                                List.of(),
                                List.of(misspelled, "tyrannosauridae")));
        for (SpeciesData species : hunters) {
            assertEquals(
                    Set.of(misspelled),
                    CladeResolution.unknownClades(species, CladeResolution.CARD_CLADES),
                    species.diet().toString());
        }

        SpeciesRegistry.replace(Map.of(EntityTypes.COW, hunters.getFirst()));
        CladeResolution.rebuild(tags(Map.of()), warnings::add);
        assertEquals(List.of("minecraft:cow: 1 unknown prey clades: ceratopsai"), warnings);
    }

    @Test
    void aCladeOfAnotherSpeciesOrOfATagIsKnown() {
        SpeciesData withUnknownNames =
                species(
                        EntityTypes.COW,
                        null,
                        Map.of("of_a_species", 0.5),
                        List.of("of_a_tag", "of_an_empty_tag"),
                        List.of("of_nobody", "nor_this"));
        SpeciesData other =
                species(EntityTypes.SHEEP, "of_a_species", Map.of(), List.of(), List.of());
        SpeciesRegistry.replace(
                Map.of(EntityTypes.COW, withUnknownNames, EntityTypes.SHEEP, other));

        CladeResolution.rebuild(
                tags(Map.of("of_a_tag", List.of(EntityTypes.PIG), "of_an_empty_tag", List.of())),
                warnings::add);

        assertEquals(
                List.of("minecraft:cow: 2 unknown prey clades: nor_this, of_nobody"), warnings);
    }

    @Test
    void theShippedFilesHaveNoUnknownClade() throws IOException {
        Set<String> listed = new HashSet<>();
        for (String name : SHIPPED_CLADES.keySet()) {
            SpeciesData species = shipped(name);
            assertEquals(
                    Set.of(),
                    CladeResolution.unknownClades(species, CladeResolution.CARD_CLADES),
                    name);
            listed.addAll(species.diet().preyPreferences().keySet());
            listed.addAll(species.diet().avoids());
            listed.addAll(species.diet().neverAttacks());
        }
        assertEquals(16, listed.size(), "the rows of the Tyrannosaurus card");
        assertEquals(CladeResolution.CARD_CLADES, listed);
    }

    @Test
    void aSpeciesInACladeTagKeepsItsOwnCladeAndGivesOneWarning() {
        SpeciesData cow = species(EntityTypes.COW, "ceratopsia", Map.of(), List.of(), List.of());
        SpeciesRegistry.replace(Map.of(EntityTypes.COW, cow));

        CladeResolution.rebuild(
                tags(
                        Map.of(
                                "paraves", List.of(EntityTypes.COW, EntityTypes.PIG),
                                "tetanurae", List.of(EntityTypes.COW))),
                warnings::add);

        assertEquals(1, warnings.size(), warnings.toString());
        String warning = warnings.getFirst();
        assertTrue(
                warning.startsWith("minecraft:cow: it has a species file, and only that file"),
                warning);
        assertTrue(warning.contains("projectnublar:clade/paraves"), warning);
        assertTrue(warning.contains("projectnublar:clade/tetanurae"), warning);
    }

    /** The registries of a data load with these clade tags: clade name to the types in its tag. */
    private static HolderLookup.Provider tags(Map<String, List<EntityType<?>>> clades) {
        MappedRegistry<EntityType<?>> types =
                new MappedRegistry<>(Registries.ENTITY_TYPE, Lifecycle.stable());
        Map<TagKey<EntityType<?>>, List<Holder<EntityType<?>>>> tags = new HashMap<>();
        clades.forEach((clade, members) -> {
            List<Holder<EntityType<?>>> holders = new ArrayList<>();
            for (EntityType<?> member : members) {
                var key = BuiltInRegistries.ENTITY_TYPE.getResourceKey(member).orElseThrow();
                holders.add(
                        types.get(key)
                                .orElseGet(() ->
                                        types.register(key, member, RegistrationInfo.BUILT_IN)));
            }
            tags.put(TagKey.create(types.key(), Constants.modLoc("clade/" + clade)), holders);
        });
        types.bindTags(tags);
        types.freeze();
        return HolderLookup.Provider.create(Stream.of(types));
    }

    private static SpeciesData species(
            EntityType<?> type,
            @Nullable String clade,
            Map<String, Double> preyPreferences,
            List<String> avoids,
            List<String> neverAttacks) {
        SpeciesData base = SpeciesData.FALLBACK;
        return new SpeciesData(
                EntityType.getKey(type),
                Optional.ofNullable(clade),
                base.stats(),
                base.group(),
                base.breeding(),
                base.growth(),
                base.behaviour(),
                new SpeciesData.Diet(base.diet().diet(), preyPreferences, avoids, neverAttacks),
                base.fossil(),
                base.movement(),
                base.look(),
                base.carriedOver(),
                base.body(),
                base.mouth(),
                base.bodyProfile());
    }

    private static SpeciesData shipped(String name) throws IOException {
        InputStream stream = PreyRulesTest.class.getResourceAsStream(FOLDER + name + ".json");
        assertNotNull(stream, name);
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return SpeciesData.CODEC
                    .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                    .getOrThrow(error -> new AssertionError(name + ": " + error));
        }
    }
}
