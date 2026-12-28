package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.FROM_NORTH;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.SURFACE_IN_BLOCK;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.WEST;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove.Trigger;
import net.dumbcode.projectnublar.entity.dinosaur.animation.ReversedClip;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.TestInput;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How dinosaurs move (F2.1): four pictures of each move, for a person's eye. Each move runs in the
 * game, and the test waits for it on the client. There is no clip for a jump or for the climb onto
 * a bank: there the animal keeps the pose that the game has. A walk backward plays the walk clip
 * from its end.
 *
 * <ul>
 *   <li>{@code f21_jump_0} to {@code _3}: an adult Velociraptor jumps an oak fence, from right to
 *       left: it leaves the ground, rises, is over the fence, and stands behind it. No part of the
 *       legs goes through the fence.
 *   <li>{@code f21_reverse_0} to {@code _3}: an adult Triceratops at its feeder, which is on the
 *       right, walks backward to the left. Its head points to the feeder in all four. The game has
 *       one feeder, the carnivore feeder, and a plant eater eats from it too. It holds wheat here,
 *       but a full feeder has one texture, so the picture shows meat.
 *   <li>{@code f21_climb_0} to {@code _3}: an adult Tyrannosaurus floats in a pond, rises at the
 *       bank on the left with its body level, and stands on the bank.
 *   <li>{@code f21_turn_0} to {@code _3}: a Velociraptor hatchling, near the camera on the right,
 *       and an adult behind it look to the left and turn round to the right. The hatchling is round
 *       first.
 *   <li>{@code f21_chase_0} to {@code _3}: a hungry Velociraptor runs after a player who sprints: 9
 *       blocks behind, near, in its attack, and in the tick in which the bite hurts the player, who
 *       is red. The run looks like a run. In the last picture there is a gap between the snout and
 *       the player: a bite that has started lands up to 1 block beyond the reach of the animal
 *       ({@code BiteAttack.FOLLOW_THROUGH_BLOCKS}).
 *   <li>{@code f21_tired_<species>_side} and {@code _above}: a tired Velociraptor and a tired
 *       Tyrannosaurus lie on the bank that they swam to. The pictures show how much of each body
 *       lies over the water.
 * </ul>
 */
public final class MotionClientGameTest implements FabricClientGameTest {
    private static final double ROW = 12.5;
    private static final double TOUCH = 0.05;

    private static final int FENCE_X = 0;
    private static final int FENCE_FIRST_Z = 10;
    private static final int FENCE_LAST_Z = 26;
    private static final int JUMP_TICKS = 200;

    private static final BlockPos FEEDER = new BlockPos(60, GROUND_Y, 12);
    private static final double FEEDER_SIDE = FEEDER.getX() + 1;
    private static final int REVERSE_TICKS = 80;
    private static final int REVERSE_GAP_TICKS = 20;

    /** The front of the body is this far from the feeder, and must be this clear at the end. */
    private static final double FEEDER_GAP = 1;

    private static final double CLEAR_BLOCKS = 1.9;
    private static final double HALF_WIDTH = 0.725;
    private static final double LEAST_REVERSE_BLOCKS = 0.8;

    /**
     * The first and the last of the 54 ticks are too slow for a back step: about 17, worked out.
     */
    private static final int LEAST_WALK_TICKS = 30;

    private static final float SAME_DIRECTION_DEGREES = 15;

    private static final AABB POND = new AABB(120, GROUND_Y, 8, 132, GROUND_Y + 3, 17);
    private static final double POND_SURFACE = GROUND_Y + 2 + SURFACE_IN_BLOCK;
    private static final double BANK_TOP = GROUND_Y + 4;
    private static final double TYRANNOSAURUS_LINE = 2.0;
    private static final BlockPos ON_BANK = new BlockPos(138, GROUND_Y + 4, 12);

    /** The way to the bank is 2.6 blocks, at 0.022 blocks per tick. */
    private static final int CLIMB_TICKS = 300;

    /** It rises 3.1 blocks at 0.5 blocks per tick: 7 ticks. */
    private static final int LEAST_RISE_TICKS = 6;

    private static final int MOST_RISE_TICKS = 8;

    private static final double FLOAT_X = 128;
    private static final int KICK_TICKS = 40;

    private static final double CLEAR_OF_EDGE_BLOCKS = 2;

    private static final Vec3 HATCHLING = new Vec3(200.7, GROUND_Y, 9);
    private static final Vec3 ADULT = new Vec3(203.5, GROUND_Y, 20.5);
    private static final Vec3 TURN_EYE = new Vec3(201, GROUND_Y + 0.3, 7.5);
    private static final int TURN_WATCH_TICKS = 60;
    private static final float ROUND_DEGREES = 15;

    /** The young needs 18 ticks and the adult 28. With the adult's turn rate both need 28. */
    private static final int LEAST_TURN_GAP_TICKS = 5;

    private static final Vec3 PLAYER = new Vec3(400.5, GROUND_Y, 60.5);
    private static final double HEAD_START_BLOCKS = 14;
    private static final double IN_VIEW_BLOCKS = 9;
    private static final double NEAR_BLOCKS = 5;
    private static final int TARGET_TICKS = 400;
    private static final int CHASE_TICKS = 700;
    private static final int CHASE_FOV_DEGREES = 40;
    private static final double CHASE_CAMERA_BLOCKS = 6;

    /** The player looks half to the side of its way, so that the camera sees both bodies. */
    private static final float CHASE_YAW = -45;

    private static final float CHASE_PITCH = -8;

    /** A sprint is 0.28 blocks per tick. */
    private static final double SPRINT_STEP = 0.25;

    private static final int FULL_SPEED_TICKS = 10;
    private static final int ATTACK_CLIP_TICKS = 5;

    /** A bite hurts 20 ticks after its start. A second bite would come later than this. */
    private static final int BITE_TICKS = 25;

    private static final AABB TIRED_POND = new AABB(240, GROUND_Y, 8, 250, GROUND_Y + 3, 15);
    private static final double TIRED_SHARE = 0.1;
    private static final int REST_TICKS = 1_500;
    private static final int LIE_DOWN_TICKS = 60;

    private final List<IllegalStateException> failures = new ArrayList<>();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(MotionClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                play(scene, "the jump", MotionClientGameTest::aVelociraptorJumpsAFence);
                play(scene, "the reverse", MotionClientGameTest::aTriceratopsBacksFromItsFeeder);
                play(scene, "the climb", MotionClientGameTest::aTyrannosaurusClimbsOutOfAPond);
                play(scene, "the turn", MotionClientGameTest::theYoungTurnsFasterThanTheAdult);
                play(
                        scene,
                        "the rest of a Velociraptor",
                        MotionClientGameTest::aTiredVelociraptorLiesOnTheBank);
                play(
                        scene,
                        "the rest of a Tyrannosaurus",
                        MotionClientGameTest::aTiredTyrannosaurusLiesOnTheBank);
                play(
                        scene,
                        "the chase",
                        MotionClientGameTest::aHungryVelociraptorBitesAPlayerWhoSprints);
            }
            scene.saveNotes("f21_motion_notes");
        }
        if (!this.failures.isEmpty()) {
            IllegalStateException all =
                    new IllegalStateException(this.failures.size() + " of the moves failed");
            this.failures.forEach(all::addSuppressed);
            throw all;
        }
    }

    /** Plays one move. The others still run when it fails, and the test fails at its end. */
    private void play(AnimalScene scene, String name, Consumer<AnimalScene> move) {
        try {
            move.accept(scene);
        } catch (IllegalStateException | AssertionError failure) {
            // Fabric's waitFor ends with an AssertionError when its time is over.
            Constants.LOG.error("Failed in {}", name, failure);
            this.failures.add(new IllegalStateException("In " + name, failure));
        }
        scene.world
                .getServer()
                .runOnServer(server -> {
                    List<Entity> left = new ArrayList<>();
                    server.overworld().getAllEntities().forEach(left::add);
                    left.stream().filter(Dinosaur.class::isInstance).forEach(Entity::discard);
                });
    }

    // The jump.

    private static void aVelociraptorJumpsAFence(AnimalScene scene) {
        scene.fill(
                new BlockPos(FENCE_X, GROUND_Y, FENCE_FIRST_Z),
                new BlockPos(FENCE_X, GROUND_Y, FENCE_LAST_Z),
                Blocks.OAK_FENCE);
        // No way round the end that is near the camera. The camera does not see it.
        scene.fill(
                new BlockPos(FENCE_X, GROUND_Y, FENCE_FIRST_Z - 20),
                new BlockPos(FENCE_X, GROUND_Y + 4, FENCE_FIRST_Z - 1),
                Blocks.BARRIER);
        scene.look(new AABB(-5, GROUND_Y, ROW, 6, GROUND_Y + 4.5, ROW), new Vec3(-0.2, 0.1, -1));
        UUID id =
                scene.spawnWithNoWill(
                        EntityInit.VELOCIRAPTOR.get(), 1, new Vec3(-5.5, GROUND_Y, ROW), EAST);
        scene.context.waitTicks(10);
        scene.runOnServer(id, animal -> walkTo(animal, new BlockPos(FENCE_X + 6, GROUND_Y, 12)));

        scene.waitForClient(id, MotionClientGameTest::isInAir, JUMP_TICKS, "it jumps");
        require(scene.onClient(id, Dinosaur::getX) < FENCE_X, "It is behind the fence already");
        scene.capture("f21_jump_0", id);
        scene.context.waitTicks(3);
        scene.capture("f21_jump_1", id);
        require(scene.onClient(id, MotionClientGameTest::isInAir), "The jump is over at once");
        scene.context.waitTicks(3);
        scene.capture("f21_jump_2", id);
        scene.waitForClient(
                id,
                animal -> !isInAir(animal) && animal.getX() > FENCE_X + 1,
                JUMP_TICKS,
                "it stands behind the fence");
        scene.capture("f21_jump_3", id);
    }

    private static boolean isInAir(Dinosaur animal) {
        return animal.getY() > GROUND_Y + TOUCH;
    }

    private static void walkTo(Dinosaur animal, BlockPos goal) {
        Path path = animal.getNavigation().createPath(goal, 0);
        require(path != null && path.canReach(), "No way to " + goal + ": " + path);
        animal.getNavigation().moveTo(path, 1);
    }

    // The reverse.

    private static void aTriceratopsBacksFromItsFeeder(AnimalScene scene) {
        scene.look(new AABB(59, GROUND_Y, ROW, 70, GROUND_Y + 4, ROW), new Vec3(0.1, 0.1, -1));
        placeFeeder(scene);
        UUID id =
                scene.spawn(
                        EntityInit.TRICERATOPS.get(),
                        1,
                        new Vec3(FEEDER_SIDE + FEEDER_GAP + HALF_WIDTH, GROUND_Y, ROW),
                        WEST);
        scene.runOnServer(
                id,
                animal ->
                        require(
                                ReverseMove.tryStart(animal, Trigger.TIGHT_TURN, FEEDER),
                                "The reverse does not start"));
        scene.waitForClient(id, MotionClientGameTest::isReversing, REVERSE_TICKS, "it backs");
        double start = scene.onClient(id, Dinosaur::getX);
        float yaw = scene.onClient(id, animal -> animal.yBodyRot);
        scene.capture("f21_reverse_0", id);
        int ticks = 0;
        int walking = 0;
        double farthest = start;
        while (scene.onClient(id, MotionClientGameTest::isReversing)) {
            require(ticks < REVERSE_TICKS, "The reverse does not end");
            scene.context.waitTick();
            ticks++;
            walking +=
                    scene.onClient(id, AnimalScene::clips).contains(ReversedClip.WALK_BACK) ? 1 : 0;
            farthest = Math.max(farthest, scene.onClient(id, Dinosaur::getX));
            if (ticks == REVERSE_GAP_TICKS || ticks == 2 * REVERSE_GAP_TICKS) {
                scene.capture("f21_reverse_" + ticks / REVERSE_GAP_TICKS, id);
            }
        }
        scene.capture("f21_reverse_3", id);
        double backed = farthest - start;
        double clear = farthest - HALF_WIDTH - FEEDER_SIDE;
        scene.note(
                "  it backed %.2f blocks in %d ticks, its legs walk in %d of them, clear by %.2f"
                        .formatted(backed, ticks, walking, clear));
        require(backed >= LEAST_REVERSE_BLOCKS, "It backed only " + backed + " blocks");
        require(clear >= CLEAR_BLOCKS, "It is clear of its feeder by only " + clear + " blocks");
        require(walking >= LEAST_WALK_TICKS, "Its legs walk in only " + walking + " ticks");
        float turned = scene.onClient(id, animal -> Mth.degreesDifferenceAbs(animal.yBodyRot, yaw));
        require(turned < SAME_DIRECTION_DEGREES, "It turned by " + turned + " degrees");
    }

    private static void placeFeeder(AnimalScene scene) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    server.overworld()
                            .setBlockAndUpdate(
                                    FEEDER,
                                    BlockInit.CARNIVORE_FEEDER_ONE.get().defaultBlockState());
                    DinosaurFeederBlockEntity feeder =
                            (DinosaurFeederBlockEntity) server.overworld().getBlockEntity(FEEDER);
                    require(feeder.fill(new ItemStack(Items.WHEAT, 64)), "The feeder took no food");
                    feeder.dispenseFood();
                });
    }

    private static boolean isReversing(Dinosaur animal) {
        return animal.getEntityData().get(Dinosaur.REVERSING);
    }

    private static void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal) / 2);
        DinoNeedsUtils.updateHungryFlag(animal);
    }

    // The climb onto a bank.

    private static void aTyrannosaurusClimbsOutOfAPond(AnimalScene scene) {
        scene.look(new AABB(120, GROUND_Y, ROW, 141, BANK_TOP + 4.5, ROW), new Vec3(0, 0.05, -1));
        scene.buildPond(POND, 14, 1);
        double line = POND_SURFACE - TYRANNOSAURUS_LINE;
        Vec3 start = new Vec3(FLOAT_X, line, ROW);
        UUID id = scene.spawnWithNoWill(EntityInit.TYRANNOSAURUS_REX.get(), 1, start, EAST);
        scene.context.waitTicks(20);
        require(scene.onServer(id, Dinosaur::waterMode) == Mode.SWIM, "It does not swim");
        scene.capture("f21_climb_0", id);
        HeightWatch watch = new HeightWatch(id);
        ServerTickEvents.END_SERVER_TICK.register(watch::tick);
        scene.runOnServer(id, animal -> walkTo(animal, ON_BANK));

        scene.waitForClient(
                id, animal -> animal.getY() > line + 0.3, CLIMB_TICKS, "it rises at the bank");
        scene.capture("f21_climb_1", id);
        scene.context.waitTicks(4);
        scene.capture("f21_climb_2", id);
        for (int tick = 0; !scene.onServer(id, MotionClientGameTest::isOnBank); tick++) {
            require(
                    tick < KICK_TICKS,
                    "It does not stand on the bank: " + scene.onServer(id, AnimalScene::describe));
            scene.context.waitTick();
        }
        // Its path goes on, so for the picture it walks clear of the edge.
        scene.waitForClient(
                id,
                animal -> animal.getX() > POND.maxX + CLEAR_OF_EDGE_BLOCKS,
                CLIMB_TICKS,
                "it walks onto the bank");
        scene.capture("f21_climb_3", id);

        int riseTicks = scene.world.getServer().computeOnServer(_ -> watch.end(line, BANK_TOP));
        scene.note("  it rose to the height of the bank in " + riseTicks + " ticks");
        require(
                riseTicks >= LEAST_RISE_TICKS && riseTicks <= MOST_RISE_TICKS,
                "It rose to the bank in " + riseTicks + " ticks");
    }

    /** Whether it stands on the bank. Half of its body can still be over the water. */
    private static boolean isOnBank(Dinosaur animal) {
        return animal.waterMode() == Mode.LAND
                && animal.onGround()
                && Math.abs(animal.getY() - BANK_TOP) < TOUCH
                && animal.getBoundingBox().maxX > POND.maxX;
    }

    // The turn.

    private static void theYoungTurnsFasterThanTheAdult(AnimalScene scene) {
        scene.lookFrom(TURN_EYE, TURN_EYE.add(0, -0.03, 1));
        UUID young = scene.spawnWithNoWill(EntityInit.VELOCIRAPTOR.get(), 0, HATCHLING, EAST);
        UUID adult = scene.spawnWithNoWill(EntityInit.VELOCIRAPTOR.get(), 1, ADULT, EAST);
        scene.context.waitTicks(20);
        int youngTicks = -1;
        int adultTicks = -1;
        for (int tick = 0; tick < TURN_WATCH_TICKS; tick++) {
            if (youngTicks < 0 && isRound(scene, young)) {
                youngTicks = tick;
            }
            if (adultTicks < 0 && isRound(scene, adult)) {
                adultTicks = tick;
            }
            if (tick % 8 == 0 && tick <= 24) {
                scene.capture("f21_turn_" + tick / 8, young, adult);
            }
            goWest(scene, young, HATCHLING.x - 6);
            goWest(scene, adult, ADULT.x - 12);
            scene.context.waitTick();
        }
        scene.note("Half turn: young " + youngTicks + " ticks, adult " + adultTicks);
        require(
                youngTicks > 0 && adultTicks >= youngTicks + LEAST_TURN_GAP_TICKS,
                "The half turn took the young "
                        + youngTicks
                        + " ticks and the adult "
                        + adultTicks);
    }

    private static boolean isRound(AnimalScene scene, UUID id) {
        return scene.onClient(
                id, animal -> Mth.degreesDifferenceAbs(animal.yBodyRot, WEST) < ROUND_DEGREES);
    }

    private static void goWest(AnimalScene scene, UUID id, double x) {
        scene.runOnServer(
                id,
                animal ->
                        animal.getMoveControl()
                                .setWantedPosition(x, animal.getY(), animal.getZ(), 1));
    }

    // The rest at the edge of a bank.

    private static void aTiredVelociraptorLiesOnTheBank(AnimalScene scene) {
        scene.look(new AABB(244, GROUND_Y + 1, 11.5, 256, GROUND_Y + 6, 11.5), FROM_NORTH);
        scene.buildPond(TIRED_POND, 10, 0);
        Vec3 start = new Vec3(244.5, POND_SURFACE - 1.05, 11.5);
        swimsTiredToTheBank(scene, EntityInit.VELOCIRAPTOR.get(), start, TIRED_POND.maxX);
    }

    private static void aTiredTyrannosaurusLiesOnTheBank(AnimalScene scene) {
        scene.look(new AABB(120, GROUND_Y, ROW, 141, BANK_TOP + 4.5, ROW), FROM_NORTH);
        scene.buildPond(POND, 14, 1);
        Vec3 start = new Vec3(FLOAT_X, POND_SURFACE - TYRANNOSAURUS_LINE, ROW);
        swimsTiredToTheBank(scene, EntityInit.TYRANNOSAURUS_REX.get(), start, POND.maxX);
    }

    private static void swimsTiredToTheBank(
            AnimalScene scene, EntityType<? extends Dinosaur> type, Vec3 start, double edge) {
        UUID id = scene.spawn(type, 1, start, EAST);
        scene.runOnServer(
                id,
                animal ->
                        DinoNeedsUtils.setCurrentStamina(
                                animal,
                                (float) (TIRED_SHARE * DinoNeedsUtils.getMaxStamina(animal))));
        scene.waitForClient(
                id,
                animal -> animal.getEntityData().get(Dinosaur.IS_SWIMMING_STATE),
                LIE_DOWN_TICKS,
                "it swims");
        scene.waitForClient(id, Dinosaur::isResting, REST_TICKS, "it rests");
        scene.context.waitTicks(LIE_DOWN_TICKS);
        require(scene.onClient(id, Dinosaur::isResting), "It got up again");
        require(scene.onServer(id, Dinosaur::waterMode) == Mode.LAND, "It rests in the water");
        require(scene.onServer(id, Dinosaur::isWaterTired), "It did not go to the bank to rest");

        AABB body = scene.onClient(id, AnimalScene::modelBox);
        String name = "f21_tired_" + EntityType.getKey(type).getPath();
        scene.look(body, FROM_NORTH);
        scene.capture(name + "_side", id);
        scene.look(body, new Vec3(-0.7, 0.8, -1));
        scene.capture(name + "_above", id);
        scene.note(
                "  its middle lies %.3f blocks from the edge of the bank"
                        .formatted(scene.onClient(id, Dinosaur::getX) - edge));
    }

    // The chase.

    private static void aHungryVelociraptorBitesAPlayerWhoSprints(AnimalScene scene) {
        scene.lookFrom(PLAYER.add(0, 2, 0), PLAYER.add(10, 2, 0));
        scene.input.command(
                "tp @p %s %s %s %s %s"
                        .formatted(PLAYER.x, PLAYER.y, PLAYER.z, CHASE_YAW, CHASE_PITCH));
        scene.input.gameMode(GameType.SURVIVAL);
        scene.world
                .getServer()
                .runOnServer(_ ->
                        scene.input
                                .player()
                                .getAttribute(Attributes.CAMERA_DISTANCE)
                                .setBaseValue(CHASE_CAMERA_BLOCKS));
        scene.setView(CHASE_FOV_DEGREES, 0, true);
        // The camera must not roll when the bite lands.
        scene.context.runOnClient(client -> client.options.damageTiltStrength().set(0.0));
        setCamera(scene, CameraType.THIRD_PERSON_FRONT);
        UUID id =
                scene.spawn(
                        EntityInit.VELOCIRAPTOR.get(),
                        1,
                        PLAYER.subtract(HEAD_START_BLOCKS, 0, 0),
                        EAST);
        scene.runOnServer(id, MotionClientGameTest::makeHungry);
        TestInput keys = scene.context.getInput();
        try {
            scene.world
                    .getServer()
                    .waitFor(
                            server ->
                                    server.overworld().getEntity(id) instanceof Dinosaur hunter
                                            && hunter.getTarget() == scene.input.player(),
                            TARGET_TICKS);
            // Forward and left go half to the left of the view, so the player runs east.
            keys.holdKey(options -> options.keyUp);
            keys.holdKey(options -> options.keyLeft);
            keys.holdKey(options -> options.keySprint);
            pictureChase(scene, id);
        } finally {
            keys.releaseKey(options -> options.keySprint);
            keys.releaseKey(options -> options.keyLeft);
            keys.releaseKey(options -> options.keyUp);
            setCamera(scene, CameraType.FIRST_PERSON);
        }
    }

    private static void pictureChase(AnimalScene scene, UUID id) {
        scene.context.waitTicks(FULL_SPEED_TICKS);
        requireSprint(scene, "at the start of the chase");
        scene.waitForClient(
                id,
                hunter -> hunter.distanceTo(player()) < IN_VIEW_BLOCKS,
                CHASE_TICKS,
                "it comes nearer to the player who sprints");
        scene.capture("f21_chase_0", id);
        noteChase(scene, id);

        scene.waitForClient(
                id,
                hunter -> hunter.distanceTo(player()) < NEAR_BLOCKS,
                CHASE_TICKS,
                "it is near the player who sprints");
        requireSprint(scene, "when the hunter is near");
        require(scene.onClient(id, AnimalScene::clips).contains("run"), "No run clip in the chase");
        scene.capture("f21_chase_1", id);
        noteChase(scene, id);

        scene.waitForClient(id, Dinosaur::isAttacking, CHASE_TICKS, "it attacks");
        int ticks = 0;
        while (scene.context.computeOnClient(client -> client.player.hurtTime) == 0) {
            requireSprint(scene, "before the bite");
            require(ticks < BITE_TICKS, "The bite did not hurt the player in " + ticks + " ticks");
            if (ticks == ATTACK_CLIP_TICKS) {
                scene.capture("f21_chase_2", id);
                noteChase(scene, id);
            }
            scene.context.waitTick();
            ticks++;
        }
        scene.note("  the bite hurt the player " + ticks + " ticks after its start");
        scene.capture("f21_chase_3", id);
        noteChase(scene, id);
        require(
                scene.onServer(id, hunter -> scene.input.player().getLastHurtByMob() == hunter),
                "Something other than the hunter hurt the player");
    }

    private static LocalPlayer player() {
        return Minecraft.getInstance().player;
    }

    private static void noteChase(AnimalScene scene, UUID id) {
        scene.note(
                scene.onClient(
                        id,
                        hunter ->
                                "  the player at %.2f, %.2f blocks away, sprints %s, health %.1f"
                                        .formatted(
                                                player().getX(),
                                                hunter.distanceTo(player()),
                                                player().isSprinting(),
                                                player().getHealth())));
    }

    private static void requireSprint(AnimalScene scene, String when) {
        scene.context.runOnClient(client -> {
            double step = client.player.getX() - client.player.xo;
            require(
                    client.player.isSprinting() && step > SPRINT_STEP,
                    "The player does not sprint " + when + ": " + step + " blocks in a tick");
        });
    }

    private static void setCamera(AnimalScene scene, CameraType type) {
        scene.context.runOnClient(client -> client.options.setCameraType(type));
        scene.context.waitTick();
    }

    /**
     * The height of an animal after each tick of the server. The test thread cannot count these
     * ticks: the server goes on while a picture is drawn. Server thread only.
     */
    private static final class HeightWatch {
        private final UUID id;
        private final List<Double> heights = new ArrayList<>();

        /** Fabric keeps a listener for the whole run. After the end it does nothing. */
        private boolean isOver;

        HeightWatch(UUID id) {
            this.id = id;
        }

        void tick(MinecraftServer server) {
            if (!this.isOver && server.overworld().getEntity(this.id) instanceof Dinosaur animal) {
                this.heights.add(animal.getY());
            }
        }

        /**
         * Ends the watch and returns the ticks from the last one at {@code low} to {@code high}.
         */
        int end(double low, double high) {
            this.isOver = true;
            int start = 0;
            for (int tick = 0; tick < this.heights.size(); tick++) {
                double height = this.heights.get(tick);
                if (height < low + TOUCH) {
                    start = tick;
                } else if (height > high - TOUCH) {
                    return tick - start;
                }
            }
            throw new IllegalStateException("It never rose from " + low + " to " + high);
        }
    }
}
