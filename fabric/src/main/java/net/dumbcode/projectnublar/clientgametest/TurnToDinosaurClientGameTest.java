package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animation.AnimationController;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.AnimationChoice;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * What a player sees who looks away from an animal and turns back to it, when the animal did
 * something behind the player's back. It needs no other mod: a run with Project Nublar alone is the
 * reference, and a run beside Entity Culling, which leaves out most of the client's tick of an
 * animal out of view, is the question. The cow shows how far plain Minecraft goes wrong. The scene
 * measures and has no limit: it fails only when it did not play what it says.
 *
 * <p>In each case the player first sees the animal stand, from ten blocks in the north, and turns
 * away by half a circle. Then the animal acts. Then the player turns back between two ticks. The
 * animals have no will of their own. They move through their own move control, as in play; the
 * server's flags of the sitting and the resting animal are set by the test, in the order and with
 * the times of the behaviour {@code Rest}.
 *
 * <p>From the turn on the world runs one tick at a time, because a picture takes ticks. Each line
 * of the log is {@code turn_to | animal | case | tick | bodyYawDiff | posDiff | clip | expected}:
 *
 * <ul>
 *   <li>tick 0 is the first frame after the turn, before any tick;
 *   <li>{@code bodyYawDiff} is the client's body yaw less the server's, in degrees;
 *   <li>{@code posDiff} is the distance between the two animals, in blocks. An animal that moves
 *       has some in plain Minecraft too, because a client follows a few ticks behind;
 *   <li>{@code clip} names the clips that play on the client, with {@code (blend)} while a
 *       controller still goes over from another pose;
 *   <li>{@code expected} is the clip for the state of the server's animal. A cow has no clips.
 * </ul>
 *
 * <p>After a turn the player goes on looking for 20 seconds, with lines and pictures at the ticks
 * 100, 200 and 400. Then the animal walks on the way it looks, and one line with the case {@code
 * walk_on} has the ticks until the client's body is right.
 *
 * <p>The pictures {@code turn_to_<animal>_<case>_<tick>}, for the animals {@code
 * tyrannosaurus_rex}, {@code velociraptor} and {@code cow} and the ticks 0, 1, 2, 3, 5, 10 and 20.
 * The camera looks to the south, so the east is at the left. A right picture shows the same in all:
 *
 * <ul>
 *   <li>{@code turn}: the animal stands still, seen from its side and a little from behind, with
 *       its head to the right. It does not turn while the player looks.
 *   <li>{@code gait}: the animal runs to the left with its head to the left, and its legs run.
 *   <li>{@code rest}: the dinosaur lies on the ground with its head to the left. It does not lie
 *       down while the player looks.
 *   <li>{@code turn_rest}: the dinosaur turned and then lay down, so it rests with its head to the
 *       right.
 * </ul>
 */
public final class TurnToDinosaurClientGameTest implements FabricClientGameTest {
    private static final String CULLING_MOD = "entityculling";
    private static final Vec3 START = new Vec3(0.5, AnimalScene.GROUND_Y, 0.5);

    /** From the feet of the animal to the eyes of a standing player ten blocks in the north. */
    private static final Vec3 TO_EYES = new Vec3(0, 1.62, -10);

    private static final Vec3 SOUTH = new Vec3(0, 0, 10);
    private static final int VIEW_DEGREES = 70;
    private static final double HALF_CIRCLE = 180;

    /** {@code Entity.turn} takes the way of the mouse, not degrees. */
    private static final double DEGREES_PER_TURN = 0.15;

    /** More than the longest part of an animal outside its hitbox and vanilla's margin. */
    private static final double OUT_OF_VIEW_BLOCKS = 4;

    private static final int SEEN_TICKS = 40;
    private static final int AWAY_TICKS = 5;

    /** Two seconds. */
    private static final int SETTLED_TICKS = 40;

    /** The turn of the animal goes on to this yaw: 150 degrees from the east through the south. */
    private static final float TURNED_YAW = AnimalScene.EAST + 150;

    private static final float TURNED_DEGREES = 1;
    private static final float SETTLED_DEGREES = 10;
    private static final int TURN_TIMEOUT_TICKS = 200;
    private static final double GOAL_BLOCKS = 20;

    private static final int RUN_TICKS = 40;

    /** The ticks of the run between the last move of the camera and the turn to the animal. */
    private static final int APPROACH_TICKS = 10;

    /** The least way of a run in a tick; a Tyrannosaurus runs 0.325 blocks. */
    private static final double RUN_BLOCKS = 0.2;

    /** Vanilla's modifier of a cow that flees. */
    private static final double COW_RUN = 2;

    /** How long {@code Rest} lets an animal sit before it rests. */
    private static final int SIT_TICKS = 69;

    private static final int LAST_TICK = 20;
    private static final List<Integer> LATER_TICKS = List.of(100, 200, 400);
    private static final int WALK_TIMEOUT_TICKS = 100;
    private static final Set<Integer> PICTURES = Set.of(0, 1, 2, 3, 5, 10, LAST_TICK, 100, 400);
    private static final String NO_CLIP = "-";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        Constants.LOG.info(
                "turn_to | group {} | Entity Culling {}",
                OtherModsRig.groupName(),
                FabricLoader.getInstance()
                        .getModContainer(CULLING_MOD)
                        .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                        .orElse("is not there"));
        GapParts parts = new GapParts("The turn to an animal");
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                // The restore puts the player's own view back.
                scene.setView(VIEW_DEGREES, 0, true);
                for (EntityType<?> type :
                        List.of(
                                EntityInit.TYRANNOSAURUS_REX.get(),
                                EntityInit.VELOCIRAPTOR.get(),
                                EntityTypes.COW)) {
                    for (Act act : Act.values()) {
                        if (!act.isRest() || isDinosaur(type)) {
                            parts.run(
                                    "turn_to " + Look.name(type, act),
                                    () -> play(scene, type, act));
                        }
                    }
                }
            }
        }
        parts.finish();
    }

    private static void play(AnimalScene scene, EntityType<?> type, Act act) {
        try (Look look = new Look(scene, type, act)) {
            look.play();
        }
    }

    private static boolean isDinosaur(EntityType<?> type) {
        return EntityInit.dinosaurTypes().contains(type);
    }

    /** What the animal does behind the player's back. */
    private enum Act {
        /** It walks round until it looks another way, and stands. */
        TURN(AnimationChoice.IDLE),
        /** It runs to the east, and goes on when the player looks. */
        GAIT(AnimationChoice.RUN),
        /** It sits down and rests. */
        REST(AnimationChoice.REST),
        /** It walks round until it looks another way, sits down and rests. */
        TURN_REST(AnimationChoice.REST);

        private final AnimationChoice clip;

        Act(AnimationChoice clip) {
            this.clip = clip;
        }

        private boolean isRest() {
            return this == REST || this == TURN_REST;
        }

        private boolean isTurn() {
            return this == TURN || this == TURN_REST;
        }

        private String label() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** One animal in one case. */
    private static final class Look implements AutoCloseable {
        private final AnimalScene scene;
        private final EntityType<?> type;
        private final Act act;
        private final String animal;
        private final String name;
        private final UUID id;

        Look(AnimalScene scene, EntityType<?> type, Act act) {
            this.scene = scene;
            this.type = type;
            this.act = act;
            this.animal = ClipChangesClientGameTest.name(type);
            this.name = name(type, act);
            this.id = spawn();
        }

        static String name(EntityType<?> type, Act act) {
            return ClipChangesClientGameTest.name(type) + "_" + act.label();
        }

        @SuppressWarnings("unchecked")
        private UUID spawn() {
            if (isDinosaur(this.type)) {
                // Each type in that list is one of a dinosaur.
                return this.scene.spawnWithNoWill(
                        (EntityType<? extends Dinosaur>) this.type, 1, START, AnimalScene.EAST);
            }
            UUID cow =
                    this.scene
                            .world
                            .getServer()
                            .computeOnServer(server -> {
                                Mob mob =
                                        OtherModsAnimals.add(server.overworld(), this.type, START);
                                mob.removeFreeWill();
                                return mob.getUUID();
                            });
            this.scene.context.waitFor(client -> client.level.getEntity(cow) instanceof Mob);
            return cow;
        }

        void play() {
            if (isDinosaur(this.type)) {
                this.scene.keepMainIdle(this.id);
            }
            this.scene.lookFrom(START.add(TO_EYES), START.add(TO_EYES).add(SOUTH));
            this.scene.context.waitTicks(SEEN_TICKS);
            requireInView();
            turnCamera();
            this.scene.context.waitTicks(AWAY_TICKS);
            requireOutOfView();

            act();
            try (StoppedWorld stopped = new StoppedWorld(this.scene.context, this.scene.world)) {
                approach(stopped);
                requireOutOfView();
                requireActed("before the turn");
                turnCamera();
                // The world stands still. The game only has to draw a frame of the new view.
                this.scene.context.waitTicks(2);
                requireInView();
                look(0);
                for (int tick = 1; tick <= LAST_TICK; tick++) {
                    step(stopped);
                    look(tick);
                }
                requireActed("at the end");
                requireInView();
            }
            if (this.act.isTurn()) {
                keepLooking();
            }
            if (this.act == Act.TURN) {
                walkOn();
            }
        }

        /** The world runs again, and the player goes on looking at the animal, which stays. */
        private void keepLooking() {
            int now = LAST_TICK;
            for (int tick : LATER_TICKS) {
                this.scene.context.waitTicks(tick - now);
                look(tick);
                now = tick;
            }
        }

        /** The animal walks on the way it looks until the client's body is right too. */
        private void walkOn() {
            int tick = 0;
            while (Math.abs(bodyYawDiff()) > SETTLED_DEGREES && tick < WALK_TIMEOUT_TICKS) {
                ask(TURNED_YAW, 1);
                this.scene.context.waitTick();
                tick++;
            }
            Constants.LOG.info(
                    "turn_to | %s | walk_on | %d | %.1f"
                            .formatted(this.animal, tick, bodyYawDiff()));
        }

        /** Returns the client's body yaw less the server's, in degrees. */
        private float bodyYawDiff() {
            float bodyYaw = onServer(mob -> mob.yBodyRot);
            return onClient((_, mob) -> Mth.wrapDegrees(mob.yBodyRot - bodyYaw));
        }

        /** Takes the animal out of the world. */
        @Override
        public void close() {
            onServer(mob -> {
                mob.discard();
                return null;
            });
            this.scene.context.waitFor(client -> client.level.getEntity(this.id) == null);
        }

        // What the animal does.

        private void act() {
            switch (this.act) {
                case TURN -> turnRound();
                case GAIT -> {
                    for (int tick = 0; tick < RUN_TICKS; tick++) {
                        askToRun();
                        this.scene.context.waitTick();
                    }
                }
                case REST -> lieDown();
                case TURN_REST -> {
                    turnRound();
                    lieDown();
                }
            }
        }

        private void lieDown() {
            setState("sit", true);
            this.scene.context.waitTicks(SIT_TICKS);
            setState("sit", false);
            setState("rest", true);
            this.scene.context.waitTicks(SETTLED_TICKS);
        }

        private void turnRound() {
            // The body follows the yaw while the animal walks, so it goes on until both are there.
            for (int tick = 0;
                    turnLeft(Mob::getYRot) > TURNED_DEGREES
                            || turnLeft(mob -> mob.yBodyRot) > TURNED_DEGREES;
                    tick++) {
                require(tick < TURN_TIMEOUT_TICKS, "The animal does not turn: " + describe());
                ask(TURNED_YAW, 1);
                this.scene.context.waitTick();
            }
            this.scene.context.waitTicks(SETTLED_TICKS);
        }

        /** Returns how far a yaw of the server's animal is from the end of its turn. */
        private float turnLeft(Function<Mob, Float> yaw) {
            return onServer(mob -> Mth.degreesDifferenceAbs(yaw.apply(mob), TURNED_YAW));
        }

        private void askToRun() {
            ask(AnimalScene.EAST, onServer(Look::runModifier));
        }

        private static double runModifier(Mob mob) {
            return mob instanceof Dinosaur dino ? dino.runModifier() : COW_RUN;
        }

        /** Asks for one tick of a walk: the move control forgets it when it has used it. */
        private void ask(float yaw, double speedModifier) {
            Vec3 way = Vec3.directionFromRotation(0, yaw).scale(GOAL_BLOCKS);
            onServer(mob -> {
                mob.getMoveControl()
                        .setWantedPosition(
                                mob.getX() + way.x, mob.getY(), mob.getZ() + way.z, speedModifier);
                return null;
            });
        }

        private void setState(String state, boolean isOn) {
            this.scene.runOnServer(
                    this.id, animal -> DinoAnimationUtils.setAnimationState(animal, state, isOn));
        }

        // The camera and the ticks of the stopped world.

        /**
         * Puts the camera, which still looks away, ten blocks north of the place where the animal
         * is in the middle of the pictures, and lets the animal go on for some ticks.
         */
        private void approach(StoppedWorld stopped) {
            Vec3 feet = onServer(Mob::position);
            Vec3 way = onServer(mob -> mob.position().subtract(mob.oldPosition()));
            Vec3 eyes = feet.add(way.scale(APPROACH_TICKS + LAST_TICK / 2.0)).add(TO_EYES);
            this.scene.lookFrom(eyes, eyes.subtract(SOUTH));
            for (int tick = 0; tick < APPROACH_TICKS; tick++) {
                if (this.act == Act.GAIT) {
                    askToRun();
                }
                // No frame shows the animal, so its clips stand still as in a running game.
                stopped.step();
            }
        }

        private void step(StoppedWorld stopped) {
            if (this.act == Act.GAIT) {
                askToRun();
            }
            if (isDinosaur(this.type)) {
                stopped.step(1, this.id);
            } else {
                stopped.step();
            }
        }

        /** Turns the player by half a circle, as the mouse does, with no tick in it. */
        private void turnCamera() {
            this.scene.context.runOnClient(
                    client -> client.player.turn(HALF_CIRCLE / DEGREES_PER_TURN, 0));
        }

        // The checks, without which the numbers mean nothing.

        private void requireOutOfView() {
            require(
                    !isInView(OUT_OF_VIEW_BLOCKS),
                    this.name + " is in view behind the player's back: " + describe());
        }

        private void requireInView() {
            require(isInView(0), this.name + " is not in view: " + describe());
        }

        private boolean isInView(double margin) {
            return onClient((client, mob) ->
                    client.gameRenderer
                            .mainCamera()
                            .getCullFrustum()
                            .isVisible(mob.getBoundingBox().inflate(margin)));
        }

        private void requireActed(String when) {
            double way = onServer(mob -> mob.position().distanceTo(mob.oldPosition()));
            boolean isRight =
                    switch (this.act) {
                        case TURN ->
                                way < RUN_BLOCKS / 10
                                        && turnLeft(mob -> mob.yBodyRot) < SETTLED_DEGREES;
                        case GAIT -> way > RUN_BLOCKS;
                        case REST, TURN_REST ->
                                onServer(mob ->
                                        mob instanceof Dinosaur dino
                                                && dino.isResting()
                                                && !dino.isSitting());
                    };
            require(
                    isRight,
                    "%s: the server's animal does not do it %s, %.3f blocks in a tick, %s"
                            .formatted(this.name, when, way, describe()));
        }

        // What the player sees.

        private void look(int tick) {
            Vec3 place = onServer(Mob::position);
            float bodyYaw = onServer(mob -> mob.yBodyRot);
            String line =
                    onClient((_, mob) ->
                            "turn_to | %s | %s | %d | %.1f | %.3f | %s | %s"
                                    .formatted(
                                            this.animal,
                                            this.act.label(),
                                            tick,
                                            Mth.wrapDegrees(mob.yBodyRot - bodyYaw),
                                            mob.position().distanceTo(place),
                                            clip(mob),
                                            expected(mob)));
            Constants.LOG.info(line);
            if (PICTURES.contains(tick)) {
                this.scene.capture("turn_to_" + this.name + "_" + tick);
            }
        }

        private static String clip(Mob mob) {
            if (!(mob instanceof Dinosaur dino)) {
                return NO_CLIP;
            }
            boolean isBlend =
                    dino
                            .getAnimatableInstanceCache()
                            .getManagerForId(dino.getId())
                            .getAnimationControllers()
                            .values()
                            .stream()
                            .anyMatch(AnimationController::isTransitioning);
            Set<String> clips = AnimalScene.clips(dino);
            return (clips.isEmpty() ? "none" : String.join("+", clips))
                    + (isBlend ? " (blend)" : "");
        }

        /** Returns the clip of the case. The main idle clip is the first one of a stand. */
        private String expected(Mob mob) {
            if (!(mob instanceof Dinosaur)) {
                return NO_CLIP;
            }
            var clip = DinoAnimationAvailability.first(this.type, this.act.clip);
            require(clip != null, this.animal + " has no clip for " + this.act);
            return clip.getAnimationStages().getFirst().animationName();
        }

        private String describe() {
            Function<Mob, String> look =
                    mob ->
                            "at %s, yaw %.1f, body %.1f"
                                    .formatted(mob.position(), mob.getYRot(), mob.yBodyRot);
            return "server " + onServer(look) + "; client " + onClient((_, mob) -> look.apply(mob));
        }

        // The two sides.

        private <T> T onServer(Function<Mob, T> work) {
            return this.scene
                    .world
                    .getServer()
                    .computeOnServer(server -> work.apply(mob(server.overworld())));
        }

        private <T> T onClient(ClientStep<T> work) {
            return this.scene.context.computeOnClient(
                    client -> work.run(client, mob(client.level)));
        }

        private Mob mob(Level level) {
            Entity entity = level.getEntity(this.id);
            require(entity instanceof Mob, "No animal of " + this.name + ": " + entity);
            return (Mob) entity;
        }
    }

    /**
     * Work on the client thread with the animal.
     *
     * @param <T> the type of the result
     */
    @FunctionalInterface
    private interface ClientStep<T> {
        /** Runs with the game and the client's animal. */
        T run(Minecraft client, Mob mob);
    }
}
