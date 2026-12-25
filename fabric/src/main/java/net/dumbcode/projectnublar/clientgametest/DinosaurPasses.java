package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.ints.Int2ObjectAVLTreeMap;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.client.model.SkinFiles;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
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
 * vertices, and the layers of the skin that it draws. This render layer is added last to the
 * species' renderer. Once armed, it records the next draw of the species with a finished skin into
 * a picture-in-picture texture: before that draw's body it puts forwarding collections into the
 * picture's submit storage, so each custom geometry of the draw passes through them to the game
 * unchanged, and after the layers over the body it draws each recorded pass once more into a
 * counter of vertices. Client thread only.
 */
final class DinosaurPasses extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
    private static final int OPAQUE = 255;

    /**
     * The last order of a pass over the body: the shining eyes. The eyelids and the glow marks have
     * the order 1, and the body and its outline 0.
     */
    private static final int LAST_ORDER = 2;

    /** A waking animal shows no eyelids, and a Triceratops one of its horn layers. */
    private static final String EYELIDS = "eyelids";

    private static final String HORNS = "horn";

    private boolean armed;
    private @Nullable List<Submitted> recording;
    private @Nullable String blocked;
    private @Nullable Skin drawnSkin;
    private List<Pass> drawn = List.of();

    private DinosaurPasses(DinosaurRenderer dinosaurs) {
        super(dinosaurs);
    }

    /**
     * Arms the recording layer of a species for its next draw into a screen's picture, and adds the
     * layer to the species' renderer the first time. The renderer has its own layers from the
     * start, so this one comes after them.
     *
     * @param client the game
     * @param type the species
     * @return the armed layer
     */
    static DinosaurPasses arm(Minecraft client, EntityType<? extends Dinosaur> type) {
        DinosaurPasses passes =
                findOrAdd(client, probe(client, type), DinosaurPasses.class, DinosaurPasses::new);
        passes.armed = true;
        passes.recording = null;
        passes.blocked = null;
        passes.drawnSkin = null;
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
        return this.drawnSkin != null || this.blocked != null;
    }

    /**
     * Fails unless the recorded draw was one pass of vanilla's cutout type with opaque vertices,
     * and its skin was made of every layer of the animal: the base, each colour layer and each
     * detail, and one horn layer for a Triceratops. A screen draws its animal into a picture whose
     * alpha it blends over the screen, so a pass with clear vertices leaves holes there that the
     * world does not show (lead, 2026-12-13). The animal must be awake and wear the base set of its
     * species.
     *
     * @param where names the part of the screen in the failure messages
     */
    void requireEveryLayer(String where) {
        require(this.blocked == null, where + ": " + this.blocked);
        Skin skin = this.drawnSkin;
        require(skin != null, where + " was not drawn into a screen's picture");
        require(
                this.drawn.size() == 1
                        && this.drawn.getFirst().type() == RenderTypes.entityCutout(skin.texture()),
                where + " does not draw " + skin.texture() + " in one pass: " + this.drawn);
        Pass pass = this.drawn.getFirst();
        require(
                pass.vertices() > 0 && pass.lowestAlpha() == OPAQUE,
                where + " draws a pass with no vertex or with clear vertices: " + pass);
        List<Identifier> laid = BakedSkins.filesOf(skin.key());
        Set<Identifier> wanted = layerTextures(skin.species(), skin.sex());
        require(laid.containsAll(wanted), where + " has the layers " + laid + ", not " + wanted);
        List<Identifier> others = laid.stream().filter(file -> !wanted.contains(file)).toList();
        boolean hasHorns = skin.species() == EntityInit.TRICERATOPS.get();
        require(
                others.size() == (hasHorns ? 1 : 0)
                        && others.stream().allMatch(DinosaurPasses::isHornFile),
                where + " also has the layers " + others);
    }

    /**
     * Puts forwarding collections into the picture's storage before the body of an armed draw into
     * a picture-in-picture texture: at the order of the body and at each one of a pass over it. The
     * first pictures of a new animal can show the base layer file alone, until its skin is ready:
     * such a draw is passed over, so a skin that never comes fails the test that waits for it.
     */
    @Override
    public void preRender(
            RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector renderTasks) {
        if (!this.armed
                || RenderSystem.outputColorTextureOverride == null
                || !(renderTasks instanceof SubmitNodeStorage storage)
                || BakedSkins.keyOf(info.renderState()) == null) {
            return;
        }
        this.armed = false;
        Int2ObjectAVLTreeMap<SubmitNodeCollection> orders = storage.getSubmitsPerOrder();
        for (int order = 0; order <= LAST_ORDER; order++) {
            SubmitNodeCollection collection = orders.get(order);
            if (collection != null && !isEmpty(collection)) {
                this.blocked = "order " + order + " of the picture held another draw";
                return;
            }
            // The picture keeps used orders between draws. Even an empty Forwarding can
            // still send the body at order 0 to the previous species' recorder.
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

    /** Draws each recorded pass into a counter of vertices, after the layers over the body. */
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
        // Read at once: another look can take the place of this skin in the next frame.
        LivingEntityRenderState state = info.renderState();
        boolean isMale = Boolean.TRUE.equals(state.getGeckolibData(DinosaurRenderer.MALE));
        this.drawnSkin =
                new Skin(
                        state.entityType,
                        isMale ? Gender.MALE : Gender.FEMALE,
                        BakedSkins.textureOf(state),
                        Objects.requireNonNull(BakedSkins.keyOf(state), "key"));
    }

    /** Makes a female of the species on the client, as the screens make their animals. */
    private static Dinosaur probe(Minecraft client, EntityType<?> type) {
        var made = type.create(client.level, new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
        require(made instanceof Dinosaur, "Could not make a " + type);
        return (Dinosaur) made;
    }

    /**
     * Returns the files of the layers that every waking animal of a species and sex wears in the
     * base set: the base, each colour layer and each detail, from the folder of its sex or the one
     * that both sexes share. The horns of a Triceratops are not among them, because each animal has
     * one of 12 horn layers.
     */
    static Set<Identifier> layerTextures(EntityType<?> species, Gender sex) {
        Identifier id = EntityType.getKey(species);
        SkinFiles.Resolved files = SkinFiles.of(id, SkinSets.BASE, sex);
        Set<Identifier> textures = new LinkedHashSet<>();
        textures.add(fileOf(files, BaseSpecies.BASE_LAYER));
        for (SpeciesLayers.Layer row : SpeciesLayers.of(id, SkinSets.BASE, sex)) {
            if (!row.name().equals(EYELIDS) && !row.name().startsWith(HORNS)) {
                textures.add(fileOf(files, row.name()));
            }
        }
        return textures;
    }

    private static Identifier fileOf(SkinFiles.Resolved files, String layer) {
        return Objects.requireNonNull(files.file(layer, null), () -> "No file of " + layer);
    }

    /** Whether a layer file is one of the horns of a Triceratops. */
    static boolean isHornFile(Identifier file) {
        String path = file.getPath();
        return path.startsWith(HORNS, path.lastIndexOf('/') + 1);
    }

    /**
     * The skin of the recorded draw.
     *
     * @param species the species of the animal
     * @param sex its sex
     * @param texture the texture that it drew
     * @param key the layers that the texture had in that draw
     */
    private record Skin(EntityType<?> species, Gender sex, Identifier texture, BakeKey key) {}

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
