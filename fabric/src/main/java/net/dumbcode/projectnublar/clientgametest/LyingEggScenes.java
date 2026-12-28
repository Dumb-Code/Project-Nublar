package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import java.util.function.BiFunction;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LyingEgg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Egg;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggFaces;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The F1.15 row of {@link PlacedEggLookClientGameTest} with an egg that lies on its side, whose
 * Javadoc says what its pictures show. The frames "Tip" and "At rest" have the cameras of the
 * approved page {@code lying-egg}. GameTest thread only.
 */
final class LyingEggScenes {
    private static final Species SPECIES = Species.VELOCIRAPTOR;
    private static final Vec3 CENTRE = new Vec3(8.5, EggScene.FLOOR_Y, -6.5);

    /** The tick of the page's frame "Tip". Its frame "At rest" is the end of the tip. */
    private static final int TIP_FRAME_TICKS = 8;

    /** The page's two cameras: the turn from the way of the top, and the height, in degrees. */
    static final Vec3 SIDE = view(77, 12);

    static final Vec3 FRONT = view(10, 16);

    /** Where the egg is from its first frame until it lies, with its top to the north. */
    private static final AABB TIP_ROOM =
            new AABB(CENTRE.add(-0.2, 0, -0.33), CENTRE.add(0.2, 0.67, 0.62));

    /** Half the length of the shell. */
    private static final double HALF_LENGTH_BLOCKS = 10.1 / 32;

    private static final double PAIR_OFFSET_BLOCKS = 0.35;
    private static final AABB PAIR_ROOM =
            new AABB(CENTRE.add(-0.6, 0, -0.25), CENTRE.add(0.7, 0.65, 0.25));

    /** Ticks for a new egg to come to rest. */
    static final int SETTLE_TICKS = LyingEgg.TIP_TICKS + 5;

    private LyingEggScenes() {
        throw new AssertionError("No LyingEggScenes instances");
    }

    static void run(EggScene scene) {
        framesOfThePage(scene);
        besideAStandingEgg(scene);
    }

    private static void framesOfThePage(EggScene scene) {
        // It lost its roll, so no rock moves it.
        Egg egg = lay(scene, CENTRE, Direction.getYRot(Direction.NORTH));
        scene.freeze();
        scene.setTip(egg, TIP_FRAME_TICKS);
        AABB tipping = scene.faces(List.of(egg)).getFirst().box(null);
        require(
                Math.abs(tipping.minY) < EggScene.PLACE_TOLERANCE
                        && tipping.maxY > 2 * HALF_LENGTH_BLOCKS * Math.cos(Math.PI / 4)
                        && tipping.getCenter().z > 0.1,
                egg + " does not roll over its heel to the north: " + tipping);
        showFrame(scene, egg, "f115_pt05_tip");

        scene.setTip(egg, LyingEgg.TIP_TICKS);
        requireLies(scene, egg);
        showFrame(scene, egg, "f115_pt05_rest");
        scene.clear();
    }

    private static void showFrame(EggScene scene, Egg egg, String name) {
        scene.look(TIP_ROOM, SIDE);
        scene.requireLarge(List.of(egg), name + "_side");
        scene.picture(name + "_side");
        scene.look(TIP_ROOM, FRONT);
        scene.requireLarge(List.of(egg), name + "_front");
        scene.picture(name + "_front");
    }

    /** The standing egg is at the right of the picture. The lying one has its top to the left. */
    private static void besideAStandingEgg(EggScene scene) {
        Vec3 aside = new Vec3(PAIR_OFFSET_BLOCKS, 0, 0);
        Egg standing = scene.place(SPECIES, CENTRE.subtract(aside));
        Egg lying = lay(scene, CENTRE.add(aside), Direction.getYRot(Direction.EAST));
        scene.context.waitTicks(SETTLE_TICKS);
        scene.freeze();
        scene.setStage(List.of(standing), 0, PlainEggScenes.REST_TICKS);
        EggFaces upright = scene.faces(List.of(standing)).getFirst();
        upright.requireOnFloor();
        upright.requireStampOnShell();
        requireLies(scene, lying);
        scene.look(PAIR_ROOM, EggScene.FRONT);
        scene.requireLarge(List.of(standing, lying), "f115_pt05_lying_and_standing");
        scene.picture("f115_pt05_lying_and_standing");
        scene.clear();
    }

    /** Places an egg that will not hatch as a normal click does, with its top to this yaw. */
    private static Egg lay(EggScene scene, Vec3 place, float yaw) {
        return lay(
                scene,
                SPECIES,
                place,
                yaw,
                (level, stack) -> EggTestSupport.idWithOutcome(level, stack, false));
    }

    /**
     * Places an egg as a normal click does.
     *
     * @param scene the scene
     * @param species what the egg holds
     * @param place the middle of the egg on the floor
     * @param yaw where its top points to
     * @param pickId gives the id of the egg, from which its hatch and its opening follow
     */
    static Egg lay(
            EggScene scene,
            Species species,
            Vec3 place,
            float yaw,
            BiFunction<ServerLevel, ItemStack, UUID> pickId) {
        ItemStack stack = species.stack(GenderChoice.MALE);
        UUID id =
                scene.onServer(level ->
                        PlacedEggEntity.place(
                                        level, place, stack, pickId.apply(level, stack), yaw, null)
                                .orElseThrow()
                                .getUUID());
        return scene.await(id, species);
    }

    /** Requires the drawn shell on the floor over its place, inside its hitbox. */
    private static void requireLies(EggScene scene, Egg egg) {
        EggFaces faces = scene.faces(List.of(egg)).getFirst();
        faces.requireOnFloor();
        AABB shell = faces.box(egg.sprite("shell"));
        AABB hitbox =
                scene.context.computeOnClient(client -> {
                    PlacedEggEntity placed = EggScene.egg(client, egg.id());
                    return placed.getBoundingBox().move(placed.position().reverse());
                });
        double length = Math.max(shell.getXsize(), shell.getZsize());
        require(
                Math.abs(length - 2 * HALF_LENGTH_BLOCKS) < EggScene.PLACE_TOLERANCE
                        && shell.getYsize() < length / 1.5,
                egg + " does not lie: " + shell);
        AABB room = hitbox.inflate(EggScene.PLACE_TOLERANCE);
        require(
                room.minmax(shell).equals(room),
                egg + " has the shell " + shell + " outside its hitbox " + hitbox);
    }

    /** Returns the way to a camera left of the north, where the side with the code is. */
    private static Vec3 view(double leftDegrees, double upDegrees) {
        double left = Math.toRadians(leftDegrees);
        return new Vec3(-Math.sin(left), Math.tan(Math.toRadians(upDegrees)), -Math.cos(left));
    }
}
