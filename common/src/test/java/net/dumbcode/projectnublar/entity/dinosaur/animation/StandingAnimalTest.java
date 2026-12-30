package net.dumbcode.projectnublar.entity.dinosaur.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.entity.dinosaur.animation.StandingFeetTest.Rig;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs.Leg;
import net.dumbcode.projectnublar.util.DinoAnimationAvailability;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * An animal that walks, stops and acts, with its own animator, its three controllers, its model and
 * its clips: the hand-over from the animator to the stance.
 */
class StandingAnimalTest {
    private static final int STOPS = 6;

    private static final Map<String, BakedAnimations> FILES = new HashMap<>();

    static List<String> species() {
        return GaitNumbersTest.SPECIES;
    }

    @BeforeAll
    static void startTheRegistries() {
        TestBootstrap.ensure();
    }

    /** A walk, a pace between walk and run, and a run into a wall. */
    @ParameterizedTest
    @MethodSource("species")
    void eachFootOnTheGroundStaysWhereTheStopLeftIt(String species) {
        for (double pace : new double[] {0, 0.5, 1}) {
            for (int stop = 0; stop < STOPS; stop++) {
                Scene scene = new Scene(species);
                scene.play(3, 0);
                scene.play(40 + 3 * stop, scene.blocksAt(pace));
                scene.play(1, 0);
                boolean[] onGround = scene.feetOnGround();
                String what = "%s, pace %.1f, stop %d".formatted(species, pace, stop);
                scene.assertFeetStay(onGround, what);
            }
        }
    }

    /**
     * The walk blends in for 13 ticks, and the body stops after three of them. The stance adds only
     * the part of the walk that showed, so the legs go softly from the pose of the last frame.
     */
    @ParameterizedTest
    @MethodSource("species")
    void aStopInTheFirstTicksOfAWalkGoesOnSoftlyFromThePoseThatShows(String species) {
        Scene scene = new Scene(species);
        scene.play(3, 0);
        scene.play(3, scene.blocksAt(0));
        // In the third of these ticks the legs stand, still in the pose of the frame before.
        scene.play(3, 0);
        scene.turns.clear();

        scene.play(1, 0);

        scene.assertNoFarTurn(4, scene.turns.keySet(), species);
    }

    /**
     * A bite, a hit, a drink and a swim that end 2 to 14 ticks after the body stopped, at once out
     * of a run or slowly out of a walk. In the first tick of a stand the client still waits for a
     * late packet: an act that ends there ends in a walk.
     */
    @ParameterizedTest
    @MethodSource("species")
    void noBoneTurnsMoreThan25DegreesInAFrameWhenAnActEndsAfterAStop(String species) {
        for (EntityDataAccessor<Boolean> act :
                List.of(
                        Dinosaur.IS_ATTACKING_STATE,
                        Dinosaur.IS_FLINCHING_STATE,
                        Dinosaur.IS_DRINKING_STATE,
                        Dinosaur.IS_SWIMMING_STATE)) {
            for (boolean isRun : new boolean[] {true, false}) {
                for (int stillTicks : new int[] {2, 3, 4, 6, 8, 10, 14}) {
                    for (int stop = 0; stop < STOPS; stop++) {
                        Scene scene = new Scene(species);
                        scene.animal.getRandom().setSeed(stop);
                        scene.framesPerTick = 3;
                        scene.actAndStop(act, isRun, 40 + 5 * stop, stillTicks);

                        scene.turns.clear();
                        scene.animal.setState(act, false);
                        scene.play(8, 0);

                        String what =
                                "%s, act %d, run %s, %d still ticks, stop %d"
                                        .formatted(species, act.id(), isRun, stillTicks, stop);
                        scene.assertNoFarTurn(25, scene.turns.keySet(), what);
                    }
                }
            }
        }
    }

    /** From a slow walk to more than the pace of the run clip, with each clip of a bite. */
    @ParameterizedTest
    @MethodSource("species")
    void noBoneTurnsMoreThan25DegreesInAFrameWhenAnAttackStartsAtAnyPace(String species) {
        for (double pace : new double[] {0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.85, 1, 1.25}) {
            for (int start = 0; start < 12; start++) {
                Scene scene = new Scene(species);
                scene.animal.getRandom().setSeed(start);
                double blocks = pace * scene.blocksAt(1);
                scene.play(40 + (pace < 0.3 ? 4 : 1) * start, blocks);

                scene.turns.clear();
                scene.animal.setState(Dinosaur.IS_ATTACKING_STATE, true);
                scene.play(8, blocks);

                // The other bones show the run alone, which turns a foot by up to 51 degrees.
                String what = "%s at %.2f of the run, start %d".formatted(species, pace, start);
                scene.assertNoFarTurn(25, scene.bonesOfTheAct(), what);
            }
        }
    }

    /**
     * A rest, a drink and a swim leave the legs in their default pose, also those of a species
     * whose legs stay as they landed.
     */
    @ParameterizedTest
    @MethodSource("species")
    void aWalkAfterAnActThatTookTheLegsBeginsAtTheStartPhase(String species) {
        for (EntityDataAccessor<Boolean> act :
                List.of(
                        Dinosaur.IS_DRINKING_STATE,
                        Dinosaur.IS_SWIMMING_STATE,
                        Dinosaur.IS_RESTING_STATE)) {
            Scene scene = new Scene(species);
            scene.walkActAndWalk(act);
            assertEquals(scene.numbers.startPhase(), scene.step.pointAt(0), "act " + act.id());
        }
    }

    /**
     * The player looks away from a standing animal and back: soon after its stop, while the walk
     * still fades, and later. Its feet are where they are for a player who looks on.
     */
    @ParameterizedTest
    @MethodSource("species")
    void aLookAwayDoesNotMoveTheFeetOfAStandingAnimal(String species) {
        double mostPixels = species.equals("brachiosaurus") ? 4 : 1;
        for (int stoodTicks : new int[] {4, 20}) {
            for (int unseenTicks : new int[] {2, 30}) {
                Scene seen = new Scene(species);
                Scene unseen = new Scene(species);
                for (Scene scene : List.of(seen, unseen)) {
                    scene.play(3, 0);
                    scene.play(47, scene.blocksAt(0));
                    scene.play(stoodTicks, 0);
                }
                seen.play(unseenTicks, 0);
                unseen.tickUnseen(unseenTicks, 0);
                unseen.comeBackIntoView();
                List<Vector3f> places = seen.feet();
                List<Vector3f> feet = unseen.feet();
                for (int foot = 0; foot < places.size(); foot++) {
                    double pixels = 16 * feet.get(foot).distance(places.get(foot));
                    String when = "%s, %d and %d ticks".formatted(species, stoodTicks, unseenTicks);
                    assertTrue(pixels < mostPixels, when + ": " + pixels + " pixels off");
                }
            }
        }
    }

    /** It stood when the player looked away, and it stands elsewhere when he looks back. */
    @ParameterizedTest
    @MethodSource("species")
    void aWalkOutOfViewEndsTheStance(String species) {
        Scene scene = new Scene(species);
        scene.play(47, scene.blocksAt(0));
        scene.play(8, 0);
        assertNotNull(scene.controllers.get(2).getCurrentRawAnimation(), "it has no stance");
        scene.tickUnseen(20, scene.blocksAt(0));
        scene.tickUnseen(8, 0);
        scene.comeBackIntoView();
        assertNull(scene.controllers.get(2).getCurrentRawAnimation(), "the old stance is back");
    }

    /** The server does not know which clip of a bite plays, and most leave the legs. */
    @ParameterizedTest
    @MethodSource("species")
    void aWalkAfterABiteGoesOnFromTheLastStep(String species) {
        for (int seed = 0; seed < 4; seed++) {
            Scene scene = new Scene(species);
            scene.animal.getRandom().setSeed(seed);
            double stopped = scene.walkActAndWalk(Dinosaur.IS_ATTACKING_STATE);
            assertEquals(stopped, scene.step.pointAt(0));
        }
    }

    /**
     * Half a minute of a walk and then a stop. With 10 ticks a second, or with packets that come up
     * to 300 ms late, the body stands for some ticks on its way on a client. The legs stand in the
     * third still tick after the stop when the packets are in time.
     */
    @ParameterizedTest
    @MethodSource("species")
    void aWalkEndsOnAClientOnlyWhenTheServerEndedIt(String species) {
        for (int millisPerTick : new int[] {50, 100}) {
            for (int latest : new int[] {0, 300}) {
                Scene scene = new Scene(species);
                Network network = new Network(scene, millisPerTick);
                RandomSource random = RandomSource.create(7);
                int ticks = 30_000 / millisPerTick;
                double blocks = scene.blocksAt(0);
                network.serve(ticks, blocks, packet -> random.nextInt(latest + 1));
                network.serve(20, 0, packet -> random.nextInt(latest + 1));

                while (!scene.step.isWalking()) {
                    network.playTick();
                }
                int stillTicks = 0;
                while (scene.step.isWalking()) {
                    stillTicks = network.playTick() ? 0 : stillTicks + 1;
                }
                String what =
                        "%s, %d ms a tick, up to %d ms late"
                                .formatted(species, millisPerTick, latest);
                assertFalse(network.isOnItsWay(), what);
                boolean isOnTime = millisPerTick == 50 && latest == 0;
                assertTrue(!isOnTime || stillTicks == 3, what + ": " + stillTicks);
            }
        }
    }

    /**
     * At four paces from the walk to the run, one packet comes up to two ticks late. Behind it the
     * body goes faster to be in time again, but the legs do not go into the run and back for it.
     */
    @ParameterizedTest
    @MethodSource("species")
    void noLegBoneTurnsMoreThan25DegreesInAFrameAfterALatePacket(String species) {
        for (double pace : new double[] {0.1, 0.3, 0.5, 0.7}) {
            for (int late : new int[] {50, 100}) {
                for (int packet = 12; packet < 24; packet++) {
                    int latePacket = packet;
                    Scene scene = new Scene(species);
                    scene.framesPerTick = 3;
                    Network network = new Network(scene, 50);
                    network.serve(100, scene.blocksAt(pace), i -> i == latePacket ? late : 0);
                    network.play(30);
                    scene.turns.clear();
                    network.play(60);
                    String what = "%s at %.1f, %d ms late".formatted(species, pace, late);
                    scene.assertNoFarTurn(25, scene.bonesOfTheLegs(), what);
                }
            }
        }
    }

    /**
     * The server ends a way back, or turns it into a walk ahead, while the client draws the last
     * three ticks of it.
     */
    @ParameterizedTest
    @MethodSource("species")
    void theLegsStepBackwardUntilTheDrawnBodyIsAtTheEndOfAWayBack(String species) {
        for (boolean isWalkAhead : new boolean[] {false, true}) {
            Scene scene = new Scene(species);
            scene.animal.putOnClient(null);
            scene.animal.setState(Dinosaur.REVERSING, true);
            double blocks = scene.blocksAt(0) / 2;
            scene.play(17, -blocks);
            GaitMix.Phase server = new GaitMix.Phase();
            for (int tick = 0; tick < 20; tick++) {
                server.tick(-blocks, 20 * blocks, scene.numbers);
            }
            double end = server.pointAt(1);
            for (int tick = 0; tick < 3 && !isWalkAhead; tick++) {
                server.tick(0, 0, scene.numbers);
            }

            scene.animal.setState(Dinosaur.REVERSING, false);
            Vec3 place = scene.animal.position().add(0, 0, -3 * blocks);
            scene.animal.getInterpolation().interpolateTo(place, 0, 0);
            scene.animator.takeStepState(server.state());
            for (int tick = 0; tick < 3; tick++) {
                scene.play(1, -blocks);
                double step = scene.step.pointAt(1) - scene.step.pointAt(0);
                assertEquals(-blocks / scene.numbers.walkCycle(), step, 1.0E-4, species);
            }
            assertEquals(end, scene.step.pointAt(1), 1.0E-4, species);
        }
    }

    /**
     * What a client sees of an animal on a server, as vanilla sends it: its place in every third
     * tick and with each change of its step state, one packet after the other. The client goes to
     * each new place in three ticks.
     */
    private static final class Network {
        private static final int CLIENT_MILLIS = 50;
        private static final int NO_STATE = -1;

        private final Scene scene;
        private final int millisPerTick;
        private final GaitMix.Phase server = new GaitMix.Phase();
        private final Deque<Packet> packets = new ArrayDeque<>();
        private double serverPlace;
        private double sentPlace;
        private int serverTick;
        private int sent;
        private int lastArrival;
        private double clientPlace;
        private double target;
        private int stepsLeft;
        private int clientTick;

        Network(Scene scene, int millisPerTick) {
            this.scene = scene;
            this.millisPerTick = millisPerTick;
            scene.animal.putOnClient(null);
        }

        /** Moves the animal on the server, and sends what a client gets of it. */
        void serve(int ticks, double blocks, IntUnaryOperator millisLate) {
            for (int i = 0; i < ticks; i++) {
                boolean walked = this.server.isWalking();
                this.server.tick(blocks, 20 * blocks, this.scene.numbers);
                this.serverPlace += blocks;
                this.serverTick++;
                boolean isChange = walked != this.server.isWalking();
                if (isChange || this.serverTick % 3 == 0 && this.serverPlace != this.sentPlace) {
                    int onItsWay = millisLate.applyAsInt(this.sent++);
                    int arrival = this.serverTick * this.millisPerTick + onItsWay;
                    this.lastArrival = Math.max(this.lastArrival, arrival);
                    int state = isChange ? this.server.state() : NO_STATE;
                    this.packets.add(new Packet(this.lastArrival, this.serverPlace, state));
                    this.sentPlace = this.serverPlace;
                }
            }
        }

        boolean isOnItsWay() {
            return !this.packets.isEmpty();
        }

        void play(int ticks) {
            for (int i = 0; i < ticks; i++) {
                playTick();
            }
        }

        /**
         * Plays a tick of the client.
         *
         * @return whether the body moved
         */
        boolean playTick() {
            this.clientTick++;
            int now = this.clientTick * CLIENT_MILLIS;
            while (!this.packets.isEmpty() && this.packets.peek().arrival() <= now) {
                receive(this.packets.poll());
            }
            double blocks = 0;
            if (this.stepsLeft > 0) {
                blocks = (this.target - this.clientPlace) / this.stepsLeft--;
                this.clientPlace += blocks;
            }
            this.scene.play(1, blocks);
            return blocks > 0;
        }

        private void receive(Packet packet) {
            this.target = packet.place();
            this.stepsLeft = 3;
            this.scene.animal.getInterpolation().interpolateTo(new Vec3(0, 64, this.target), 0, 0);
            if (packet.state() != NO_STATE) {
                this.scene.animator.takeStepState(packet.state());
            }
        }

        /** The place and the step state, or {@link #NO_STATE}, with the time of the arrival. */
        private record Packet(int arrival, double place, int state) {}
    }

    /** One animal of a species, tick by tick. */
    private static final class Scene {
        private final BareDinosaur animal = BareDinosaur.make();
        private final BakedAnimations file;
        private final Rig rig;
        private final WalkLegs walkLegs;
        private final GaitMix.Numbers numbers;
        private final List<AnimationController<Dinosaur>> controllers = new ArrayList<>();
        private final GeoModel<Dinosaur> model = new FileModel();
        private final Frame frame = new Frame();
        private final DinoAnimator animator;
        private final GaitMix.Phase step;

        /** The bones of the last frame. */
        private Map<String, BoneSnapshot> pose = Map.of();

        /** The farthest turn of each bone in one frame, in degrees. */
        private final Map<String, Double> turns = new HashMap<>();

        private int framesPerTick = 1;
        private float partialTick;

        @SuppressWarnings("unchecked") // Every controller of a dinosaur is made for a dinosaur.
        Scene(String species) {
            this.file = FILES.computeIfAbsent(species, Scene::load);
            this.rig = Rig.of(species);
            this.animal.species = species;
            this.animal.model = Constants.modLoc(species);
            this.animal.skins = SkinSets.of(GaitNumbersTest.species(species)).getFirst();
            this.walkLegs = this.animal.walkLegs();
            this.numbers = new GaitNumbers().of(this.animal);
            this.animator =
                    new DinoAnimator(
                            this.animal,
                            (before, name) -> ModelClips.of(before, name, new LoadedFile()));
            this.animal.useAnimator(this.animator);
            this.step = stepOf(this.animator);
            List<AnimationController<?>> all = new ArrayList<>();
            this.animal.registerControllers(new AnimatableManager.ControllerRegistrar(all));
            all.forEach(one -> this.controllers.add((AnimationController<Dinosaur>) one));
        }

        private static BakedAnimations load(String species) {
            try {
                return MissingClipPoseTest.load(species);
            } catch (IOException e) {
                throw new IllegalStateException(species, e);
            }
        }

        private static GaitMix.Phase stepOf(DinoAnimator animator) {
            try {
                Field phase = DinoAnimator.class.getDeclaredField("phase");
                phase.setAccessible(true);
                return (GaitMix.Phase) phase.get(animator);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }

        /**
         * The way of a tick between the speeds of the walk clip, 0, and of the run clip, 1. A
         * Parasaurolophus does not run on four legs (D1238): there 1 is its fastest stroll.
         */
        double blocksAt(double part) {
            double walk = this.numbers.walkClipSpeed();
            double run = this.numbers.runClipSpeed();
            if (Double.isInfinite(run)) {
                SkinNumbers skin = this.animal.skins.numbers();
                run = MassRules.paceSpeed(skin.ambleSpeed(), skin.runSpeed(), 0.65);
            }
            return (walk + part * (run - walk)) / 20;
        }

        /** Plays some ticks in which the body goes ahead. */
        void play(int ticks, double blocks) {
            for (int tick = 0; tick < ticks; tick++) {
                tickUnseen(1, blocks);
                for (int frame = 0; frame < this.framesPerTick; frame++) {
                    this.partialTick = (float) frame / this.framesPerTick;
                    draw();
                }
            }
        }

        /** Plays some ticks in which the body goes ahead and no frame draws it. */
        void tickUnseen(int ticks, double blocks) {
            for (int tick = 0; tick < ticks; tick++) {
                this.animal.standAt(0, 64, this.animal.getZ() + blocks);
                this.animator.clientTick();
                this.animal.tickCount++;
            }
        }

        /** Draws the first frame after some ticks out of view. */
        void comeBackIntoView() {
            this.partialTick = 0;
            this.frame.addGeckolibData(RestartableAnimationController.BACK_IN_VIEW, true);
            draw();
            this.frame.getDataMap().clear();
        }

        /**
         * Walks, stands, acts, stands again and takes a first step.
         *
         * @return the point of the step at which the first walk stopped
         */
        double walkActAndWalk(EntityDataAccessor<Boolean> act) {
            play(47, blocksAt(0));
            play(4, 0);
            double stopped = this.step.pointAt(1);
            this.animal.setState(act, true);
            play(12, 0);
            this.animal.setState(act, false);
            play(4, 0);
            play(1, blocksAt(0));
            return stopped;
        }

        /** The bones that the clip of the main controller moves. */
        Set<String> bonesOfTheAct() {
            Set<String> names = new HashSet<>();
            for (BoneAnimation bone :
                    this.controllers
                            .get(1)
                            .getCurrentAnimationPoint()
                            .animation()
                            .boneAnimations()) {
                names.add(bone.boneName());
            }
            return names;
        }

        /** The bones of the legs, from the thigh to the foot. */
        Set<String> bonesOfTheLegs() {
            Set<String> names = new HashSet<>();
            this.rig.bones.keySet().stream()
                    .filter(name -> Leg.ofBone(name) != null)
                    .forEach(names::add);
            return names;
        }

        /** Walks or runs, begins to act 14 ticks before the body stops, and stands some ticks. */
        void actAndStop(EntityDataAccessor<Boolean> act, boolean isRun, int ticks, int stillTicks) {
            double blocks = blocksAt(isRun ? 1 : 0);
            play(3, 0);
            play(ticks, blocks);
            this.animal.setState(act, true);
            for (int left = 14; left > 0; left--) {
                play(1, isRun ? blocks : blocks * left / 14);
            }
            play(stillTicks, 0);
        }

        /** Checks how far some bones turned in one frame at most since the last clear. */
        void assertNoFarTurn(double most, Set<String> names, String what) {
            assertFalse(this.turns.isEmpty(), what);
            this.turns.forEach((name, degrees) ->
                    assertTrue(
                            degrees <= most || !names.contains(name),
                            () -> what + ": " + name + " turned " + degrees));
        }

        /** The feet move with the idle of the Brachiosaurus, which plays from the stop on. */
        void assertFeetStay(boolean[] stays, String what) {
            double mostPixels = this.animal.species.equals("brachiosaurus") ? 2 : 0.5;
            List<Vector3f> places = feet();
            for (int tick = 1; tick <= 14; tick++) {
                play(1, 0);
                List<Vector3f> feet = feet();
                for (int foot = 0; foot < stays.length; foot++) {
                    double pixels = 16 * feet.get(foot).distance(places.get(foot));
                    assertTrue(
                            !stays[foot] || pixels < mostPixels,
                            what + ", tick " + tick + ": " + pixels + " pixels off");
                }
            }
        }

        private static double degreesBetween(BoneSnapshot one, BoneSnapshot other) {
            double cosine = Math.abs(rotationOf(one).dot(rotationOf(other)));
            return Math.toDegrees(2 * Math.acos(Math.min(1, cosine)));
        }

        private static Quaternionf rotationOf(BoneSnapshot bone) {
            return new Quaternionf().rotationZYX(bone.getRotZ(), bone.getRotY(), bone.getRotX());
        }

        private void draw() {
            Map<String, BoneSnapshot> bones = new HashMap<>();
            this.rig.bones.forEach((name, bone) -> bones.put(name, BoneSnapshot.create(bone)));
            for (AnimationController<Dinosaur> controller : this.controllers) {
                MolangQueries.Actor<Dinosaur> actor =
                        new MolangQueries.Actor<>(
                                this.animal,
                                this.frame,
                                controller,
                                this.frame.getAnimatableAge(),
                                this.partialTick,
                                null,
                                null,
                                null);
                ControllerState state =
                        controller.extractControllerState(
                                this.animal, this.frame, null, actor, this.model);
                if (state != null) {
                    AnimationProcessor.createBoneSnapshots(
                            state, name -> Optional.ofNullable(bones.get(name)));
                }
            }
            this.pose.forEach((name, before) ->
                    this.turns.merge(name, degreesBetween(before, bones.get(name)), Math::max));
            this.pose = bones;
        }

        List<Vector3f> feet() {
            return this.rig.feet(this.pose, 1);
        }

        /** Whether the walk has each foot on the ground in the step of the last frame. */
        boolean[] feetOnGround() {
            boolean[] onGround = new boolean[this.rig.feet.size()];
            for (int foot = 0; foot < onGround.length; foot++) {
                Leg leg = Leg.ofBone(this.rig.feet.get(foot).name());
                double shift = this.step.shareAt(1) * this.numbers.legShifts()[leg.ordinal()];
                double point = this.step.pointAt(1) + shift;
                onGround[foot] = this.walkLegs.steps().get(leg).isOnGround(point);
            }
            return onGround;
        }

        private final class LoadedFile implements ModelClips.Files {
            @Override
            public int[] available(Identifier model, AnimationChoice choice) {
                return DinoAnimationAvailability.inFile(Scene.this.file, choice);
            }

            @Override
            public BakedAnimations loaded(Identifier model) {
                return Scene.this.file;
            }
        }

        private final class Frame implements GeoRenderState {
            private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

            @Override
            public Map<DataTicket<?>, Object> getDataMap() {
                return this.data;
            }

            @Override
            public float getPartialTick() {
                return Scene.this.partialTick;
            }

            @Override
            public double getAnimatableAge() {
                return Scene.this.animal.tickCount + (double) Scene.this.partialTick;
            }
        }

        private final class FileModel extends GeoModel<Dinosaur> {
            @Override
            public Identifier getModelResource(GeoRenderState renderState) {
                return Scene.this.animal.model;
            }

            @Override
            public Identifier getTextureResource(GeoRenderState renderState) {
                return Scene.this.animal.model;
            }

            @Override
            public Identifier getAnimationResource(Dinosaur animatable) {
                return animatable.drawnModel();
            }

            @Override
            public BakedGeoModel getBakedModel(Identifier location) {
                return Scene.this.rig.clipsOfWalk.getBakedModel(null);
            }

            @Override
            public Animation getBakedAnimation(Dinosaur animatable, String name) {
                Animation made = animatable.madeClip(name);
                Animation clip = made == null ? Scene.this.file.getAnimation(name) : made;
                return Objects.requireNonNull(clip, name);
            }
        }
    }
}
