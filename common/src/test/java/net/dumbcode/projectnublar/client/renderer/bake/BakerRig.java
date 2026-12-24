package net.dumbcode.projectnublar.client.renderer.bake;

import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.mask.PatchKind;
import net.dumbcode.projectnublar.client.renderer.mask.SparseLayer;
import net.minecraft.resources.Identifier;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.jetbrains.annotations.Nullable;

/**
 * A skin baker with a graphics card that only takes notes, and with another thread that the test
 * runs by hand. A test skin has one layer file of one colour, and its packed colour is the colour
 * that it is baked in.
 */
public final class BakerRig {
    /** The side of a test skin in texels. */
    public static final int SIDE = 8;

    /** The thread that lays the slow looks. */
    public final HandExecutor background = new HandExecutor();

    /** Every skin that went to the graphics card, in order. */
    public final List<Upload> uploads = new ArrayList<>();

    /** The names that have a texture now. */
    public final Set<Identifier> textures = new HashSet<>();

    /** The time that the baker reads, in milliseconds. */
    public long millis = 1_000;

    /** The threads that freed all textures, one entry for each time. */
    public final List<Thread> releasedOn = new ArrayList<>();

    /** The baker under test, with room for 32 skins and up to 128 edited ones. */
    public final SkinBaker baker =
            new SkinBaker(new SkinSlots(new NotingGpu()), this.background, () -> this.millis);

    /** Creates the rig. */
    public BakerRig() {
        this.baker.sizes(32, 128);
    }

    /**
     * One skin on the graphics card.
     *
     * @param texture the name that it is drawn by
     * @param colour the colour of its first texel, ARGB
     * @param texels the number of its texels
     */
    public record Upload(Identifier texture, int colour, int texels) {}

    /** The base layer file of a species, as the mod names it. */
    public static Identifier baseFile(String species) {
        return Identifier.fromNamespaceAndPath(
                "projectnublar", "textures/entity/" + species + "/female/base.png");
    }

    /** The key of an animal of a species in one colour. */
    public static BakeKey key(String species, int colour) {
        return key(species, colour, LookPart.PLAIN);
    }

    /** The key of a piebald animal: its look draws a patch. */
    public static BakeKey piebald(String species, int colour) {
        var patch = new LookPart.Patch(PatchKind.SPLASHES, 5, 6, 0.4, LookPart.Patch.FULL);
        var half = new LookPart.HalfPart(List.of("piebald"), 32, patch, null);
        return key(species, colour, new LookPart(1, null, false, half, null));
    }

    private static BakeKey key(String species, int colour, LookPart look) {
        return BakeKey.of(
                Identifier.fromNamespaceAndPath("projectnublar", species),
                List.of(new BakeLayer(baseFile(species), colour, 1, BakeLayer.NO_MOVE)),
                look,
                0);
    }

    /** A layer file with one colour on every texel. */
    public static SparseLayer painted(int colour, int side) {
        int[] texels = new int[side * side];
        Arrays.fill(texels, 0xFF000000 | colour);
        return SparseLayer.of(texels, side, side);
    }

    /** Reads the base file of some species at once, so that their skins can be asked for. */
    public BakerRig withFilesOf(String... species) {
        List<LayerSources.Skin> skins =
                Arrays.stream(species)
                        .map(name ->
                                new LayerSources.Skin(
                                        baseFile(name), Set.of(baseFile(name)), false))
                        .toList();
        this.baker
                .sources()
                .replace(
                        LayerSources.decode(skins, (_, _) -> painted(0x808080, SIDE), Runnable::run)
                                .join());
        return this;
    }

    /** Asks for the skin of a key, as an animal does when the frame is prepared. */
    public @Nullable Identifier ask(DrawnSkin animal, BakeKey key, BakeCache.Room room) {
        return this.baker.skinOf(animal, key, room, layersOf(key));
    }

    /** Asks for the skin of an animal that never drew before. */
    public @Nullable Identifier ask(BakeKey key, BakeCache.Room room) {
        return ask(new DrawnSkin(), key, room);
    }

    /** One layer that is baked in the packed colour of the key. */
    public static Supplier<List<LayerCompositor.Source>> layersOf(BakeKey key) {
        int colour = 0xFF000000 | key.layers().getFirst().packedColour();
        return () -> List.of(source(painted(0x808080, SIDE), colour));
    }

    /** A layer in one colour. */
    static LayerCompositor.Source source(SparseLayer texels, int colour) {
        var half = new LayerCompositor.Half(texels, (_, _) -> colour, 1, null);
        return new LayerCompositor.Source(half, null, null);
    }

    /**
     * One presented frame.
     *
     * @param requests what the animals of the world and of the screen ask for
     */
    public void frame(Runnable requests) {
        FrameCount.next();
        requests.run();
        this.baker.runJob();
    }

    /** Frames in which nobody asks for a skin. */
    public void emptyFrames(int count) {
        for (int i = 0; i < count; i++) {
            frame(() -> {});
        }
    }

    /** Bakes one skin in a frame of its own and returns its texture. */
    public Identifier bake(DrawnSkin animal, BakeKey key, BakeCache.Room room) {
        frame(() -> ask(animal, key, room));
        FrameCount.next();
        return ask(animal, key, room);
    }

    /** Runs a task and returns the lines that the mod logs. */
    public static List<String> linesOf(Runnable task) {
        var output = new StringWriter();
        var appender = WriterAppender.newBuilder().setName("skin-test").setTarget(output).build();
        var logger = (Logger) LogManager.getLogger("Project Nublar");
        appender.start();
        logger.addAppender(appender);
        try {
            task.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString().lines().toList();
    }

    /** Reads a file of one colour, or fails as a missing one does. */
    static LayerSources.Reader readerOf(Set<Identifier> there, int side) {
        return (file, _) -> {
            if (!there.contains(file)) {
                throw new IOException("no file " + file);
            }
            return painted(0x808080, side);
        };
    }

    private final class NotingGpu implements SkinSlots.Gpu {
        @Override
        public void upload(Identifier name, int[] argb, int width, int height) {
            BakerRig.this.uploads.add(new Upload(name, argb[0], width * height));
            BakerRig.this.textures.add(name);
        }

        @Override
        public void release(Identifier name) {
            if (!BakerRig.this.textures.remove(name)) {
                throw new IllegalStateException(name + " has no texture");
            }
        }

        @Override
        public void releaseAll() {
            BakerRig.this.textures.clear();
            BakerRig.this.releasedOn.add(Thread.currentThread());
        }
    }
}
