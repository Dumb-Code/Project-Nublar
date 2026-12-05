package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The turning animals of the legacy Sequence and Edit pages: the code of the screen before the
 * framework, cut out with no change. Client thread only.
 */
final class LegacyEntityPreview {
    private final SequencerScreen screen;

    /**
     * Makes the previews of a screen.
     *
     * @param screen the screen whose size places the previews
     */
    LegacyEntityPreview(SequencerScreen screen) {
        this.screen = screen;
    }

    /**
     * Creates a preview entity in the client level. Like 1.20.1 {@code EntityType.create(Level)},
     * only the type's feature flags are checked: 26.2's {@code create(Level, EntitySpawnReason)}
     * would also refuse a monster on Peaceful.
     *
     * <p>The preview gets the id -1, as vanilla's spawner display entity does ({@code
     * BaseSpawner.SET_DISPLAY_ENTITY_ID}). A 26.2 entity takes its id from {@code
     * Level.getNextEntityId()}, which is 0 on the client (only the server hands out ids), and
     * {@code getId()} throws on 0. The renderer reads the id of every living entity it draws.
     */
    @Nullable
    Entity createPreview(EntityType<?> type) {
        Level level = Minecraft.getInstance().level;
        if (!type.isEnabled(level.enabledFeatures())) {
            return null;
        }
        Entity entity = type.create(level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
        if (entity != null) {
            entity.setId(-1);
        }
        return entity;
    }

    /**
     * Draws a living entity as 1.20.1 {@code InventoryScreen.renderEntityInInventory} did: its feet
     * at ({@code x}, {@code y}), {@code scale} GUI pixels per block, turned by {@code pose}. 26.2
     * draws a GUI entity into a texture of its own; here that texture covers the whole screen, so
     * only the current scissor cuts the entity, as before. One such entity per frame: a second
     * {@code graphics.entity} call would reuse the same texture ({@link
     * GuiEntityGroupRenderState}).
     */
    void extractEntity(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int scale,
            Quaternionf pose,
            LivingEntity entity) {
        int width = this.screen.width;
        int height = this.screen.height;
        Vector3f feet = new Vector3f((x - width / 2.0F) / scale, (y - height / 2.0F) / scale, 0.0F);
        graphics.entity(renderState(entity), scale, feet, pose, null, 0, 0, width, height);
    }

    /**
     * Adds a group of entities to this frame. {@code GuiGraphicsExtractor} has no public method for
     * a mod's picture-in-picture state, but a screen extracts into the game's one GUI render state
     * ({@code Minecraft} gives {@code gameRenderState().guiRenderState} to {@code Gui}, which
     * builds the screen's extractor on it), and {@code graphics.entity} adds its state there the
     * same way.
     */
    void extractEntityGroup(GuiEntityGroupRenderState group) {
        Minecraft.getInstance()
                .gameRenderer
                .gameRenderState()
                .guiRenderState
                .addPicturesInPictureState(group);
    }

    /**
     * The entity's render state as 1.20.1 drew screen entities: no shadow, no outline, full light.
     */
    EntityRenderState renderState(LivingEntity entity) {
        EntityRenderState renderState =
                Minecraft.getInstance()
                        .getEntityRenderDispatcher()
                        .getRenderer(entity)
                        .createRenderState(entity, 1.0F);
        renderState.shadowPieces.clear();
        renderState.outlineColor = 0;
        renderState.lightCoords = LightCoordsUtil.FULL_BRIGHT;
        return renderState;
    }
}
