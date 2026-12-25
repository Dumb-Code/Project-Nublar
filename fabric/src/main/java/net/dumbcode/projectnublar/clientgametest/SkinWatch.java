package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.constant.DataTickets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookRows;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Looks at the skin of every dinosaur that a frame draws: whose skin it is, by the colours of the
 * animal's own genome, and how many skins came. It takes the texture from what the game extracted
 * for the frame, asks the baker after the skin job of the frame what that texture shows, and never
 * asks what the animal remembers. A finished skin counts only when it is whole: each file of the
 * animal, in its order ({@link #filesOf}). Client thread only, once per presented frame.
 */
final class SkinWatch {
    private static final String BASE = "base";
    private static final String HORN = "horn";

    /** The ends of the names of the horn files, in the order of {@link HornLook#COLOURS}. */
    static final List<String> HORN_COLOURS = List.of("", "_grey", "_black");

    /** The event has no way to leave it, so it is entered once. */
    private static boolean isRegistered;

    /** The textures of the level's dinosaurs in the present frame, by entity id. */
    private static final Map<Integer, Identifier> DRAWN = new LinkedHashMap<>();

    private final Set<String> faults = new TreeSet<>();
    private long lastNumber = -1;
    private int lastBakes;

    /** What a texture is to the animal that draws it. */
    enum Skin {
        /** The finished skin with the colours of the animal. */
        OWN,
        /** A finished skin with all files of its sex and species, and with no colours. */
        BARE,
        /** The base layer file alone. */
        FILE,
        /** The skin of another animal, one with other files than its own, or no picture at all. */
        FOREIGN
    }

    /**
     * What the dinosaurs drew in one frame.
     *
     * @param own the animals with their own skin
     * @param bare those with a whole skin with no colours
     * @param file those with their base layer file
     * @param skins the different finished skins with colours
     * @param uploads the skins that this frame brought to the graphics card; 0 when the test did
     *     not see the frame before
     */
    record Seen(
            List<Dinosaur> own,
            List<Dinosaur> bare,
            List<Dinosaur> file,
            Set<BakeKey> skins,
            int uploads) {
        /** Returns how many animals the frame shows. */
        int drawn() {
            return this.own.size() + this.bare.size() + this.file.size();
        }

        @Override
        public String toString() {
            return "%d with their own of %d skins, %d with no colours, %d with a layer file"
                    .formatted(
                            this.own.size(), this.skins.size(), this.bare.size(), this.file.size());
        }
    }

    /** Looks at the frame that was just drawn. An animal with a skin that is not its own faults. */
    Seen look(Minecraft client, long number) {
        int bakes = SkinBaker.get().bakesMade();
        // Between two waits of a test some frames pass unseen.
        int uploads = number == this.lastNumber + 1 ? bakes - this.lastBakes : 0;
        if (uploads > 1) {
            this.faults.add("A frame brought " + uploads + " skins");
        }
        this.lastNumber = number;
        this.lastBakes = bakes;

        if (!isRegistered) {
            isRegistered = true;
            LevelExtractionEvents.END_EXTRACTION.register(_ -> takeTextures());
        }
        Seen seen =
                new Seen(
                        new ArrayList<>(),
                        new ArrayList<>(),
                        new ArrayList<>(),
                        new HashSet<>(),
                        uploads);
        for (Map.Entry<Integer, Identifier> one : DRAWN.entrySet()) {
            // A packet can have taken the animal away since.
            if (!(client.level.getEntity(one.getKey()) instanceof Dinosaur animal)
                    || !animal.isAlive()) {
                continue;
            }
            Identifier texture = one.getValue();
            switch (kindOf(client, animal, texture)) {
                case OWN -> {
                    seen.own().add(animal);
                    seen.skins().add(SkinBaker.get().keyOf(texture));
                }
                case BARE -> seen.bare().add(animal);
                case FILE -> seen.file().add(animal);
                case FOREIGN -> this.faults.add(describe(animal, texture));
            }
        }
        return seen;
    }

    /** Returns what was wrong so far, each fault once. */
    Set<String> faults() {
        return Set.copyOf(this.faults);
    }

    /** Keeps the texture of each dinosaur that the frame will draw. The game drops them soon. */
    private static void takeTextures() {
        DRAWN.clear();
        Minecraft client = Minecraft.getInstance();
        for (EntityRenderState state :
                client.gameRenderer.gameRenderState().levelRenderState.entityRenderStates) {
            if (state instanceof LivingEntityRenderState animal) {
                Identifier texture = animal.getGeckolibData(DinosaurRenderer.TEXTURE);
                Long id = animal.getGeckolibData(DataTickets.ANIMATABLE_INSTANCE_ID);
                if (texture != null && id != null) {
                    DRAWN.put(id.intValue(), texture);
                }
            }
        }
    }

    /** Tells whose skin a texture is, for an animal whose saved colours lie on the base set. */
    static Skin kindOf(Minecraft client, Dinosaur animal, Identifier texture) {
        BakeKey key = SkinBaker.get().keyOf(texture);
        if (key == null) {
            boolean isBaseFile =
                    texture.equals(fileOf(animal, BASE))
                            && client.getResourceManager().getResource(texture).isPresent();
            return isBaseFile ? Skin.FILE : Skin.FOREIGN;
        }
        if (!BakedSkins.filesOf(key).equals(filesOf(animal, SkinSets.BASE))) {
            return Skin.FOREIGN;
        }
        Map<VariantLayer, LayerColour> colours = animal.getDinoData().layerColours();
        boolean isBare = key.layers().stream().allMatch(SkinWatch::isPainted);
        if (isBare && !colours.isEmpty()) {
            return Skin.BARE;
        }
        for (BakeLayer layer : key.layers()) {
            VariantLayer name = VariantLayer.ownSet(nameOf(layer));
            if (layer.packedColour() != packed(animal, name, colours.get(name))) {
                return Skin.FOREIGN;
            }
        }
        return Skin.OWN;
    }

    private static boolean isPainted(BakeLayer layer) {
        return layer.packedColour() == LayerTint.NONE;
    }

    /** Returns the colour of a layer as a skin has it. */
    static int packed(Dinosaur animal, VariantLayer layer, @Nullable LayerColour colour) {
        if (colour == null) {
            return LayerTint.NONE;
        }
        SpeciesProjection species = Dinosaur.speciesProjection(animal.getType());
        return LayerTint.pack(
                colour,
                species.medianOf(layer, animal.getDinoData().gender()),
                BASE.equals(layer.layer()));
    }

    /** Returns the name of a layer from its file. */
    static String nameOf(BakeLayer layer) {
        String path = layer.texture().getPath();
        return path.substring(path.lastIndexOf('/') + 1, path.lastIndexOf('.'));
    }

    /** Returns the file of a layer of the base set that the two sexes do not share. */
    static Identifier fileOf(Dinosaur animal, String layer) {
        return fileOf(animal, SkinSets.BASE, folderOf(animal.getDinoData().gender()), layer);
    }

    /**
     * Returns the files of the whole skin of an animal with no picked layers, from the lowest to
     * the highest: the base, each row of its sex, its one pair of horns, and the tips on them. The
     * closed eyes are a pass of their own.
     *
     * @param set the id of its skin set, which has the rows of the base set or its own ones; its
     *     files lie in a folder with this name
     */
    static List<Identifier> filesOf(Dinosaur animal, String set) {
        DinoData genome = animal.getDinoData();
        String hornSet = HORN + HornLook.set(genome, animal.getUUID());
        String horns = hornSet + HORN_COLOURS.get(HornLook.colour(genome, animal.getUUID()));
        String tips = HornLook.yellowTips(genome) ? hornSet + "_yellow" : horns;
        String sex = folderOf(genome.gender());

        List<Identifier> files = new ArrayList<>();
        files.add(fileOf(animal, set, sex, BASE));
        for (SpeciesLayers.Layer row :
                LookRows.inDrawingOrder(
                        SpeciesLayers.of(
                                EntityType.getKey(animal.getType()), set, genome.gender()))) {
            String name = row.name();
            boolean isDrawn =
                    name.startsWith(HORN)
                            ? name.equals(horns) || name.equals(tips)
                            : !name.equals(BASE) && !name.equals("eyelids");
            if (isDrawn) {
                files.add(fileOf(animal, set, row.sharedByGenders() ? "shared" : sex, name));
            }
        }
        return files;
    }

    private static String folderOf(Gender sex) {
        return sex.getSerializedName();
    }

    private static Identifier fileOf(Dinosaur animal, String set, String folder, String layer) {
        Identifier species = EntityType.getKey(animal.getType());
        String ofSet = set.isEmpty() ? folder : set + "/" + folder;
        return species.withPath(
                "textures/entity/%s/%s/%s.png".formatted(species.getPath(), ofSet, layer));
    }

    private static String describe(Dinosaur animal, Identifier texture) {
        return EntityType.getKey(animal.getType()).getPath()
                + " draws "
                + texture
                + ", which shows "
                + SkinBaker.get().keyOf(texture);
    }
}
