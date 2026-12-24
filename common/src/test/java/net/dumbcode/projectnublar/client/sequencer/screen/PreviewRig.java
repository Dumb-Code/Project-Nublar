package net.dumbcode.projectnublar.client.sequencer.screen;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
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
     */
    record Extraction(int tickCount, float partialTick, Identifier texture) {
        /** Returns the age that the clip of the entity plays at, in ticks. */
        double age() {
            return this.tickCount + (double) this.partialTick;
        }
    }

    private ScreenRex rex;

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
        this.rex.genome = new DinoData();
        return this.rex;
    }

    @Override
    public EntityRenderState extract(LivingEntity entity, float partialTick) {
        Identifier texture = entity instanceof Dinosaur dinosaur ? skinOf(dinosaur) : null;
        this.extractions.add(new Extraction(entity.tickCount, partialTick, texture));
        return new LivingEntityRenderState();
    }

    @Override
    public Identifier skinOf(Dinosaur animal) {
        return this.looks.skinOf(animal.drawnSkin(), animal.getDinoData());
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

    /** A dinosaur in no level: its genome gives its size and its model. A male is half as large. */
    static final class ScreenRex extends TyrannosaurusRexEntity {
        private static final EntityDimensions MODEL = EntityDimensions.scalable(4, 2);
        private static final EntityDimensions LONG_MODEL = EntityDimensions.scalable(5, 2);

        private DinoData genome;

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

        private String variant() {
            return this.genome.lookChoices().phenotype().modelVariant();
        }

        @Override
        public EntityDimensions modelBounds() {
            return variant().equals(LONG) ? LONG_MODEL : MODEL;
        }

        @Override
        public float scaleFactor() {
            if (this.genome.gender() == Gender.MALE) {
                return 0.75F;
            }
            return variant().equals(TALL) ? 1.65F : 1.5F;
        }
    }
}
