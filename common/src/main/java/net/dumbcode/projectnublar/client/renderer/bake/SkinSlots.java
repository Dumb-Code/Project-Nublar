package net.dumbcode.projectnublar.client.renderer.bake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

/**
 * The textures of the skin slots. Each slot number of the {@link BakeCache} has one texture name
 * for good, because the game keeps a render type for each name that it ever drew: a new name for
 * each skin would fill the memory.
 *
 * <p>A slot takes memory on the graphics card (4 MB for a skin of 1024 × 1024) from its first skin
 * until {@link #free} or {@link #clear}. A later skin makes a new texture under the same name.
 * Render thread only.
 */
final class SkinSlots {
    private static final String NAMESPACE = "projectnublar";
    private static final String PATH = "dino_bake/slot_";

    private final Gpu gpu;

    /** The name of each slot, by its number; it grows with the highest number. */
    private final List<Identifier> names = new ArrayList<>();

    /**
     * Creates the slots, with no texture yet.
     *
     * @param gpu what holds the textures
     */
    SkinSlots(Gpu gpu) {
        this.gpu = gpu;
    }

    /** Where the skins go. */
    interface Gpu {
        /**
         * Writes a skin into the texture of a name, and makes the texture when there is none.
         *
         * @param name the name that a render type draws
         * @param argb the texels, ARGB, row by row; the caller uses the array again
         * @param width the width of the skin in texels
         * @param height the height of the skin in texels
         */
        void upload(Identifier name, int[] argb, int width, int height);

        /**
         * Frees the texture of a name. No frame may draw the name until {@link #upload} makes the
         * texture again.
         *
         * @param name a name that has a texture
         */
        void release(Identifier name);

        /** Frees every texture that {@link #upload} made. */
        void releaseAll();
    }

    /** Returns the texture name of a slot: the same object each time. */
    Identifier name(int index) {
        while (this.names.size() <= index) {
            this.names.add(Identifier.fromNamespaceAndPath(NAMESPACE, PATH + this.names.size()));
        }
        return this.names.get(index);
    }

    /** Returns the number of the slot with a texture name, or -1 for any other texture. */
    int indexOf(Identifier texture) {
        return this.names.indexOf(texture);
    }

    /** Writes a skin into a slot. */
    void upload(int index, int[] argb, int width, int height) {
        this.gpu.upload(name(index), argb, width, height);
    }

    /** Frees the texture of one slot. Its name stays. */
    void free(int index) {
        this.gpu.release(name(index));
    }

    /** Frees the texture of every slot. The names stay. */
    void clear() {
        this.gpu.releaseAll();
    }

    /** The textures of the running game. */
    static final class GameTextures implements Gpu {
        private final Map<Identifier, BakedSkinTexture> textures = new HashMap<>();

        @Override
        public void upload(Identifier name, int[] argb, int width, int height) {
            BakedSkinTexture texture = this.textures.get(name);
            if (texture != null) {
                texture.upload(argb, width, height);
                return;
            }
            texture = new BakedSkinTexture(name);
            texture.upload(argb, width, height);
            this.textures.put(name, texture);
            manager().register(name, texture);
        }

        @Override
        public void release(Identifier name) {
            if (this.textures.remove(name) != null) {
                // The manager closes the texture.
                manager().release(name);
            }
        }

        @Override
        public void releaseAll() {
            if (!this.textures.isEmpty()) {
                // The manager closes each texture.
                this.textures.keySet().forEach(manager()::release);
                this.textures.clear();
            }
        }

        private static TextureManager manager() {
            return Minecraft.getInstance().getTextureManager();
        }
    }
}
