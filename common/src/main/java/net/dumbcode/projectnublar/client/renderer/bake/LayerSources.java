package net.dumbcode.projectnublar.client.renderer.bake;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The painted texels of every layer file that a dinosaur of this world can draw, ready for a bake.
 * The files are read off the render thread, before an animal needs them, so a new skin never waits
 * for the disk.
 *
 * <p>{@link #decode} reads files on any thread and changes nothing here. {@link #get} may be asked
 * on any thread; only the render thread calls the methods that change what is here.
 */
public final class LayerSources {
    private static final Logger LOG = LoggerFactory.getLogger("Project Nublar");

    private volatile Loaded loaded = Loaded.NOTHING;

    /** Creates the sources, with no file. */
    LayerSources() {}

    /** Reads one layer file. */
    @FunctionalInterface
    public interface Reader {
        /**
         * Reads the texels of a file. Called on any thread, for several files at one time.
         *
         * @param file the layer file
         * @param ofMod true to read the mod's own file and not that of a resource pack
         * @return its painted texels
         * @throws IOException if the file is not there or is no picture
         */
        SparseLayer read(Identifier file, boolean ofMod) throws IOException;
    }

    /**
     * The files of one skin set and sex. A layer that is not as large as the base cannot be laid on
     * it: it goes, unless another skin whose base it fits has it too.
     *
     * @param base the base layer file
     * @param files every layer file, the base too; copied
     * @param ofMod true to read the mod's own files and not those of a resource pack
     */
    public record Skin(Identifier base, Set<Identifier> files, boolean ofMod) {
        /** Copies the files. */
        public Skin {
            Objects.requireNonNull(base, "base");
            files = Set.copyOf(files);
        }
    }

    /** The files that one {@link #decode} read. Immutable. */
    public static final class Decoded {
        private final List<Skin> skins;
        private final Map<Identifier, SparseLayer> layers = new HashMap<>();
        private final Map<Identifier, Exception> failures = new HashMap<>();

        private Decoded(List<Skin> skins, Collection<CompletableFuture<Result>> results) {
            this.skins = skins;
            for (CompletableFuture<Result> done : results) {
                Result result = done.join();
                if (result.layer() == null) {
                    this.failures.put(result.file(), result.failure());
                } else {
                    this.layers.put(result.file(), result.layer());
                }
            }
        }
    }

    /**
     * Returns the painted texels of a layer file.
     *
     * @param texture the layer file
     * @return its texels, or null when the file is not read yet or cannot be used
     */
    public @Nullable SparseLayer get(Identifier texture) {
        return this.loaded.layers().get(texture);
    }

    /**
     * Returns whether nothing is left to read for some skins. A file that cannot be used counts as
     * read.
     */
    public boolean hasAll(Collection<Skin> skins) {
        Loaded now = this.loaded;
        return skins.stream().flatMap(skin -> skin.files().stream()).allMatch(now::isSettled);
    }

    /**
     * Returns whether a file was read and cannot be used: it is no picture, or it has another size
     * than the base of each skin that it is a file of.
     *
     * @param file the layer file
     */
    public boolean isUnusable(Identifier file) {
        return this.loaded.unusable().contains(file);
    }

    /**
     * Returns whether a key can be laid: every layer is read, and its base can be used. An animal
     * draws without any other layer that cannot be used.
     */
    boolean hasAll(BakeKey key) {
        Loaded now = this.loaded;
        if (!now.layers().containsKey(key.layers().getFirst().texture())) {
            return false;
        }
        for (BakeLayer layer : key.layers()) {
            if (!now.isSettled(layer.texture())) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads the files of some skins, each in a task of its own.
     *
     * @param skins the skins
     * @param reader reads one file
     * @param executor runs the tasks
     * @return the files, when the last one is read; {@link #add} or {@link #replace} takes them
     */
    public static CompletableFuture<Decoded> decode(
            Collection<Skin> skins, Reader reader, Executor executor) {
        return decode(List.copyOf(skins), _ -> true, reader, executor);
    }

    /** Reads the files of some skins that are not here yet, as {@link #decode}. */
    public CompletableFuture<Decoded> decodeMissing(
            Collection<Skin> skins, Reader reader, Executor executor) {
        Loaded now = this.loaded;
        return decode(List.copyOf(skins), file -> !now.isSettled(file), reader, executor);
    }

    private static CompletableFuture<Decoded> decode(
            List<Skin> skins, Predicate<Identifier> wanted, Reader reader, Executor executor) {
        // A file of a whole skin and of a broken one, as a layer of both sexes, is that of the
        // packs.
        Map<Identifier, Boolean> files = new LinkedHashMap<>();
        for (Skin skin : skins) {
            for (Identifier file : skin.files()) {
                if (wanted.test(file)) {
                    files.merge(file, skin.ofMod(), Boolean::logicalAnd);
                }
            }
        }
        List<CompletableFuture<Result>> results = new ArrayList<>(files.size());
        files.forEach((file, ofMod) ->
                results.add(
                        CompletableFuture.supplyAsync(
                                () -> Result.of(file, ofMod, reader), executor)));
        return CompletableFuture.allOf(results.toArray(CompletableFuture<?>[]::new))
                .thenApply(_ -> new Decoded(skins, results));
    }

    /**
     * Adds the files that a {@link #decodeMissing} read. A file that was here already is replaced.
     *
     * @param decoded the files
     */
    public void add(Decoded decoded) {
        this.loaded = this.loaded.with(decoded);
    }

    /**
     * Puts the files that a {@link #decode} read in place of all others: after a resource reload.
     *
     * @param decoded the files
     */
    public void replace(Decoded decoded) {
        this.loaded = Loaded.NOTHING.with(decoded);
    }

    /**
     * Forgets every file that none of these skins has.
     *
     * @param skins the skins that an animal can still draw
     */
    public void keepOnly(Collection<Skin> skins) {
        Set<Identifier> files = new HashSet<>();
        skins.forEach(skin -> files.addAll(skin.files()));
        this.loaded = this.loaded.only(files);
    }

    /** Forgets every file. */
    public void clear() {
        this.loaded = Loaded.NOTHING;
    }

    /**
     * What the read of one file gave.
     *
     * @param file the file
     * @param layer its texels, or null when it cannot be read
     * @param failure why it cannot be read, or null
     */
    private record Result(
            Identifier file, @Nullable SparseLayer layer, @Nullable Exception failure) {
        private static Result of(Identifier file, boolean ofMod, Reader reader) {
            try {
                return new Result(file, reader.read(file, ofMod), null);
            } catch (IOException | RuntimeException e) {
                // A pack can hold anything, and no picture of it may stop the game. Logged when the
                // render thread takes the files: an outdated read stays silent.
                return new Result(file, null, e);
            }
        }
    }

    /**
     * The files that are here. Immutable.
     *
     * @param layers the texels of each file that can be used
     * @param unusable the files that are read and cannot be used
     */
    private record Loaded(Map<Identifier, SparseLayer> layers, Set<Identifier> unusable) {
        private static final Loaded NOTHING = new Loaded(Map.of(), Set.of());

        private Loaded {
            layers = Map.copyOf(layers);
            unusable = Set.copyOf(unusable);
        }

        private boolean isSettled(Identifier file) {
            return this.layers.containsKey(file) || this.unusable.contains(file);
        }

        private Loaded only(Set<Identifier> files) {
            Map<Identifier, SparseLayer> kept = new HashMap<>(this.layers);
            kept.keySet().retainAll(files);
            Set<Identifier> keptUnusable = new HashSet<>(this.unusable);
            keptUnusable.retainAll(files);
            return new Loaded(kept, keptUnusable);
        }

        /** These files and the new ones, with a log line for each new one that cannot be used. */
        private Loaded with(Decoded decoded) {
            decoded.failures.forEach(
                    (file, failure) -> LOG.error("Cannot read the skin layer {}", file, failure));
            Map<Identifier, SparseLayer> all = new HashMap<>(this.layers);
            all.putAll(decoded.layers);
            Set<Identifier> bad = new HashSet<>(this.unusable);
            bad.addAll(decoded.failures.keySet());
            // The file of the mod can take the place of a bad one of a pack.
            bad.removeAll(all.keySet());
            Set<Identifier> fitting = new HashSet<>();
            Set<Identifier> misfits = new HashSet<>();
            for (Skin skin : decoded.skins) {
                SparseLayer base = all.get(skin.base());
                for (Identifier file : skin.files()) {
                    SparseLayer layer = all.get(file);
                    if (base != null && layer != null) {
                        (isOfOneSize(layer, base) ? fitting : misfits).add(file);
                    }
                }
            }
            misfits.forEach(
                    file -> RenderNotices.once(RenderNotices.Reason.LAYER_SIZE, file.toString()));
            misfits.removeAll(fitting);
            all.keySet().removeAll(misfits);
            bad.addAll(misfits);
            return new Loaded(all, bad);
        }
    }

    /** Returns whether two layers fit on one skin. */
    static boolean isOfOneSize(SparseLayer layer, SparseLayer base) {
        return layer.width() == base.width() && layer.height() == base.height();
    }
}
