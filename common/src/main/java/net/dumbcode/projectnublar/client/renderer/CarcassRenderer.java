package net.dumbcode.projectnublar.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a carcass as the animal that it was (F2.1): one client-only dinosaur per carcass, in no
 * world, with the genome and the size of the dead one. The renderer of its species draws it, so a
 * carcass has the skin, the horns and the layers of the animal with no code of its own. Its skin is
 * baked once for each of its four tint steps, never per frame.
 *
 * <p>The display animal has no health, so it plays its {@code dead} clip, and that clip has run to
 * its end before the first drawn frame ({@link #layDown}). Its time then stands still: it lies in
 * the last frame, and a species with no such clip stands in its rest pose.
 *
 * <p>The animal is made when its carcass is first in view. From then on a carcass costs the draw of
 * one animal per frame. Render thread only.
 */
public final class CarcassRenderer extends EntityRenderer<CarcassEntity, CarcassRenderer.State> {
    /** The id of an entity that is in no world, as vanilla's spawner gives its display entity. */
    private static final int DISPLAY_ID = -1;

    /**
     * How far the culling box reaches past the hitbox before the display animal exists, in blocks
     * for a size ratio of 1. It covers the longest lying body in both scale modes, so it uses the
     * size and not the hitbox, which does not follow the model in the second mode.
     */
    private static final float FIRST_CULLING_MARGIN = 8.5F;

    /** An age past the end of every death clip, in ticks: ten minutes. */
    private static final int AFTER_CLIP_TICKS = 12_000;

    /** Creates a renderer that finds the species renderers through the dispatcher. */
    public CarcassRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(CarcassEntity carcass) {
        AABB vanilla = super.getBoundingBoxForCulling(carcass);
        Dinosaur animal = carcass.displayAnimal();
        if (animal == null) {
            // Every carcass in range is tested, also behind the camera: make no animal here.
            return vanilla.inflate(carcass.sizeRatio() * FIRST_CULLING_MARGIN);
        }
        return DinosaurRenderer.cullingBox(animal, carcass, vanilla);
    }

    /** As a living animal: a body that reaches into a wall is as bright as its brightest part. */
    @Override
    protected int getSkyLightLevel(CarcassEntity carcass, BlockPos pos) {
        return TallLight.skyLight(carcass);
    }

    @Override
    protected int getBlockLightLevel(CarcassEntity carcass, BlockPos pos) {
        // Vanilla draws a burning body at full block light.
        return carcass.isOnFire()
                ? super.getBlockLightLevel(carcass, pos)
                : TallLight.blockLight(carcass);
    }

    @Override
    public void extractRenderState(CarcassEntity carcass, State state, float partialTick) {
        super.extractRenderState(carcass, state, partialTick);
        Dinosaur animal = this.getOrMakeAnimal(carcass);
        if (animal == null) {
            state.animal = null;
            return;
        }
        int step = carcass.tintStep();
        if (step != animal.displayTintStep()) {
            DinosaurRenderer.setTint(animal, carcass, step);
        }
        turnTo(animal, carcass.getYRot(partialTick));
        animal.snapTo(state.x, state.y, state.z, animal.getYRot(), 0);
        // The partial tick stays 0, so that the time of the clip stands still.
        state.animal = this.entityRenderDispatcher.getRenderer(animal).createRenderState(animal, 0);
        state.animal.lightCoords = state.lightCoords;
        state.animal.outlineColor = state.outlineColor;
    }

    @Override
    public void submit(
            State state, PoseStack poses, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poses, collector, camera);
        if (state.animal != null) {
            this.entityRenderDispatcher.submit(state.animal, camera, 0, 0, 0, poses, collector);
        }
    }

    /**
     * Returns the display animal of a carcass, made the first time and again for another model;
     * null for no known species.
     */
    private @Nullable Dinosaur getOrMakeAnimal(CarcassEntity carcass) {
        Dinosaur animal = carcass.displayAnimal();
        if (animal == null) {
            animal = create(carcass);
            if (animal != null) {
                this.layDown(animal);
                carcass.setDisplayAnimal(animal);
            }
        }
        return animal;
    }

    private static @Nullable Dinosaur create(CarcassEntity carcass) {
        EntityType<?> species = carcass.species();
        if (species == null) {
            return null;
        }
        // As the Edit tab makes its preview animal.
        Entity made =
                species.create(
                        carcass.level(), new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
        if (!(made instanceof Dinosaur animal)) {
            return null;
        }
        animal.setId(DISPLAY_ID);
        UUID animalId = carcass.animalId().orElseGet(carcass::getUUID);
        animal.setUUID(animalId);
        animal.getEntityData().set(Dinosaur.SIZE_RATIO, carcass.sizeRatio());
        DinosaurRenderer.setTint(animal, carcass, carcass.tintStep());
        animal.setHealth(0);
        return animal;
    }

    /**
     * Runs the death clip of a new display animal to its last frame. GeckoLib moves a clip on only
     * while it extracts a render state, by the age that the animal gained since the last one: the
     * first extraction starts the clip, and the second one, ten minutes later, ends it. The clip
     * holds its last frame.
     *
     * <p>GeckoLib's {@code setAnimationTime} cannot replace the jump (5.5.8): before the first
     * extraction the start of the clip sets the time back to 0, and after it the frame does not
     * change while the age stands still, so the carcass would stay in its rest pose.
     */
    private void layDown(Dinosaur animal) {
        EntityRenderer<? super Dinosaur, ?> renderer =
                this.entityRenderDispatcher.getRenderer(animal);
        renderer.createRenderState(animal, 0);
        animal.tickCount = AFTER_CLIP_TICKS;
        renderer.createRenderState(animal, 0);
    }

    private static void turnTo(Dinosaur animal, float yaw) {
        animal.setYRot(yaw);
        animal.yBodyRot = yaw;
        animal.yBodyRotO = yaw;
        animal.yHeadRot = yaw;
        animal.yHeadRotO = yaw;
    }

    /** The render state of a carcass: the state of the animal that it draws. */
    static final class State extends EntityRenderState {
        private @Nullable EntityRenderState animal;
    }
}
