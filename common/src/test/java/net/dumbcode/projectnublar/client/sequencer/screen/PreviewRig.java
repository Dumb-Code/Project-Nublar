package net.dumbcode.projectnublar.client.sequencer.screen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.model.LookRig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;

/**
 * The game behind the preview animals of the Sequencer, with no client. A pig type stands for the
 * species of the dinosaur, because the species of the mod are registered by a loader. Each
 * extraction draws the skin of its dinosaur, as the renderer of the species does.
 */
final class PreviewRig implements LegacyEntityPreview.Game {
    /** The type that {@link #make} gives a dinosaur for. */
    static final EntityType<?> DINOSAUR = EntityTypes.PIG;

    /** The look variant whose animals are 11/10 as tall as the others. */
    static final String TALL = "tall";

    /**
     * The look variant that draws the model of the Velociraptor, whose quills rise to 3.585 blocks
     * at scale 1 in its main idle. Its bounds are those of the others.
     */
    static final String RAISED = "raised";

    /** The look variant that draws the model of the male Tyrannosaurus, with the same bounds. */
    static final String LONG_TAIL = "long_tail";

    /** The look variant with a longer model at the same scale. */
    static final String LONG = "long";

    /** The skins of the dinosaurs. */
    final LookRig looks = new LookRig();

    /** Every extraction, in order. */
    final List<Extraction> extractions = new ArrayList<>();

    /**
     * One extraction of a render state.
     *
     * @param tickCount the age of the entity in whole ticks at that time
     * @param partialTick the part of a tick that it was extracted at
     * @param texture what it drew; null for an animal that is no dinosaur
     * @param modelChecks how often the clips of the dinosaur could follow its model before
     */
    record Extraction(int tickCount, float partialTick, Identifier texture, int modelChecks) {
        /** Returns the age that the clip of the entity plays at, in ticks. */
        double age() {
            return this.tickCount + (double) this.partialTick;
        }
    }

    private ScreenRex rex;

    /** Makes the genome of each new dinosaur. */
    private Supplier<DinoData> firstGenome = DinoData::new;

    /** What the server sent of the species of the dinosaurs; its two sexes have one size. */
    private SpeciesProjection species =
            new SpeciesProjection(Constants.modLoc("dilophosaurus"), 3, "jurassic");

    /** The server sends the species with a female that is 11/10 as large as the male. */
    void sendLargerFemales() {
        this.species =
                this.species.withSizeWeights(
                        Optional.of(new SpeciesData.GenderSizeWeights(1.0, 1.1)));
    }

    /** The next dinosaurs start with a genome. */
    void startAs(Supplier<DinoData> genome) {
        this.firstGenome = genome;
    }

    /** Returns the dinosaur that was made last. */
    Dinosaur made() {
        return this.rex;
    }

    /** Returns the last extraction. */
    Extraction last() {
        return this.extractions.getLast();
    }

    @Override
    public Entity make(EntityType<?> type) {
        if (type != DINOSAUR) {
            return withoutConstructor(Cow.class);
        }
        this.rex = withoutConstructor(ScreenRex.class);
        this.rex.genome = this.firstGenome.get();
        return this.rex;
    }

    @Override
    public EntityRenderState extract(LivingEntity entity, float partialTick) {
        Identifier texture = entity instanceof Dinosaur dinosaur ? skinOf(dinosaur) : null;
        int modelChecks = entity instanceof ScreenRex screenRex ? screenRex.modelChecks : 0;
        this.extractions.add(new Extraction(entity.tickCount, partialTick, texture, modelChecks));
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier skinOf(Dinosaur animal) {
        return this.looks.skinOf(animal.drawnSkin(), animal.getDinoData());
    }

    @Override
    public SpeciesProjection speciesOf(Dinosaur animal) {
        return this.species;
    }

    /** Makes an object with every field at its default value: an entity needs a level. */
    static <T> T withoutConstructor(Class<T> type) {
        try {
            // By name, because javac warns on a direct use of Unsafe.
            Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
            Field field = unsafeType.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return type.cast(
                    unsafeType
                            .getMethod("allocateInstance", Class.class)
                            .invoke(field.get(null), type));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** A dinosaur in no level: its genome gives its size and its model. */
    static final class ScreenRex extends TyrannosaurusRexEntity {
        private static final EntityDimensions MODEL = EntityDimensions.scalable(4, 2);
        private static final EntityDimensions LONG_MODEL = EntityDimensions.scalable(5, 2);

        private DinoData genome;

        /** How often the preview let the clips follow the model. */
        int modelChecks;

        private ScreenRex() {
            super(null, null);
        }

        @Override
        public DinoData getDinoData() {
            return this.genome;
        }

        @Override
        public void setDinoData(DinoData dinoData) {
            this.genome = dinoData;
        }

        /** The one of an entity reads its synced name, which this one has not. */
        @Override
        public String toString() {
            return "ScreenRex@" + System.identityHashCode(this);
        }

        @Override
        public void restartClipsIfModelChanged() {
            this.modelChecks++;
        }

        private String variant() {
            return this.genome.lookChoices().phenotype().modelVariant();
        }

        @Override
        public Identifier drawnModel() {
            return Constants.modLoc(
                    switch (variant()) {
                        case RAISED -> "velociraptor";
                        case LONG_TAIL -> "tyrannosaurus_rex_male";
                        default -> "screen_rex";
                    });
        }

        @Override
        public EntityDimensions modelBounds() {
            return variant().equals(LONG) ? LONG_MODEL : MODEL;
        }

        @Override
        public float scaleFactor() {
            double sizeFactor = this.genome.variation().sizeFactor();
            return (float) ((variant().equals(TALL) ? 1.65 : 1.5) * sizeFactor);
        }
    }
}
