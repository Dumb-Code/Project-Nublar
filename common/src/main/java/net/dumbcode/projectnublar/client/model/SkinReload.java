package net.dumbcode.projectnublar.client.model;

import com.geckolib.cache.GeckoLibResources;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.PigmentTable;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.dumbcode.projectnublar.entity.dinosaur.RenderKeys;
import net.dumbcode.projectnublar.entity.dinosaur.SpeciesSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Util;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the dinosaur skins right when their files or their species change, with no restart.
 *
 * <ul>
 *   <li>The resource packs load (at the start, with F3 + T, or with another pack): every layer file
 *       and every pigment table is read again, and every finished skin and glow mask goes.
 *   <li>The server sends the species (at a join, or after {@code /reload}): only the species whose
 *       look changed lose their finished skins and their glow masks, and only files that are not
 *       here yet are read.
 *   <li>GeckoLib loads its models, before or after this listener: the skins and the masks that were
 *       made on the old models go, and a skin set whose own model is not there draws as the base
 *       set.
 *   <li>The files are read, and a base file among them cannot be used: it is no picture, or one
 *       that is fitted to another model has another size than its set. It counts as missing until
 *       the resource packs load again, so {@link SkinFiles} settles what its animals wear before a
 *       look is made with it.
 * </ul>
 *
 * <p>The files are read off the render thread. Until those of a species are there, its animals draw
 * their base layer file. Each loader registers the instance as a reload listener of the client, and
 * calls {@link #beforeFrame}, {@link #serverLeft} and {@link #levelLeft}. Render thread only, but
 * for these last two.
 */
public final class SkinReload implements PreparableReloadListener {
    /** The name under which each loader registers the listener. */
    public static final Identifier ID = Constants.modLoc("dinosaur_skins");

    private static final SkinReload INSTANCE =
            new SkinReload(
                    new RunningGame(),
                    SkinBaker.get(),
                    Util.backgroundExecutor().forName("dinosaurSkinFiles"));

    private final Game game;
    private final SkinBaker baker;
    private final Executor background;

    /** The species that the files are for. */
    private Map<EntityType<?>, SpeciesProjection> seen = Map.of();

    /** The checked files of each species, also of a set whose model GeckoLib does not have. */
    private Map<Identifier, SkinFiles.OfSpecies> files = Map.of();

    /** The base files of these resource packs that were read and cannot be used. */
    private final Set<Identifier> badBases = new HashSet<>();

    /**
     * The files that are being read for {@link #seen}, or null. Each other snapshot and each reload
     * of the resource packs drops them, so files that are ready are always the right ones.
     */
    private @Nullable CompletableFuture<LayerSources.Decoded> reading;

    /** The species whose glow masks go as soon as their new files are read. */
    private final Set<Identifier> outdatedMasks = new HashSet<>();

    /** The models that the skins and the masks are made on; null before the first frame. */
    private @Nullable Object models;

    /** Whether the check of the layer files waits for its turn ({@link LayerAudit}). */
    private boolean isAuditDue;

    private Object loads = new Object();

    /**
     * Creates the listener.
     *
     * @param game what it reads of the game
     * @param baker holds the finished skins and the layers
     * @param background reads the files after a join or a {@code /reload}
     */
    SkinReload(Game game, SkinBaker baker, Executor background) {
        this.game = game;
        this.baker = baker;
        this.background = background;
    }

    /** What the listener reads of the game. */
    interface Game {
        /** Returns what the server sent of each species: another map for each snapshot. */
        Map<EntityType<?>, SpeciesProjection> species();

        /** Returns the layer files of some resource packs. */
        LayerFiles filesOf(ResourceManager packs);

        /** Returns the layer files of the resource packs that are loaded now. */
        LayerFiles files();

        /** Returns the models that GeckoLib loaded: another object after each load. */
        Object models();

        /**
         * Returns the files of a model that GeckoLib does not have: the model and its clips. A file
         * that is not there and one that cannot be read count alike.
         *
         * @param model the name of the model, such as {@code projectnublar:velociraptor}
         */
        List<Identifier> missingFilesOf(Identifier model);

        /** Forgets the glow masks of one species. */
        void forgetMasks(Identifier species);

        /** Forgets the glow masks of every species. */
        void forgetAllMasks();

        /** Checks the layer files of the species on their models ({@link LayerAudit#logIfOn}). */
        void audit(Collection<SpeciesProjection> species, LayerSources layers);

        /** Runs a task on the render thread, at once or after the tasks that wait there. */
        void onRenderThread(Runnable task);
    }

    /** The layer files. Used on any thread. */
    interface LayerFiles extends LayerSources.Reader {
        /** Returns whether a resource pack or the mod has a file. */
        boolean exists(Identifier file);
    }

    /** Returns the reload listener of the client. */
    public static PreparableReloadListener listener() {
        return INSTANCE;
    }

    /**
     * Takes a new species snapshot, the files that are read by now, and the sizes of the config.
     * Call it once per presented frame, before the world and the screen are extracted.
     */
    public static void beforeFrame() {
        SkinBaker.get().sizes(RenderKeys.bakeCacheSize(), RenderKeys.bakeEditedCeiling());
        INSTANCE.startFrame();
    }

    /**
     * Frees every skin and every layer when the client leaves a server. Safe on every thread: the
     * work runs on the render thread.
     */
    public static void serverLeft() {
        INSTANCE.leaveServer();
    }

    /**
     * Frees every skin and every glow mask when the client leaves a level, also for another
     * dimension. The layers stay: the species are the same. Safe on every thread, as {@link
     * #serverLeft}.
     */
    public static void levelLeft() {
        INSTANCE.leaveLevel();
    }

    /**
     * Returns an object that is another one after each change of the files or of the layers. Code
     * that keeps a list of layers makes it again when the object is another one ({@code !=}).
     */
    public static Object loads() {
        return INSTANCE.loads;
    }

    /** Does the work of {@link #serverLeft}. */
    void leaveServer() {
        this.game.onRenderThread(this::forgetServer);
    }

    /** Does the work of {@link #levelLeft}. */
    void leaveLevel() {
        this.game.onRenderThread(() -> {
            this.baker.clear();
            this.game.forgetAllMasks();
        });
    }

    /** Does the work of {@link #beforeFrame}: a few comparisons in most frames. */
    void startFrame() {
        followModels();
        Map<EntityType<?>, SpeciesProjection> now = this.game.species();
        if (now != this.seen) {
            follow(now);
        }
        if (this.reading != null && this.reading.isDone()) {
            this.baker.sources().add(this.reading.join());
            this.reading = null;
            this.loads = new Object();
            dropBadBases();
            if (this.reading == null) {
                forgetOutdatedMasks();
            }
        }
        if (this.isAuditDue && this.reading == null && !this.seen.isEmpty()) {
            this.isAuditDue = false;
            this.game.audit(this.seen.values(), this.baker.sources());
        }
    }

    /**
     * Drops what was made on models that GeckoLib replaced. No loader tells whether its reload
     * comes before this one, and a frame can lie between the two.
     */
    private void followModels() {
        Object now = this.game.models();
        if (now == this.models) {
            return;
        }
        if (this.models != null) {
            this.game.forgetAllMasks();
            this.baker.clear();
            SkinFiles.install(drawable(this.files, SkinFiles::reportBroken));
            this.loads = new Object();
            this.isAuditDue = true;
        }
        this.models = now;
    }

    /** The files that the animals can draw with the models that GeckoLib has now. */
    private Map<Identifier, SkinFiles.OfSpecies> drawable(
            Map<Identifier, SkinFiles.OfSpecies> files, Consumer<String> broken) {
        Map<Identifier, SkinFiles.OfSpecies> drawable = HashMap.newHashMap(files.size());
        files.forEach((id, sets) ->
                drawable.put(id, sets.drawable(id, this.game::missingFilesOf, broken)));
        return drawable;
    }

    private void forgetOutdatedMasks() {
        this.outdatedMasks.forEach(this.game::forgetMasks);
        this.outdatedMasks.clear();
    }

    /** Brings the files, the skins and the layers in line with a new species snapshot. */
    private void follow(Map<EntityType<?>, SpeciesProjection> now) {
        if (now.isEmpty()) {
            forgetServer();
            this.seen = now;
            return;
        }
        Map<Identifier, SpeciesProjection> before = byId(this.seen);
        Set<Identifier> changed = new HashSet<>(before.keySet());
        for (SpeciesProjection species : now.values()) {
            Identifier id = species.entityType();
            if (looksTheSame(before.get(id), species)) {
                changed.remove(id);
            } else {
                changed.add(id);
            }
        }
        this.seen = now;
        checkFiles(changed);
    }

    /**
     * Checks the species again of which a base file was read and cannot be used. Each such file is
     * found once, so this ends also when the file of the mod has a fault too.
     */
    private void dropBadBases() {
        LayerSources sources = this.baker.sources();
        Set<Identifier> broken = new HashSet<>();
        this.files.forEach((species, files) -> {
            for (Identifier base : files.bases()) {
                if (sources.isUnusable(base) && this.badBases.add(base)) {
                    broken.add(species);
                }
            }
        });
        if (!broken.isEmpty()) {
            checkFiles(broken);
        }
    }

    /** Whether a file can be a part of a skin, by what is known of it now. */
    private boolean isThere(LayerFiles files, Identifier file) {
        return !this.badBases.contains(file) && files.exists(file);
    }

    /**
     * Checks the files of some species of {@link #seen} and reads those that are not here yet. The
     * finished skins of these species go, and those of species that are gone.
     *
     * @param changed the ids of the species; those of all others keep their files
     */
    private void checkFiles(Set<Identifier> changed) {
        LayerFiles files = this.game.files();
        Map<Identifier, SkinFiles.OfSpecies> checked = new HashMap<>();
        Map<Identifier, SkinFiles.OfSpecies> found = new HashMap<>();
        for (SpeciesProjection species : this.seen.values()) {
            Identifier id = species.entityType();
            if (changed.contains(id)) {
                found.put(id, SkinFiles.check(species, file -> isThere(files, file)));
            } else {
                checked.put(id, this.files.get(id));
            }
        }
        Map<Identifier, SkinFiles.OfSpecies> drawable = drawable(found, SkinFiles::reportBroken);
        // The masks of a species that did not change are kept by its files, so these stay.
        checked.keySet().forEach(id -> drawable.put(id, SkinFiles.installed().get(id)));
        checked.putAll(found);
        this.files = checked;
        SkinFiles.install(drawable);
        this.baker.forget(key -> isOfAny(changed, key.layers().getFirst().texture()));

        LayerSources sources = this.baker.sources();
        // Of a base set that broke now, the files of the packs are here, and those of the mod must
        // take their place.
        sources.keepOnly(
                skinsOf(checked.values()).stream()
                        .filter(skin -> !skin.ofMod() || !isOfAny(changed, skin.base()))
                        .toList());
        List<LayerSources.Skin> skins = skinsOf(drawable.values());
        this.reading =
                sources.hasAll(skins) ? null : sources.decodeMissing(skins, files, this.background);
        this.loads = new Object();
        // A mask that is made before the files are there would stay as it is.
        this.outdatedMasks.addAll(changed);
        if (this.reading == null) {
            forgetOutdatedMasks();
        }
    }

    /** Whether the skin sets and the palettes of a species are those that its files are for. */
    private static boolean looksTheSame(@Nullable SpeciesProjection before, SpeciesProjection now) {
        return before != null
                && before.skins().equals(now.skins())
                && before.layers().equals(now.layers());
    }

    private static boolean isOfAny(Set<Identifier> species, Identifier base) {
        for (Identifier id : species) {
            if (SkinFiles.isOf(id, base)) {
                return true;
            }
        }
        return false;
    }

    private static Map<Identifier, SpeciesProjection> byId(
            Map<EntityType<?>, SpeciesProjection> species) {
        Map<Identifier, SpeciesProjection> byId = HashMap.newHashMap(species.size());
        species.values().forEach(projection -> byId.put(projection.entityType(), projection));
        return byId;
    }

    private static List<LayerSources.Skin> skinsOf(Collection<SkinFiles.OfSpecies> species) {
        return species.stream().flatMap(files -> files.skins().stream()).toList();
    }

    private void forgetServer() {
        this.seen = Map.of();
        this.reading = null;
        this.files = Map.of();
        this.badBases.clear();
        SkinFiles.install(Map.of());
        this.baker.clear();
        this.baker.sources().clear();
        this.outdatedMasks.clear();
        this.game.forgetAllMasks();
        this.loads = new Object();
    }

    @Override
    public CompletableFuture<Void> reload(
            SharedState currentReload,
            Executor taskExecutor,
            PreparationBarrier preparationBarrier,
            Executor reloadExecutor) {
        // The packs of a read that still runs are closed by now.
        this.reading = null;
        RenderNotices.clear();
        Object models = this.game.models();
        Map<EntityType<?>, SpeciesProjection> species = this.game.species();
        ResourceManager packs = currentReload.resourceManager();
        LayerFiles files = this.game.filesOf(packs);
        CompletableFuture<Map<Identifier, PigmentTable>> tables =
                CompletableFuture.supplyAsync(() -> PigmentTables.read(packs), taskExecutor);
        return CompletableFuture.supplyAsync(() -> checkAll(species, files), taskExecutor)
                .thenCompose(checked ->
                        LayerSources.decode(skinsOf(checked.values()), files, taskExecutor)
                                .thenCombine(
                                        tables,
                                        (layers, read) ->
                                                new Loaded(species, checked, layers, read, models)))
                .thenCompose(preparationBarrier::wait)
                .thenAcceptAsync(this::install, reloadExecutor);
    }

    private static Map<Identifier, SkinFiles.OfSpecies> checkAll(
            Map<EntityType<?>, SpeciesProjection> species, LayerFiles files) {
        Map<Identifier, SkinFiles.OfSpecies> checked = HashMap.newHashMap(species.size());
        species.values()
                .forEach(projection ->
                        checked.put(
                                projection.entityType(),
                                SkinFiles.check(projection, files::exists)));
        return checked;
    }

    /** Puts the files of a resource reload in place. A newer snapshot is seen in the next frame. */
    private void install(Loaded loaded) {
        this.seen = loaded.species();
        this.reading = null;
        this.files = loaded.files();
        this.badBases.clear();
        // The models can still be those of the old packs. Then the frame that sees the new ones
        // looks again, and only it may write into the log.
        boolean hasNewModels = this.game.models() != loaded.oldModels();
        SkinFiles.install(drawable(this.files, hasNewModels ? SkinFiles::reportBroken : _ -> {}));
        PigmentTables.install(loaded.tables());
        this.baker.clear();
        this.baker.sources().replace(loaded.layers());
        this.outdatedMasks.clear();
        this.game.forgetAllMasks();
        this.isAuditDue = true;
        this.loads = new Object();
        dropBadBases();
    }

    /**
     * What a resource reload prepared.
     *
     * @param species the species snapshot that the files are for
     * @param files the checked files
     * @param layers their layers
     * @param tables the pigment tables of the packs
     * @param oldModels the models that GeckoLib had when the reload began
     */
    private record Loaded(
            Map<EntityType<?>, SpeciesProjection> species,
            Map<Identifier, SkinFiles.OfSpecies> files,
            LayerSources.Decoded layers,
            Map<Identifier, PigmentTable> tables,
            Object oldModels) {}

    /** The running client. */
    private static final class RunningGame implements Game {
        @Override
        public Map<EntityType<?>, SpeciesProjection> species() {
            return SpeciesSnapshot.current();
        }

        @Override
        public LayerFiles filesOf(ResourceManager packs) {
            return new PackFiles(packs);
        }

        @Override
        public LayerFiles files() {
            return new PackFiles(Minecraft.getInstance().getResourceManager());
        }

        @Override
        public Object models() {
            return GeckoLibResources.getBakedModels();
        }

        @Override
        public List<Identifier> missingFilesOf(Identifier model) {
            Identifier name = model.withPrefix("entity/");
            List<Identifier> missing = new ArrayList<>(2);
            if (!GeckoLibResources.getBakedModels().cache().containsKey(name)) {
                missing.add(name.withPath("geckolib/models/%s.geo.json"::formatted));
            }
            if (!GeckoLibResources.getBakedAnimations().cache().containsKey(name)) {
                missing.add(name.withPath("geckolib/animations/%s.animation.json"::formatted));
            }
            return missing;
        }

        @Override
        public void forgetMasks(Identifier species) {
            GlowMasks.forget(species);
        }

        @Override
        public void forgetAllMasks() {
            GlowMasks.reload();
        }

        @Override
        public void audit(Collection<SpeciesProjection> species, LayerSources layers) {
            LayerAudit.logIfOn(species, layers, files(), ModelSurfaces::of);
        }

        @Override
        public void onRenderThread(Runnable task) {
            Minecraft.getInstance().execute(task);
        }
    }

    /**
     * The layer files of the loaded resource packs. Each call counts as one lookup.
     *
     * @param packs the resource packs, the mod's own files among them
     */
    private record PackFiles(ResourceManager packs) implements LayerFiles {
        @Override
        public boolean exists(Identifier file) {
            SkinBaker.get().countLookup();
            return this.packs.getResource(file).isPresent();
        }

        @Override
        public SparseLayer read(Identifier file, boolean ofMod) throws IOException {
            SkinBaker.get().countLookup();
            try (InputStream stream = ofMod ? openOfMod(file) : this.packs.open(file);
                    NativeImage image = NativeImage.read(stream)) {
                return SparseLayer.of(image.getPixels(), image.getWidth(), image.getHeight());
            }
        }

        private static InputStream openOfMod(Identifier file) throws FileNotFoundException {
            String path = "/assets/" + file.getNamespace() + "/" + file.getPath();
            InputStream stream = SkinReload.class.getResourceAsStream(path);
            if (stream == null) {
                throw new FileNotFoundException("The mod has no file " + path);
            }
            return stream;
        }
    }
}
