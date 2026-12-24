package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LayerPicks;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What a male Nublar Velociraptor wears when his look has a fault: the base of the Sorna set in a
 * size that does not fit, or a skin that the other thread cannot make. The rows of the raptor, the
 * file check, the looks and the bake are those of the mod.
 */
class BrokenPackLooksTest {
    private static final Identifier RAPTOR = id("velociraptor");
    private static final Identifier SORNA_MODEL = id("velociraptor_sorna");
    private static final SpeciesProjection SPECIES = ReloadRig.raptorWithSorna(SORNA_MODEL);
    private static final Identifier OWN_BASE = id("textures/entity/velociraptor/male/base.png");
    private static final Identifier FITTED_BASE =
            id("textures/entity/velociraptor/sorna/on_velociraptor/male/base.png");

    /** A male of the Nublar set with the base that the Sorna set has for his model. */
    private static final DinoData MIXED =
            PigmentRig.withPicks(
                    Gender.MALE, "", new LayerPicks(Map.of("base", "sorna"), List.of()));

    private final BakerRig bakes = new BakerRig();
    private final ReloadRig client = new ReloadRig(this.bakes.baker);

    /** Whether the patches of a skin cannot be made. */
    private boolean hasFault;

    private final SkinLooks.Source source =
            new SkinLooks.Source(
                    SpeciesLayers.OfSpecies::new,
                    SkinFiles::of,
                    this.bakes.baker.sources(),
                    Object::new,
                    _ -> PigmentRig.raptorTable(),
                    this::surface);

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    @AfterEach
    void forgetTheFiles() {
        RenderNotices.clear();
        SkinFiles.install(Map.of());
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    /** The model has one face, on the top left quarter of the skin. */
    private ModelSurface surface(Identifier model, int skinSize) {
        if (this.hasFault) {
            throw new IllegalStateException("a fault of the test");
        }
        float[] corners = {0, 4, 0, 0, 4, 4, 0, 0, 4, 0, 0, 0};
        var face = new ModelSurface.Face("body", corners, 0, 0, skinSize / 2, skinSize / 2);
        return ModelSurface.of(List.of(face), Map.of(), skinSize, 1);
    }

    /** The client loads resource packs in which some files have half the size. */
    private void loadPacks(Predicate<Identifier> isSmall) {
        this.client.isSmall = isSmall;
        this.client.send(SPECIES);
        this.client.reloadPacks();
        this.client.startFrameAndRead();
    }

    /** The eyes, the claws and so on of the Nublar male. */
    private static boolean isOwnDetail(Identifier file) {
        for (SpeciesLayers.Layer row : SpeciesLayers.of(RAPTOR, SkinSets.BASE, Gender.MALE)) {
            String folder = row.sharedByGenders() ? "shared/" : "male/";
            if (row.kind() == SpeciesLayers.Kind.DETAIL
                    && file.getPath()
                            .equals(
                                    "textures/entity/velociraptor/"
                                            + folder
                                            + row.name()
                                            + ".png")) {
                return true;
            }
        }
        return false;
    }

    /** Draws the animal for some frames and returns the skin that it wears in the last one. */
    private @Nullable BakeKey drawnAfter(int frames, DrawnSkin state, DinoData genome) {
        SkinSet set =
                SkinSets.resolve(
                        SkinSets.of(SPECIES.skins()),
                        genome.lookChoices().phenotype().modelVariant());
        SkinLooks.Animal animal =
                new SkinLooks.Animal().set(RAPTOR, genome, new UUID(4, 6), set, RAPTOR, SPECIES, 0);
        List<Identifier> drawn = new ArrayList<>();
        for (int i = 0; i < frames; i++) {
            this.bakes.frame(() -> {
                DrawnSkin.Look look = SkinLooks.lookOf(state, animal, this.source);
                drawn.add(SkinLooks.textureOf(state, look, this.bakes.baker, FrameCount.now()));
            });
            this.bakes.background.runAll();
        }
        return this.bakes.baker.keyOf(drawn.getLast());
    }

    private static Identifier baseOf(BakeKey key) {
        return key.layers().getFirst().texture();
    }

    /**
     * One pack has the fitted base in half the size, and the other one also the details that this
     * animal wears, so nothing of the picked look can be laid.
     */
    @Test
    void aFittedBaseThatCannotBeUsedGivesWayToTheBaseOfTheOwnSet() {
        List<Predicate<Identifier>> packs =
                List.of(FITTED_BASE::equals, file -> file.equals(FITTED_BASE) || isOwnDetail(file));
        List<DinoData> looks = List.of(MIXED, PigmentRig.piebald(MIXED, 1, 6, 0.5));

        for (Predicate<Identifier> pack : packs) {
            for (DinoData genome : looks) {
                loadPacks(pack);
                DrawnSkin state = new DrawnSkin();

                BakeKey drawn = drawnAfter(12, state, genome);

                assertNotNull(drawn, "a finished skin");
                assertEquals(OWN_BASE, baseOf(drawn));
                assertNull(state.waitingFor(), "its own look and no stand-in");
                assertFalse(state.isStandIn());
                assertEquals(BakerRig.SIDE * BakerRig.SIDE, this.bakes.uploads.getLast().texels());
            }
        }

        loadPacks(_ -> false);
        assertEquals(FITTED_BASE, baseOf(drawnAfter(12, new DrawnSkin(), MIXED)), "a whole pack");
    }

    @Test
    void aPatchedLookThatTheOtherThreadCannotMakeDrawsItsStandIn() {
        loadPacks(_ -> false);
        DinoData nublar = PigmentRig.animal(Gender.MALE, "");
        DinoData piebald = PigmentRig.piebald(nublar, 1, 6, 0.5);
        this.hasFault = true;
        DrawnSkin state = new DrawnSkin();

        List<BakeKey> drawn = new ArrayList<>();
        List<String> lines = BakerRig.linesOf(() -> drawn.add(drawnAfter(40, state, piebald)));

        assertTrue(state.isStandIn());
        assertEquals(drawnAfter(3, new DrawnSkin(), nublar), drawn.getFirst());
        assertEquals(1, lines.stream().filter(line -> line.startsWith("Cannot make")).count());
        BakeKey albino = drawnAfter(3, new DrawnSkin(), PigmentRig.albino(nublar));
        assertNotEquals(drawn.getFirst(), albino, "the next look bakes");
        assertNotNull(albino);

        this.hasFault = false;
        this.client.reloadPacks();
        this.client.startFrame();
        BakeKey patched = drawnAfter(12, state, piebald);
        assertEquals(List.of("piebald"), patched.look().main().conditions());
        assertFalse(state.isStandIn(), "a reload tries again");
    }
}
