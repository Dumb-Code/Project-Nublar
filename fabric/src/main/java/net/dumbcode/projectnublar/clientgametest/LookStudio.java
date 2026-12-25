package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.client.model.SkinLooks;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Shows one adult after another on the same spot, side-on at noon, and tells what each draws. Every
 * animal has a fixed id, so what follows from the id is the same in each run. GameTest thread only.
 */
final class LookStudio {
    /** The size of one picture of a sheet: near that of the approved pigment sheets. */
    static final WindowSize TILE = new WindowSize(760, 400, 1);

    static final Vec3 SPOT = StillAnimalScene.SPOT;

    /** A new skin comes in the next frames, after its layer files are read. */
    static final int SKIN_FRAMES = 1200;

    /** The first half of every id. */
    private static final long IDS = 0xF24_0001L;

    private static final int CLIENT_TIMEOUT_TICKS = 200;

    /** The largest model reaches this many times as far as the box of its species. */
    private static final double LARGEST_MODEL = 1.7;

    final StillAnimalScene scene;
    final ClientGameTestContext context;

    /** The species that the camera was set for. */
    private @Nullable Body body;

    /** The model, and maybe its part, that fills the view; null for a wider view. */
    private @Nullable Object framed;

    private long animals;

    /** A saved picture of this run: the sheets go beside it. */
    private @Nullable Path lastPicture;

    LookStudio(StillAnimalScene scene) {
        this.scene = scene;
        this.context = scene.eggs.context;
    }

    /**
     * What one animal drew.
     *
     * @param key its finished skin
     * @param model the model that it draws
     * @param texels the texels of that skin on the graphics card, ARGB, row by row
     * @param drawn the one drawing of a frame
     */
    record Portrait(BakeKey key, Identifier model, int[] texels, DrawnAnimal drawn) {
        /** Returns the files of the skin, from the bottom to the top. */
        List<Identifier> files() {
            return BakedSkins.filesOf(this.key);
        }

        /** Counts the texels on the faces of some bones that are not fully clear. */
        int painted(Collection<String> bones) {
            ModelBones model = ModelBones.of(this.model);
            int side = (int) Math.round(Math.sqrt(this.texels.length));
            int painted = 0;
            for (String bone : bones) {
                for (Rectangle face : model.facesOf(bone)) {
                    for (int y = face.y; y < face.y + face.height; y++) {
                        for (int x = face.x; x < face.x + face.width; x++) {
                            painted += ARGB.alpha(this.texels[y * side + x]) > 0 ? 1 : 0;
                        }
                    }
                }
            }
            return painted;
        }
    }

    /** Skins that must all differ, by what they were made of and by what they look like. */
    final class Distinct {
        private final Map<BakeKey, String> keys = new HashMap<>();
        private final Map<Integer, String> texels = new HashMap<>();

        /** Adds a skin and checks it against all before it. */
        void add(String name, Portrait portrait) {
            String same = this.keys.put(portrait.key(), name);
            LookStudio.this.scene.check(same == null, name + " has the skin of " + same);
            same = this.texels.put(Arrays.hashCode(portrait.texels()), name);
            LookStudio.this.scene.check(same == null, name + " looks the same as " + same);
        }

        int size() {
            return this.keys.size();
        }
    }

    // The animals.

    /** Adds an adult on the spot and waits until the client draws its own finished skin. */
    UUID show(Body body, DinoData genome) {
        return show(body, genome, new UUID(IDS, ++this.animals));
    }

    private UUID show(Body body, DinoData genome, UUID id) {
        if (body != this.body) {
            this.body = body;
            aim(body.sideView(SPOT, LARGEST_MODEL));
        }
        this.scene.change(level -> {
            Dinosaur animal = body.type().create(level, EntitySpawnReason.COMMAND);
            require(animal != null, "Could not make a " + body);
            animal.setUUID(id);
            animal.snapTo(SPOT.x, SPOT.y, SPOT.z, StillAnimalScene.SIDE_ON, 0);
            animal.setYBodyRot(StillAnimalScene.SIDE_ON);
            animal.setYHeadRot(StillAnimalScene.SIDE_ON);
            animal.setNoAi(true);
            // It plays its main idle clip only.
            animal.getEntityData().set(Dinosaur.HERD_TRAVELS, true);
            animal.prepareSpawn(genome, 1);
            require(level.addFreshEntity(animal), body + " did not spawn");
        });
        this.context.waitFor(
                client -> client.level.getEntity(id) instanceof Dinosaur, CLIENT_TIMEOUT_TICKS);
        awaitSkin(id);
        return id;
    }

    /** Waits until a frame draws the finished skin of the animal itself. */
    void awaitSkin(UUID id) {
        PresentedFrames.until(
                this.context,
                SKIN_FRAMES,
                "the finished skin of the animal itself",
                (client, number) -> ownSkin(EggScene.dinosaur(client.level, id), number) != null);
    }

    private static @Nullable Identifier ownSkin(Dinosaur animal, long number) {
        DrawnSkin state = animal.drawnSkin();
        Identifier texture = state.textureOf(number);
        BakeKey key = texture == null ? null : SkinBaker.get().keyOf(texture);
        boolean isFinished = state.waitingFor() == null && !state.isStandIn();
        return isFinished && key != null && key.equals(state.key()) ? texture : null;
    }

    /**
     * Reads what an animal with its own skin draws. Checks that it is one pass with that skin.
     *
     * @param name who it is, for the failures
     */
    Portrait portrait(UUID id, String name) {
        Identifier[] texture = {null};
        PresentedFrames.until(
                this.context,
                1,
                "the skin of " + name,
                (client, number) -> {
                    texture[0] = ownSkin(EggScene.dinosaur(client.level, id), number);
                    return texture[0] != null;
                });
        DrawnAnimal drawn = GameDraws.ofAnimal(this.context, id, 1).getFirst();
        boolean isOnePass =
                this.context.computeOnClient(
                        _ -> drawn.types().equals(List.of(RenderTypes.entityCutout(texture[0]))));
        this.scene.check(isOnePass, name + " draws not one pass with its skin: " + drawn.types());
        return new Portrait(
                this.scene.onClient(id, (_, animal) -> animal.drawnSkin().key()),
                this.scene.onClient(id, (_, animal) -> SkinLooks.modelOf(animal)),
                BakedSkins.texels(this.context, texture[0]),
                drawn);
    }

    // The pictures.

    /** Saves a picture of the whole animal, as large as the window allows. */
    BufferedImage picture(UUID id, Portrait portrait, String name) {
        Object model = List.of(portrait.model(), "whole");
        if (!model.equals(this.framed)) {
            this.framed = model;
            this.scene.lookLevel(portrait.drawn().box(SPOT));
        }
        awaitSkin(id);
        return take(name);
    }

    /** Saves a picture of some bones of the animal. */
    BufferedImage picture(UUID id, Portrait portrait, Set<String> bones, String name) {
        Object part = List.of(portrait.model(), bones);
        if (!part.equals(this.framed)) {
            this.framed = part;
            AABB box = null;
            List<Vec3> corners =
                    this.context.computeOnClient(_ ->
                            ModelBones.of(portrait.model())
                                    .cornersOf(portrait.drawn().corners(0), bones));
            for (Vec3 corner : corners) {
                AABB point = new AABB(SPOT.add(corner), SPOT.add(corner));
                box = box == null ? point : box.minmax(point);
            }
            this.scene.lookLevel(box);
        }
        awaitSkin(id);
        return take(name);
    }

    /** Saves what the camera sees. */
    BufferedImage take(String name) {
        this.lastPicture = this.scene.picture(name);
        return Pictures.read(this.lastPicture);
    }

    /** Sets the camera so that a box fills the view. The next picture of an animal sets it anew. */
    void aim(AABB box) {
        this.framed = null;
        this.scene.lookLevel(box);
    }

    /** Saves the pictures in rows as one file. */
    BufferedImage sheet(String name, int columns, List<@Nullable BufferedImage> tiles) {
        BufferedImage sheet = TileSheet.of(columns, new ArrayList<>(tiles));
        TileSheet.save(lastPicture(), name, sheet);
        return sheet;
    }

    /** Saves an approved picture of {@code docs/mockups} at the left of a sheet of this run. */
    void besideMockUp(String name, String mockUp, BufferedImage sheet) {
        PictureSheet.beside(lastPicture(), name, PictureSheet.mockUp(lastPicture(), mockUp), sheet);
    }

    private Path lastPicture() {
        require(this.lastPicture != null, "No picture was taken yet");
        return this.lastPicture;
    }
}
