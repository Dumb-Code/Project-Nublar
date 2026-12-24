package net.dumbcode.projectnublar.client.model;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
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
 * hand. Every layer file of a species is there and has one colour. The packs can hold a damaged
 * file or one of another size; the files of the mod itself have no fault.
 */
public final class ReloadRig implements SkinReload.Game {
    /** The colour of every file of the loaded packs; a file is read in the colour of that time. */
    public int packColour = 0x101010;

    /** The colour of every file of the mod itself, which a broken base set reads. */
    public int modColour = 0x202020;

    /** The files of the packs that are no picture. */
    public final Set<Identifier> damaged = new HashSet<>();

    /** Which files of the packs have half the width and height of the others. */
    public Predicate<Identifier> isSmall = _ -> false;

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

    /**
     * What a server sends of the Velociraptor with a Sorna set on a model of its own.
     *
     * @param model the model of that set
     */
    public static SpeciesProjection raptorWithSorna(Identifier model) {
        SpeciesProjection raptor = species("velociraptor", 0x111111);
        SpeciesData.Variant sorna =
                new SpeciesData.Variant(
                        "sorna",
                        "sorna",
                        List.of("badlands"),
                        Optional.of(new SkinModel(model, 3.5, 10, 3.5)),
                        1,
                        SkinProfile.Overrides.NONE);
        SpeciesData.Look look = SpeciesData.Look.NONE.withVariants(List.of(sorna));
        return new SpeciesProjection(
                raptor.entityType(),
                2,
                "cretaceous",
                raptor.layers(),
                Optional.empty(),
                0xFFFFFF,
                1,
                1,
                1,
                1,
                1,
                SkinData.of(SpeciesData.FALLBACK.withLook(look)));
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
                ReloadRig rig = ReloadRig.this;
                rig.read.add(file);
                if (ofMod) {
                    return BakerRig.painted(rig.modColour, BakerRig.SIDE);
                }
                if (rig.damaged.contains(file)) {
                    throw new IOException("a damaged picture");
                }
                int side = rig.isSmall.test(file) ? BakerRig.SIDE / 2 : BakerRig.SIDE;
                return BakerRig.painted(rig.packColour, side);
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
