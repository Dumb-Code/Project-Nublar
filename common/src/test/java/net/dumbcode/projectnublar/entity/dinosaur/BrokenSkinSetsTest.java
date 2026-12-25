package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.model.ReloadRig;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * An animal of a skin set whose own model the client does not have ({@link BrokenSkinSets}), from
 * the file check to the values that the renderer reads of the animal. The pig stands for the
 * species, because a unit test has no entity type of the mod; the animal has the model values of
 * the Velociraptor.
 */
class BrokenSkinSetsTest {
    private static final Identifier PIG = Identifier.withDefaultNamespace("pig");
    private static final Identifier OWN_MODEL = Constants.modLoc("velociraptor_test");
    private static final Identifier GEO =
            Constants.modLoc("geckolib/models/entity/velociraptor_test.geo.json");

    private final ReloadRig rig = new ReloadRig(new BakerRig().baker);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void forgetTheSpecies() {
        SpeciesRegistry.clearProjections();
        BrokenSkinSets.replace(Map.of());
        RenderNotices.clear();
    }

    /** A raptor with no game round it. */
    private static final class Raptor extends VelociraptorEntity {
        private Level level;
        private DinoData genome;

        private Raptor() {
            super(null, null);
        }

        private static Raptor of(String set, Gender sex) {
            Raptor raptor = BareDinosaur.withoutConstructor(Raptor.class);
            raptor.level = BareDinosaur.withoutConstructor(ClientLevel.class);
            set(Level.class, raptor.level, "isClientSide", true);
            set(Dinosaur.class, raptor, "skin", new SkinState());
            Phenotype look = new Phenotype(Optional.of(set), Optional.empty(), Optional.empty());
            CloneVariation none = CloneVariation.EMPTY;
            raptor.genome =
                    new DinoData()
                            .withVariation(
                                    new CloneVariation(
                                            none.statFactors(),
                                            none.sizeFactor(),
                                            Optional.of(sex),
                                            none.riskBehaviour(),
                                            none.randomGenePercents(),
                                            none.layerColours()))
                            .withLookChoices(
                                    new LookChoices(
                                            look, Optional.empty(), Optional.empty(), List.of()));
            return raptor;
        }

        private static void set(Class<?> owner, Object object, String name, Object value) {
            try {
                Field field = owner.getDeclaredField(name);
                field.setAccessible(true);
                field.set(object, value);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public EntityType<?> getType() {
            return EntityTypes.PIG;
        }

        @Override
        public Level level() {
            return this.level;
        }

        @Override
        public DinoData getDinoData() {
            return this.genome;
        }
    }

    /**
     * A species with an adult height of 1 block in its file; the hitbox of a Velociraptor is made
     * for 2.1. The set {@code own} has a model with the space 10 × 4 blocks.
     */
    private static SpeciesData species() {
        SpeciesData.Variant own =
                new SpeciesData.Variant(
                        "own",
                        "own",
                        List.of("badlands"),
                        Optional.of(new SkinModel(OWN_MODEL, 3.5, 10, 4)),
                        1,
                        SkinProfile.Overrides.NONE);
        assertEquals(1, SpeciesData.FALLBACK.growth().baseHeightBlocks(), "the tests need it");
        return SpeciesData.FALLBACK.withLook(SpeciesData.Look.NONE.withVariants(List.of(own)));
    }

    private static SpeciesProjection projection() {
        return new SpeciesProjection(
                PIG,
                1,
                "cretaceous",
                List.of(),
                Optional.empty(),
                0xFFFFFF,
                1,
                1,
                1,
                1,
                1,
                SkinData.of(species()));
    }

    private void join() {
        SpeciesProjection species = projection();
        SpeciesRegistry.acceptProjections(List.of(species));
        this.rig.send(species);
        this.rig.startFrameAndRead();
    }

    @Test
    void anAnimalOfAWholeSetHasTheValuesOfItsOwnModel() {
        join();

        for (Gender sex : Gender.values()) {
            Raptor raptor = Raptor.of("own", sex);
            assertEquals(OWN_MODEL, raptor.drawnModel());
            assertEquals(10, raptor.modelBounds().width());
            assertEquals(4, raptor.modelBounds().height());
            assertEquals(2.1 / 3.5, raptor.adultScaleOffset(), 1.0E-6);
            assertEquals(3.5, raptor.standingTop(), 1.0E-6);
        }
    }

    /**
     * The file of a species can name any adult height. The hitbox stays, so an adult of each set is
     * drawn as high as it, with the model of the species and with an own one.
     */
    @Test
    void anotherAdultHeightInTheFileLeavesEachModelInTheHitbox() {
        join();

        for (String set : List.of(SkinSets.BASE, "own")) {
            Raptor raptor = Raptor.of(set, Gender.MALE);
            assertEquals(2.1, raptor.correctedBaseBox().height(), 1.0E-6, set);
            assertEquals(2.1, raptor.standingTop() * raptor.adultScaleOffset(), 0.01, set);
        }
    }

    /**
     * It draws the model of the species, so it has the scale, the space and the clips of that one,
     * and not those of a model that is not there. Its set stays, and so does the size that the
     * server gave it.
     */
    @Test
    void anAnimalWhoseModelTheClientLacksHasTheValuesOfTheModelOfItsSpecies() {
        this.rig.missingModelFiles = Map.of(OWN_MODEL, List.of(GEO));
        join();

        for (Gender sex : Gender.values()) {
            Raptor broken = Raptor.of("own", sex);
            Raptor base = Raptor.of(SkinSets.BASE, sex);
            assertEquals(PIG, broken.drawnModel(), "the model, whose file has its clips");
            assertEquals(base.modelBounds(), broken.modelBounds(), "the culling box");
            assertEquals(3.490, broken.modelBounds().height(), 1.0E-6, "the Velociraptor");
            assertEquals(base.adultScaleOffset(), broken.adultScaleOffset(), "the scale");
            assertEquals(base.standingTop(), broken.standingTop());
            assertEquals("own", broken.skinSet().id());
        }
    }

    /** With a resource pack that has the model the animal in view takes it. */
    @Test
    void theAnimalTakesItsOwnModelWhenItComes() {
        this.rig.missingModelFiles = Map.of(OWN_MODEL, List.of(GEO));
        join();
        Raptor raptor = Raptor.of("own", Gender.MALE);
        assertEquals(PIG, raptor.drawnModel());

        this.rig.missingModelFiles = Map.of();
        this.rig.reloadPacks();
        this.rig.loadedModels = new Object();
        this.rig.startFrame();

        assertEquals(OWN_MODEL, raptor.drawnModel());
        assertEquals(2.1 / 3.5, raptor.adultScaleOffset(), 1.0E-6);
    }

    /** One sex can lack a texture: only its animals wear the base set. */
    @Test
    void aSetThatIsBrokenForOneSexStaysWholeForTheOther() {
        join();
        BrokenSkinSets.replace(Map.of(PIG, Map.of(Gender.FEMALE, Set.of("own"))));

        assertEquals(PIG, Raptor.of("own", Gender.FEMALE).drawnModel());
        assertEquals(OWN_MODEL, Raptor.of("own", Gender.MALE).drawnModel());
    }

    /** The server of a game with one player runs beside its client, and it draws nothing. */
    @Test
    void anAnimalOfTheServerKeepsItsOwnModel() {
        BrokenSkinSets.replace(Map.of(PIG, Map.of(Gender.MALE, Set.of("own"))));
        Raptor raptor = Raptor.of("own", Gender.MALE);
        Raptor.set(Level.class, raptor.level, "isClientSide", false);
        Raptor.set(Dinosaur.class, raptor, "speciesData", species());
        Raptor.set(Dinosaur.class, raptor, "speciesDataGeneration", SpeciesRegistry.generation());

        assertEquals(OWN_MODEL, raptor.drawnModel());
    }
}
