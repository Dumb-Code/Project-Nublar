package net.dumbcode.projectnublar.client.model;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.HandExecutor;
import net.dumbcode.projectnublar.client.renderer.bake.LayerSources;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/**
 * The reload listener of the skins with a server, resource packs and threads that the test moves by
 * hand. Every layer file of a species is there and has one colour.
 */
public final class ReloadRig implements SkinReload.Game {
    /** The colour of every file of the loaded packs; a file is read in the colour of that time. */
    public int packColour = 0x101010;

    /** Every file that was read, in order. */
    public final List<Identifier> read = new ArrayList<>();

    /** The thread that reads the files after a snapshot. */
    public final HandExecutor background = new HandExecutor();

    /** The species whose glow masks were forgotten, in order; {@link #ALL_MASKS} for every one. */
    public final List<String> forgottenMasks = new ArrayList<>();

    /** What {@link #forgottenMasks} holds when the masks of every species were forgotten. */
    public static final String ALL_MASKS = "all";

    /** The species of each check of the layer files, in order. */
    public final List<List<String>> audits = new ArrayList<>();

    /** The models that GeckoLib loaded; the test puts another object here for a reload. */
    public Object loadedModels = new Object();

    /** The files of each model that GeckoLib could not load, by the name of the model. */
    public Map<Identifier, List<Identifier>> missingModelFiles = Map.of();

    /** What waits for the render thread. */
    public final HandExecutor renderThread = new HandExecutor();

    private final Thread testThread = Thread.currentThread();
    private final SkinReload reload;
    private Map<EntityType<?>, SpeciesProjection> species = Map.of();

    /** Creates the listener of a client that is on no server. */
    public ReloadRig(SkinBaker baker) {
        this.reload = new SkinReload(this, baker, this.background);
        SkinFiles.install(Map.of());
    }

    /**
     * What a server sends of a species with the base set alone.
     *
     * @param height the height of the base set in blocks
     * @param paletteColour the one colour of its palettes
     */
    public static SpeciesProjection species(String name, float height, int paletteColour) {
        return new SpeciesProjection(
                Identifier.fromNamespaceAndPath("projectnublar", name),
                height,
                "cretaceous",
                List.of(
                        new SpeciesProjection.LayerMedian(
                                VariantLayer.ownSet("base"), null, null, paletteColour)));
    }

    /** What a server sends of a species that is 2 blocks high. */
    public static SpeciesProjection species(String name, int paletteColour) {
        return species(name, 2, paletteColour);
    }

    /** The server sends its species, all in one snapshot. */
    public void send(SpeciesProjection... sent) {
        List<EntityType<?>> types =
                List.of(EntityTypes.PIG, EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.GOAT);
        Map<EntityType<?>, SpeciesProjection> snapshot = new HashMap<>();
        for (int i = 0; i < sent.length; i++) {
            snapshot.put(types.get(i), sent[i]);
        }
        this.species = Map.copyOf(snapshot);
    }

    /** The client leaves the server on a network thread, as Fabric can tell it. */
    public void leaveOnANetworkThread() {
        this.species = Map.of();
        Thread network = new Thread(this.reload::leaveServer, "network");
        network.start();
        try {
            network.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /** The client goes to another dimension. */
    public void leaveLevel() {
        this.reload.leaveLevel();
    }

    /** What happens just before a frame is extracted. */
    public void startFrame() {
        this.reload.startFrame();
    }

    /** The start of a frame, the reads that it started, and the start of the next frame. */
    public void startFrameAndRead() {
        startFrame();
        this.background.runAll();
        startFrame();
    }

    /** The first half of a resource reload. The files are read when {@code tasks} runs. */
    public CompletableFuture<Void> startReload(HandExecutor tasks) {
        return this.reload.reload(
                new PreparableReloadListener.SharedState(ResourceManager.Empty.INSTANCE),
                tasks,
                CompletableFuture::completedFuture,
                tasks);
    }

    /** A whole resource reload. */
    public void reloadPacks() {
        HandExecutor tasks = new HandExecutor();
        CompletableFuture<Void> done = startReload(tasks);
        tasks.runAll();
        done.join();
    }

    @Override
    public Map<EntityType<?>, SpeciesProjection> species() {
        return this.species;
    }

    @Override
    public SkinReload.LayerFiles filesOf(ResourceManager packs) {
        return files();
    }

    @Override
    public SkinReload.LayerFiles files() {
        return new SkinReload.LayerFiles() {
            @Override
            public boolean exists(Identifier file) {
                return true;
            }

            @Override
            public SparseLayer read(Identifier file, boolean ofMod) throws IOException {
                ReloadRig.this.read.add(file);
                return BakerRig.painted(ReloadRig.this.packColour, BakerRig.SIDE);
            }
        };
    }

    @Override
    public Object models() {
        return this.loadedModels;
    }

    @Override
    public List<Identifier> missingFilesOf(Identifier model) {
        return this.missingModelFiles.getOrDefault(model, List.of());
    }

    @Override
    public void forgetMasks(Identifier species) {
        this.forgottenMasks.add(species.getPath());
    }

    @Override
    public void forgetAllMasks() {
        this.forgottenMasks.add(ALL_MASKS);
    }

    @Override
    public void audit(Collection<SpeciesProjection> species, LayerSources layers) {
        this.audits.add(species.stream().map(one -> one.entityType().getPath()).toList());
    }

    @Override
    public void onRenderThread(Runnable task) {
        if (Thread.currentThread() == this.testThread) {
            task.run();
        } else {
            this.renderThread.execute(task);
        }
    }
}
