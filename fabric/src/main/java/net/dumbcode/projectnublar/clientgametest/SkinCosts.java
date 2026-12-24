package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.clientgametest.SkinWatch.Seen;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

/**
 * Times the crowds of the bake cache, one line in the log for each stage. {@link FramePerformance}
 * says what the times mean; no time passes or fails the test, only the counts do. These numbers are
 * added:
 *
 * <ul>
 *   <li><b>skin job</b>: the time that the render thread spends in a frame to make one skin: it
 *       lays the layers over each other and uploads the picture. Only the mod runs this job; the
 *       test looks on. These skins have no patches, so no other thread lays them.
 *   <li><b>skins</b>: how many skins the stage made, and how long after the spawn the last one was
 *       there.
 *   <li><b>textures</b>: every texture of a skin that is on the graphics card at the end of the
 *       stage, and their bytes, 4 for each texel. Those that show no skin now and wait for the next
 *       one are among them, because they take the same memory. How many show a skin is a number of
 *       its own.
 * </ul>
 */
final class SkinCosts {
    private static final int UNEDITED = 100;
    private static final int EDITED = 140;

    /** The start values of {@code render.bake_cache_size} and {@code bake_edited_ceiling}. */
    private static final int KEPT = 32;

    private static final int CEILING = 128;

    private static final int WARM_UP_FRAMES = 200;
    private static final int TIMED_FRAMES = 300;
    private static final int SKIN_FRAMES = 600;

    /** The start of the names of the textures of skins. */
    private static final String TEXTURES = "dino_bake/slot_";

    private static final int BYTES_PER_TEXEL = 4;
    private static final double BYTES_PER_MB = 1 << 20;

    private final StillAnimalScene scene;
    private final ClientGameTestContext context;
    private final SkinWatch watch;

    SkinCosts(StillAnimalScene scene, SkinWatch watch) {
        this.scene = scene;
        this.context = scene.eggs.context;
        this.watch = watch;
    }

    /** Lets the baker drop every skin of a species, so its animals ask again. Client thread. */
    static void forget(Body body) {
        String folder = "textures/entity/" + EntityType.getKey(body.type()).getPath() + "/";
        SkinBaker.get()
                .forget(key -> key.layers().getFirst().texture().getPath().startsWith(folder));
    }

    /** Times the view of the crowds, empty and with each crowd. The camera is there already. */
    void ofTheCrowds() {
        FramePerformance.logSettings(this.context, "the crowds of the bake cache");
        List<EntityType<?>> animals = List.of(Body.GALLIMIMUS.type(), Body.TRICERATOPS.type());
        try (FramePerformance frames = FramePerformance.start(this.context, animals)) {
            frames.timeCalls(SkinBaker.class, "runJob");
            settled(frames, "empty floor", 0);

            arrive(
                    frames,
                    UNEDITED + " unedited Gallimimus while their skins come",
                    Crowd.rows(0, UNEDITED, false),
                    seen -> seen.own().size() == KEPT && seen.bare().size() == UNEDITED - KEPT);
            settled(frames, UNEDITED + " unedited Gallimimus settled", UNEDITED);

            List<Crowd.Animal> triceratops = Crowd.hornLooks();
            Crowd.add(this.scene, triceratops);
            int both = UNEDITED + triceratops.size();
            frames.begin("arrival");
            frames.until((client, count) -> look(client, count).drawn() == both);
            frames.drop();
            settled(frames, triceratops.size() + " Triceratops in front of that crowd", both);
            this.scene.eggs.clear();

            arrive(
                    frames,
                    EDITED + " edited Gallimimus while their skins come",
                    Crowd.rows(0, EDITED, true),
                    seen -> seen.own().size() == CEILING && seen.bare().size() == EDITED - CEILING);
            settled(frames, EDITED + " edited Gallimimus settled", EDITED);
            this.scene.eggs.clear();
        }
    }

    private void settled(FramePerformance frames, String name, int animals) {
        frames.settled(name, WARM_UP_FRAMES, TIMED_FRAMES, animals, this::textures);
    }

    /** Times a crowd of new animals with no skin, from the spawn to the last skin. */
    private void arrive(
            FramePerformance frames,
            String name,
            List<Crowd.Animal> animals,
            Predicate<Seen> isDone) {
        int before =
                this.context.computeOnClient(_ -> {
                    forget(Body.GALLIMIMUS);
                    return SkinBaker.get().bakesMade();
                });
        Arrival arrival = new Arrival(before);
        frames.begin(name);
        Crowd.add(this.scene, animals);
        frames.until((client, count) -> {
            Seen seen = look(client, count);
            arrival.see(SkinBaker.get().bakesMade());
            return isDone.test(seen);
        });
        frames.end(() ->
                String.format(
                        Locale.ROOT,
                        "%d skins, the last one %.2f s after the spawn; %s",
                        arrival.bakes - before,
                        arrival.seconds(),
                        textures()));
    }

    private Seen look(Minecraft client, int frames) {
        Seen seen = this.watch.look(client, FrameCount.now());
        require(frames <= SKIN_FRAMES, "Not in " + SKIN_FRAMES + " frames, now " + seen);
        return seen;
    }

    /**
     * Times the Edit page while the mouse drags the colour, one step at the end of each frame, with
     * a herd behind the page that has no skins. Checks the frame after each step, the first one
     * too: the preview has the colour of the step, and takes the one skin of the frame.
     *
     * @param mouse the mouse, not pressed yet
     * @param steps how many colours it drags
     * @param herd how many Gallimimus are in view
     * @return what was wrong, each fault once
     */
    Set<String> drag(ColourDrag mouse, int steps, int herd) {
        Set<String> wrong = new TreeSet<>();
        try (FramePerformance frames =
                FramePerformance.start(this.context, List.of(Body.GALLIMIMUS.type()))) {
            frames.timeCalls(SkinBaker.class, "runJob");
            frames.begin("a colour dragged on the Edit page, " + herd + " Gallimimus behind it");
            frames.until((client, count) -> {
                Seen seen = this.watch.look(client, FrameCount.now());
                if (count > 1 && !mouse.isShown(client)) {
                    wrong.add("the preview shows another colour than the wheel");
                }
                if (count > 1 && seen.uploads() != 1) {
                    wrong.add("a frame with " + seen.uploads() + " skins");
                }
                if (count > 1 && (seen.drawn() != herd || !seen.own().isEmpty())) {
                    wrong.add("the herd has " + seen);
                }
                if (count == 1) {
                    forget(Body.GALLIMIMUS);
                }
                if (count <= steps) {
                    mouse.move(client);
                }
                return count > steps;
            });
            frames.end(this::textures);
        }
        return wrong;
    }

    /** Describes the textures of skins that the game has now. Client thread only. */
    private String textures() {
        Map<Identifier, AbstractTexture> registered =
                ColourWheelTextureClientGameTest.textures(Minecraft.getInstance());
        int textures = 0;
        int used = 0;
        long bytes = 0;
        for (Map.Entry<Identifier, AbstractTexture> one : registered.entrySet()) {
            Identifier name = one.getKey();
            if (!name.getNamespace().equals(Constants.MODID)
                    || !name.getPath().startsWith(TEXTURES)) {
                continue;
            }
            var texture = one.getValue().getTexture();
            textures++;
            used += SkinBaker.get().keyOf(name) != null ? 1 : 0;
            bytes += (long) BYTES_PER_TEXEL * texture.getWidth(0) * texture.getHeight(0);
        }
        return String.format(
                Locale.ROOT,
                "%d textures of skins with %.0f MB, and %d of them show a skin",
                textures,
                bytes / BYTES_PER_MB,
                used);
    }

    /** When the skins of a crowd came. */
    private static final class Arrival {
        private final long spawnNanos = System.nanoTime();
        private long lastNanos = this.spawnNanos;
        private int bakes;

        Arrival(int bakes) {
            this.bakes = bakes;
        }

        void see(int now) {
            if (now != this.bakes) {
                this.bakes = now;
                this.lastNanos = System.nanoTime();
            }
        }

        double seconds() {
            return (this.lastNanos - this.spawnNanos) / (double) TimeUnit.SECONDS.toNanos(1);
        }
    }
}
