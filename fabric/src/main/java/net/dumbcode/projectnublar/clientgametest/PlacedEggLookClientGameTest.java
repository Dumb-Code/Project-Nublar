package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.clientgametest.Pictures.PixelBox;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity.HatchResult;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * F1.9 P1 to P5, P12 (the look) and P17: the placed eggs on a plain light blue floor at noon, with
 * the HUD hidden and a narrow view angle. In each picture of eggs alone, every egg fills at least a
 * third of the picture's height.
 *
 * <p>The eggs stand upright, as a player who sneaks places them; only the {@code f115_pt05}
 * pictures show one that lies. Each stage comes from the egg's saved start and hatch time. The code
 * reads the faces that the egg's renderer submits. Each picture of the five models is also compared
 * with one of the same empty place ({@code f19_empty_*}), so an egg that does not draw or has a
 * hole in its middle fails.
 *
 * <p>The camera looks from the north, the side of the QR stamp, so a row to the east runs from
 * right to left. The five models are, from right to left: {@code round}, {@code tyrannosaurus},
 * {@code tall_3}, {@code normal} and {@code velociraptor}.
 *
 * <ul>
 *   <li>{@code f19_p05_stage_1_front} and {@code f19_p05_stage_1_above}: five whole upright eggs on
 *       the floor with no crack; from the front each has one sharp QR stamp on its shell.
 *   <li>{@code f19_p05_stage_2_front} and {@code f19_p05_stage_2_above}: the same five eggs, each
 *       with a first crack.
 *   <li>{@code f19_p05_stage_3_front} and {@code f19_p05_stage_3_above}: the same five eggs, each
 *       with clearly more cracks than in stage 2.
 *   <li>{@code f19_p04_rock_stage_1} and {@code f19_p04_rock_stage_3}: the five eggs lean to one
 *       side on their bases, a little in stage 1 and clearly more in stage 3.
 *   <li>{@code f19_p05_pair_north}, {@code f19_p05_pair_east}, {@code f19_p05_pair_south}, {@code
 *       f19_p05_pair_west} and {@code f19_p05_pair_above}: a {@code round} and a {@code normal} egg
 *       with a closed shell on that side, with no hole and no clear or checkered pixel.
 *   <li>{@code f19_p12_broken_front} and {@code f19_p12_broken_above}: five upright eggs with their
 *       top part gone, with no stamp and no crack, as a world from before F1.15 holds them.
 *   <li>{@code f19_p02_six_species}: from right to left the Brachiosaurus, Tyrannosaurus,
 *       Triceratops, Gallimimus, Velociraptor and Dilophosaurus eggs, the last two with one shape
 *       and two tints.
 *   <li>{@code f19_p17_<species>}, one per species: from right to left a standing player figure,
 *       the species' egg and its hatchling, all three whole and on the floor.
 *   <li>{@code f115_pt05_tip_side} and {@code f115_pt05_tip_front} ({@link LyingEggScenes}): one
 *       Velociraptor egg in the middle of its tip, from the side and from the front. It leans
 *       halfway over on the edge of its base, its top to the left and then to the viewer.
 *   <li>{@code f115_pt05_rest_side} and {@code f115_pt05_rest_front}: the same egg on its side,
 *       flat on the floor. From the side its top is at the left and its QR code looks at the
 *       viewer; from the front its top looks at the viewer and the code is on its right side.
 *   <li>{@code f115_pt05_lying_and_standing}: at the right a Velociraptor egg that stands, at the
 *       left one that lies with its top to the left. Both show their QR code.
 *   <li>{@code f115_pt06_ground}, {@code f115_pt06_shell} and {@code f115_pt06_bed} ({@link
 *       PlainEggScenes}): two Velociraptor eggs upright on the floor, as the pieces of their open
 *       shells, and on the bed of an Incubator. The right one is printed and has its QR code in all
 *       three. The left one is from the Eggs tab: the same shell with no black square on it.
 * </ul>
 */
public final class PlacedEggLookClientGameTest implements FabricClientGameTest {
    private static final double ROW_SPACING_BLOCKS = 0.42;
    private static final double SIX_SPACING_BLOCKS = 0.42;
    private static final double PAIR_OFFSET_BLOCKS = 0.25;
    private static final Vec3 ROW_CENTRE = new Vec3(8.5, EggScene.FLOOR_Y, -6.5);

    /** Ticks into a stage at which no rock turns the egg. */
    private static final int REST_TICKS = 15;

    /** Ticks into a stage at which a rock starts. The frozen frame draws the next tick. */
    private static final int ROCK_TICKS = 0;

    private static final double MIN_ROCK_DEGREES = 1;
    private static final double RIGID_TOLERANCE_DEGREES = 0.5;

    /** The corners above this height show the turn; those near the base turn too little to read. */
    private static final double MIN_LEVER_BLOCKS = 0.2;

    private static final double MIN_TOP_LOSS_BLOCKS = 0.05;
    private static final double MIN_COVER = 0.98;
    private static final double PLAYER_HEIGHT_BLOCKS = 1.8;
    private static final float SIDE_ON_YAW = 90F;
    private static final int TURN_TICKS = 40;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            try (Restore _ = scene.processor.window(EggScene.WIDE);
                    Restore _ = scene.narrowView()) {
                // A spectator's feet can be in the floor, so the eyes get down to an egg.
                scene.input.gameMode(GameType.SPECTATOR);
                Map<View, BufferedImage> empty = new EnumMap<>(View.class);
                for (View view : View.values()) {
                    scene.look(view.box, view.direction);
                    empty.put(view, Pictures.read(scene.picture("f19_empty_" + view.suffix)));
                }
                fiveModels(scene, empty);
                roundAndNormal(scene, empty);
                sixSpecies(scene);
                for (Species species : Species.values()) {
                    besideHatchling(scene, species);
                }
                LyingEggScenes.run(scene);
                PlainEggScenes.run(scene);
            }
        }
    }

    private static void fiveModels(EggScene scene, Map<View, BufferedImage> empty) {
        List<Egg> eggs = row(scene, Species.FIVE_MODELS, ROW_SPACING_BLOCKS);
        for (int stage = 0; stage < EggScene.STAGES; stage++) {
            scene.setStage(eggs, stage, REST_TICKS);
            checkIntact(scene, eggs, stage);
            String name = "f19_p05_stage_" + (stage + 1);
            photograph(scene, eggs, View.ROW_FRONT, name + "_front", empty);
            photograph(scene, eggs, View.ROW_ABOVE, name + "_above", empty);
        }
        rocks(scene, eggs);
        broken(scene, eggs, empty);
        scene.clear();
    }

    /** Requires a turn about the base in each stage, larger than in the stage before. */
    private static void rocks(EggScene scene, List<Egg> eggs) {
        scene.look(View.ROW_FRONT.box, View.ROW_FRONT.direction);
        List<Double> before = null;
        for (int stage = 0; stage < EggScene.STAGES; stage++) {
            List<Double> angles = rockAngles(scene, eggs, stage);
            for (int egg = 0; before != null && egg < eggs.size(); egg++) {
                require(
                        angles.get(egg) > before.get(egg),
                        eggs.get(egg) + " rocks " + before.get(egg) + ", then " + angles.get(egg));
            }
            before = angles;
            if (stage != 1) {
                scene.picture("f19_p04_rock_stage_" + (stage + 1));
            }
        }
    }

    /** Starts a rock and returns each egg's angle. */
    private static List<Double> rockAngles(EggScene scene, List<Egg> eggs, int stage) {
        scene.setStage(eggs, stage, REST_TICKS);
        List<EggFaces> still = scene.faces(eggs);
        scene.setStage(eggs, stage, ROCK_TICKS);
        List<EggFaces> turned = scene.faces(eggs);
        List<Double> angles = new ArrayList<>();
        for (int index = 0; index < eggs.size(); index++) {
            angles.add(turnDegrees(eggs.get(index), still.get(index), turned.get(index)));
        }
        return List.copyOf(angles);
    }

    /** Returns the angle between two draws; requires one stiff turn about the egg's base. */
    private static double turnDegrees(Egg egg, EggFaces still, EggFaces turned) {
        List<Vector3f> before = still.corners(null);
        List<Vector3f> after = turned.corners(null);
        require(before.size() == after.size(), egg + " changes its faces when it rocks");
        double smallest = Double.MAX_VALUE;
        double largest = -Double.MAX_VALUE;
        for (int corner = 0; corner < before.size(); corner++) {
            Vector3f a = before.get(corner);
            Vector3f b = after.get(corner);
            // The base is the origin: a turn about it keeps each corner's distance.
            require(
                    Math.abs(a.length() - b.length()) < EggScene.PLACE_TOLERANCE,
                    egg + " does not rock about its base: " + a + " moves to " + b);
            if (a.y > MIN_LEVER_BLOCKS) {
                double angle = Math.toDegrees(Math.atan2(b.x, b.y) - Math.atan2(a.x, a.y));
                smallest = Math.min(smallest, angle);
                largest = Math.max(largest, angle);
            }
        }
        require(
                largest - smallest < RIGID_TOLERANCE_DEGREES,
                egg + " bends: its corners turn " + smallest + " to " + largest + " degrees");
        double angle = Math.max(Math.abs(smallest), Math.abs(largest));
        require(angle >= MIN_ROCK_DEGREES, egg + " rocks only " + angle + " degrees");
        return angle;
    }

    /** Loads the five eggs as the broken shells of an old world, then checks and shows them. */
    private static void broken(EggScene scene, List<Egg> intact, Map<View, BufferedImage> empty) {
        scene.setStage(intact, 0, REST_TICKS);
        List<Double> tops =
                scene.faces(intact).stream().map(faces -> faces.box(null).maxY).toList();
        List<Egg> broken = intact.stream().map(scene::fail).toList();

        // Ticks at which an intact egg rocks, so an upright broken egg proves that it stands still.
        scene.setStage(broken, EggScene.STAGES - 1, ROCK_TICKS);
        List<EggFaces> drawn = scene.faces(broken);
        for (int index = 0; index < broken.size(); index++) {
            Egg egg = broken.get(index);
            EggFaces faces = drawn.get(index);
            faces.requireSprites(Set.of(egg.sprite("shell")));
            faces.requireOnFloor();
            double top = faces.box(null).maxY;
            require(
                    top <= tops.get(index) - MIN_TOP_LOSS_BLOCKS,
                    egg + " is " + top + " blocks high broken and " + tops.get(index) + " whole");
        }
        photograph(scene, broken, View.ROW_FRONT, "f19_p12_broken_front", empty);
        photograph(scene, broken, View.ROW_ABOVE, "f19_p12_broken_above", empty);
    }

    private static void roundAndNormal(EggScene scene, Map<View, BufferedImage> empty) {
        Vec3 corner = new Vec3(PAIR_OFFSET_BLOCKS, 0, PAIR_OFFSET_BLOCKS);
        List<Egg> eggs =
                List.of(
                        scene.place(Species.BRACHIOSAURUS, ROW_CENTRE.subtract(corner)),
                        scene.place(Species.GALLIMIMUS, ROW_CENTRE.add(corner)));
        scene.freeze();
        // Stage 1 has no crack overlay that could hide a hole.
        scene.setStage(eggs, 0, REST_TICKS);
        checkIntact(scene, eggs, 0);
        for (View view : View.PAIR) {
            photograph(scene, eggs, view, "f19_p05_" + view.suffix, empty);
        }
        scene.clear();
    }

    private static void sixSpecies(EggScene scene) {
        List<Egg> eggs = row(scene, List.of(Species.values()), SIX_SPACING_BLOCKS);
        scene.setStage(eggs, 0, REST_TICKS);
        checkIntact(scene, eggs, 0);
        List<EggFaces> drawn = scene.faces(eggs);
        Set<Integer> velociraptor = shellTints(eggs, drawn, Species.VELOCIRAPTOR);
        Set<Integer> dilophosaurus = shellTints(eggs, drawn, Species.DILOPHOSAURUS);
        require(
                velociraptor.size() == 1
                        && dilophosaurus.size() == 1
                        && !velociraptor.equals(dilophosaurus),
                "The Velociraptor egg has the tints "
                        + velociraptor
                        + " and the Dilophosaurus egg "
                        + dilophosaurus);
        scene.look(EggScene.rowBox(ROW_CENTRE, eggs.size(), SIX_SPACING_BLOCKS), EggScene.FRONT);
        scene.requireLarge(eggs, "f19_p02_six_species");
        scene.picture("f19_p02_six_species");
        scene.clear();
    }

    private static Set<Integer> shellTints(List<Egg> eggs, List<EggFaces> drawn, Species species) {
        Set<Integer> tints = new HashSet<>();
        for (int index = 0; index < eggs.size(); index++) {
            Egg egg = eggs.get(index);
            if (egg.species() == species) {
                tints.addAll(drawn.get(index).tints(egg.sprite("shell")));
            }
        }
        return Set.copyOf(tints);
    }

    /** Places the eggs in a row to the east and freezes the world. */
    private static List<Egg> row(EggScene scene, List<Species> kinds, double spacing) {
        List<Egg> eggs = new ArrayList<>();
        for (int index = 0; index < kinds.size(); index++) {
            double x = (index - (kinds.size() - 1) / 2.0) * spacing;
            eggs.add(scene.place(kinds.get(index), ROW_CENTRE.add(x, 0, 0)));
        }
        scene.freeze();
        return List.copyOf(eggs);
    }

    /** Takes a picture of still eggs and compares it with the picture of the empty place. */
    private static void photograph(
            EggScene scene,
            List<Egg> eggs,
            View view,
            String name,
            Map<View, BufferedImage> empty) {
        scene.look(view.box, view.direction);
        List<PixelBox> boxes = scene.requireLarge(eggs, name);
        BufferedImage picture = Pictures.read(scene.picture(name));
        List<Pictures.Pixel> changed = Pictures.changedPixels(empty.get(view), picture);
        for (PixelBox box : boxes) {
            int width = box.right() - box.left();
            int height = box.bottom() - box.top();
            // The middle fifth: the narrowest cube of each model is wider than that.
            PixelBox middle = box.grow(-width * 2 / 5, -height / 8);
            long covered = changed.stream().filter(middle::contains).count();
            require(
                    middle.area() > 0 && covered >= MIN_COVER * middle.area(),
                    name + ": an egg covers " + covered + " of the pixels in " + middle);
        }
    }

    /** Requires each species' model with its stamp and the stage's cracks, at rest on the floor. */
    private static void checkIntact(EggScene scene, List<Egg> eggs, int stage) {
        List<EggFaces> drawn = scene.faces(eggs);
        for (int index = 0; index < eggs.size(); index++) {
            Egg egg = eggs.get(index);
            Set<Identifier> sprites =
                    new HashSet<>(Set.of(egg.sprite("shell"), egg.sprite("stamp")));
            if (stage > 0) {
                sprites.add(egg.sprite("crack_" + stage));
                sprites.add(egg.sprite("crack_" + stage + "_highlight"));
            }
            EggFaces faces = drawn.get(index);
            faces.requireSprites(sprites);
            faces.requireOnFloor();
            faces.requireStampOnShell();
        }
    }

    /** Shows a player figure, the egg and a real hatchling that has climbed out, at full size. */
    private static void besideHatchling(EggScene scene, Species species) {
        Egg egg = scene.place(species, ROW_CENTRE);
        // Out of the picture, with the shell that it leaves. It moves beside the first egg below.
        UUID baby = scene.hatch(scene.place(species, ROW_CENTRE.add(-12, 0, 0)));
        AABB shown =
                scene.onServer(level -> {
                    Dinosaur animal = EggScene.dinosaur(level, baby);
                    animal.setNoAi(true);
                    double length = animal.modelBounds().width() * animal.scaleFactor();
                    double height = animal.modelBounds().height() * animal.scaleFactor();
                    animal.snapTo(ROW_CENTRE.add(0.4 + length / 2, 0, 0), SIDE_ON_YAW, 0F);
                    return new AABB(
                            ROW_CENTRE.add(-1.1, 0, -0.3),
                            ROW_CENTRE.add(
                                    0.5 + length, Math.max(height, PLAYER_HEIGHT_BLOCKS), 0.3));
                });
        scene.input.command(
                ("summon minecraft:mannequin %s %s %s"
                                + " {immovable:1b,hide_description:1b,Rotation:[180f,0f]}")
                        .formatted(ROW_CENTRE.x - 0.7, ROW_CENTRE.y, ROW_CENTRE.z));
        // Dinosaur.setYRot eases the turn over several ticks.
        scene.world
                .getServer()
                .waitFor(server -> turnSideOn(EggScene.dinosaur(server.overworld(), baby)));
        scene.look(shown, EggScene.FRONT);
        scene.context.waitFor(
                client -> EggScene.dinosaur(client.level, baby).eggClimbPose(0F) == null,
                EggOpening.OPEN_TICKS + 20);
        // The hatchling rests for the picture. Its heading there is not checked.
        scene.context.waitTicks(TURN_TICKS);
        // A rock would put the shell out of its hitbox for a moment.
        scene.freeze();
        scene.setStage(List.of(egg), 0, REST_TICKS);
        String name = "f19_p17_" + species.id().getPath();
        scene.context.runOnClient(client -> checkGroup(client, egg, baby, shown));
        ClientGameTestScreenshots.requireEntityInView(scene.context, egg.id(), name);
        ClientGameTestScreenshots.requireEntityInView(scene.context, baby, name);
        scene.picture(name);
        scene.clear();
    }

    private static boolean turnSideOn(Dinosaur animal) {
        animal.setYRot(SIDE_ON_YAW);
        animal.setYBodyRot(SIDE_ON_YAW);
        animal.setYHeadRot(SIDE_ON_YAW);
        return Mth.degreesDifferenceAbs(animal.getYRot(), SIDE_ON_YAW) == 0F;
    }

    /** Requires a baby, one player figure, and the egg's shell inside its hitbox. */
    private static void checkGroup(Minecraft client, Egg egg, UUID baby, AABB shown) {
        Dinosaur animal = EggScene.dinosaur(client.level, baby);
        require(
                EntityType.getKey(animal.getType()).equals(egg.species().id())
                        && animal.isBaby()
                        && animal.eggClimbPose(0F) == null
                        && animal.getGrowthStage() == 1,
                egg + " hatched " + animal + " at growth stage " + animal.getGrowthStage());
        int figures =
                client.level
                        .getEntities(EntityTypes.MANNEQUIN, shown.inflate(1), Entity::isAlive)
                        .size();
        require(figures == 1, figures + " player figures stand beside " + egg);
        PlacedEggEntity placed = EggScene.egg(client, egg.id());
        AABB shell = EggFaces.of(client, egg).box(egg.sprite("shell")).move(placed.position());
        AABB hitbox = placed.getBoundingBox().inflate(EggScene.PLACE_TOLERANCE);
        require(
                hitbox.minmax(shell).equals(hitbox),
                egg + " has the shell " + shell + " outside its hitbox " + hitbox);
    }

    /** The camera places: a row of the five models, and two eggs on a diagonal. */
    private enum View {
        ROW_FRONT("row_front", EggScene.FRONT),
        ROW_ABOVE("row_above", EggScene.ABOVE),
        PAIR_NORTH("pair_north", EggScene.FRONT),
        PAIR_EAST("pair_east", new Vec3(1, EggScene.FRONT_RISE, 0)),
        PAIR_SOUTH("pair_south", new Vec3(0, EggScene.FRONT_RISE, 1)),
        PAIR_WEST("pair_west", new Vec3(-1, EggScene.FRONT_RISE, 0)),
        PAIR_ABOVE("pair_above", EggScene.ABOVE);

        /** The views of the two eggs, from every side and from above. */
        private static final List<View> PAIR =
                List.of(PAIR_NORTH, PAIR_EAST, PAIR_SOUTH, PAIR_WEST, PAIR_ABOVE);

        private final String suffix;
        private final Vec3 direction;
        private final AABB box;

        View(String suffix, Vec3 direction) {
            this.suffix = suffix;
            this.direction = direction;
            this.box =
                    suffix.startsWith("pair")
                            ? EggScene.rowBox(ROW_CENTRE, 2, 2 * PAIR_OFFSET_BLOCKS)
                                    .inflate(0, 0, PAIR_OFFSET_BLOCKS)
                            : EggScene.rowBox(
                                    ROW_CENTRE, Species.FIVE_MODELS.size(), ROW_SPACING_BLOCKS);
        }
    }

    /** The seven Beta species and the egg model that the F1.9 plan gives each of them. */
    enum Species {
        BRACHIOSAURUS("brachiosaurus", "round"),
        TYRANNOSAURUS("tyrannosaurus_rex", "tyrannosaurus"),
        TRICERATOPS("triceratops", "tall_3"),
        GALLIMIMUS("gallimimus", "normal"),
        VELOCIRAPTOR("velociraptor", "velociraptor"),
        DILOPHOSAURUS("dilophosaurus", "velociraptor"),
        PARASAUROLOPHUS("parasaurolophus", "normal");

        /** One species for each of the five egg models. */
        static final List<Species> FIVE_MODELS =
                List.of(BRACHIOSAURUS, TYRANNOSAURUS, TRICERATOPS, GALLIMIMUS, VELOCIRAPTOR);

        private final String path;
        private final String model;

        Species(String path, String model) {
            this.path = path;
            this.model = model;
        }

        Identifier id() {
            return Constants.modLoc(this.path);
        }

        EntityType<?> type() {
            return BuiltInRegistries.ENTITY_TYPE.getValue(id());
        }

        /** Returns the sprite of a part of this species' egg model, such as {@code shell}. */
        Identifier sprite(String part) {
            return Constants.modLoc("item/egg/" + this.model + "_" + part);
        }

        /** Returns one incubated egg with a clean genome and a sure pick of the sex. */
        ItemStack stack(GenderChoice choice) {
            ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
            DefaultBase.cleanGenome(type()).withGenderChoice(choice, true).saveTo(stack);
            return stack;
        }
    }

    /**
     * A placed egg of a scene.
     *
     * @param id the entity's id
     * @param species what the egg holds
     */
    record Egg(UUID id, Species species) {
        Identifier sprite(String part) {
            return this.species.sprite(part);
        }
    }

    /**
     * The egg playtests' floor, camera and eggs. GameTest thread only, but for the static look-ups:
     * each method schedules its own work on the client or the server.
     */
    static final class EggScene {
        static final double FLOOR_Y = -60;
        static final int STAGES = 3;
        private static final float NORTH_YAW = 180;
        static final double FRONT_RISE = 0.15;
        static final double PLACE_TOLERANCE = 0.005;

        /** From the egg to the camera, for the side that shows the QR stamp. */
        static final Vec3 FRONT = new Vec3(0, FRONT_RISE, -1);

        static final Vec3 ABOVE = new Vec3(0, 1.4, -1);

        /** Wide, so a row of small eggs fills the picture's height. */
        static final WindowSize WIDE = new WindowSize(1440, 600, 2);

        private static final int NARROW_FOV_DEGREES = 30;
        private static final double FRAME_MARGIN = 1.05;
        private static final double MIN_HEIGHT_SHARE = 1 / 3.0;
        private static final double MODEL_HALF_WIDTH = 0.24;
        private static final double MODEL_HEIGHT = 0.8;
        private static final int CAMERA_SETTLE_TICKS = 5;

        /** A whole number of the longest rock interval, and longer than the test. */
        private static final long LONG_STAGE_TICKS = 80_000;

        private static final String START_KEY = "start_game_time";
        private static final String HATCH_KEY = "hatch_game_time";
        private static final String BROKEN_KEY = "broken";
        private static final String OUTCOME_KEY = "outcome";
        private static final String TIP_KEY = "tip_game_time";

        final ClientGameTestContext context;
        final TestSingleplayerContext world;
        final ProcessorScene processor;
        final PlayerInput input;

        EggScene(ClientGameTestContext context, TestSingleplayerContext world) {
            this.context = context;
            this.world = world;
            this.processor = new ProcessorScene(context, world);
            this.input = new PlayerInput(context, world);
            // Blue, so the pale shells and the dark cracks stand out in each picture.
            this.input.command("fill -20 -61 -30 36 -61 16 minecraft:light_blue_concrete");
            this.input.command("weather clear");
        }

        /** Returns the box of a row of eggs along the x axis. */
        static AABB rowBox(Vec3 centre, int count, double spacing) {
            double half = (count - 1) * spacing / 2 + MODEL_HALF_WIDTH;
            return new AABB(
                    centre.add(-half, 0, -MODEL_HALF_WIDTH),
                    centre.add(half, MODEL_HEIGHT, MODEL_HALF_WIDTH));
        }

        /** Runs a step on the server thread with the overworld and returns its result. */
        <T> T onServer(ServerStep<T> step) {
            return this.world.getServer().computeOnServer(server -> step.run(server.overworld()));
        }

        /**
         * Stands an egg of the species that will hatch upright, with its code to the north, and
         * waits until the client has it.
         */
        Egg place(Species species, Vec3 pos) {
            return place(species, species.stack(GenderChoice.MALE), pos);
        }

        /** Places this egg item of the species as {@link #place(Species, Vec3)} does. */
        Egg place(Species species, ItemStack stack, Vec3 pos) {
            UUID id =
                    onServer(level ->
                            PlacedEggEntity.place(
                                            level,
                                            pos,
                                            stack,
                                            EggTestSupport.idWithOutcome(level, stack, true),
                                            NORTH_YAW,
                                            null,
                                            true)
                                    .orElseThrow(
                                            () -> new IllegalStateException("No egg of " + species))
                                    .getUUID());
            return await(id, species);
        }

        /** Waits until the client has the egg. */
        Egg await(UUID id, Species species) {
            this.context.waitFor(client -> client.level.getEntity(id) instanceof PlacedEggEntity);
            return new Egg(id, species);
        }

        /** Swaps the egg for one that will hatch, if it would fail, and waits for the client. */
        Egg sure(Egg egg) {
            UUID id = onServer(level -> EggTestSupport.sureEgg(egg(level, egg.id())).getUUID());
            return await(id, egg.species());
        }

        /** Hatches the egg at once, waits until the client has the hatchling and returns its id. */
        UUID hatch(Egg egg) {
            UUID id = sure(egg).id();
            HatchResult result = onServer(level -> egg(level, id).completeHatchNow());
            require(result == HatchResult.HATCHED, egg + " gave " + result);
            UUID baby = EggHatch.babyId(id);
            this.context.waitFor(client -> client.level.getEntity(baby) instanceof Dinosaur);
            return baby;
        }

        /**
         * Loads the egg as the shell that a failed hatch left in a world from before F1.15, and
         * waits until the client has the broken egg.
         */
        Egg fail(Egg egg) {
            onServer(level -> {
                PlacedEggEntity shell = egg(level, egg.id());
                editSave(
                        shell,
                        tag -> {
                            tag.putBoolean(BROKEN_KEY, true);
                            tag.remove(OUTCOME_KEY);
                        });
                require(shell.isBroken(), egg + " did not load as a broken egg");
                return shell;
            });
            this.context.waitFor(client ->
                    client.level.getEntity(egg.id()) instanceof PlacedEggEntity placed
                            && placed.isBroken());
            return egg;
        }

        /** Stops the ticks and waits until the client's game time is the server's. */
        void freeze() {
            this.input.command("tick freeze");
            this.context.waitFor(client -> client.level.tickRateManager().isFrozen());
            long now =
                    this.world
                            .getServer()
                            .computeOnServer(server -> {
                                server.forceGameTimeSynchronization();
                                return server.overworld().getGameTime();
                            });
            this.context.waitFor(client -> client.level.getGameTime() == now);
        }

        /** Discards every entity but the player and lets the ticks run again. */
        void clear() {
            this.world
                    .getServer()
                    .runOnServer(server -> {
                        List<Entity> found = new ArrayList<>();
                        server.overworld().getAllEntities().forEach(found::add);
                        found.removeIf(entity -> entity instanceof Player);
                        found.forEach(Entity::discard);
                    });
            this.input.command("tick unfreeze");
            this.context.waitFor(client -> {
                for (Entity entity : client.level.entitiesForRendering()) {
                    if (!(entity instanceof Player)) {
                        return false;
                    }
                }
                return !client.level.tickRateManager().isFrozen();
            });
        }

        /** Puts the eggs this many ticks into a crack stage that lasts longer than the test. */
        void setStage(List<Egg> eggs, int stage, int ticks) {
            for (Egg egg : eggs) {
                setAge(egg, stage * LONG_STAGE_TICKS + ticks, STAGES * LONG_STAGE_TICKS);
            }
        }

        /**
         * Gives an egg the saved times of one that was placed {@code ageTicks} ago, as a load of
         * the world does, and waits until the client has them.
         */
        void setAge(Egg egg, long ageTicks, long hatchTicks) {
            long start =
                    onServer(level -> {
                        long placedAt = level.getGameTime() - ageTicks;
                        loadTimes(egg(level, egg.id()), placedAt, placedAt + hatchTicks);
                        return placedAt;
                    });
            this.context.waitFor(client ->
                    client.level.getEntity(egg.id()) instanceof PlacedEggEntity placed
                            && placed.getStartGameTime() == start
                            && placed.getHatchGameTime() == start + hatchTicks);
        }

        /**
         * Shows a lying egg this many ticks after its placing, at which it began to tip. The world
         * is frozen, and a frozen frame draws the next tick.
         */
        void setTip(Egg egg, int shownTicks) {
            long tip =
                    onServer(level -> {
                        long start = level.getGameTime() + 1 - shownTicks;
                        editSave(
                                egg(level, egg.id()),
                                tag -> {
                                    tag.putLong(START_KEY, start);
                                    tag.putLong(TIP_KEY, start);
                                });
                        return start;
                    });
            this.context.waitFor(client ->
                    client.level.getEntity(egg.id()) instanceof PlacedEggEntity placed
                            && placed.getStartGameTime() == tip
                            && placed.tipGameTime() == tip);
        }

        /** Loads the egg's own save into it again after a change. */
        private static void editSave(PlacedEggEntity egg, Consumer<CompoundTag> change) {
            var registries = egg.level().registryAccess();
            TagValueOutput saved =
                    TagValueOutput.createWithContext(ProblemReporter.DISCARDING, registries);
            egg.saveWithoutId(saved);
            CompoundTag tag = saved.buildResult();
            change.accept(tag);
            egg.load(TagValueInput.create(ProblemReporter.DISCARDING, registries, tag));
        }

        private static void loadTimes(PlacedEggEntity egg, long start, long hatch) {
            editSave(
                    egg,
                    tag -> {
                        tag.putLong(START_KEY, start);
                        tag.putLong(HATCH_KEY, hatch);
                    });
            require(
                    egg.getStartGameTime() == start && egg.getHatchGameTime() == hatch,
                    egg + " did not load its times");
        }

        /** Returns the faces that each egg's renderer submits in the frame that shows now. */
        List<EggFaces> faces(List<Egg> eggs) {
            return this.context.computeOnClient(
                    client -> eggs.stream().map(egg -> EggFaces.of(client, egg)).toList());
        }

        /** Narrows the view angle, so that the eggs at the ends of a row are not stretched. */
        Restore narrowView() {
            int fov = this.context.computeOnClient(client -> client.options.fov().get());
            double effects =
                    this.context.computeOnClient(client -> client.options.fovEffectScale().get());
            setView(NARROW_FOV_DEGREES, 0);
            return () -> setView(fov, effects);
        }

        private void setView(int fovDegrees, double effects) {
            this.context.runOnClient(client -> {
                client.options.fov().set(fovDegrees);
                client.options.fovEffectScale().set(effects);
            });
            this.context.waitTicks(CAMERA_SETTLE_TICKS);
        }

        /**
         * Puts the eyes on the line from the box's middle in this direction, at the least distance
         * at which the whole box fits the picture, and turns them to the middle.
         */
        void look(AABB box, Vec3 direction) {
            Vec3 centre = box.getCenter();
            double distance =
                    this.context.computeOnClient(client -> distance(client, box, direction));
            Vec3 eye = centre.add(direction.normalize().scale(distance));
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.input.stand(eye.subtract(0, eyeHeight, 0), centre);
            this.world.getConnection().waitForChunksRender();
            this.context.waitTicks(CAMERA_SETTLE_TICKS);
            Vec3 camera =
                    this.context.computeOnClient(
                            client -> client.gameRenderer.mainCamera().position());
            require(camera.distanceTo(eye) < PLACE_TOLERANCE, camera + " is not at " + eye);
        }

        static double distance(Minecraft client, AABB box, Vec3 direction) {
            Vec3 back = direction.normalize();
            Vec3 right = new Vec3(-back.z, 0, back.x).normalize();
            Vec3 up = back.cross(right).normalize();
            var window = client.getWindow();
            double vertical =
                    Math.tan(Math.toRadians(client.gameRenderer.mainCamera().getFov() / 2));
            double horizontal = vertical * window.getWidth() / window.getHeight();
            double distance = 0;
            for (double x : new double[] {box.minX, box.maxX}) {
                for (double y : new double[] {box.minY, box.maxY}) {
                    for (double z : new double[] {box.minZ, box.maxZ}) {
                        Vec3 corner = new Vec3(x, y, z).subtract(box.getCenter());
                        double needed =
                                Math.max(
                                        Math.abs(corner.dot(right)) / horizontal,
                                        Math.abs(corner.dot(up)) / vertical);
                        distance = Math.max(distance, needed * FRAME_MARGIN + corner.dot(back));
                    }
                }
            }
            return distance;
        }

        /**
         * Requires each egg whole in the picture and at least a third as high as it; returns the
         * boxes that the eggs cover, in pixels.
         */
        List<PixelBox> requireLarge(List<Egg> eggs, String picture) {
            return this.context.computeOnClient(client -> {
                int width = client.getWindow().getWidth();
                int height = client.getWindow().getHeight();
                List<PixelBox> boxes = new ArrayList<>();
                for (Egg egg : eggs) {
                    PixelBox box = EggFaces.of(client, egg).onScreen(client, width, height);
                    require(
                            box.left() >= 0
                                    && box.top() >= 0
                                    && box.right() <= width
                                    && box.bottom() <= height,
                            picture + " cuts " + egg + " at " + box);
                    require(
                            box.bottom() - box.top() >= MIN_HEIGHT_SHARE * height,
                            picture + " shows " + egg + " too small, in " + box);
                    boxes.add(box);
                }
                return List.copyOf(boxes);
            });
        }

        /** Saves a picture with the HUD and the hand hidden and returns its file. */
        Path picture(String name) {
            hideHud(true);
            try {
                return this.processor.capture(name);
            } finally {
                hideHud(false);
            }
        }

        private void hideHud(boolean hidden) {
            this.context.runOnClient(client -> {
                if (client.gui.hud.isHidden() != hidden) {
                    client.gui.hud.toggle();
                }
            });
            this.context.waitTick();
        }

        /** Returns the server's living egg. Server thread only. */
        static PlacedEggEntity egg(ServerLevel level, UUID id) {
            if (level.getEntity(id) instanceof PlacedEggEntity egg && egg.isAlive()) {
                return egg;
            }
            throw new IllegalStateException("The server lacks the egg " + id);
        }

        /** Returns the client's egg. Client thread only. */
        static PlacedEggEntity egg(Minecraft client, UUID id) {
            if (client.level.getEntity(id) instanceof PlacedEggEntity egg) {
                return egg;
            }
            throw new IllegalStateException("The client lacks the egg " + id);
        }

        /** Returns the living dinosaur with this id. Only on the thread of the level. */
        static Dinosaur dinosaur(Level level, UUID id) {
            if (level.getEntity(id) instanceof Dinosaur animal && animal.isAlive()) {
                return animal;
            }
            throw new IllegalStateException("The level lacks the dinosaur " + id);
        }

        /**
         * Work on the server thread.
         *
         * @param <T> the type of the result
         */
        @FunctionalInterface
        interface ServerStep<T> {
            /** Runs with the overworld. */
            T run(ServerLevel level);
        }
    }

    /**
     * The faces that a placed egg's renderer submits in one frame, with their corners relative to
     * the egg's place. Filled once by {@link #of}, then only read.
     */
    static final class EggFaces extends SubmitNodeStorage {
        private final List<Face> faces = new ArrayList<>();
        private final Egg egg;
        private final Vec3 position;

        private EggFaces(Egg egg, Vec3 position) {
            this.egg = egg;
            this.position = position;
        }

        /** Draws the egg as the world renderer does in this frame. Client thread only. */
        static EggFaces of(Minecraft client, Egg egg) {
            PlacedEggEntity placed = EggScene.egg(client, egg.id());
            require(
                    placed.getSpeciesId().equals(egg.species().id().toString()),
                    egg + " is on the client an egg of " + placed.getSpeciesId());
            EggFaces drawn = new EggFaces(egg, placed.position());
            float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            var dispatcher = client.getEntityRenderDispatcher();
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            dispatcher.submit(
                    dispatcher.extractEntity(placed, partialTick),
                    camera,
                    0,
                    0,
                    0,
                    new PoseStack(),
                    drawn);
            require(!drawn.faces.isEmpty(), "The renderer draws nothing for " + egg);
            return drawn;
        }

        /** Requires exactly these sprites, and so no missing texture. */
        void requireSprites(Set<Identifier> expected) {
            Set<Identifier> found = new HashSet<>();
            this.faces.forEach(face -> found.add(face.sprite()));
            require(
                    !found.contains(MissingTextureAtlasSprite.getLocation()),
                    this.egg + " draws the missing texture");
            require(found.equals(expected), this.egg + " draws " + found + ", not " + expected);
        }

        /** Requires the lowest face on the floor and the model upright over the egg's place. */
        void requireOnFloor() {
            AABB box = box(null);
            require(
                    Math.abs(this.position.y - EggScene.FLOOR_Y) < EggScene.PLACE_TOLERANCE
                            && Math.abs(box.minY) < EggScene.PLACE_TOLERANCE,
                    this.egg
                            + " is at the height "
                            + this.position.y
                            + " and its lowest face is "
                            + box.minY
                            + " above that");
            Vec3 centre = box.getCenter();
            require(
                    Math.hypot(centre.x, centre.z) < EggScene.PLACE_TOLERANCE,
                    this.egg + " is drawn " + centre + " off its place");
        }

        /** Requires a stamp to the north, and each stamp face inside the box of the shell. */
        void requireStampOnShell() {
            Identifier stamp = this.egg.sprite("stamp");
            AABB shell = box(this.egg.sprite("shell")).inflate(EggScene.PLACE_TOLERANCE);
            AABB stamped = box(stamp);
            require(
                    shell.minmax(stamped).equals(shell),
                    this.egg + " has its stamp " + stamped + " outside its shell " + shell);
            require(
                    this.faces.stream()
                            .anyMatch(face ->
                                    face.sprite().equals(stamp) && face.side() == Direction.NORTH),
                    this.egg + " has no stamp on its north side");
        }

        /** Returns the tints of the faces with this sprite. */
        Set<Integer> tints(Identifier sprite) {
            return this.faces.stream()
                    .filter(face -> face.sprite().equals(sprite))
                    .map(Face::tint)
                    .collect(Collectors.toUnmodifiableSet());
        }

        /** Returns the corners of the faces with this sprite, or of all faces for null. */
        List<Vector3f> corners(@Nullable Identifier sprite) {
            List<Vector3f> found = new ArrayList<>();
            for (Face face : this.faces) {
                if (sprite == null || face.sprite().equals(sprite)) {
                    found.addAll(face.corners());
                }
            }
            require(!found.isEmpty(), this.egg + " has no face with the sprite " + sprite);
            return List.copyOf(found);
        }

        /** Returns the box around {@link #corners}. */
        AABB box(@Nullable Identifier sprite) {
            return around(corners(sprite).stream().map(Vec3::new).toList());
        }

        private static AABB around(List<Vec3> points) {
            AABB box = new AABB(points.getFirst(), points.getFirst());
            for (Vec3 point : points) {
                box = box.minmax(new AABB(point, point));
            }
            return box;
        }

        /** Returns the box that the egg covers in a picture of the game camera's view. */
        PixelBox onScreen(Minecraft client, int width, int height) {
            List<Vec3> points = new ArrayList<>();
            for (Vector3f corner : corners(null)) {
                Vec3 point = this.position.add(new Vec3(corner));
                points.add(client.gameRenderer.projectPointToScreen(point));
            }
            AABB screen = around(points);
            return new PixelBox(
                    (int) Math.floor((screen.minX + 1) / 2 * width),
                    (int) Math.floor((1 - screen.maxY) / 2 * height),
                    (int) Math.ceil((screen.maxX + 1) / 2 * width),
                    (int) Math.ceil((1 - screen.minY) / 2 * height));
        }

        @Override
        public void submitItem(
                PoseStack pose,
                ItemDisplayContext display,
                int light,
                int overlay,
                int outlineColour,
                int[] tints,
                List<BakedQuad> submitted,
                ItemStackRenderState.FoilType foil) {
            for (BakedQuad quad : submitted) {
                List<Vector3f> corners = new ArrayList<>(BakedQuad.VERTEX_COUNT);
                for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                    corners.add(
                            pose.last()
                                    .pose()
                                    .transformPosition(quad.position(vertex), new Vector3f()));
                }
                int index = quad.materialInfo().tintIndex();
                this.faces.add(
                        new Face(
                                quad.materialInfo().sprite().contents().name(),
                                quad.direction(),
                                index >= 0 && index < tints.length ? tints[index] : -1,
                                List.copyOf(corners)));
            }
        }

        /**
         * One submitted face.
         *
         * @param sprite the texture
         * @param side the side of the model that the face is on, before any turn
         * @param tint the colour that the texture is multiplied with, -1 for none
         * @param corners the four corners relative to the egg's place
         */
        private record Face(Identifier sprite, Direction side, int tint, List<Vector3f> corners) {}
    }
}
