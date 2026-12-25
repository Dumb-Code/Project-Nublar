package net.dumbcode.projectnublar.client.renderer;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.LightLayer;

/**
 * The light on the body of a tall animal. Vanilla lights a whole entity by the one block at its
 * eyes, so a Brachiosaurus with its head in the leaves or in a wall was dark from nose to tail.
 * Here the brightest of three blocks lights the body: the one at the feet, the one at half the eye
 * height and the one at the eyes.
 *
 * <p>Render thread only. A question makes no object.
 */
public final class TallLight {
    /** The position of each question. Its x and z are those of the entity that asked last. */
    private static final BlockPos.MutableBlockPos COLUMN = new BlockPos.MutableBlockPos();

    private TallLight() {
        throw new AssertionError();
    }

    /**
     * Returns the block light on the body of an entity. It does not ask whether the entity burns:
     * vanilla draws a burning one at full block light, and the caller keeps that.
     *
     * @param entity an entity in a level
     * @return the light of the brightest of the three blocks, 0 to 15
     */
    public static int blockLight(Entity entity) {
        return brightest(entity, LightLayer.BLOCK);
    }

    /**
     * Returns the sky light on the body of an entity. As in vanilla it is the light of a clear
     * noon: the game darkens it by the time of the day when it draws.
     *
     * @param entity an entity in a level
     * @return the light of the brightest of the three blocks, 0 to 15
     */
    public static int skyLight(Entity entity) {
        return brightest(entity, LightLayer.SKY);
    }

    /**
     * Returns the light at the head of an entity as it is now, with the dark of night and storm in
     * it. Only for a head in a solid block do the other two blocks count ({@link
     * DinoGlowLayer#lightAtHead}).
     *
     * @param entity an entity in a level
     * @return the light, 0 to 15
     */
    public static int atHead(Entity entity) {
        double y = entity.getY();
        float eyeHeight = entity.getEyeHeight();
        return DinoGlowLayer.lightAtHead(
                entity.level(),
                COLUMN.set(entity.getX(), y, entity.getZ()),
                Mth.floor(y),
                Mth.floor(y + eyeHeight / 2),
                Mth.floor(y + eyeHeight));
    }

    private static int brightest(Entity entity, LightLayer layer) {
        return brightest(
                entity.level(),
                layer,
                entity.getX(),
                entity.getY(),
                entity.getZ(),
                entity.getEyeHeight());
    }

    /**
     * Returns the brightest of the three blocks of an entity in one kind of light.
     *
     * @param level the level
     * @param layer the block light or the sky light
     * @param x the place of the entity
     * @param y the height of its feet
     * @param z the place of the entity
     * @param eyeHeight how far its eyes are above its feet, in blocks
     * @return the light, 0 to 15
     */
    static int brightest(
            BlockAndLightGetter level,
            LightLayer layer,
            double x,
            double y,
            double z,
            float eyeHeight) {
        int feet = level.getBrightness(layer, COLUMN.set(x, y, z));
        int middle = level.getBrightness(layer, COLUMN.setY(Mth.floor(y + eyeHeight / 2)));
        int head = level.getBrightness(layer, COLUMN.setY(Mth.floor(y + eyeHeight)));
        return Math.max(feet, Math.max(middle, head));
    }
}
