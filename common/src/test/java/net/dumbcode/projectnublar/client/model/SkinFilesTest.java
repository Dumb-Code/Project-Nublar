package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.client.model.SkinFiles.Resolved;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Which file each layer of a skin has, with a list of files in place of the resource packs. */
class SkinFilesTest {
    private static final Identifier RAPTOR = file("velociraptor");
    private static final Identifier SORNA_MODEL = file("velociraptor_sorna");
    private static final String FOLDER = "textures/entity/velociraptor/";

    private static final SkinSet BASE = set("", "", null);
    private static final SkinSet JP = set("jp", "park", null);
    private static final SkinSet SORNA = set("sorna", "sorna", SORNA_MODEL);

    private static final SpeciesLayers.Layer STRIPES = row("stripes", false);
    private static final SpeciesLayers.Layer EYES = row("eyes", true);
    private static final SpeciesLayers.Layer CREST = row("crest", false);

    /** Every set has stripes and shared eyes on its own model, and its crest for the other one. */
    private static final LookRows.Fitted ROWS =
            (set, model, _) ->
                    Objects.equals(set.model().map(SkinModel::files).orElse(null), model)
                            ? List.of(STRIPES, EYES)
                            : List.of(CREST);

    @BeforeEach
    @AfterEach
    void forgetTheFiles() {
        RenderNotices.clear();
        SkinFiles.install(Map.of());
    }

    private static Identifier file(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    private static SkinSet set(String id, String folder, @Nullable Identifier model) {
        return new SkinSet(
                id,
                folder,
                List.of(),
                Optional.ofNullable(model).map(files -> new SkinModel(files, 1, 1, 1)),
                new SkinNumbers(1, 0, 0, 1, 1),
                1);
    }

    private static SpeciesLayers.Layer row(String name, boolean shared) {
        return new SpeciesLayers.Layer(
                name, SpeciesLayers.Kind.PATTERN, 3, null, shared, null, List.of());
    }

    private static SkinFiles.OfSpecies install(Predicate<Identifier> exists, SkinSet... sets) {
        SkinFiles.OfSpecies files = SkinFiles.check(RAPTOR, List.of(sets), ROWS, exists);
        SkinFiles.install(Map.of(RAPTOR, files));
        return files;
    }

    /** Every file but some. */
    private static Predicate<Identifier> allBut(String... paths) {
        return file -> !List.of(paths).contains(file.getPath());
    }

    @Test
    void aSetWithEveryFileResolvesToItsOwnFiles() {
        List<String> lines = BakerRig.linesOf(() -> install(allBut(), BASE, JP));

        Resolved base = SkinFiles.of(RAPTOR, "", Gender.FEMALE);
        assertEquals(file(FOLDER + "female/base.png"), base.file("base", null));
        assertEquals(file(FOLDER + "female/stripes.png"), base.file("stripes", null));
        Resolved park = SkinFiles.of(RAPTOR, "jp", Gender.MALE);
        assertEquals(file(FOLDER + "park/male/base.png"), park.file("base", null));
        assertEquals(file(FOLDER + "park/male/stripes.png"), park.file("stripes", null));
        assertNull(park.file("belly", null), "a layer that the set does not have");
        assertEquals(List.of(), lines);
        assertTrue(SkinFiles.isOf(RAPTOR, park.file("base", null)));
        assertFalse(SkinFiles.isOf(file("veloci"), park.file("base", null)));
    }

    @Test
    void aSetWithOneMissingFileDrawsTheBaseSetAndLogsOneError() {
        String gone = FOLDER + "park/male/stripes.png";
        List<String> lines =
                BakerRig.linesOf(() -> {
                    install(allBut(gone), BASE, JP);
                    install(allBut(gone), BASE, JP);
                });

        Resolved male = SkinFiles.of(RAPTOR, "jp", Gender.MALE);
        assertEquals(file(FOLDER + "male/base.png"), male.file("base", null));
        assertEquals(file(FOLDER + "male/stripes.png"), male.file("stripes", null));
        Resolved female = SkinFiles.of(RAPTOR, "jp", Gender.FEMALE);
        assertEquals(file(FOLDER + "park/female/stripes.png"), female.file("stripes", null));
        assertEquals(
                List.of(
                        "Broken skin set: projectnublar:velociraptor, jp set, male: no usable file"
                                + " projectnublar:"
                                + gone),
                lines);
    }

    @Test
    void aBrokenBaseSetDrawsTheModsOwnFiles() {
        String gone = FOLDER + "male/stripes.png";
        List<SkinFiles.OfSpecies> files = new ArrayList<>();
        List<String> lines = BakerRig.linesOf(() -> files.add(install(allBut(gone), BASE)));

        Resolved male = SkinFiles.of(RAPTOR, "", Gender.MALE);
        assertEquals(file(gone), male.file("stripes", null), "the file of the mod");
        for (LayerSources.Skin skin : files.getFirst().skins()) {
            boolean isMale = skin.base().getPath().contains("/male/");
            assertEquals(isMale, skin.ofMod(), "read from the mod and not from a pack");
            assertEquals(3, skin.files().size());
        }
        assertEquals(
                List.of(
                        "Broken skin set: projectnublar:velociraptor, base set, male:"
                                + " no usable file projectnublar:"
                                + gone),
                lines);
    }

    @Test
    void aSharedRowHasOneFileForBothSexes() {
        install(allBut(), BASE, JP);

        for (Gender sex : Gender.values()) {
            assertEquals(
                    file(FOLDER + "shared/eyes.png"),
                    SkinFiles.of(RAPTOR, "", sex).file("eyes", null));
            assertEquals(
                    file(FOLDER + "park/shared/eyes.png"),
                    SkinFiles.of(RAPTOR, "jp", sex).file("eyes", null));
        }
    }

    @Test
    void aLayerFittedToAnotherModelIsFoundInItsOnModelFolder() {
        String gone = FOLDER + "on_velociraptor_sorna/male/crest.png";
        List<String> lines = BakerRig.linesOf(() -> install(allBut(gone), BASE, SORNA));

        Resolved base = SkinFiles.of(RAPTOR, "", Gender.FEMALE);
        assertEquals(
                file(FOLDER + "on_velociraptor_sorna/female/crest.png"),
                base.file("crest", SORNA_MODEL));
        assertNull(base.file("crest", null), "the crest of the body is in its own layers");
        assertNull(base.file("stripes", SORNA_MODEL));
        Resolved sorna = SkinFiles.of(RAPTOR, "sorna", Gender.FEMALE);
        assertEquals(
                file(FOLDER + "sorna/on_velociraptor/female/crest.png"), sorna.file("crest", null));
        assertEquals(file(FOLDER + "sorna/female/stripes.png"), sorna.file("stripes", SORNA_MODEL));
        assertEquals(SORNA_MODEL, sorna.model());

        Resolved male = SkinFiles.of(RAPTOR, "", Gender.MALE);
        assertNull(male.file("crest", SORNA_MODEL), "a missing fitted file drops only its row");
        assertEquals(file(FOLDER + "male/stripes.png"), male.file("stripes", null));
        assertEquals(
                List.of("Missing skin layer for the drawn model: projectnublar:" + gone), lines);
    }

    @Test
    void aBrokenSetWithItsOwnModelAnswersWithTheBaseFiles() {
        SkinFiles.OfSpecies files = install(allBut(FOLDER + "sorna/male/base.png"), BASE, SORNA);

        Resolved male = SkinFiles.of(RAPTOR, "sorna", Gender.MALE);
        assertNull(male.model(), "the files are painted for the model of the species");
        assertEquals(file(FOLDER + "male/base.png"), male.file("base", SORNA_MODEL));
        assertEquals(file(FOLDER + "male/base.png"), male.file("base", null));
        Set<String> bases = new HashSet<>();
        files.skins().forEach(skin -> bases.add(skin.base().getPath()));
        assertEquals(
                Set.of(
                        FOLDER + "male/base.png",
                        FOLDER + "female/base.png",
                        FOLDER + "sorna/female/base.png"),
                bases);
    }

    /** A server's data pack has a set, and the client has no resource pack for it. */
    @Test
    void aSetThatLacksTheFilesOfBothSexesIsNamedInOneLine() {
        List<String> lines =
                BakerRig.linesOf(
                        () -> install(file -> !file.getPath().contains("/sorna/"), BASE, SORNA));

        for (Gender sex : Gender.values()) {
            assertNull(SkinFiles.of(RAPTOR, "sorna", sex).model(), sex + "");
        }
        assertEquals(
                List.of(
                        "Broken skin set: projectnublar:velociraptor, sorna set: no usable file"
                                + " projectnublar:textures/entity/velociraptor/sorna/male/base.png"
                                + " and 4 more"),
                lines);
    }

    @Test
    void aSetWhoseModelIsNotLoadedAnswersWithTheBaseFiles() {
        SkinFiles.OfSpecies files = install(allBut(), BASE, JP, SORNA);
        Identifier geo = file("geckolib/models/entity/velociraptor_sorna.geo.json");
        Identifier clips = file("geckolib/animations/entity/velociraptor_sorna.animation.json");
        List<Identifier> asked = new ArrayList<>();
        List<String> lines = new ArrayList<>();

        SkinFiles.OfSpecies drawable =
                files.drawable(
                        RAPTOR,
                        model -> {
                            asked.add(model);
                            return List.of(geo, clips);
                        },
                        lines::add);

        assertEquals(List.of(SORNA_MODEL), asked, "one look for the one model of a set");
        assertEquals(
                List.of(
                        "projectnublar:velociraptor, sorna set: cannot load "
                                + geo
                                + " and "
                                + clips),
                lines);
        SkinFiles.install(Map.of(RAPTOR, drawable));
        for (Gender sex : Gender.values()) {
            Resolved sorna = SkinFiles.of(RAPTOR, "sorna", sex);
            Identifier base = SkinFiles.of(RAPTOR, "", sex).file("base", null);
            assertNull(sorna.model(), "the files are painted for the model of the species");
            assertEquals(base, sorna.file("base", null));
            assertEquals(base, sorna.file("base", SORNA_MODEL));
            assertEquals(
                    file(FOLDER + "park/" + sex.getSerializedName() + "/base.png"),
                    SkinFiles.of(RAPTOR, "jp", sex).file("base", null),
                    "a set on the model of the species");
        }
        assertSame(files, files.drawable(RAPTOR, _ -> List.of(), lines::add));
        assertEquals(1, lines.size(), "a model that is there needs no line");
    }

    @Test
    void aSecondAskMakesNoLookup() {
        List<Identifier> lookups = new ArrayList<>();
        install(file -> lookups.add(file), BASE, JP, SORNA);
        int before = lookups.size();
        assertEquals(
                3, before - Set.copyOf(lookups).size(), "only the shared file of each set twice");

        Resolved first = SkinFiles.of(RAPTOR, "jp", Gender.MALE);
        assertSame(first, SkinFiles.of(RAPTOR, "jp", Gender.MALE));
        first.file("stripes", null);
        assertEquals(before, lookups.size());
    }

    @Test
    void anUnknownSetAndASpeciesThatTheServerDidNotSendHaveTheBaseFiles() {
        install(allBut(), BASE, JP);
        assertSame(
                SkinFiles.of(RAPTOR, "", Gender.MALE), SkinFiles.of(RAPTOR, "gone", Gender.MALE));

        SkinFiles.install(Map.of());
        Resolved files = SkinFiles.of(RAPTOR, "jp", Gender.MALE);
        assertEquals(file(FOLDER + "male/base.png"), files.file("base", null));
        assertEquals(file(FOLDER + "male/stripes.png"), files.file("stripes", null));
        assertSame(files, SkinFiles.of(RAPTOR, "jp", Gender.MALE));
    }
}
