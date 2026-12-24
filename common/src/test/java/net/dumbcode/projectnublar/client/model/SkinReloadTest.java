package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.BakeCache.Room;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.HandExecutor;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * What goes and what is read again beside the skins: the glow masks, the pigment tables and the
 * check of the layer files. The server, the packs and the threads are moved by hand.
 */
class SkinReloadTest {
    private static final Identifier REX = id("tyrannosaurus_rex");
    private static final SpeciesProjection OLD_REX =
            ReloadRig.species("tyrannosaurus_rex", 0x111111);
    private static final SpeciesProjection NEW_REX =
            ReloadRig.species("tyrannosaurus_rex", 0x222222);
    private static final SpeciesProjection RAPTOR = ReloadRig.species("velociraptor", 0x111111);

    private final BakerRig bakes = new BakerRig();
    private final ReloadRig rig = new ReloadRig(this.bakes.baker);

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    @AfterEach
    void forgetTheFiles() {
        RenderNotices.clear();
        SkinFiles.install(Map.of());
        PigmentTables.install(Map.of());
        System.clearProperty(LayerAudit.PROPERTY);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", path);
    }

    @Test
    void theMasksOfAChangedSpeciesGoWhenItsNewFilesAreThere() {
        this.rig.send(OLD_REX);
        this.rig.startFrame();
        assertEquals(List.of(), this.rig.forgottenMasks, "its files are not read yet");

        this.rig.background.runAll();
        this.rig.startFrame();
        assertEquals(List.of("tyrannosaurus_rex"), this.rig.forgottenMasks);
        this.rig.startFrame();
        assertEquals(1, this.rig.forgottenMasks.size(), "once for each change");

        // Every file is here, so nothing waits; the raptor is new and the rex is as before.
        this.rig.send(NEW_REX);
        this.rig.startFrame();
        assertEquals(List.of("tyrannosaurus_rex", "tyrannosaurus_rex"), this.rig.forgottenMasks);
    }

    @Test
    void theMasksOfASpeciesThatDidNotChangeStay() {
        this.rig.send(OLD_REX);
        this.rig.startFrameAndRead();
        this.rig.forgottenMasks.clear();

        this.rig.send(OLD_REX, RAPTOR);
        this.rig.startFrameAndRead();

        assertEquals(List.of("velociraptor"), this.rig.forgottenMasks);
    }

    /** The second snapshot comes while the files of the first one are read. */
    @Test
    void twoSnapshotsInARowForgetTheMasksOfBoth() {
        this.rig.send(OLD_REX);
        this.rig.startFrame();
        this.rig.send(OLD_REX, RAPTOR);
        this.rig.startFrameAndRead();

        assertEquals(2, this.rig.forgottenMasks.size());
        assertTrue(
                this.rig.forgottenMasks.containsAll(List.of("tyrannosaurus_rex", "velociraptor")));
    }

    @Test
    void aLogOutFreesEveryMask() {
        this.rig.send(OLD_REX);
        this.rig.startFrameAndRead();
        this.rig.forgottenMasks.clear();

        this.rig.leaveOnANetworkThread();
        assertEquals(List.of(), this.rig.forgottenMasks, "a texture goes on the render thread");
        this.rig.renderThread.runAll();

        assertEquals(List.of(ReloadRig.ALL_MASKS), this.rig.forgottenMasks);
    }

    @Test
    void aResourceReloadFreesEveryMaskAndReadsTheTablesAgain() {
        PigmentTables.install(Map.of(REX, new PigmentTable(List.of())));
        assertNotNull(PigmentTables.of(REX));

        this.rig.reloadPacks();

        assertEquals(List.of(ReloadRig.ALL_MASKS), this.rig.forgottenMasks);
        assertNull(PigmentTables.of(REX), "the packs of the test have no table");
    }

    /** GeckoLib can load its models after the skins, with a frame between the two. */
    @Test
    void whatWasMadeOnTheModelsOfBeforeGoesWhenGeckoLibLoadsOthers() {
        this.rig.send(OLD_REX);
        this.rig.startFrameAndRead();
        this.rig.forgottenMasks.clear();
        this.bakes.bake(new DrawnSkin(), BakerRig.key("tyrannosaurus_rex", 1), Room.PLAIN);
        assertFalse(this.bakes.textures.isEmpty());
        this.rig.startFrame();
        assertEquals(List.of(), this.rig.forgottenMasks);

        this.rig.loadedModels = new Object();
        this.rig.startFrame();

        assertEquals(List.of(ReloadRig.ALL_MASKS), this.rig.forgottenMasks);
        assertTrue(this.bakes.textures.isEmpty(), "the skins too");
        this.rig.startFrame();
        assertEquals(1, this.rig.forgottenMasks.size());
    }

    // The check of the layer files

    /** The model has one face, on the top left quarter of the skin of 8 x 8 texels. */
    private static ModelSurface quarter(Identifier model, int skinSize) {
        float[] corners = {0, 4, 0, 0, 4, 4, 0, 0, 4, 0, 0, 0};
        var face = new ModelSurface.Face("body", corners, 0, 0, skinSize / 2, skinSize / 2);
        return ModelSurface.of(List.of(face), Map.of(), skinSize, 1);
    }

    // A set with a model of its own that GeckoLib does not have

    private static final Identifier OWN_MODEL = id("velociraptor_test");
    private static final Identifier GEO = id("geckolib/models/entity/velociraptor_test.geo.json");
    private static final String NOTICE =
            "Broken skin set: projectnublar:velociraptor, sorna set: cannot load " + GEO;

    /** What the server sends of the Velociraptor when a data pack gives a set its own model. */
    private static SpeciesProjection raptorWithOwnModel() {
        SpeciesData.Variant sorna =
                new SpeciesData.Variant(
                        "sorna",
                        "sorna",
                        List.of("badlands"),
                        Optional.of(new SkinModel(OWN_MODEL, 3.5, 10, 3.5)),
                        1,
                        SkinProfile.Overrides.NONE);
        SpeciesData.Look look = SpeciesData.Look.NONE.withVariants(List.of(sorna));
        return new SpeciesProjection(
                RAPTOR.entityType(),
                2,
                "cretaceous",
                RAPTOR.layers(),
                Optional.empty(),
                0xFFFFFF,
                1,
                1,
                1,
                1,
                1,
                SkinData.of(SpeciesData.FALLBACK.withLook(look)));
    }

    /** The model that a Sorna animal draws; null for the one of its species. */
    private static @Nullable Identifier drawnModel() {
        Identifier male = SkinFiles.of(RAPTOR.entityType(), "sorna", Gender.MALE).model();
        assertEquals(male, SkinFiles.of(RAPTOR.entityType(), "sorna", Gender.FEMALE).model());
        return male;
    }

    @Test
    void aSetWhoseModelIsNotThereDrawsTheBaseSetWithOneNotice() {
        this.rig.missingModelFiles = Map.of(OWN_MODEL, List.of(GEO));
        this.rig.send(raptorWithOwnModel());

        List<String> lines =
                BakerRig.linesOf(() -> {
                    for (int frame = 0; frame < 50; frame++) {
                        this.rig.startFrameAndRead();
                        assertNull(drawnModel(), "in frame " + frame);
                    }
                });

        assertEquals(List.of(NOTICE), lines);
        assertTrue(this.rig.read.stream().noneMatch(file -> file.getPath().contains("/sorna/")));
        // Another species comes. The files of this one stay the same object, and so its masks.
        SkinFiles.Resolved before = SkinFiles.of(RAPTOR.entityType(), "sorna", Gender.MALE);
        this.rig.send(raptorWithOwnModel(), OLD_REX);
        assertEquals(List.of(), BakerRig.linesOf(this.rig::startFrameAndRead));
        assertSame(before, SkinFiles.of(RAPTOR.entityType(), "sorna", Gender.MALE));
    }

    /** The two listeners of a reload come in any order, and a frame can lie between them. */
    @Test
    void aModelThatComesWithAnotherResourcePackIsDrawnFromThenOn() {
        for (boolean isGeckoLibFirst : new boolean[] {true, false}) {
            RenderNotices.clear();
            this.rig.missingModelFiles = Map.of(OWN_MODEL, List.of(GEO));
            this.rig.send(raptorWithOwnModel());
            this.rig.startFrameAndRead();
            assertNull(drawnModel(), "before the pack");

            List<String> lines =
                    BakerRig.linesOf(() -> {
                        Runnable geckoLib =
                                () -> {
                                    this.rig.missingModelFiles = Map.of();
                                    this.rig.loadedModels = new Object();
                                };
                        HandExecutor tasks = new HandExecutor();
                        CompletableFuture<Void> done = this.rig.startReload(tasks);
                        if (isGeckoLibFirst) {
                            geckoLib.run();
                            this.rig.startFrame();
                        }
                        tasks.runAll();
                        done.join();
                        this.rig.startFrame();
                        if (!isGeckoLibFirst) {
                            assertNull(drawnModel(), "in a frame before GeckoLib has the model");
                            geckoLib.run();
                            this.rig.startFrame();
                        }
                    });

            assertEquals(OWN_MODEL, drawnModel(), "GeckoLib first: " + isGeckoLibFirst);
            assertEquals(List.of(), lines, "GeckoLib first: " + isGeckoLibFirst);
            this.rig.send();
            this.rig.startFrame();
        }
    }

    /** A pack goes, or its model file has a fault now: each reload names it once. */
    @Test
    void aModelThatALaterReloadLosesGivesTheBaseSetWithOneNotice() {
        this.rig.send(raptorWithOwnModel());
        this.rig.startFrameAndRead();
        assertEquals(OWN_MODEL, drawnModel());

        for (boolean isGeckoLibFirst : new boolean[] {true, false}) {
            List<String> lines =
                    BakerRig.linesOf(() -> {
                        this.rig.missingModelFiles = Map.of(OWN_MODEL, List.of(GEO));
                        if (isGeckoLibFirst) {
                            HandExecutor tasks = new HandExecutor();
                            CompletableFuture<Void> done = this.rig.startReload(tasks);
                            this.rig.loadedModels = new Object();
                            tasks.runAll();
                            done.join();
                        } else {
                            this.rig.reloadPacks();
                            this.rig.loadedModels = new Object();
                        }
                        this.rig.startFrame();
                        this.rig.startFrame();
                    });

            assertNull(drawnModel());
            assertEquals(List.of(NOTICE), lines, "GeckoLib first: " + isGeckoLibFirst);
        }
    }

    @Test
    void theAuditNamesTheTexelsOfEachLayerThatLieOnNoFace() {
        this.rig.send(OLD_REX);
        this.rig.startFrameAndRead();

        List<String> lines =
                LayerAudit.linesOf(
                        OLD_REX,
                        this.bakes.baker.sources(),
                        this.rig.files(),
                        SkinReloadTest::quarter);

        String folder = "projectnublar:textures/entity/tyrannosaurus_rex/";
        String texels = ": 48 of 64 texels on no face";
        assertTrue(
                lines.contains(
                        folder + "male/base.png on projectnublar:tyrannosaurus_rex_male" + texels),
                lines.toString());
        assertTrue(
                lines.stream().anyMatch(line -> line.startsWith(folder + "female/eyes.png on ")),
                lines.toString());
        assertEquals(lines.size(), lines.stream().distinct().count());
    }

    /** At the start of the client no server has sent a species, so the check waits for one. */
    @Test
    void theAuditRunsOnceAfterEachResourceReloadWithTheFilesThere() {
        this.rig.reloadPacks();
        this.rig.startFrame();
        assertEquals(List.of(), this.rig.audits);

        this.rig.send(OLD_REX);
        this.rig.startFrame();
        assertEquals(List.of(), this.rig.audits, "its files are not read yet");
        this.rig.background.runAll();
        this.rig.startFrame();
        this.rig.startFrame();
        assertEquals(List.of(List.of("tyrannosaurus_rex")), this.rig.audits);

        this.rig.reloadPacks();
        this.rig.startFrame();
        this.rig.startFrame();
        assertEquals(2, this.rig.audits.size());
    }

    @Test
    void theAuditLogsOnlyWithItsProperty() {
        this.rig.send(OLD_REX);
        this.rig.startFrameAndRead();
        Runnable audit =
                () ->
                        LayerAudit.logIfOn(
                                List.of(OLD_REX),
                                this.bakes.baker.sources(),
                                this.rig.files(),
                                SkinReloadTest::quarter);
        assertEquals(List.of(), BakerRig.linesOf(audit));

        System.setProperty(LayerAudit.PROPERTY, "true");
        List<String> lines = BakerRig.linesOf(audit);

        assertFalse(lines.isEmpty());
        assertTrue(lines.stream().allMatch(line -> line.startsWith("Coverage audit: ")));
    }
}
