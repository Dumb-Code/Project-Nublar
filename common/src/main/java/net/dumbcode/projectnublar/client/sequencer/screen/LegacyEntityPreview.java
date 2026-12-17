package net.dumbcode.projectnublar.client.sequencer.screen;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The preview animals of the Sequencer screen, for the info card of the Sequence tab and for the
 * legacy Edit page. Client thread only.
 */
final class LegacyEntityPreview {
    private static final String PREVIEW_UUID_NAME = Constants.MODID + ":preview/";

    /**
     * Creates a preview entity in the client level. Like 1.20.1 {@code EntityType.create(Level)},
     * only the type's feature flags are checked: 26.2's {@code create(Level, EntitySpawnReason)}
     * would also refuse a monster on Peaceful.
     *
     * <p>The preview gets the id -1, as vanilla's spawner display entity does ({@code
     * BaseSpawner.SET_DISPLAY_ENTITY_ID}). A 26.2 entity takes its id from {@code
     * Level.getNextEntityId()}, which is 0 on the client (only the server hands out ids), and
     * {@code getId()} throws on 0. The renderer reads the id of every living entity it draws.
     *
     * <p>It also gets the one UUID of its type ({@link #previewUuid}). The constructor gives each
     * entity a random UUID, and a look that comes from the UUID, such as the horns of a Triceratops
     * with no pick, would change each time the screen makes the animal again.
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
            entity.setUUID(previewUuid(EntityType.getKey(type)));
        }
        return entity;
    }

    /**
     * Returns the UUID of every preview animal of a type: the same one at each call, in each world
     * and after a restart of the game.
     *
     * @param type the id of the entity type
     */
    static UUID previewUuid(Identifier type) {
        return UUID.nameUUIDFromBytes((PREVIEW_UUID_NAME + type).getBytes(StandardCharsets.UTF_8));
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
     * A fish is in water, so it stands upright.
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
        showAsInWater(renderState, entity instanceof AbstractFish);
        return renderState;
    }

    /**
     * Shows a fish as in water: vanilla's fish renderers lay a fish on its side out of it, and a
     * preview entity is in no water. Any other animal keeps its state.
     *
     * @param state the animal's render state
     * @param fish true for a fish
     */
    static void showAsInWater(EntityRenderState state, boolean fish) {
        if (fish && state instanceof LivingEntityRenderState living) {
            living.isInWater = true;
        }
    }
}
