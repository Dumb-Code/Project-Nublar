package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F2.1A scene 1: the animals grow, and the drawn model and the hitbox grow together. The animals
 * stand still, side-on, on a light blue floor at noon. White lines are the hitbox, a red line is
 * the height of the eyes and a blue arrow is the look. Each animal plays only its main idle clip,
 * with the head up. Its round shadow, as vanilla draws one, has the radius of its species times its
 * size, in both size modes.
 *
 * <ul>
 *   <li>{@code growth_rex_on_0}: a Tyrannosaurus hatchling, and right beside its tail a much
 *       smaller Velociraptor. Each stands on the floor, and the top of its hitbox is at the top of
 *       its head or back.
 *   <li>{@code growth_rex_on_25}, {@code _50}, {@code _100}: the same Tyrannosaurus at a quarter
 *       and a half of its growth and as an adult. The hitbox ends at the top of the model in each.
 *   <li>{@code growth_rex_off_0} to {@code _100}: the same with the other size mode. Its hitbox is
 *       narrower and ends at three quarters of the model's height, in all four alike.
 *   <li>{@code growth_step_before} and {@code growth_step_after}: one step of the growth lies
 *       between them. The two animals have the same pose, and the same size to the eye.
 *   <li>{@code growth_roof_full}: a Triceratops under a stone roof two blocks above the floor. Its
 *       hitbox ends just under the roof, and no part of its back or frill is in the stone.
 *   <li>{@code growth_roof_gone_part}: no roof; the same animal is larger than before.
 *   <li>{@code growth_roof_gone_adult}: the same animal, adult: half as high again as under the
 *       roof.
 *   <li>{@code growth_family_<species>}: from the left a newborn, a half-grown animal and an adult
 *       of the species, apart from each other, all on the floor and with the same shape. The
 *       half-grown one is a little more than half as high as the adult, the newborn a twelfth.
 * </ul>
 */
public final class GrowthClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1600, 700, 2);

    private static final double SIZE_TOLERANCE = 0.02;

    /** 45 days: the ticks in which a Tyrannosaurus grows up. */
    private static final long REX_GROWTH_TICKS = 1_080_000;

    /** The size against an adult at the growth of 0, a quarter, a half and 1. */
    private static final Map<Integer, Double> SIZES =
            Map.of(0, 0.08, 25, 0.32, 50, 0.54667, 100, 1.0);

    /** The hitbox of an adult Tyrannosaurus and of a Velociraptor with the size mode off. */
    private static final double REX_BOX_MODE_OFF = 3.0;

    private static final double RAPTOR_BOX_MODE_OFF = 0.6;

    /** A Velociraptor hatchling of half the size: a twelfth and a half of 0.5. */
    private static final double SMALL_RATIO = 0.04;

    private static final int PASS_TICKS = 8;

    /** Two turns of the main idle clip of the Tyrannosaurus. */
    private static final int POSE_TICKS = 142;

    /** Two poses that look the same: the corners of the model are this near in the mean. */
    private static final double SAME_POSE_BLOCKS = 0.012;

    /** Moves a Tyrannosaurus on by a little more than one size step of 0.01 blocks. */
    private static final long ONE_STEP_TICKS = 3_000;

    private static final double ONE_STEP_BLOCKS = 0.01;

    /** Moves a Tyrannosaurus on by 0.09 blocks in each growth pass. */
    private static final long FAST_TICKS = 27_000;

    private static final double FAST_BLOCKS = 0.0907;
    private static final int FAST_PASSES = 24;

    private static final int ROOF_BLOCKS = 2;
    private static final int ROOF_RADIUS = 3;

    /** What a held Triceratops grows by in one pass: a fiftieth of 3 blocks. */
    private static final double HELD_STEP_BLOCKS = 0.06;

    /** From 2 blocks to 3 in steps of 0.06 the growth takes 17 passes, 136 ticks. */
    private static final int CATCH_UP_TICKS = 150;

    private static final double GAP_SHARE = 0.12;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.eggs.narrowView();
                    Restore _ = scene.noHud()) {
                Sizes sizes = new Sizes(scene);
                try (Restore _ = scene.hitboxes()) {
                    growUp(scene, sizes, true);
                    growUp(scene, sizes, false);
                    oneStep(scene, sizes);
                    fastGrowth(scene, sizes);
                    lowRoof(scene, sizes);
                }
                for (Body body : Body.values()) {
                    family(scene, sizes, body);
                }
            }
            scene.report();
        }
    }

    /** From hatchling to adult in one size mode, with a very small Velociraptor at its side. */
    private static void growUp(StillAnimalScene scene, Sizes sizes, boolean isScaleModeOn) {
        String mode = isScaleModeOn ? "on" : "off";
        Body rexBody = Body.TYRANNOSAURUS;
        Body raptorBody = Body.VELOCIRAPTOR;
        double rexBox = isScaleModeOn ? rexBody.boxHeight : REX_BOX_MODE_OFF;
        double raptorBox = isScaleModeOn ? raptorBody.boxHeight : RAPTOR_BOX_MODE_OFF;
        Vec3 beside = StillAnimalScene.SPOT.add(0.75, 0, 0);

        boolean before = scene.setScaleMode(isScaleModeOn);
        UUID rex;
        UUID small;
        try {
            rex = scene.spawn(rexBody, 0, StillAnimalScene.SPOT);
            small = scene.spawn(raptorBody, StillAnimalScene.sized(raptorBody, 0.5), 0, beside);
        } finally {
            scene.setScaleMode(before);
        }
        sizes.check(small, raptorBody, SMALL_RATIO, raptorBox, "small hatchling, mode " + mode);
        AABB both =
                rexBody.sideView(StillAnimalScene.SPOT, SIZES.get(0))
                        .minmax(raptorBody.sideView(beside, SMALL_RATIO));

        int age = 0;
        for (int percent : new int[] {0, 25, 50, 100}) {
            if (percent > 0) {
                long ticks = REX_GROWTH_TICKS / 100 * (percent - age);
                scene.change(rex, animal -> animal.shiftBirthStamp(ticks));
                age = percent;
            }
            double ratio = SIZES.get(percent);
            sizes.check(rex, rexBody, ratio, rexBox, "Tyrannosaurus " + percent + " % " + mode);
            scene.look(percent == 0 ? both : rexBody.sideView(StillAnimalScene.SPOT, ratio));
            scene.picture("growth_rex_" + mode + "_" + percent);
            if (percent == 0) {
                // The body of the large one would push it away.
                scene.discard(small);
            }
        }
        scene.eggs.clear();
    }

    /** One step of the growth is too small to see. */
    private static void oneStep(StillAnimalScene scene, Sizes sizes) {
        Body body = Body.TYRANNOSAURUS;
        UUID rex = scene.spawn(body, 0.3, StillAnimalScene.SPOT);
        scene.look(body.sideView(StillAnimalScene.SPOT, 0.37));
        double before = sizes.drawnHeight(rex, body);
        DrawnAnimal pose = drawn(scene, rex);
        scene.picture("growth_step_before");
        scene.change(rex, animal -> animal.shiftBirthStamp(ONE_STEP_TICKS));
        scene.eggs.context.waitTicks(PASS_TICKS);
        double after = sizes.drawnHeight(rex, body);
        awaitPose(scene, rex, pose);
        scene.picture("growth_step_after");
        double step = after - before;
        scene.check(
                step > 0.5 * ONE_STEP_BLOCKS && step < 1.5 * ONE_STEP_BLOCKS,
                "The model grew by " + step + " blocks in one step, not by 0.01");
        scene.eggs.clear();
    }

    private static DrawnAnimal drawn(StillAnimalScene scene, UUID id) {
        return scene.onClient(id, DrawnAnimal::of);
    }

    /** Waits until the idle clip has the animal in a pose again. */
    private static void awaitPose(StillAnimalScene scene, UUID id, DrawnAnimal pose) {
        double nearest = Double.POSITIVE_INFINITY;
        for (int tick = 0; tick < POSE_TICKS; tick++) {
            double off = drawn(scene, id).mean(pose);
            if (off < SAME_POSE_BLOCKS) {
                return;
            }
            nearest = Math.min(nearest, off);
            scene.eggs.context.waitTick();
        }
        throw new IllegalStateException("The pose came back only to " + nearest + " blocks");
    }

    /** A growth 3,000 times as fast as in the game: the box never lags the model by two ticks. */
    private static void fastGrowth(StillAnimalScene scene, Sizes sizes) {
        Body body = Body.TYRANNOSAURUS;
        UUID rex = scene.spawn(body, 0.3, StillAnimalScene.SPOT);
        double first = sizes.drawnHeight(rex, body);
        double last = first;
        boolean wasRight = true;
        for (int tick = 0; tick < FAST_PASSES * PASS_TICKS; tick++) {
            if (tick % PASS_TICKS == 0) {
                scene.change(rex, animal -> animal.shiftBirthStamp(FAST_TICKS));
            }
            scene.eggs.context.waitTick();
            double drawn = sizes.drawnHeight(rex, body);
            double box = scene.onClient(rex, (client, animal) -> (double) animal.getBbHeight());
            double share = body.modelTop / body.boxHeight;
            boolean isRight = Math.abs(drawn / (box * share) - 1) < SIZE_TOLERANCE;
            // The client takes a new size into the box in the tick after it drew the model with it.
            scene.check(
                    isRight || wasRight,
                    "In tick " + tick + " the model is " + drawn + " high and the box " + box);
            double step = drawn - last;
            // Two passes can reach the client in one of its ticks.
            scene.check(
                    step > -0.001 && step < 2.1 * FAST_BLOCKS,
                    "In tick " + tick + " the model grows by " + step + " blocks");
            wasRight = isRight;
            last = drawn;
        }
        require(last > first + 1.5, "The model grew only from " + first + " to " + last);
        scene.eggs.clear();
    }

    /** A Triceratops that is as old as an adult fills its low room, and grows on without it. */
    private static void lowRoof(StillAnimalScene scene, Sizes sizes) {
        Body body = Body.TRICERATOPS;
        setRoof(scene, Blocks.SMOOTH_STONE);
        UUID animal = scene.spawn(body, 0, StillAnimalScene.SPOT);
        scene.change(animal, young -> young.setGrowthFraction(1));
        double held = awaitStill(scene, animal);
        scene.check(
                held > ROOF_BLOCKS - 1.1 * HELD_STEP_BLOCKS && held <= ROOF_BLOCKS,
                "Under a roof of 2 blocks the hitbox is " + held + " blocks high");
        double drawnHeld = sizes.drawnHeight(animal, body);
        scene.check(drawnHeld <= ROOF_BLOCKS, "The model is " + drawnHeld + " high under the roof");
        scene.lookLevel(body.sideView(StillAnimalScene.SPOT, 1));
        scene.picture("growth_roof_full");

        setRoof(scene, Blocks.AIR);
        double last = drawnHeld;
        boolean isShown = false;
        int tick = 0;
        while (last < body.modelTop - 0.001 && tick < 2 * CATCH_UP_TICKS) {
            scene.eggs.context.waitTick();
            tick++;
            double drawn = sizes.drawnHeight(animal, body);
            scene.check(
                    drawn - last > -0.001 && drawn - last < 1.1 * HELD_STEP_BLOCKS,
                    "With no roof the model grows by " + (drawn - last) + " in tick " + tick);
            last = drawn;
            if (!isShown && drawn > 2.4) {
                scene.picture("growth_roof_gone_part");
                isShown = true;
            }
        }
        require(isShown, "The Triceratops stayed at " + last + " blocks with no roof");
        Constants.LOG.info("Playtest: the Triceratops caught up in {} ticks", tick);
        scene.check(tick <= CATCH_UP_TICKS, "It took " + tick + " ticks to catch up");
        sizes.check(animal, body, 1, body.boxHeight, "Triceratops with no roof");
        scene.picture("growth_roof_gone_adult");
        scene.eggs.clear();
    }

    private static void setRoof(StillAnimalScene scene, Block block) {
        BlockPos middle = BlockPos.containing(StillAnimalScene.SPOT).above(ROOF_BLOCKS);
        scene.change(level -> {
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            middle.offset(-ROOF_RADIUS, 0, -ROOF_RADIUS),
                            middle.offset(ROOF_RADIUS, 0, ROOF_RADIUS))) {
                level.setBlockAndUpdate(pos, block.defaultBlockState());
            }
        });
        scene.eggs.context.waitFor(client -> client.level.getBlockState(middle).is(block));
    }

    /** Waits until the animal's hitbox did not grow for three passes; returns its height. */
    private static double awaitStill(StillAnimalScene scene, UUID id) {
        double height = 0;
        int stillTicks = 0;
        for (int tick = 0; tick < 3 * CATCH_UP_TICKS && stillTicks < 3 * PASS_TICKS; tick++) {
            scene.eggs.context.waitTick();
            double now = scene.onClient(id, (client, animal) -> (double) animal.getBbHeight());
            stillTicks = now == height ? stillTicks + 1 : 0;
            height = now;
        }
        require(stillTicks >= 3 * PASS_TICKS, "The animal under the roof never stopped growing");
        return height;
    }

    /** One picture of a species with its newborn, its half-grown and its adult animal. */
    private static void family(StillAnimalScene scene, Sizes sizes, Body body) {
        double gap = GAP_SHARE * body.reach;
        double half = SIZES.get(50);
        double newborn = SIZES.get(0);
        Vec3 adultAt = StillAnimalScene.SPOT;
        // The camera looks south, so east is on the left.
        Vec3 halfAt = adultAt.add(body.reach * (1 + half) + gap, 0, 0);
        Vec3 newbornAt = halfAt.add(body.reach * (half + newborn) + gap, 0, 0);

        UUID adult = scene.spawn(body, 1, adultAt);
        UUID young = scene.spawn(body, 0.5, halfAt);
        UUID baby = scene.spawn(body, 0, newbornAt);
        sizes.check(adult, body, 1, body.boxHeight, body + " adult");
        sizes.check(young, body, half, body.boxHeight, body + " half-grown");
        sizes.check(baby, body, newborn, body.boxHeight, body + " newborn");

        String picture = "growth_family_" + body.name().toLowerCase(Locale.ROOT);
        scene.look(
                body.sideView(adultAt, 1)
                        .minmax(body.sideView(halfAt, half))
                        .minmax(body.sideView(newbornAt, newborn)));
        for (UUID id : new UUID[] {adult, young, baby}) {
            ClientGameTestScreenshots.requireEntityInView(scene.eggs.context, id, picture);
        }
        scene.picture(picture);
        scene.eggs.clear();
    }

    /**
     * Measures the drawn models against one adult of the species in its rest pose, whose height the
     * test knows. An animal in the world plays an idle clip, which moves its head, so its highest
     * point is no measure of its size.
     */
    private static final class Sizes {
        private final StillAnimalScene scene;
        private final Map<Body, DrawnAnimal> adults = new EnumMap<>(Body.class);

        Sizes(StillAnimalScene scene) {
            this.scene = scene;
        }

        /** Returns the height that the drawn model of the client's animal has in its rest pose. */
        double drawnHeight(UUID id, Body body) {
            DrawnAnimal adult = this.adults.computeIfAbsent(body, this::adult);
            return this.scene.onClient(
                    id,
                    (client, animal) ->
                            DrawnAnimal.of(client, animal).sizeAgainst(adult) * body.modelTop);
        }

        private DrawnAnimal adult(Body body) {
            return this.scene.eggs.context.computeOnClient(client -> {
                Dinosaur display =
                        StillAnimalScene.display(
                                client, body, DefaultBase.cleanGenome(body.type()));
                DrawnAnimal drawn = DrawnAnimal.of(client, display, 0);
                double top = drawn.top();
                Constants.LOG.info("Playtest: an adult {} is drawn {} high", body, top);
                require(
                        Math.abs(top / body.modelTop - 1) < SIZE_TOLERANCE,
                        "An adult " + body + " is drawn " + top + ", not " + body.modelTop);
                return drawn;
            });
        }

        /** Checks the hitbox and the drawn model of an animal of a size ratio. */
        void check(UUID id, Body body, double ratio, double adultBox, String who) {
            this.scene.awaitHeight(id, ratio * adultBox);
            double box = this.scene.onClient(id, (client, animal) -> (double) animal.getBbHeight());
            double drawn = drawnHeight(id, body);
            double expected = box * body.modelTop / adultBox;
            Constants.LOG.info("Playtest: {}: box {}, model {}", who, box, drawn);
            this.scene.check(
                    Math.abs(drawn / expected - 1) < SIZE_TOLERANCE,
                    who + ": the box is " + box + " and the model " + drawn + ", not " + expected);
            checkStance(id, body, ratio, who);
            checkShadow(id, body, ratio, who);
        }

        private void checkShadow(UUID id, Body body, double ratio, String who) {
            double radius =
                    this.scene.onClient(
                            id,
                            (client, animal) ->
                                    (double)
                                            client.getEntityRenderDispatcher()
                                                    .extractEntity(animal, 1)
                                                    .shadowRadius);
            double expected = body.shadowRadius * ratio;
            this.scene.check(
                    Math.abs(radius / expected - 1) < SIZE_TOLERANCE,
                    who + ": the radius of the shadow is " + radius + ", not " + expected);
        }

        /** The animal stands on the floor with its head up: its model ends at both. */
        private void checkStance(UUID id, Body body, double ratio, String who) {
            double height = body.modelTop * ratio;
            AABB model = drawn(this.scene, id).box(Vec3.ZERO);
            Constants.LOG.info(
                    "Playtest: {}: from {} to {}, not {}", who, model.minY, model.maxY, height);
            this.scene.check(
                    Math.abs(model.minY) < body.idleFeet * height
                            && Math.abs(model.maxY - height) < body.idleHead * height,
                    who
                            + ": the model goes from "
                            + model.minY
                            + " to "
                            + model.maxY
                            + " blocks above the floor, not from 0 to "
                            + height);
        }
    }
}
