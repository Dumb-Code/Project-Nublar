package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation;
import net.dumbcode.projectnublar.api.dinosaur.CloneVariation.RolledHorns;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Up to 190 Gallimimus in rows, each in colours of its own, seen from above. It names nothing of
 * the baked skins, so the crowd is the same one before and after them.
 */
final class Crowd {
    static final WindowSize WINDOW = new WindowSize(1280, 720, 2);

    /** The camera, north of the rows. */
    static final Vec3 EYE = new Vec3(8.5, EggScene.FLOOR_Y + 28, -50);

    /** What the camera looks at: the middle of the rows. */
    static final Vec3 MIDDLE = new Vec3(8.5, EggScene.FLOOR_Y, -8);

    /** No two animals with a number below this have the same colour on the base layer. */
    private static final int COLOURS = 190;

    private static final int COLUMNS = 14;
    private static final double COLUMN_BLOCKS = 5;
    private static final double ROW_BLOCKS = 2.8;
    private static final double NORTH = -16;

    private static final int GIANT_COLUMNS = 10;
    private static final double GIANT_COLUMN_BLOCKS = 7;
    private static final double GIANT_ROW_BLOCKS = 4;

    // The Triceratops stand between the camera and the rows.
    private static final int HORN_COLUMNS = 8;
    private static final double HORN_COLUMN_BLOCKS = 6.5;
    private static final double HORN_ROW_BLOCKS = 4;
    private static final double HORN_NORTH = -30;

    private static final double LAYER_HUE_STEP = 0.38;
    private static final float SATURATION = 0.75F;
    private static final float BRIGHTNESS = 0.85F;

    private Crowd() {
        throw new AssertionError("No instances");
    }

    /**
     * An animal to add: an adult that stands side-on.
     *
     * @param body its species
     * @param genome its genome
     * @param place where it stands
     */
    record Animal(Body body, DinoData genome, Vec3 place) {}

    /**
     * Returns a part of the crowd.
     *
     * @param first the number of the first animal, which gives its place and its colours
     * @param count how many animals
     * @param isEdited whether a player coloured their eggs
     */
    static List<Animal> rows(int first, int count, boolean isEdited) {
        return numbered(
                first,
                count,
                number ->
                        gallimimus(
                                number,
                                COLOURS,
                                isEdited,
                                new Vec3(
                                        MIDDLE.x
                                                + (number % COLUMNS - (COLUMNS - 1) / 2.0)
                                                        * COLUMN_BLOCKS,
                                        EggScene.FLOOR_Y,
                                        NORTH + number / COLUMNS * ROW_BLOCKS)));
    }

    /**
     * Returns unedited adult Brachiosaurus in ten columns, in the space of the rows. They are so
     * large that they stand in one another.
     */
    static List<Animal> giants(int count) {
        return numbered(
                0,
                count,
                number -> {
                    Gender sex = number % 2 == 0 ? Gender.FEMALE : Gender.MALE;
                    double column = number % GIANT_COLUMNS - (GIANT_COLUMNS - 1) / 2.0;
                    DinoData genome =
                            coloured(Body.BRACHIOSAURUS, sex, number, COLOURS)
                                    .withVariation(rolled(Optional.empty(), false));
                    return new Animal(
                            Body.BRACHIOSAURUS,
                            genome,
                            new Vec3(
                                    MIDDLE.x + column * GIANT_COLUMN_BLOCKS,
                                    EggScene.FLOOR_Y,
                                    NORTH + number / GIANT_COLUMNS * GIANT_ROW_BLOCKS));
                });
    }

    /** Returns 24 unedited Triceratops: one of each sex, horn set and horn colour. */
    static List<Animal> hornLooks() {
        int looks = Gender.values().length * HornLook.SETS.size() * HornLook.COLOURS.size();
        List<Animal> animals = new ArrayList<>(looks);
        for (Gender sex : Gender.values()) {
            for (String set : HornLook.SETS) {
                for (String colour : HornLook.COLOURS) {
                    int number = animals.size();
                    double column = number % HORN_COLUMNS - (HORN_COLUMNS - 1) / 2.0;
                    Vec3 place =
                            new Vec3(
                                    MIDDLE.x + column * HORN_COLUMN_BLOCKS,
                                    EggScene.FLOOR_Y,
                                    HORN_NORTH + number / HORN_COLUMNS * HORN_ROW_BLOCKS);
                    CloneVariation horns = rolled(Optional.of(new RolledHorns(set, colour)), false);
                    animals.add(
                            new Animal(
                                    Body.TRICERATOPS,
                                    coloured(Body.TRICERATOPS, sex, number, looks)
                                            .withVariation(horns),
                                    place));
                }
            }
        }
        return animals;
    }

    static List<Animal> numbered(int first, int count, IntFunction<Animal> maker) {
        return IntStream.range(first, first + count).mapToObj(maker).toList();
    }

    /**
     * Returns one Gallimimus: a female for an even number, else a male.
     *
     * @param number its number, which gives its colours
     * @param of how many different colours there are
     */
    static Animal gallimimus(int number, int of, boolean isEdited, Vec3 place) {
        Gender sex = number % 2 == 0 ? Gender.FEMALE : Gender.MALE;
        DinoData genome =
                coloured(Body.GALLIMIMUS, sex, number, of)
                        .withVariation(rolled(Optional.empty(), isEdited));
        return new Animal(Body.GALLIMIMUS, genome, place);
    }

    /** Returns a genome with a colour on each layer: no two numbers have one on the base. */
    static DinoData coloured(Body body, Gender sex, int number, int of) {
        Map<String, LayerColour> colours = new LinkedHashMap<>();
        for (String layer : HerdCostCases.colourLayers(body, sex)) {
            double hue = Mth.frac((double) number / of + colours.size() * LAYER_HUE_STEP);
            colours.put(layer, LayerColour.of(Mth.hsvToRgb((float) hue, SATURATION, BRIGHTNESS)));
        }
        return HerdCostCases.genome(body, sex, colours);
    }

    /** What a hatch rolled: maybe horns, and whether a player had coloured the egg. */
    static CloneVariation rolled(Optional<RolledHorns> horns, boolean isEdited) {
        CloneVariation none = CloneVariation.EMPTY;
        return new CloneVariation(
                none.statFactors(),
                none.sizeFactor(),
                none.gender(),
                none.riskBehaviour(),
                none.randomGenePercents(),
                none.layerColours(),
                horns,
                false,
                isEdited,
                none.pigmentLook());
    }

    /** Adds animals on the server; returns their ids in the same order. */
    static Set<UUID> add(StillAnimalScene scene, List<Animal> animals) {
        List<UUID> ids =
                scene.eggs.onServer(level ->
                        animals.stream()
                                .map(animal ->
                                        HerdCostCases.addStill(
                                                level,
                                                animal.body(),
                                                animal.genome(),
                                                animal.place()))
                                .toList());
        Set<UUID> ordered = new LinkedHashSet<>(ids);
        require(ordered.size() == animals.size(), "Two animals have one id");
        return ordered;
    }
}
