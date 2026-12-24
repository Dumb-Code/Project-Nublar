package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.BakeLayer;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Looks at the skin of every dinosaur in every frame: whose skin it is, by the colours of the
 * animal's own genome, and how many skins came. It asks the baker what each texture shows, and
 * never what the animal believes that it draws. Client thread only, once per presented frame.
 */
final class SkinWatch {
    private static final String BASE = "base";

    /** The ends of the names of the horn files, in the order of {@link HornLook#COLOURS}. */
    static final List<String> HORN_COLOURS = List.of("", "_grey", "_black");

    private final Set<String> faults = new TreeSet<>();
    private long lastNumber = -1;
    private int lastBakes;

    /** What a texture is to the animal that draws it. */
    enum Skin {
        /** The finished skin with the colours of the animal. */
        OWN,
        /** A finished skin of its sex and species with no colours. */
        BARE,
        /** The base layer file alone. */
        FILE,
        /** The skin of another animal, or no picture at all. */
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

        Seen seen =
                new Seen(
                        new ArrayList<>(),
                        new ArrayList<>(),
                        new ArrayList<>(),
                        new HashSet<>(),
                        uploads);
        for (Dinosaur animal : dinosaurs(client)) {
            Identifier texture = animal.drawnSkin().textureOf(number);
            if (texture == null) {
                continue;
            }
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

    /** Returns the living dinosaurs of the level, drawn or not. */
    static List<Dinosaur> dinosaurs(Minecraft client) {
        List<Dinosaur> found = new ArrayList<>();
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof Dinosaur animal && animal.isAlive()) {
                found.add(animal);
            }
        }
        return found;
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
        if (!key.layers().getFirst().texture().equals(fileOf(animal, BASE))) {
            return Skin.FOREIGN;
        }
        if (!hasItsHorns(animal, key)) {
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

    /** Tells whether the horns of a skin, if it has any, are those of the animal. */
    private static boolean hasItsHorns(Dinosaur animal, BakeKey key) {
        DinoData genome = animal.getDinoData();
        String horns =
                "horn"
                        + HornLook.set(genome, animal.getUUID())
                        + HORN_COLOURS.get(HornLook.colour(genome, animal.getUUID()));
        return key.layers().stream()
                .map(SkinWatch::nameOf)
                .filter(name -> name.startsWith("horn") && !name.endsWith("_yellow"))
                .allMatch(horns::equals);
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
        Identifier species = EntityType.getKey(animal.getType());
        String sex = animal.isMale() ? "male" : "female";
        return species.withPath(
                "textures/entity/%s/%s/%s.png".formatted(species.getPath(), sex, layer));
    }

    private static String describe(Dinosaur animal, Identifier texture) {
        return EntityType.getKey(animal.getType()).getPath()
                + " draws "
                + texture
                + ", which shows "
                + SkinBaker.get().keyOf(texture);
    }
}
