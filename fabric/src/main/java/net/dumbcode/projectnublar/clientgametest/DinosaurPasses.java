package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.client.renderer.DinoColourLayer;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.layer.DinoLayer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The passes that the game itself draws for a dinosaur in a screen's picture (picture-in-picture:
 * the Edit preview, the Sequence tab's card): the render type of each pass and the alpha of its
 * vertices. This render layer is added last to the species' renderer. Once armed, it records the
 * next draw of the species into a picture-in-picture texture: before that draw's base pass it puts
 * forwarding collections into the picture's submit storage, so each custom geometry of the draw
 * passes through them to the game unchanged, and after the colour layers it draws each recorded
 * pass once more into a counter of vertices. Client thread only.
 */
final class DinosaurPasses extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    private static final int OPAQUE = 255;

    /**
     * The renderer's visibility of each colour layer in a frame ({@code
     * DinosaurRenderer.LAYER_VISIBLE}): GeckoLib keeps one ticket per name and type.
     */
    private static final DataTicket<boolean[]> LAYER_VISIBLE =
            DataTicket.create("projectnublar_dinosaur_layer_visible", boolean[].class);

    private boolean armed;
    private @Nullable List<Submitted> recording;
    private @Nullable String blocked;
    private @Nullable LivingEntityRenderState drawnState;
    private List<Pass> drawn = List.of();

    private DinosaurPasses(DinosaurRenderer dinosaurs) {
        super(dinosaurs);
    }

    /**
     * Arms the recording layer of a species for its next draw into a screen's picture, and adds the
     * layer to the species' renderer the first time. The species must have drawn a female once, so
     * that its colour layers come before this one.
     *
     * @param client the game
     * @param type the species
     * @return the armed layer
     */
    static DinosaurPasses arm(Minecraft client, EntityType<? extends Dinosaur> type) {
        DinosaurPasses passes =
                findOrAdd(
                        client,
                        probe(client, type),
                        DinosaurPasses.class,
                        dinosaurs -> {
                            boolean isColoured = false;
                            for (var layer : dinosaurs.getRenderLayers()) {
                                isColoured |= layer instanceof DinoColourLayer;
                            }
                            require(
                                    isColoured,
                                    type + " has drawn no animal yet, so it has no colour layer");
                            return new DinosaurPasses(dinosaurs);
                        });
        passes.armed = true;
        passes.recording = null;
        passes.blocked = null;
        passes.drawnState = null;
        passes.drawn = List.of();
        return passes;
    }

    /**
     * Returns the render layer that a test put on the species' renderer, and adds it last the first
     * time.
     *
     * @param <T> the class of the layer
     * @param client the game
     * @param animal an animal of the species
     * @param kind the class of the layer
     * @param make makes the layer for the renderer
     * @return the layer of the renderer
     */
    static <T extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState>> T findOrAdd(
            Minecraft client, Dinosaur animal, Class<T> kind, Function<DinosaurRenderer, T> make) {
        var found = client.getEntityRenderDispatcher().getRenderer(animal);
        require(found instanceof DinosaurRenderer, animal + " has no dinosaur renderer");
        DinosaurRenderer renderer = (DinosaurRenderer) found;
        for (var layer : renderer.getRenderLayers()) {
            if (kind.isInstance(layer)) {
                return kind.cast(layer);
            }
        }
        T added = make.apply(renderer);
        renderer.withRenderLayer(added);
        return added;
    }

    /** Returns true once the armed layer recorded a draw into a screen's picture. */
    boolean hasDrawn() {
        return this.drawnState != null || this.blocked != null;
    }

    /**
     * Fails unless the recorded draw drew the base texture and the texture of each colour layer
     * that the animal showed, every pass with opaque vertices. A screen draws its animal into a
     * picture whose alpha it blends over the screen, so a pass with clear vertices leaves holes
     * there that the world does not show (lead, 2026-12-13). The animal must be female and have no
     * colour of the player or the hatch: each layer then draws with vanilla's translucent type.
     *
     * @param client the game
     * @param where names the part of the screen in the failure messages
     */
    void requireEveryLayer(Minecraft client, String where) {
        require(this.blocked == null, where + ": " + this.blocked);
        LivingEntityRenderState state = this.drawnState;
        require(state != null, where + " was not drawn into a screen's picture");
        List<RenderType> expected = new ArrayList<>();
        expected.add(RenderTypes.entityCutout(this.renderer.getTextureLocation(state)));
        for (Identifier texture : layerTextures(client, state)) {
            expected.add(RenderTypes.entityTranslucent(texture));
        }
        for (RenderType type : expected) {
            require(drawsType(type), where + " does not draw " + type + ": " + this.drawn);
        }
        for (Pass pass : this.drawn) {
            require(
                    pass.vertices() > 0 && pass.lowestAlpha() == OPAQUE,
                    where + " draws a pass with no vertex or with clear vertices: " + pass);
        }
    }

    private boolean drawsType(RenderType type) {
        for (Pass pass : this.drawn) {
            if (pass.type() == type) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts forwarding collections into the picture's storage before the base pass of an armed draw
     * into a picture-in-picture texture: at order 0 and at the order of each colour layer.
     */
    @Override
    public void preRender(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        if (!this.armed
                || RenderSystem.outputColorTextureOverride == null
                || !(renderTasks instanceof SubmitNodeStorage storage)) {
            return;
        }
        this.armed = false;
        boolean[] visible = info.renderState().getGeckolibData(LAYER_VISIBLE);
        int lastOrder = visible == null ? 0 : visible.length;
        Int2ObjectAVLTreeMap<SubmitNodeCollection> orders = storage.getSubmitsPerOrder();
        for (int order = 0; order <= lastOrder; order++) {
            SubmitNodeCollection collection = orders.get(order);
            if (collection != null && !isEmpty(collection)) {
                this.blocked = "order " + order + " of the picture held another draw";
                return;
            }
            // The picture keeps used orders between draws. Even an empty Forwarding can
            // still send the base pass at order 0 to the previous species' recorder.
            orders.put(order, new Forwarding(this));
        }
        this.recording = new ArrayList<>();
    }

    private static boolean isEmpty(SubmitNodeCollection collection) {
        for (FeatureRenderPhase<?> phase : collection.allPhases()) {
            if (!phase.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Draws each recorded pass into a counter of vertices, after the colour layers submitted. */
    @Override
    public void submitRenderTask(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        List<Submitted> recorded = this.recording;
        if (recorded == null) {
            return;
        }
        this.recording = null;
        List<Pass> passes = new ArrayList<>(recorded.size());
        for (Submitted submit : recorded) {
            VertexAlpha vertices = new VertexAlpha();
            submit.geometry().render(new PoseStack().last(), vertices);
            passes.add(new Pass(submit.type(), vertices.count, vertices.lowestAlpha));
        }
        this.drawn = List.copyOf(passes);
        this.drawnState = info.renderState();
    }

    /** Makes a female of the species on the client, as the screens make their animals. */
    private static Dinosaur probe(Minecraft client, EntityType<?> type) {
        var made = type.create(client.level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
        require(made instanceof Dinosaur, "Could not make a " + type);
        return (Dinosaur) made;
    }

    /**
     * Returns the textures of the colour layers that the state shows: the layers that the renderer
     * builds for a female of the species and marks visible in this frame. A layer may show on one
     * animal only (a Triceratops shows one of its horn sets), so a new female of the species must
     * show as many layers, not the same ones.
     */
    private static List<Identifier> layerTextures(Minecraft client, LivingEntityRenderState state) {
        Dinosaur probe = probe(client, state.entityType);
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

    /**
     * A collection of one order of the picture's storage that also hands each custom geometry to
     * the recording layer while it records; the game draws everything as before.
     */
    private static final class Forwarding extends SubmitNodeCollection {
        private final DinosaurPasses layer;

        Forwarding(DinosaurPasses layer) {
            this.layer = layer;
        }

        @Override
        public void submitCustomGeometry(
                PoseStack pose,
                RenderType type,
                SubmitNodeCollector.CustomGeometryRenderer geometry) {
            List<Submitted> recording = this.layer.recording;
            if (recording != null) {
                recording.add(new Submitted(type, geometry));
            }
            super.submitCustomGeometry(pose, type, geometry);
        }
    }

    /** Counts the vertices of one pass and keeps the lowest alpha of their colours. */
    private static final class VertexAlpha extends VertexReader {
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
    }
}
