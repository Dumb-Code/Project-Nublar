package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.dataticket.DataTicket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;

/**
 * The passes that a dinosaur's render state draws, read from its submitted draw commands: the
 * render type of each pass and the alpha of its vertices. GeckoLib submits the base pass and each
 * colour layer ({@code DinoColourLayer}, at the collector of its own order) as custom geometry;
 * each pass is drawn here after the submit, as the game draws it, into a counter of vertices.
 * Client thread only.
 */
final class DinosaurPasses extends SubmitNodeStorage {
    private static final int OPAQUE = 255;

    /**
     * The renderer's visibility of each colour layer in a frame ({@code
     * DinosaurRenderer.LAYER_VISIBLE}): GeckoLib keeps one ticket per name and type.
     */
    private static final DataTicket<boolean[]> LAYER_VISIBLE =
            DataTicket.create("projectnublar_dinosaur_layer_visible", boolean[].class);

    private final List<Submitted> submitted = new ArrayList<>();

    private DinosaurPasses() {}

    /**
     * Fails unless the render state draws the base texture and the texture of each colour layer
     * that the animal shows, every pass with opaque vertices. A screen draws its animal into a
     * picture whose alpha it blends over the screen, so a pass with clear vertices leaves holes
     * there that the world does not show (lead, 2026-12-13). The animal must be female and have no
     * colour of the player or the hatch: each layer then draws with vanilla's translucent type.
     *
     * @param client the game
     * @param state the extracted render state of a dinosaur
     * @param where names the part of the screen in the failure messages
     */
    static void requireEveryLayer(Minecraft client, EntityRenderState state, String where) {
        require(
                state instanceof LivingEntityRenderState,
                where + " draws no living animal: " + state.entityType);
        LivingEntityRenderState animal = (LivingEntityRenderState) state;
        var drawer = client.getEntityRenderDispatcher().getRenderer(animal);
        require(
                drawer instanceof DinosaurRenderer,
                where + " draws no dinosaur: " + state.entityType);
        DinosaurRenderer renderer = (DinosaurRenderer) drawer;
        List<Pass> passes = draw(client, animal);
        List<RenderType> expected = new ArrayList<>();
        expected.add(RenderTypes.entityCutout(renderer.getTextureLocation(animal)));
        for (Identifier texture : layerTextures(client, animal)) {
            expected.add(RenderTypes.entityTranslucent(texture));
        }
        for (RenderType type : expected) {
            require(drawsType(passes, type), where + " does not draw " + type + ": " + passes);
        }
        for (Pass pass : passes) {
            require(
                    pass.vertices() > 0 && pass.lowestAlpha() == OPAQUE,
                    where + " draws a pass with no vertex or with clear vertices: " + pass);
        }
    }

    private static boolean drawsType(List<Pass> passes, RenderType type) {
        for (Pass pass : passes) {
            if (pass.type() == type) {
                return true;
            }
        }
        return false;
    }

    /** Submits the render state as the screen's picture does, then draws each submitted pass. */
    private static List<Pass> draw(Minecraft client, LivingEntityRenderState state) {
        DinosaurPasses submits = new DinosaurPasses();
        client.getEntityRenderDispatcher()
                .submit(state, new CameraRenderState(), 0, 0, 0, new PoseStack(), submits);
        List<Pass> passes = new ArrayList<>(submits.submitted.size());
        for (Submitted submit : submits.submitted) {
            VertexAlpha vertices = new VertexAlpha();
            submit.geometry().render(new PoseStack().last(), vertices);
            passes.add(new Pass(submit.type(), vertices.count, vertices.lowestAlpha));
        }
        return passes;
    }

    /**
     * Returns the textures of the colour layers that the state shows: the layers that the renderer
     * builds for a female of the species and marks visible in this frame. A layer may show on one
     * animal only (a Triceratops shows one of its horn sets), so a new female of the species must
     * show as many layers, not the same ones.
     */
    private static List<Identifier> layerTextures(Minecraft client, LivingEntityRenderState state) {
        var made =
                state.entityType.create(
                        client.level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
        require(made instanceof Dinosaur, "Could not make a " + state.entityType);
        Dinosaur probe = (Dinosaur) made;
        boolean drawnMale = Boolean.TRUE.equals(state.getGeckolibData(DinosaurRenderer.MALE));
        require(
                !probe.isMale() && !drawnMale,
                "The layer check expects a female " + state.entityType);
        List<DinoLayer> layers = probe.getLayers();
        boolean[] visible = state.getGeckolibData(LAYER_VISIBLE);
        require(
                visible != null && visible.length == layers.size(),
                "The render state of " + state.entityType + " has no visibility per layer");
        List<Identifier> textures = new ArrayList<>();
        int shownOnProbe = 0;
        for (int i = 0; i < layers.size(); i++) {
            DinoLayer layer = layers.get(i);
            if (!layer.getRenderRequirement().apply(probe)) {
                continue;
            }
            if (layer.isVisibleFor(probe)) {
                shownOnProbe++;
            }
            if (visible[i]) {
                textures.add(layer.getTextureLocation(probe));
            }
        }
        require(
                !textures.isEmpty() && textures.size() == shownOnProbe,
                state.entityType + " shows " + textures + "; a new one shows " + shownOnProbe);
        return textures;
    }

    /** Keeps the passes of every order: the base pass at order 0, each layer at its own. */
    @Override
    public SubmitNodeCollection order(int order) {
        return new Recorder(this.submitted);
    }

    /** One pass as submitted: its render type and the draw that the game runs later. */
    private record Submitted(
            RenderType type, SubmitNodeCollector.CustomGeometryRenderer geometry) {}

    /**
     * One drawn pass.
     *
     * @param type the render type
     * @param vertices the number of vertices that it drew
     * @param lowestAlpha the lowest alpha of its vertex colours, 0 to 255
     */
    private record Pass(RenderType type, int vertices, int lowestAlpha) {}

    /** Keeps the custom geometry of one order; other submits are stored as vanilla stores them. */
    private static final class Recorder extends SubmitNodeCollection {
        private final List<Submitted> submitted;

        Recorder(List<Submitted> submitted) {
            this.submitted = submitted;
        }

        @Override
        public void submitCustomGeometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer geometry) {
            this.submitted.add(new Submitted(type, geometry));
        }
    }

    /** Counts the vertices of one pass and keeps the lowest alpha of their colours. */
    private static final class VertexAlpha implements VertexConsumer {
        private int count;
        private int lowestAlpha = Integer.MAX_VALUE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.count++;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            this.lowestAlpha = Math.min(this.lowestAlpha, alpha);
            return this;
        }

        @Override
        public VertexConsumer setColor(int colour) {
            this.lowestAlpha = Math.min(this.lowestAlpha, ARGB.alpha(colour));
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
