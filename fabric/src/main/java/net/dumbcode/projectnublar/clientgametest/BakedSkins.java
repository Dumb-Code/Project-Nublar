package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The finished skin that a dinosaur draws, for the tests of its colours: the layers that it is made
 * of, and its texels as the graphics card has them. Client thread only, but for {@link #texels}.
 */
final class BakedSkins {
    private static final int READ_TIMEOUT_TICKS = 200;
    private static final int SKIN_TIMEOUT_TICKS = 200;
    private static final int OPAQUE = 255;

    private BakedSkins() {
        throw new AssertionError("No instances");
    }

    /** Returns the one texture that the dinosaur of a render state draws. */
    static Identifier textureOf(EntityRenderState state) {
        require(state instanceof LivingEntityRenderState, state.entityType + " is no dinosaur");
        Identifier texture =
                ((LivingEntityRenderState) state).getGeckolibData(DinosaurRenderer.TEXTURE);
        require(texture != null, "The render state of " + state.entityType + " has no texture");
        return texture;
    }

    /**
     * Returns what the skin of a render state is made of now.
     *
     * @return the key, or null while the animal draws the base layer file alone, because its first
     *     skin is not ready
     */
    static @Nullable BakeKey keyOf(EntityRenderState state) {
        return SkinBaker.get().keyOf(textureOf(state));
    }

    /**
     * Asks for the skin of an animal, as a frame does.
     *
     * @return its own finished skin in its present look, or null while it draws a skin that stands
     *     in for it
     */
    static @Nullable Identifier finishedSkinOf(Dinosaur animal) {
        Identifier skin = SkinLooks.skinOf(animal, FrameCount.now());
        DrawnSkin state = animal.drawnSkin();
        boolean isFinished = state.waitingFor() == null && !state.isStandIn();
        return isFinished && SkinBaker.get().keyOf(skin) != null ? skin : null;
    }

    /**
     * Waits until an animal of the world draws its own finished skin. Before that it shows only a
     * stand-in with no colours. GameTest thread only; it works in a frozen world too.
     */
    static void await(ClientGameTestContext context, UUID id) {
        context.waitFor(
                client ->
                        client.level.getEntity(id) instanceof Dinosaur animal
                                && finishedSkinOf(animal) != null,
                SKIN_TIMEOUT_TICKS);
    }

    /** Returns the layer files of a skin in the order in which they are laid, the base first. */
    static List<Identifier> filesOf(BakeKey key) {
        return key.layers().stream().map(BakeLayer::texture).toList();
    }

    /**
     * Returns the painted texels of one layer that the skin shows with nothing over them: those
     * that are solid and that no later layer paints. In a finished skin each of them has the colour
     * of this layer alone.
     *
     * @param key the skin
     * @param place the place of the layer in {@link #filesOf}
     */
    static SparseLayer uncovered(BakeKey key, int place) {
        List<Identifier> files = filesOf(key);
        SparseLayer layer = paintedTexels(files.get(place));
        int[] shown = new int[layer.width() * layer.height()];
        for (int i = 0; i < layer.size(); i++) {
            if (ARGB.alpha(layer.argb(i)) == OPAQUE) {
                shown[layer.index(i)] = layer.argb(i);
            }
        }
        for (Identifier file : files.subList(place + 1, files.size())) {
            SparseLayer over = paintedTexels(file);
            for (int i = 0; i < over.size(); i++) {
                shown[over.index(i)] = 0;
            }
        }
        SparseLayer uncovered = SparseLayer.of(shown, layer.width(), layer.height());
        require(uncovered.size() > 0, "Other layers cover all of " + files.get(place));
        return uncovered;
    }

    private static SparseLayer paintedTexels(Identifier file) {
        return Objects.requireNonNull(SkinBaker.get().sources().get(file), file::toString);
    }

    /**
     * Reads the texels of a texture back from the graphics card. GameTest thread only.
     *
     * @return the texels as ARGB, row by row
     */
    static int[] texels(ClientGameTestContext context, Identifier texture) {
        AtomicReference<int[]> read = new AtomicReference<>();
        context.runOnClient(client ->
                readBack(client.getTextureManager().getTexture(texture).getTexture(), read::set));
        context.waitFor(_ -> read.get() != null, READ_TIMEOUT_TICKS);
        return read.get();
    }

    /**
     * Asks for the texels of a texture, as {@code TextureUtil.writeAsPNG} does: the graphics card
     * gives them in a later frame.
     */
    private static void readBack(GpuTexture texture, Consumer<int[]> result) {
        int count = texture.getWidth(0) * texture.getHeight(0);
        GpuBuffer buffer =
                RenderSystem.getDevice()
                        .createBuffer(
                                () -> "Skin of a dinosaur",
                                GpuBuffer.USAGE_MAP_READ | GpuBuffer.USAGE_COPY_DST,
                                (long) count * Integer.BYTES);
        Runnable copied =
                () -> {
                    int[] argb = new int[count];
                    try (GpuBufferSlice.MappedView view = buffer.map(true, false)) {
                        ByteBuffer data = view.data();
                        for (int texel = 0; texel < count; texel++) {
                            argb[texel] = ARGB.fromABGR(data.getInt(texel * Integer.BYTES));
                        }
                    }
                    buffer.close();
                    result.accept(argb);
                };
        RenderSystem.getDevice()
                .createCommandEncoder()
                .copyTextureToBuffer(texture, buffer, 0, copied, 0);
    }
}
