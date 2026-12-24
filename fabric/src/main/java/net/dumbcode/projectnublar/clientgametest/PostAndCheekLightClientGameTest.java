package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.clientgametest.DrawnFaces.Face;
import net.dumbcode.projectnublar.clientgametest.DrawnFaces.Shade;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Line G5 of the 0.0.34 checklist: the light on the faces of the two fence posts and on the cheeks
 * of a Velociraptor. A face that is far brighter or darker than others that point the same way goes
 * to the log as a finding, and so does a face that the game lights as if it pointed elsewhere. The
 * scene fails only when it has nothing to measure.
 *
 * <p>In each picture, faces that point the same way must have the same light; no single small part
 * is oddly bright or dark. The dark rings and the paint of a texture are no fault.
 *
 * <ul>
 *   <li>{@code w34_g5_low_day_1} and {@code _2}, {@code w34_g5_low_night_1} and {@code _2}: one
 *       whole Low Security Fence Post, 3 blocks high, from two opposite corners.
 *   <li>{@code w34_g5_low_near_day_1} to {@code w34_g5_low_near_night_2}: the middle of that post,
 *       with the rings that hold the wires.
 *   <li>{@code w34_g5_high_day_1} to {@code w34_g5_high_near_night_2}: the same of one High
 *       Security Fence Post, 8 blocks high.
 *   <li>{@code w34_g5_low_diagonal_day_1} to {@code w34_g5_high_diagonal_night_2}: the middle of a
 *       post that a wire turns by 45 degrees. {@code _1} shows the first post of the run and {@code
 *       _2} the other one, each from the side from which its wires go away. In {@code _2} a wire
 *       still crosses the left edge of the post; the log leaves its pixels out. The rings that hold
 *       the wires have the same light on both sides of the post as the other parts that face that
 *       way.
 *   <li>{@code w34_g5_cheek_left} and {@code w34_g5_cheek_right}: the head of an adult Velociraptor
 *       that roars, from each side. The skin between the upper and the lower jaw, behind the teeth,
 *       has the light of the head round it, and looks the same in both pictures. {@code
 *       w34_g5_cheek_left_diagonal} and {@code w34_g5_cheek_right_diagonal}: the same with the
 *       animal turned by 45 degrees.
 * </ul>
 */
public final class PostAndCheekLightClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(900, 900, 1);
    private static final BlockPos LOW = new BlockPos(8, -60, -7);
    private static final BlockPos HIGH = new BlockPos(20, -60, -7);
    private static final BlockPos LOW_RUN = new BlockPos(6, -60, 4);
    private static final BlockPos HIGH_RUN = new BlockPos(18, -60, 4);
    private static final List<Vec3> SIDES =
            List.of(new Vec3(0.6, 0.12, -1), new Vec3(-0.6, 0.12, 1));
    private static final double NEAR_HALF_BLOCKS = 0.6;
    private static final int LEAST_PIXELS = 25;

    /** A face this much brighter or darker than the middle one of its direction is a finding. */
    private static final double FAR_OFF = 0.12;

    /**
     * The straight posts show at most 1.1 times the brightness of their texture, a white wire in
     * front of a post 3 times and more.
     */
    private static final double MOST_LIT_SHARE = 1.5;

    /** For a picture with nothing in front of the faces: each pixel counts. */
    private static final double ANY_SHARE = Double.POSITIVE_INFINITY;

    private static final double SAME_DIRECTION_DEGREES = 8;
    private static final double LIGHT_ERROR_DEGREES = 5;
    private static final int MOST_LOG_LINES = 12;

    // The two cheeks are flat cubes of 0 by 5 by 4 units on a texture of 256 by 256.
    private static final double TEXTURE_SIDE = 256;
    private static final double LEFT_CHEEK_U = 78;
    private static final double RIGHT_CHEEK_U = 88;
    private static final double CHEEK_V = 112;
    private static final double CHEEK_U_SIZE = 8;
    private static final double CHEEK_V_SIZE = 9;
    private static final double HEAD_HALF_BLOCKS = 0.45;

    /** The open mouth shows about 13,000 pixels of a cheek here, the shut one about 650. */
    private static final int LEAST_CHEEK_PIXELS = 4_000;

    private static final String ROAR = "roar";

    /** The roar opens the mouth to 35 to 37 degrees for 3 ticks, about 1.5 seconds in. */
    private static final String JAW = "jawLower1";

    private static final double OPEN_JAW_DEGREES = 30;
    private static final int ROAR_TICKS = 60;
    private static final float DIAGONAL = 45;
    private static final int TURN_TIMEOUT_TICKS = 60;

    /** The two posts of a diagonal run are this far apart on both axes. */
    private static final int RUN_BLOCKS = 4;

    private static final int LINK_TIMEOUT_TICKS = 60;
    private static final double POST_STAND_OFF = 2.5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        GapParts parts = new GapParts("The light on the posts and the cheeks");
        parts.run("G5 posts", () -> posts(context, parts));
        parts.run("G5 cheeks", () -> cheeks(context, parts));
        parts.finish();
    }

    // The posts.

    private static void posts(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            scene.input.command("gamerule minecraft:advance_time false");
            try (Restore _ = scene.processor.window(WINDOW);
                    Restore _ = scene.narrowView()) {
                scene.input.gameMode(GameType.SPECTATOR);
                parts.run(
                        "G5 low post",
                        () ->
                                post(
                                        scene,
                                        "low",
                                        LOW,
                                        BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get()));
                parts.run(
                        "G5 low diagonal posts",
                        () ->
                                diagonal(
                                        scene,
                                        "low",
                                        LOW_RUN,
                                        BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get()));
                parts.run(
                        "G5 high post",
                        () ->
                                post(
                                        scene,
                                        "high",
                                        HIGH,
                                        BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get()));
                parts.run(
                        "G5 high diagonal posts",
                        () ->
                                diagonal(
                                        scene,
                                        "high",
                                        HIGH_RUN,
                                        BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get()));
            }
        }
    }

    /** Shows one post that no wire turns, whole and near, by day and by night. */
    private static void post(EggScene scene, String name, BlockPos base, Block block) {
        place(scene, name, base, block);
        List<Face> faces = faces(scene, base);
        logLight(name + " post", faces);
        AABB whole = DrawnFaces.box(faces);
        for (String time : List.of("day", "night")) {
            setTime(scene, time);
            for (int side = 0; side < SIDES.size(); side++) {
                String end = time + "_" + (side + 1);
                picture(
                        scene,
                        base,
                        whole,
                        SIDES.get(side),
                        "w34_g5_" + name + "_" + end,
                        ANY_SHARE);
                picture(
                        scene,
                        base,
                        middle(base, block),
                        SIDES.get(side),
                        "w34_g5_" + name + "_near_" + end,
                        ANY_SHARE);
            }
        }
    }

    /**
     * Joins two posts by a wire that runs at 45 degrees, which turns both, with two real clicks of
     * a wire spool, and shows the middle of the first one.
     */
    private static void diagonal(EggScene scene, String name, BlockPos base, Block block) {
        BlockPos other = base.offset(RUN_BLOCKS, 0, RUN_BLOCKS);
        place(scene, name, base, block);
        place(scene, name, other, block);
        scene.input.gameMode(GameType.CREATIVE);
        ItemStack spools = new ItemStack(ItemInit.WIRE_SPOOL.get());
        spools.setCount(spools.getMaxStackSize());
        scene.input.give(Map.of(0, spools));
        scene.input.select(0);
        useOnPost(scene, base);
        useOnPost(scene, other);
        scene.input.give(Map.of());
        scene.input.gameMode(GameType.SPECTATOR);
        scene.context.waitFor(
                client -> isDiagonal(client.level, base) && isDiagonal(client.level, other),
                LINK_TIMEOUT_TICKS);

        logLight(name + " post at 45 degrees", faces(scene, base));
        // The wires go from the first post to the south-east, and from the other one to the
        // north-west, so each camera looks along them. One still crosses the edge of a post.
        List<BlockPos> posts = List.of(base, other);
        for (String time : List.of("day", "night")) {
            setTime(scene, time);
            for (int side = 0; side < SIDES.size(); side++) {
                BlockPos post = posts.get(side);
                picture(
                        scene,
                        post,
                        middle(post, block),
                        SIDES.get(side),
                        "w34_g5_" + name + "_diagonal_" + time + "_" + (side + 1),
                        MOST_LIT_SHARE);
            }
        }
    }

    private static boolean isDiagonal(BlockGetter level, BlockPos base) {
        double turn = Math.abs(pole(level, base).getCachedRotation()) % 90;
        return Math.abs(turn - DIAGONAL) < SAME_DIRECTION_DEGREES;
    }

    private static void place(EggScene scene, String name, BlockPos base, Block block) {
        String id = Constants.MODID + ":" + name + "_security_electric_fence_post";
        scene.input.command(
                "setblock %d %d %d %s".formatted(base.getX(), base.getY(), base.getZ(), id));
        for (int layer = 0; layer < height(block); layer++) {
            Fixture.waitForMachine(scene.context, base.above(layer), block);
        }
        // A new post gets its outline in its first tick.
        scene.context.waitFor(client -> !pole(client.level, base).isShouldRefreshNextTick());
    }

    private static int height(Block block) {
        return ((ElectricFencePostBlock) block).getType().getHeight();
    }

    private static BlockEntityElectricFencePole pole(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof BlockEntityElectricFencePole pole) {
            return pole;
        }
        throw new IllegalStateException("No fence post at " + pos);
    }

    /** Clicks the lowest block of a post with the held item. */
    private static void useOnPost(EggScene scene, BlockPos base) {
        // The outline stands beside the middle of the block. That of a High post reaches out of the
        // block's own cell, and the crosshair meets a block only inside its cell.
        Vec3 target =
                scene.context.computeOnClient(client ->
                        pole(client.level, base)
                                .getCachedShape()
                                .bounds()
                                .intersect(new AABB(BlockPos.ZERO))
                                .getCenter()
                                .add(Vec3.atLowerCornerOf(base)));
        scene.input.useAt(
                new Vec3(target.x, base.getY(), target.z - POST_STAND_OFF),
                target,
                hit -> hit.getBlockPos().equals(base));
    }

    private static List<Face> faces(EggScene scene, BlockPos base) {
        return scene.context
                .computeOnClient(client -> DrawnFaces.ofPost(client, base))
                .matching(_ -> true);
    }

    private static AABB middle(BlockPos base, Block block) {
        double size = 2 * NEAR_HALF_BLOCKS;
        Vec3 centre = Vec3.atBottomCenterOf(base).add(0, height(block) / 2.0, 0);
        return AABB.ofSize(centre, size, size, size);
    }

    private static void setTime(EggScene scene, String time) {
        boolean isNight = "night".equals(time);
        scene.input.command("time set " + (isNight ? "midnight" : "noon"));
        scene.world.getServer().waitFor(server -> server.overworld().isDarkOutside() == isNight);
    }

    /** Shows a post and compares its faces; {@code mostShare} is that of {@link DrawnFaces}. */
    private static void picture(
            EggScene scene, BlockPos base, AABB box, Vec3 side, String name, double mostShare) {
        scene.look(box, side);
        BufferedImage picture = Pictures.read(scene.picture(name));
        List<Shade> shades =
                scene.context.computeOnClient(client ->
                        DrawnFaces.ofPost(client, base)
                                .measure(client, picture, LEAST_PIXELS, mostShare));
        compare(name, shades);
    }

    // The cheeks.

    private static void cheeks(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.eggs.narrowView()) {
                parts.run("G5 cheeks side-on", () -> roar(scene, StillAnimalScene.SIDE_ON, ""));
                parts.run("G5 cheeks at 45 degrees", () -> roar(scene, DIAGONAL, "_diagonal"));
            }
        }
    }

    /** Shows both cheeks of a Velociraptor with this heading in the middle of its roar. */
    private static void roar(StillAnimalScene scene, float yaw, String suffix) {
        UUID id = scene.spawn(Body.VELOCIRAPTOR, 1, StillAnimalScene.SPOT);
        try {
            turn(scene, id, yaw);
            // The clip and its bones move only while the game draws the animal.
            scene.look(Body.VELOCIRAPTOR.sideView(StillAnimalScene.SPOT, 1));
            try (StoppedWorld stopped = new StoppedWorld(scene.eggs.context, scene.eggs.world)) {
                scene.change(
                        id, animal -> DinoAnimationUtils.setAnimationState(animal, ROAR, true));
                openMouth(scene, stopped, id);
                showCheeks(scene, id, suffix);
            }
        } finally {
            scene.discard(id);
        }
    }

    /** Runs the roar tick by tick until the game draws the lower jaw wide open. */
    private static void openMouth(StillAnimalScene scene, StoppedWorld stopped, UUID id) {
        PoseLog bones = scene.onClient(id, DinosaurBones::start);
        try {
            BonePose shut = drawnPose(scene, bones);
            double widest = 0;
            for (int tick = 0; tick < ROAR_TICKS; tick++) {
                stopped.step(1, id);
                BonePose now = drawnPose(scene, bones);
                double jaw = now.largestTurn(shut, JAW::equals).amount();
                widest = Math.max(widest, jaw);
                if (jaw >= OPEN_JAW_DEGREES) {
                    require(
                            scene.onClient(id, (_, animal) -> AnimalScene.clips(animal))
                                    .contains(ROAR),
                            "Something other than the roar opens the mouth");
                    GapParts.log(
                            "G5",
                            "the jaw is %.1f degrees open after %d ticks".formatted(jaw, tick + 1));
                    return;
                }
            }
            throw new IllegalStateException(
                    "The Velociraptor opens its mouth by %.1f degrees at the most in %d ticks: %s"
                            .formatted(
                                    widest,
                                    ROAR_TICKS,
                                    scene.onClient(
                                            id, (_, animal) -> AnimalScene.describe(animal))));
        } finally {
            scene.eggs.context.runOnClient(_ -> bones.stop());
        }
    }

    private static BonePose drawnPose(StillAnimalScene scene, PoseLog bones) {
        scene.eggs.context.runOnClient(_ -> bones.takeLast());
        scene.eggs.context.waitTick();
        return scene.eggs
                .context
                .computeOnClient(_ -> bones.takeLast())
                .orElseThrow(() -> new IllegalStateException("The game does not draw the animal"));
    }

    /** Turns the animal on both sides. Its body eases into the turn. */
    private static void turn(StillAnimalScene scene, UUID id, float yaw) {
        scene.eggs
                .world
                .getServer()
                .waitFor(
                        server -> turnOnce(EggScene.dinosaur(server.overworld(), id), yaw),
                        TURN_TIMEOUT_TICKS);
        scene.eggs.context.waitFor(
                client -> turnOnce(EggScene.dinosaur(client.level, id), yaw), TURN_TIMEOUT_TICKS);
    }

    private static boolean turnOnce(Dinosaur animal, float yaw) {
        boolean isTurned =
                Mth.degreesDifferenceAbs(animal.yBodyRot, yaw) < 0.5F
                        && Mth.degreesDifferenceAbs(animal.yBodyRotO, yaw) < 0.5F;
        animal.setYRot(yaw);
        animal.setYBodyRot(yaw);
        animal.setYHeadRot(yaw);
        return isTurned;
    }

    private static void showCheeks(StillAnimalScene scene, UUID id, String suffix) {
        DrawnFaces drawn = scene.onClient(id, DrawnFaces::ofDinosaur);
        List<Face> left = cheek(drawn, LEFT_CHEEK_U);
        List<Face> right = cheek(drawn, RIGHT_CHEEK_U);
        logLight("left cheek" + suffix, left);
        logLight("right cheek" + suffix, right);
        logLight("whole Velociraptor" + suffix, drawn.matching(_ -> true));
        Vec3 head = DrawnFaces.box(left).getCenter().lerp(DrawnFaces.box(right).getCenter(), 0.5);
        showCheek(scene, id, head, left, LEFT_CHEEK_U, "w34_g5_cheek_left" + suffix);
        showCheek(scene, id, head, right, RIGHT_CHEEK_U, "w34_g5_cheek_right" + suffix);
    }

    private static List<Face> cheek(DrawnFaces drawn, double leftU) {
        List<Face> found = drawn.matching(face -> isCheek(face, leftU));
        require(!found.isEmpty(), "The Velociraptor draws no cheek at " + leftU);
        return found;
    }

    private static boolean isCheek(Face face, double leftU) {
        return face.isInTexture(
                leftU / TEXTURE_SIDE,
                CHEEK_V / TEXTURE_SIDE,
                (leftU + CHEEK_U_SIZE) / TEXTURE_SIDE,
                (CHEEK_V + CHEEK_V_SIZE) / TEXTURE_SIDE);
    }

    private static void showCheek(
            StillAnimalScene scene,
            UUID id,
            Vec3 head,
            List<Face> cheek,
            double leftU,
            String name) {
        // From the side on which this cheek lies, a little from above.
        Vec3 out = DrawnFaces.box(cheek).getCenter().subtract(head);
        Vec3 side = new Vec3(out.x, 0, out.z).normalize().add(0, 0.1, 0);
        double size = 2 * HEAD_HALF_BLOCKS;
        scene.eggs.look(AABB.ofSize(head, size, size, size), side);
        Path file = scene.eggs.picture(name);
        BufferedImage picture = Pictures.read(file);
        List<Shade> shades =
                scene.onClient(
                        id,
                        (client, animal) ->
                                DrawnFaces.ofDinosaur(client, animal)
                                        .measure(client, picture, LEAST_PIXELS, ANY_SHARE));
        List<Shade> shown = shades.stream().filter(shade -> isCheek(shade.face(), leftU)).toList();
        int pixels = 0;
        for (Shade shade : shown) {
            pixels += shade.pixels();
            GapParts.log(
                    "G5",
                    "%s: the cheek has %.3f of the brightness of its texture, over %d pixels"
                            .formatted(name, shade.share(), shade.pixels()));
        }
        // The colour layers of the skin change the pixels too, so these numbers are a hint only.
        compare(name, shades);
        require(
                pixels >= LEAST_CHEEK_PIXELS,
                name + " shows only " + pixels + " pixels of the cheek; is the mouth open?");
    }

    // The measures.

    /** Logs the faces that the game lights as if they pointed somewhere else. */
    private static void logLight(String what, List<Face> faces) {
        int turned = 0;
        for (Face face : faces) {
            // A flat cube has thin faces with no area and no direction.
            if (face.normal().lengthSqr() > 0 && face.lightError() > LIGHT_ERROR_DEGREES) {
                turned++;
                if (turned <= MOST_LOG_LINES) {
                    GapParts.log(
                            "G5",
                            "FINDING %s: the face at %s points to %s and is lit as %s, %.1f degrees off"
                                    .formatted(
                                            what,
                                            text(face.centre()),
                                            text(face.normal()),
                                            text(face.light()),
                                            face.lightError()));
                }
            }
        }
        GapParts.log(
                "G5",
                "%s: %d of %d faces are lit as if they pointed elsewhere"
                        .formatted(what, turned, faces.size()));
    }

    /** Compares each face with the middle one of those that point the same way. */
    private static void compare(String name, List<Shade> shades) {
        require(!shades.isEmpty(), name + " shows no face that is large enough");
        List<Shade> left = withoutHidden(name, shades);
        int findings = 0;
        int directions = 0;
        while (!left.isEmpty()) {
            Vec3 direction = left.getFirst().towards();
            List<Shade> group =
                    left.stream()
                            .filter(shade ->
                                    degrees(shade.towards(), direction) <= SAME_DIRECTION_DEGREES)
                            .sorted(Comparator.comparingDouble(Shade::share))
                            .toList();
            left.removeAll(group);
            directions++;
            double middle = group.get(group.size() / 2).share();
            GapParts.log(
                    "G5",
                    "%s: %d faces to %s have %.3f to %.3f of their texture's brightness, middle %.3f"
                            .formatted(
                                    name,
                                    group.size(),
                                    text(direction),
                                    group.getFirst().share(),
                                    group.getLast().share(),
                                    middle));
            for (Shade shade : group) {
                double off = shade.share() / middle - 1;
                if (Math.abs(off) > FAR_OFF) {
                    findings++;
                    GapParts.log(
                            "G5",
                            "FINDING %s: the face at %s is %.0f %% %s than the others to %s, over %d pixels"
                                    .formatted(
                                            name,
                                            text(shade.face().centre()),
                                            Math.abs(off) * 100,
                                            off > 0 ? "brighter" : "darker",
                                            text(direction),
                                            shade.pixels()));
                }
            }
        }
        GapParts.log(
                "G5",
                "%s: %d of %d faces in %d directions are far brighter or darker than their neighbours"
                        .formatted(name, findings, shades.size(), directions));
    }

    /** Logs what lies in front of the faces; returns the faces that still show enough of them. */
    private static List<Shade> withoutHidden(String name, List<Shade> shades) {
        List<Shade> left = new ArrayList<>(shades);
        int covered = shades.stream().mapToInt(Shade::covered).sum();
        if (covered > 0) {
            GapParts.log(
                    "G5",
                    "%s: left out %d pixels of %d faces, far brighter than their texture: a wire"
                            .formatted(
                                    name,
                                    covered,
                                    shades.stream().filter(shade -> shade.covered() > 0).count()));
            left.removeIf(shade -> {
                boolean isHidden = Double.isNaN(shade.share());
                if (isHidden) {
                    GapParts.log(
                            "G5",
                            "FINDING %s: nearly all of the face at %s is so bright; look for a wire"
                                    .formatted(name, text(shade.face().centre())));
                }
                return isHidden;
            });
            require(!left.isEmpty(), name + ": something covers every face");
        }
        return left;
    }

    private static double degrees(Vec3 a, Vec3 b) {
        return Math.toDegrees(Math.acos(Math.clamp(a.dot(b), -1, 1)));
    }

    private static String text(Vec3 value) {
        return "(%.2f %.2f %.2f)".formatted(value.x, value.y, value.z);
    }
}
