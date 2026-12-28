package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOpening;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * F1.9 P18 and P19 (D895): the cracks of style B, and the egg that comes apart at the hatch. The
 * approved looks are {@code docs/mockups/2026-12-16-egg-cracks.png} (style B) and version 1 of
 * {@code docs/mockups/2026-12-16-egg-crack-apart.html}.
 *
 * <p>P19 hatches a real egg in a frozen world and steps the real ticks between the pictures. The
 * number in a picture's name is the tick of the opening that it draws; 000 draws the first one. The
 * baby keeps its AI until the opening ends, so a step that it takes too early fails the test.
 *
 * <ul>
 *   <li>{@code f19_p18_cracks_1} and {@code f19_p18_cracks_2}: the five egg models, each with its
 *       stamped side at the right and a second side at the left; the dark lines start at one point
 *       near the shared edge with small dark chips, and in the second picture they run on over the
 *       edges and the top.
 *   <li>{@code f19_p19_<species>_000}: an upright whole egg with the cracks of the last stage.
 *   <li>{@code f19_p19_<species>_020}: the cap tips off to one side, and the baby's head shows at
 *       most just above the rest of the shell.
 *   <li>{@code f19_p19_<species>_037}: the cap lies on the floor, the sides open, and the baby is
 *       still small and low between them.
 *   <li>{@code f19_p19_<species>_047}: the cap is in pieces, the sides slump outward, and the baby
 *       leans out of the shell head first.
 *   <li>{@code f19_p19_<species>_060}: the baby stands at full size on its feet, the shell pieces
 *       lie on the floor round it, and no piece floats or sinks into the floor.
 *   <li>{@code f19_p19_<species>_120}: the same pieces and the same baby, with nothing moved but
 *       the baby's idle pose.
 *   <li>{@code f114_p45_horn_01} to {@code _60}: a Triceratops egg in each tick of its hatching.
 *       While the egg is closed, no horn and no other part of the baby comes through the shell.
 *       Then the baby grows out of the open shell with no jump (F1.14 P45).
 *   <li>{@code f115_pt05_through_end_<tick>_side} and {@code _front}: a lying Velociraptor egg, as
 *       in {@code lying-egg/shots/velociraptor-A.png} of the F1.15 pages. The ticks 017, 029, 039
 *       and 060 are its frames "Push", "Break", "Exit" and "Standing": the whole cap rolls away to
 *       the right, and the baby walks out along the floor.
 *   <li>{@code f115_pt05_over_rim_<tick>_side} and {@code _front}: a lying Triceratops egg, as in
 *       {@code triceratops-B.png}: the upper parts of the cap fall to both sides, and the baby
 *       steps over the rim of the lower one.
 * </ul>
 */
public final class PlacedEggOpeningClientGameTest implements FabricClientGameTest {
    private static final Vec3 SPOT = new Vec3(8.5, EggScene.FLOOR_Y, -6.5);
    private static final WindowSize OPENING_WINDOW = new WindowSize(1280, 720, 2);

    /** Ticks into a crack stage at which no rock turns the egg. */
    private static final int REST_TICKS = 15;

    private static final double CRACK_SPACING_BLOCKS = 0.52;
    private static final double CRACK_VIEW_DEGREES = 40;
    private static final double CRACK_VIEW_RISE = 0.3;

    private static final List<Integer> SHOWN_TICKS = List.of(0, 20, 37, 47, 60, 120);
    private static final double OPENING_VIEW_DEGREES = 55;
    private static final double OPENING_VIEW_RISE = 0.25;
    private static final double MIN_WIDTH_BLOCKS = 1.6;
    private static final double MIN_HEIGHT_BLOCKS = 1;
    private static final double STILL_TOLERANCE = 1.0e-3;

    /** The cap is off and the baby starts to rise 1.02 seconds after the hatch. */
    private static final int CLOSED_TICKS = 20;

    /** Less than the wall of the shell is thick. */
    private static final double SHELL_TOLERANCE = 0.01;

    /** The frames "Push", "Break", "Exit" and "Standing" of the page {@code lying-egg}. */
    private static final List<Integer> PAGE_TICKS = List.of(17, 29, 39, 60);

    /** Where the pieces and the baby of a lying egg are, with its top to the north. */
    private static final AABB LYING_ROOM =
            new AABB(SPOT.add(-0.6, 0, -1.15), SPOT.add(0.6, 0.6, 0.45));

    /** No shell is longer. */
    private static final double MOST_HALF_LENGTH = 0.32;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            try (Restore _ = scene.narrowView()) {
                scene.input.gameMode(GameType.SPECTATOR);
                try (Restore _ = scene.processor.window(EggScene.WIDE)) {
                    cracks(scene);
                }
                try (Restore _ = scene.processor.window(OPENING_WINDOW)) {
                    for (Species species : Species.values()) {
                        opening(scene, species);
                    }
                    everyTick(scene);
                    lying(scene, Species.VELOCIRAPTOR, LyingEgg.Opening.THROUGH_END);
                    lying(scene, Species.TRICERATOPS, LyingEgg.Opening.OVER_RIM);
                }
            }
        }
    }

    /** P18: the two crack stages on all five models, the stamped side and the side to its east. */
    private static void cracks(EggScene scene) {
        Vec3 view = sideView(new Vec3(0, 0, -1), CRACK_VIEW_DEGREES, CRACK_VIEW_RISE);
        // Across the view, so that no egg hides another one.
        Vec3 across = new Vec3(-view.z, 0, view.x).normalize().scale(CRACK_SPACING_BLOCKS);
        List<Egg> eggs = new ArrayList<>();
        AABB box = EggScene.rowBox(SPOT, 1, 0);
        for (int index = 0; index < Species.FIVE_MODELS.size(); index++) {
            Vec3 place = SPOT.add(across.scale(index - 2));
            eggs.add(scene.place(Species.FIVE_MODELS.get(index), place));
            box = box.minmax(EggScene.rowBox(place, 1, 0));
        }
        scene.freeze();
        scene.look(box, view);
        for (int stage = 1; stage < EggScene.STAGES; stage++) {
            String name = "f19_p18_cracks_" + stage;
            scene.setStage(eggs, stage, REST_TICKS);
            for (var faces : scene.faces(eggs)) {
                faces.requireOnFloor();
            }
            scene.picture(name);
        }
        scene.clear();
    }

    /** P19: one hatch of the species, from the closed egg until the shell is gone. */
    private static void opening(EggScene scene, Species species) {
        Egg egg = scene.sure(scene.place(species, SPOT));
        scene.freeze();
        scene.hatch(egg);
        Opening opening = scene.onServer(level -> Opening.start(level, egg));
        BakedSkins.await(scene.context, opening.baby());
        scene.look(opening.shown(), opening.view());
        List<Matrix4f> closed = poses(scene, opening);
        for (int shown : SHOWN_TICKS) {
            showTick(scene, opening, shown);
            String name = "f19_p19_%s_%03d".formatted(species.id().getPath(), shown);
            ClientGameTestScreenshots.requireEntityInView(scene.context, opening.baby(), name);
            scene.picture(name);
            if (shown == EggOpening.OPEN_TICKS) {
                requireMoved(closed, poses(scene, opening));
                // The opening is over in the next tick. Now keep the baby in the last picture.
                scene.world
                        .getServer()
                        .runOnServer(server ->
                                EggScene.dinosaur(server.overworld(), opening.baby())
                                        .setNoAi(true));
            }
        }

        stepTo(scene, opening, EggOpening.LIFE_TICKS - 1);
        scene.context.runOnClient(client -> opening.onlyShell(client.level));
        stepTo(scene, opening, EggOpening.LIFE_TICKS + 1);
        scene.context.waitFor(client -> shells(client.level).isEmpty());
        scene.world
                .getServer()
                .runOnServer(server -> {
                    require(shells(server.overworld()).isEmpty(), "The shell did not go");
                    opening.onlyBaby(server.overworld());
                });
        scene.clear();
    }

    /** Goes on to the frozen frame that draws this tick of the opening. */
    private static void showTick(EggScene scene, Opening opening, int shown) {
        // A frozen frame draws the tick after the game time.
        stepTo(scene, opening, Math.max(0, shown - 1));
        scene.world.getServer().runOnServer(server -> opening.check(server.overworld(), shown));
        scene.context.runOnClient(client -> {
            opening.check(client.level, shown);
            ClientTime.set(client.level, opening.start() + Math.max(0, shown - 1));
            checkClimb(client, opening, shown);
        });
    }

    /**
     * PT5: one lying egg opens this way, with the two cameras of the page. At first the whole baby
     * is in the shell, and at the end it stands on the floor ahead of the egg.
     */
    private static void lying(EggScene scene, Species species, LyingEgg.Opening way) {
        Egg egg =
                LyingEggScenes.lay(
                        scene,
                        species,
                        SPOT,
                        Direction.getYRot(Direction.NORTH),
                        (level, stack) -> EggTestSupport.idWithOpening(level, stack, way));
        scene.context.waitTicks(LyingEggScenes.SETTLE_TICKS);
        scene.freeze();
        scene.setStage(List.of(egg), 0, REST_TICKS);
        AABB shell =
                scene.faces(List.of(egg))
                        .getFirst()
                        .box(egg.sprite("shell"))
                        .inflate(SHELL_TOLERANCE);
        scene.hatch(egg);
        Opening opening = scene.onServer(level -> Opening.start(level, egg));
        BakedSkins.await(scene.context, opening.baby());
        List<Matrix4f> closed = poses(scene, opening);
        showTick(scene, opening, 1);
        AABB first = drawnBaby(scene, opening);
        require(
                shell.minmax(first).equals(shell),
                "The baby " + first + " starts outside its lying shell " + shell);

        for (int shown : PAGE_TICKS) {
            String name = "f115_pt05_%s_%03d".formatted(way.name().toLowerCase(Locale.ROOT), shown);
            showTick(scene, opening, shown);
            showLying(scene, opening, LyingEggScenes.SIDE, name + "_side");
            showLying(scene, opening, LyingEggScenes.FRONT, name + "_front");
        }
        requireMoved(closed, poses(scene, opening));
        AABB last = drawnBaby(scene, opening);
        require(
                last.maxZ < -MOST_HALF_LENGTH && Math.abs(last.minY) < SHELL_TOLERANCE,
                "The baby does not stand on the floor ahead of its egg: " + last);
        scene.clear();
    }

    private static void showLying(EggScene scene, Opening opening, Vec3 view, String name) {
        scene.look(LYING_ROOM, view);
        ClientGameTestScreenshots.requireEntityInView(scene.context, opening.baby(), name);
        scene.picture(name);
    }

    /** Returns the box round the drawn baby, relative to the place of its egg. */
    private static AABB drawnBaby(EggScene scene, Opening opening) {
        return scene.context.computeOnClient(client -> {
            Dinosaur baby = EggScene.dinosaur(client.level, opening.baby());
            return DrawnAnimal.of(client, baby, 1).box(baby.position().subtract(SPOT));
        });
    }

    /** P45: the horns of a baby Triceratops stay in the egg until its cap is off. */
    private static void everyTick(EggScene scene) {
        Egg egg = scene.sure(scene.place(Species.TRICERATOPS, SPOT));
        scene.freeze();
        // A rock would turn the egg, and make its box larger than the shell.
        scene.setStage(List.of(egg), 0, REST_TICKS);
        AABB shell =
                scene.faces(List.of(egg))
                        .getFirst()
                        .box(egg.sprite("shell"))
                        .inflate(SHELL_TOLERANCE);
        scene.hatch(egg);
        Opening opening = scene.onServer(level -> Opening.start(level, egg));
        BakedSkins.await(scene.context, opening.baby());
        scene.look(opening.shown(), opening.view());
        for (int tick = 1; tick <= EggOpening.OPEN_TICKS; tick++) {
            int shown = tick;
            stepTo(scene, opening, shown - 1);
            scene.context.runOnClient(client -> {
                ClientTime.set(client.level, opening.start() + shown - 1);
                checkClimb(client, opening, shown);
                if (shown <= CLOSED_TICKS) {
                    Dinosaur baby = EggScene.dinosaur(client.level, opening.baby());
                    AABB drawn = DrawnAnimal.of(client, baby, 1).box(Vec3.ZERO);
                    require(
                            shell.minmax(drawn).equals(shell),
                            "At tick "
                                    + shown
                                    + " the baby "
                                    + drawn
                                    + " comes through the shell "
                                    + shell);
                }
            });
            scene.picture("f114_p45_horn_%02d".formatted(shown));
        }
        scene.clear();
    }

    /** Runs real ticks until this many have passed since the hatch; the client follows. */
    private static void stepTo(EggScene scene, Opening opening, int ticks) {
        long target = opening.start() + ticks;
        long left = target - scene.onServer(Level::getGameTime);
        require(left >= 0, "The opening is already past tick " + ticks);
        if (left == 0) {
            return;
        }
        scene.input.command("tick step " + left);
        scene.world.getServer().waitFor(server -> server.overworld().getGameTime() == target);
        scene.freeze();
    }

    /**
     * Requires the climb while the egg opens, and the plain full-size baby after it. An egg has no
     * shadow, so the baby gets its own only when it is out.
     */
    private static void checkClimb(Minecraft client, Opening opening, int shown) {
        Dinosaur baby = EggScene.dinosaur(client.level, opening.baby());
        boolean climbs = baby.eggClimbPose(0F) != null;
        require(
                climbs == shown <= EggOpening.OPEN_TICKS,
                "At tick " + shown + " the baby " + (climbs ? "still climbs" : "does not climb"));
        float shadow = client.getEntityRenderDispatcher().extractEntity(baby, 0).shadowRadius;
        require(
                climbs == (shadow == 0),
                "At tick " + shown + " the radius of the baby's shadow is " + shadow);
    }

    /** Returns the poses that the shell draws now; requires each piece to draw the egg's shell. */
    private static List<Matrix4f> poses(EggScene scene, Opening opening) {
        return scene.context.computeOnClient(client -> {
            EggShellEntity shell = opening.onlyShell(client.level);
            Set<Identifier> sprites = new HashSet<>();
            List<Matrix4f> poses = new ArrayList<>();
            for (int piece = 0; piece < shell.pieceCount(); piece++) {
                // Fails on a piece that draws nothing or the missing texture.
                var quads = ItemQuads.of(client, shell.pieceStack(piece), ItemDisplayContext.NONE);
                sprites.addAll(ItemQuads.sprites(quads));
                poses.add(shell.piecePose(piece, 1F));
            }
            Egg egg = opening.egg();
            require(
                    poses.size() > 1
                            && sprites.equals(
                                    Set.of(
                                            egg.sprite("shell"),
                                            egg.sprite("inner"),
                                            egg.sprite("stamp"),
                                            egg.sprite("crack_2"),
                                            egg.sprite("crack_2_highlight"))),
                    egg + " opens into " + poses.size() + " pieces with the sprites " + sprites);
            return List.copyOf(poses);
        });
    }

    private static void requireMoved(List<Matrix4f> closed, List<Matrix4f> open) {
        int moved = 0;
        for (int piece = 0; piece < closed.size(); piece++) {
            if (!closed.get(piece).equals(open.get(piece), (float) EggScene.PLACE_TOLERANCE)) {
                moved++;
            }
        }
        // At least the cap's pieces and a side.
        require(moved > 1, "Only " + moved + " of " + closed.size() + " shell pieces moved");
    }

    private static List<EggShellEntity> shells(Level level) {
        return level.getEntitiesOfClass(EggShellEntity.class, AABB.ofSize(SPOT, 16, 8, 16));
    }

    /** Returns a direction to the camera with {@code front} turned this far to the right. */
    private static Vec3 sideView(Vec3 front, double degrees, double rise) {
        double angle = Math.toRadians(degrees);
        Vec3 side = new Vec3(-front.z, 0, front.x);
        return front.scale(Math.cos(angle)).add(side.scale(Math.sin(angle))).add(0, rise, 0);
    }

    /**
     * One hatch, as it was in its first tick.
     *
     * @param egg the egg that hatched
     * @param baby the hatchling's id
     * @param start the game time of the hatch
     * @param hitbox the hatchling's box
     * @param shown the space that the pictures show
     * @param view the direction from the egg to the camera
     */
    private record Opening(Egg egg, UUID baby, long start, AABB hitbox, AABB shown, Vec3 view) {
        /** Reads the hatch that has just happened. Server thread only. */
        static Opening start(ServerLevel level, Egg egg) {
            UUID id = EggHatch.babyId(egg.id());
            Dinosaur baby = EggScene.dinosaur(level, id);
            double scale = baby.scaleFactor();
            double width = Math.max(MIN_WIDTH_BLOCKS, baby.modelBounds().width() * scale);
            double height = Math.max(MIN_HEIGHT_BLOCKS, baby.modelBounds().height() * scale);
            // The corners of this box reach as far out as the baby does in any direction.
            double side = width * Math.sqrt(0.5);
            // The shell and the baby face this way, so each hatch shows from the same side.
            Vec3 front = Vec3.directionFromRotation(0, baby.getYRot());
            return new Opening(
                    egg,
                    id,
                    level.getGameTime(),
                    baby.getBoundingBox(),
                    AABB.ofSize(SPOT.add(0, height / 2, 0), side, height, side),
                    sideView(front, OPENING_VIEW_DEGREES, OPENING_VIEW_RISE));
        }

        /** Requires one shell, one baby and, while the egg opens, the baby's first box. */
        void check(Level level, int shown) {
            onlyShell(level);
            AABB box = onlyBaby(level).getBoundingBox();
            boolean still =
                    this.hitbox.getMinPosition().distanceTo(box.getMinPosition()) < STILL_TOLERANCE
                            && this.hitbox.getMaxPosition().distanceTo(box.getMaxPosition())
                                    < STILL_TOLERANCE;
            require(
                    still || shown > EggOpening.OPEN_TICKS,
                    "At tick " + shown + " the baby's box is " + box + ", not " + this.hitbox);
        }

        EggShellEntity onlyShell(Level level) {
            List<EggShellEntity> found = shells(level);
            require(found.size() == 1, this.egg + " has " + found.size() + " shells");
            return found.getFirst();
        }

        Dinosaur onlyBaby(Level level) {
            int babies =
                    level.getEntities(
                                    this.egg.species().type(),
                                    AABB.ofSize(SPOT, 16, 8, 16),
                                    Entity::isAlive)
                            .size();
            require(babies == 1, this.egg + " gave " + babies + " babies");
            return EggScene.dinosaur(level, this.baby);
        }
    }
}
