package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The skin set that one animal wears ({@link SkinState}). The species is the shipped Velociraptor,
 * 2.1 blocks high, with a test set {@code sorna}. On the client side the species data belongs to
 * the pig, because a unit test has no entity type of the mod.
 */
class SkinStateTest {
    private static final double DELTA = 1.0E-9;
    private static final SkinModel MODEL =
            new SkinModel(Constants.modLoc("tyrannosaurus_rex_male"), 4.14, 13.5, 4.2);

    private final SkinState skin = new SkinState();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void forgetTheClientsSpecies() {
        SpeciesRegistry.clearProjections();
    }

    /**
     * A test, and a scene of a client test, can give a client other species data with no new number
     * of the data load. The animal takes the new size in the next frame.
     */
    @Test
    void aNewProjectionUnderTheOldGenerationGivesTheNewSet() throws IOException {
        SkinSet before = this.onClientWith(raptorWithSorna(2.31));
        int generation = SpeciesRegistry.projectionGeneration();
        SkinSet after = this.onClientWith(raptorWithSorna(2.52));

        assertEquals(generation, SpeciesRegistry.projectionGeneration());
        assertEquals(2.31, before.numbers().adultHeightBlocks(), DELTA);
        assertEquals("sorna", after.id());
        assertEquals(2.52, after.numbers().adultHeightBlocks(), DELTA);
        assertEquals(2.1, this.skin.baseHeight(), DELTA);
    }

    /** The two sides agree on every value, so an animal is as large as the server says. */
    @Test
    void theServerAndAClientGiveTheSameSet() throws IOException {
        SpeciesData species = raptorWithSorna(2.31);

        SkinSet onServer = new SkinState().onServer(species, "sorna");

        assertEquals(onServer, this.onClientWith(species));
        assertEquals("sorna", onServer.id());
        SkinState.OwnModel own = this.skin.ownModel();
        assertNotNull(own, "the set has no model on the client");
        assertEquals(MODEL.files(), own.files());
    }

    /** A question in each frame makes nothing new. */
    @Test
    void theSameSpeciesDataAndPickGiveTheSameObjects() throws IOException {
        SpeciesData species = raptorWithSorna(2.31);
        SkinSet first = this.onClientWith(species);
        SkinState.OwnModel model = this.skin.ownModel();
        SpeciesProjection projection = SpeciesRegistry.projection(EntityTypes.PIG);

        assertSame(first, this.skin.onClient(projection, "sorna"));
        assertNotNull(model, "the set has no model");
        assertSame(model, this.skin.ownModel());
    }

    @Test
    void anotherPickGivesAnotherSetAndADroppedOneTheBaseSet() throws IOException {
        SpeciesData species = raptorWithSorna(2.31);

        assertEquals("sorna", this.skin.onServer(species, "sorna").id());
        for (String id : List.of("dropped", SkinSets.BASE)) {
            SkinSet base = this.skin.onServer(species, id);
            assertEquals(SkinSets.BASE, base.id(), id);
            assertEquals(2.1, base.numbers().adultHeightBlocks(), DELTA, id);
            assertNull(this.skin.ownModel(), id);
            assertEquals("sorna", this.skin.onServer(species, "sorna").id());
        }
    }

    /** A reload on the server makes another record. */
    @Test
    void anotherRecordGivesItsOwnSet() throws IOException {
        this.skin.onServer(raptorWithSorna(2.31), "sorna");

        SkinSet after = this.skin.onServer(raptorWithSorna(2.52), "sorna");

        assertEquals(2.52, after.numbers().adultHeightBlocks(), DELTA);
    }

    /** It turns 10 degrees per tick, the default rate, and draws at the scale of its species. */
    @Test
    void aClientWithNoSpeciesDataHasTheFallbackSet() {
        SkinSet set = this.skin.onClient(null, "sorna");

        assertEquals(SkinSets.BASE, set.id());
        assertEquals(10, set.numbers().turnRateDegrees(), DELTA);
        assertEquals(10, set.numbers().hatchlingTurnRateDegrees(), DELTA);
        assertEquals(set.numbers().adultHeightBlocks(), this.skin.baseHeight(), DELTA);
        assertNull(this.skin.ownModel());
    }

    /** Gives the client this species data and asks for the set {@code sorna}. */
    private SkinSet onClientWith(SpeciesData species) {
        SpeciesRegistry.acceptProjections(List.of(projectionOf(species)));
        return this.skin.onClient(SpeciesRegistry.projection(EntityTypes.PIG), "sorna");
    }

    private static SpeciesProjection projectionOf(SpeciesData species) {
        SpeciesProjection small =
                new SpeciesProjection(EntityType.getKey(EntityTypes.PIG), 2.1F, "cretaceous");
        return new SpeciesProjection(
                small.entityType(),
                small.baseHeightBlocks(),
                small.period(),
                small.layers(),
                small.eggModel(),
                small.eggTint(),
                small.labHatchSuccess(),
                small.growthDays(),
                small.turnRateDegPerTick(),
                small.hatchlingTurnRateDegPerTick(),
                small.adultMassKg(),
                SkinData.of(species));
    }

    /** The shipped Velociraptor with a set of this height and a model of its own. */
    private static SpeciesData raptorWithSorna(double height) throws IOException {
        SpeciesData raptor = ModelHeightsTest.species("velociraptor");
        SkinProfile.Overrides taller =
                new SkinProfile.Overrides(
                        new SkinProfile.GrowthValues(
                                Optional.of(height), Optional.empty(), Optional.empty()),
                        SkinProfile.MovementValues.NONE,
                        SkinProfile.BodyValues.NONE);
        SpeciesData.Variant sorna =
                new SpeciesData.Variant(
                        "sorna", "sorna", List.of("badlands"), Optional.of(MODEL), 1, taller);
        return raptor.withLook(raptor.look().withVariants(List.of(sorna)));
    }
}
