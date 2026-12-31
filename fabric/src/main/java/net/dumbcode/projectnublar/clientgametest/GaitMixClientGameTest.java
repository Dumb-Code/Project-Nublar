package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.object.LoopType;
import com.geckolib.animation.state.AnimationPoint;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BoneAnimation;
import com.geckolib.cache.animation.Keyframe;
import com.geckolib.cache.animation.KeyframeStack;
import com.geckolib.constant.DataTickets;
import com.geckolib.loading.math.value.Constant;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.MassRules;
import net.dumbcode.projectnublar.client.renderer.DinosaurRenderer;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GaitNumbers;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoAnimator;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs;
import net.dumbcode.projectnublar.entity.dinosaur.animation.WalkLegs.Leg;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A stand, acceleration to full speed, braking and a stand for each adult model.
 *
 * <p>For each model, {@code f22_gait_<model>_start} shows a still animal facing east, {@code _fast}
 * shows it striding to the left (the Parasaurolophus is on two legs), and {@code _stop} shows it
 * farther along the same line, with its feet under it.
 */
public final class GaitMixClientGameTest implements FabricClientGameTest {
    static final Vec3 START = new Vec3(0.5, GROUND_Y, 12.5);
    private static final String UPRIGHT = "move.gait_on_two_legs";
    private static final double MAX_TURN = 25;
    private static final double POSE_ERROR = 0.5;
    private static final int MIN_WALK_INTERVALS = 4;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.hiddenHudView(60)) {
                TestSpecies.keepMainIdle(context);
                for (Model model : Model.values()) {
                    run(scene, model);
                }
            }
        }
    }

    private static void run(AnimalScene scene, Model model) {
        scene.lookFrom(START.add(0, 5, -14), START.add(0, 2, 0));
        UUID id = model.spawn(scene, START, EAST);
        double pace = scene.onServer(id, Dinosaur::runBlocksPerTick);
        double reach = 48 * pace + model.body.reach;
        scene.look(
                new AABB(
                        -model.body.reach,
                        GROUND_Y,
                        10,
                        reach,
                        GROUND_Y + model.body.modelTop + 2,
                        15),
                new Vec3(0, 0.2, -1));
        String name = "f22_gait_" + model.file;
        try (Recording recording = new Recording(scene, id, true, false)) {
            scene.capture(name + "_start", id);
            try (Restore _ = drive(scene, id, pace)) {
                scene.waitForClient(id, animal -> phase(animal).shareAt(1) > 0, 80, "run share");
                scene.waitForClient(
                        id,
                        animal -> Math.abs(animal.getX() - animal.xo) >= pace * 0.97,
                        80,
                        "top pace of " + model);
                scene.context.waitTicks(4);
                scene.capture(name + "_fast", id);
            }
            scene.waitForClient(id, animal -> !phase(animal).isWalking(), 100, "brakes to rest");
            scene.context.waitTicks(12);
            scene.capture(name + "_stop", id);
            List<Frame> frames = recording.finish();
            require(!frames.getFirst().walking && !frames.getLast().walking, name + " no stands");
            require(frames.stream().anyMatch(f -> f.walking && f.blending), name + " no start");
            require(frames.stream().anyMatch(f -> f.share > 0 && f.share < 1), name + " no mix");
            require(
                    frames.stream().anyMatch(f -> f.walking && !f.blending && f.share > 0),
                    name + " no run outside the blend");
            double travelled = 0;
            for (int i = 1; i < frames.size(); i++) {
                Frame now = frames.get(i);
                Frame before = frames.get(i - 1);
                if (now.walking && before.walking && now.x > before.x + 0.0001) {
                    require(now.point > before.point, name + " stalled phase at " + now.age);
                    travelled += now.x - before.x;
                }
            }
            require(travelled > 1, name + " walked only " + travelled);
            checkTurns(frames, name);
        }
        scene.discard(id);
    }

    // Check adjacent frames for snaps. At higher frame rates sample exactly one tick back
    // between the two real poses bracketing that instant.
    private static void checkTurns(List<Frame> frames, String name) {
        int first = 0;
        int intervals = 0;
        double walkingTicks = 0;
        for (int i = 1; i < frames.size(); i++) {
            Frame now = frames.get(i);
            Frame previous = frames.get(i - 1);
            double ticks = now.age - previous.age;
            if (now.walking && previous.walking && ticks > 0) {
                intervals++;
                walkingTicks += ticks;
            }
            while (first < i - 1 && frames.get(first + 1).age <= now.age - 1) {
                first++;
            }
            Frame left = frames.get(first);
            Frame right = frames.get(first + 1);
            boolean fullTick = ticks < 1 && now.age >= left.age + 1 && right.age > left.age;
            var bones = new HashSet<>(now.rotations.keySet());
            bones.addAll(previous.rotations.keySet());
            bones.addAll(left.rotations.keySet());
            bones.addAll(right.rotations.keySet());
            for (String bone : bones) {
                checkTurn(name, bone, previous, previous, 0, now, ticks);
                if (fullTick) {
                    float part = (float) ((now.age - 1 - left.age) / (right.age - left.age));
                    checkTurn(name, bone, left, right, part, now, 1);
                }
            }
        }
        // A single slow frame is fine. A recording averaging less than ten fps is too sparse.
        require(
                intervals >= MIN_WALK_INTERVALS && intervals * 2 >= walkingTicks,
                name + " only " + intervals + " walking intervals in " + walkingTicks + " ticks");
    }

    private static void checkTurn(
            String name,
            String bone,
            Frame left,
            Frame right,
            float part,
            Frame now,
            double ticks) {
        double duration = Math.max(1, ticks);
        Quaternionf before = new Quaternionf(left.rotation(bone)).slerp(right.rotation(bone), part);
        double degrees = angle(before, now.rotation(bone)) / duration;
        double limit = MAX_TURN;
        // Crossing a start, stop or posture change cannot earn an allowance for a clip jump.
        if (now.sameGait(left) && now.sameGait(right)) {
            Quaternionf bare =
                    new Quaternionf(left.bareRotation(bone)).slerp(right.bareRotation(bone), part);
            limit = Math.max(limit, angle(bare, now.bareRotation(bone)) / duration);
        }
        require(
                degrees <= limit + POSE_ERROR,
                name
                        + " "
                        + bone
                        + " turned "
                        + degrees
                        + " degrees per tick, limit "
                        + limit
                        + " at "
                        + now.age);
    }

    static double angle(Quaternionf a, Quaternionf b) {
        double dot = Math.abs(a.dot(b)) / Math.sqrt((double) a.lengthSquared() * b.lengthSquared());
        return Math.toDegrees(2 * Math.acos(Math.min(1, dot)));
    }

    // Read the real client clock, including its server corrections, through the test-only probe.
    static GaitMix.Phase phase(Dinosaur animal) {
        Object animator = VehicleProbe.field(Dinosaur.class, "animator", animal);
        return (GaitMix.Phase) VehicleProbe.field(DinoAnimator.class, "phase", animator);
    }

    enum Model {
        REX(Body.TYRANNOSAURUS, "tyrannosaurus_rex_male"),
        RAPTOR(Body.VELOCIRAPTOR, "velociraptor"),
        DILO(Body.DILOPHOSAURUS, "dilophosaurus"),
        GALLI(Body.GALLIMIMUS, "gallimimus"),
        TRIKE(Body.TRICERATOPS, "triceratops"),
        BRACHIO(Body.BRACHIOSAURUS, "brachiosaurus"),
        PARA(Body.PARASAUROLOPHUS, "parasaurolophus"),
        FEMALE(Body.TYRANNOSAURUS, "tyrannosaurus_rex"),
        SORNA_RAPTOR(Body.VELOCIRAPTOR, "velociraptor_sorna"),
        SORNA_BRACHIO(Body.BRACHIOSAURUS, "brachiosaurus_sorna");

        final Body body;
        final String file;

        Model(Body body, String file) {
            this.body = body;
            this.file = file;
        }

        Dinosaur create(ServerLevel level, Vec3 at, float yaw) {
            Dinosaur animal = this.body.type().create(level, EntitySpawnReason.EVENT);
            require(animal != null, "Cannot create " + this);
            var genome =
                    HerdCostCases.genome(
                            this.body, this == FEMALE ? Gender.FEMALE : Gender.MALE, Map.of());
            if (this.file.endsWith("_sorna")) {
                genome = TestSpecies.ofSet(genome, "sorna");
            }
            animal.snapTo(at.x, at.y, at.z, yaw, 0);
            animal.setYBodyRot(yaw);
            animal.setYHeadRot(yaw);
            animal.prepareSpawn(genome, 1);
            animal.removeFreeWill();
            return animal;
        }

        UUID spawn(AnimalScene scene, Vec3 at, float yaw) {
            UUID id = add(scene, at, yaw);
            BakedSkins.await(scene.context, id);
            scene.context.waitTicks(15);
            return id;
        }

        UUID add(AnimalScene scene, Vec3 at, float yaw) {
            UUID id =
                    scene.world
                            .getServer()
                            .computeOnServer(server -> {
                                Dinosaur animal = create(server.overworld(), at, yaw);
                                require(
                                        server.overworld().addFreshEntity(animal),
                                        "Cannot add " + this);
                                return animal.getUUID();
                            });
            scene.context.waitFor(client ->
                    client.level.getEntity(id) instanceof Dinosaur animal
                            && animal.drawnModel().getPath().equals(this.file));
            return id;
        }
    }

    private static volatile @Nullable Drive active;
    private static boolean registered;

    private record Drive(UUID id, double pace) {}

    /** Gives the control a straight order in every server tick. Closing it lets the body brake. */
    static Restore drive(AnimalScene scene, UUID id, double pace) {
        scene.runOnServer(
                id,
                _ -> {
                    if (!registered) {
                        ServerTickEvents.START_SERVER_TICK.register(server -> {
                            Drive order = active;
                            if (order != null
                                    && server.overworld().getEntity(order.id)
                                            instanceof Dinosaur d) {
                                if (order.pace == 0) {
                                    d.ownMoveControl().halt();
                                } else {
                                    d.ownMoveControl().drive(order.pace, 0, true);
                                }
                            }
                        });
                        registered = true;
                    }
                    active = new Drive(id, pace);
                });
        return () -> active = null;
    }

    record Frame(
            double age,
            double x,
            double z,
            float yaw,
            float expectedYaw,
            float entityYaw,
            double point,
            double share,
            boolean walking,
            boolean blending,
            boolean reversing,
            String clip,
            Map<String, Quaternionf> bare,
            Map<String, Quaternionf> rotations,
            Map<String, Vector3f> feet) {
        private boolean sameGait(Frame other) {
            return this.walking && other.walking && this.clip.equals(other.clip);
        }

        private Quaternionf bareRotation(String bone) {
            return this.bare.getOrDefault(bone, new Quaternionf());
        }

        Quaternionf rotation(String bone) {
            return this.rotations.getOrDefault(bone, new Quaternionf());
        }

        double aheadOf(Frame before) {
            double facing = Math.toRadians(this.yaw);
            return (this.z - before.z) * Math.cos(facing) - (this.x - before.x) * Math.sin(facing);
        }

        boolean footMoved(Frame before) {
            for (var entry : this.rotations.entrySet()) {
                String bone = entry.getKey();
                if (bone.startsWith("foot") || bone.startsWith("hand") || bone.startsWith("toe")) {
                    Quaternionf turn = entry.getValue();
                    Quaternionf old = before.rotation(bone);
                    if (!turn.equals(old, 1.0e-7f)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    /** Pairs each real drawing with its inputs before GeckoLib reuses the render state. */
    static final class Recording implements AutoCloseable {
        private final AnimalScene scene;
        private final LegFrames layer;
        private boolean finished;

        Recording(AnimalScene scene, UUID id, boolean compare, boolean feet) {
            this.scene = scene;
            this.layer =
                    scene.onClient(
                            id,
                            animal -> {
                                Minecraft client = Minecraft.getInstance();
                                DrawnPoses drawn = DrawnPoses.start(client, animal);
                                LegFrames layer =
                                        DinosaurPasses.findOrAdd(
                                                client, animal, LegFrames.class, LegFrames::new);
                                Samples samples = new Samples(animal, drawn, compare, feet);
                                layer.samples = samples;
                                ClientTickWatch.set(_ -> samples.tick());
                                return layer;
                            });
            scene.context.waitTicks(3);
        }

        int contacts() {
            return this.scene.context.computeOnClient(_ -> this.layer.samples.contacts);
        }

        List<Frame> finish() {
            this.finished = true;
            Samples samples = this.scene.context.computeOnClient(_ -> this.layer.stop());
            return samples.judge();
        }

        @Override
        public void close() {
            if (!this.finished) {
                this.scene.context.runOnClient(_ -> this.layer.stop());
            }
        }
    }

    private static final class LegFrames
            extends GeoRenderLayer<Dinosaur, Void, LivingEntityRenderState> {
        private @Nullable Samples samples;

        LegFrames(DinosaurRenderer renderer) {
            super(renderer);
        }

        Samples stop() {
            ClientTickWatch.set(null);
            Samples taken = this.samples;
            this.samples = null;
            taken.poses = taken.drawn.stop();
            return taken;
        }

        @Override
        public void submitRenderTask(
                RenderPassInfo<LivingEntityRenderState> info, SubmitNodeCollector tasks) {
            if (this.samples != null && !(tasks instanceof DrawnAnimal)) {
                this.samples.record(info);
            }
        }
    }

    static @Nullable Leg leg(String name) {
        boolean left = name.contains("Left");
        if (!left && !name.contains("Right")) {
            return null;
        }
        if (name.startsWith("hand")
                || name.startsWith("forearm")
                || name.startsWith("delt")
                || name.startsWith("bicep")
                || name.startsWith("foot") && name.contains("Front")) {
            return left ? Leg.FRONT_LEFT : Leg.FRONT_RIGHT;
        }
        if (name.startsWith("foot")
                || name.startsWith("toe")
                || name.startsWith("thigh")
                || name.startsWith("leg")
                || name.startsWith("calf")
                || name.startsWith("ankle")) {
            return left ? Leg.LEFT : Leg.RIGHT;
        }
        return null;
    }

    private record Sample(Frame frame, boolean playing, Map<String, Quaternionf> wanted) {}

    /** All reads of the animal and the animation state happen on the client thread. */
    private static final class Samples {
        private final Dinosaur animal;
        private final DrawnPoses drawn;
        private final boolean compare;
        private final boolean feet;
        private final String model;
        private final GaitMix.Phase phase;
        private final GaitNumbers gait = new GaitNumbers();
        private final List<Sample> samples = new ArrayList<>();
        private final Set<Animation> checkedClips =
                Collections.newSetFromMap(new IdentityHashMap<>());
        private List<DrawnPoses.Frame> poses;
        private int contacts;
        private int lastTick;
        private double speed;
        private double share;
        private double previousShare;
        private boolean walked;
        private boolean upright;
        private @Nullable String failure;

        Samples(Dinosaur animal, DrawnPoses drawn, boolean compare, boolean feet) {
            this.animal = animal;
            this.drawn = drawn;
            this.compare = compare;
            this.feet = feet;
            this.model = animal.drawnModel().getPath();
            this.phase = phase(animal);
            this.lastTick = animal.tickCount;
        }

        void tick() {
            if (this.animal.tickCount == this.lastTick) {
                return;
            }
            this.lastTick = this.animal.tickCount;
            // Like DinoAnimator.followPosture, keep the tick's posture through every drawing.
            this.upright =
                    GaitMix.isOnTwoLegs(this.animal.getEntityData().get(Dinosaur.STEP_STATE));
            WalkLegs legs = this.upright ? WalkLegs.onTwoLegs(this.model) : this.animal.walkLegs();
            for (var entry : legs.steps().entrySet()) {
                this.contacts +=
                        this.phase.landings(entry.getKey().ordinal(), entry.getValue().lands());
            }
            if (!this.compare) {
                return;
            }
            double moved =
                    Math.hypot(
                            this.animal.getX() - this.animal.xo,
                            this.animal.getZ() - this.animal.zo);
            this.previousShare = this.share;
            if (moved >= 0.003 && moved <= 3) {
                this.speed += 0.3 * (20 * moved - this.speed);
                var numbers = this.gait.of(this.animal, this.upright);
                this.share =
                        this.phase.stepsBack()
                                ? 0
                                : MassRules.runClipShare(
                                        this.speed,
                                        numbers.walkClipSpeed(),
                                        numbers.runClipSpeed());
            }
            if (!this.walked) {
                this.previousShare = this.share;
            }
            this.walked = this.phase.isWalking();
            if (!this.walked) {
                this.speed = 0;
            }
        }

        void record(RenderPassInfo<LivingEntityRenderState> info) {
            var state = info.renderState();
            ControllerState[] controllers =
                    state.getGeckolibData(DataTickets.ANIMATION_CONTROLLER_STATES);
            AnimatableManager<?> manager = state.getGeckolibData(DataTickets.ANIMATABLE_MANAGER);
            if (controllers == null || manager == null) {
                return;
            }
            float part = state.getPartialTick();
            double point = this.phase.pointAt(part);
            double mix = this.phase.shareAt(part);
            double expected = this.previousShare + part * (this.share - this.previousShare);
            if (this.compare && !(Math.abs(mix - expected) < 0.00001) && this.failure == null) {
                this.failure =
                        this.model
                                + " at "
                                + state.getAnimatableAge()
                                + " share "
                                + mix
                                + " instead of "
                                + expected
                                + " at speed "
                                + this.speed;
            }
            if (this.upright && !this.model.equals("parasaurolophus") && this.failure == null) {
                this.failure = this.model + " selected the Parasaurolophus gait";
            }
            String clip = this.upright ? UPRIGHT : AnimalScene.GAIT;
            var played = PlayedClip.of(manager, clip);
            Map<String, BoneSnapshot> pose = new HashMap<>();
            Map<String, Quaternionf> wanted = new HashMap<>();
            Map<String, Quaternionf> bare = this.compare ? new HashMap<>() : Map.of();
            boolean hasGait = false;
            boolean blending = false;
            for (ControllerState controller : controllers) {
                boolean gaitHere = controller.animationPoint().animation().name().equals(clip);
                hasGait |= gaitHere;
                blending |= gaitHere && controller.transitionTime() >= 0;
                if (this.compare || this.feet) {
                    AnimationPoint old = controller.prevAnimationPoint();
                    boolean fades =
                            old != null
                                    && old.animation().name().equals(clip)
                                    && !this.phase.isWalking();
                    ControllerState source =
                            this.compare && (gaitHere || fades)
                                    ? mixed(controller, point, expected, fades, bare)
                                    : controller;
                    AnimationProcessor.createBoneSnapshots(
                            source,
                            name ->
                                    info.model()
                                            .getBone(name)
                                            .map(bone ->
                                                    pose.computeIfAbsent(
                                                            name, _ -> BoneSnapshot.create(bone))));
                }
            }
            if (this.compare) {
                pose.forEach((name, bone) -> {
                    if (leg(name) != null) {
                        wanted.put(
                                name,
                                new Quaternionf()
                                        .rotationZYX(
                                                bone.getRotZ(), bone.getRotY(), bone.getRotX()));
                    }
                });
            }
            // Recover the fraction from the actual position. A renderer that delays both
            // animation time and yaw must not be able to use its own time to pass the yaw test.
            double dx = this.animal.getX() - this.animal.xo;
            double dz = this.animal.getZ() - this.animal.zo;
            double squared = dx * dx + dz * dz;
            float positionPart =
                    squared < 1.0e-12
                            ? part
                            : (float)
                                    (((state.x - this.animal.xo) * dx
                                                    + (state.z - this.animal.zo) * dz)
                                            / squared);
            float yaw = Mth.rotLerp(positionPart, this.animal.yBodyRotO, this.animal.yBodyRot);
            float entity = Mth.rotLerp(positionPart, this.animal.yRotO, this.animal.getYRot());
            Frame frame =
                    new Frame(
                            state.getAnimatableAge(),
                            state.x,
                            state.z,
                            state.bodyRot,
                            yaw,
                            entity,
                            point,
                            mix,
                            this.phase.isWalking(),
                            blending,
                            this.animal.getEntityData().get(Dinosaur.REVERSING),
                            clip,
                            bare,
                            new HashMap<>(),
                            this.feet ? StopAndStanceClientGameTest.feet(pose) : Map.of());
            this.samples.add(new Sample(frame, played != null && hasGait, wanted));
        }

        List<Frame> judge() {
            if (this.failure != null) {
                throw new IllegalStateException(this.failure);
            }
            require(
                    !this.samples.isEmpty() && this.samples.size() == this.poses.size(),
                    this.model
                            + " drawings "
                            + this.poses.size()
                            + " samples "
                            + this.samples.size());
            List<Frame> frames = new ArrayList<>();
            String empty = Animation.generateWaitAnimation(0.05).name();
            for (int i = 0; i < this.samples.size(); i++) {
                Sample sample = this.samples.get(i);
                Frame frame = sample.frame;
                DrawnPoses.Frame pose = this.poses.get(i);
                String where = this.model + " at " + frame.age;
                require(frame.age == pose.age(), where + " wrong drawing " + pose.age());
                String clip = pose.gaitClip();
                boolean gaitHere = frame.clip.equals(clip);
                require(gaitHere || clip == null || empty.equals(clip), where + " plays " + clip);
                require(
                        frame.walking ? gaitHere && sample.playing : !gaitHere,
                        where + " walking " + frame.walking + " plays " + clip);
                frame.rotations.putAll(pose.rotations());
                if (frame.walking) {
                    require(
                            pose.rotations().keySet().stream().anyMatch(b -> leg(b) != null),
                            where + " no legs");
                }
                if (this.compare) {
                    for (var target : sample.wanted.entrySet()) {
                        String bone = target.getKey();
                        require(pose.rotations().containsKey(bone), where + " missing " + bone);
                        double error = angle(frame.rotation(bone), target.getValue());
                        require(error <= POSE_ERROR, where + " " + bone + " off by " + error);
                    }
                }
                frames.add(frame);
            }
            return frames;
        }

        // Substitute independently sampled leg rotations only. GeckoLib still applies the live
        // previous pose, easing, transition time and all other controllers (including stance).
        private ControllerState mixed(
                ControllerState state,
                double point,
                double mix,
                boolean fades,
                Map<String, Quaternionf> bare) {
            boolean two = this.upright;
            var numbers = this.gait.of(this.animal, two);
            Animation walk = PlayedClip.inFile(this.model, two ? "move.walk_upright" : "move.walk");
            Animation run =
                    this.gait.hasTwoGaits(this.animal) && !two
                            ? null
                            : PlayedClip.inFile(
                                    this.model,
                                    this.model.equals("triceratops") ? "Sprint " : "run");
            Animation original =
                    (fades ? state.prevAnimationPoint() : state.animationPoint()).animation();
            BoneAnimation[] bones = original.boneAnimations().clone();
            // A clip that fades out keeps only the bones of the one that follows it.
            if (!fades && this.checkedClips.add(original)) {
                var actual = new HashSet<String>();
                for (BoneAnimation bone : bones) {
                    actual.add(bone.boneName());
                }
                checkBones(walk, actual);
                if (run != null) {
                    checkBones(run, actual);
                }
            }
            Map<Double, Map<String, Vector3f>> byShift = new HashMap<>();
            for (int i = 0; i < bones.length; i++) {
                BoneAnimation bone = bones[i];
                Leg leg = leg(bone.boneName());
                double shift =
                        leg != null && leg.ordinal() < numbers.legShifts().length
                                ? numbers.legShifts()[leg.ordinal()]
                                : 0;
                var turns =
                        byShift.computeIfAbsent(
                                shift,
                                _ ->
                                        turns(
                                                state,
                                                walk,
                                                run,
                                                point + mix * shift,
                                                numbers.runShift() + shift,
                                                mix));
                Vector3f turn = turns.get(bone.boneName());
                if (turn == null && mix == 0) {
                    // A leg bone keyed only in the run is at rest in a pure walk.
                    turn = new Vector3f();
                }
                if (turn != null) {
                    // Save the clip mix before GeckoLib applies transitions and stance weights.
                    bare.put(
                            bone.boneName(), new Quaternionf().rotationZYX(turn.z, turn.y, turn.x));
                    if (leg == null) {
                        continue;
                    }
                    var keys = bone.rotationKeyFrames();
                    var rotation =
                            new KeyframeStack(
                                    key(turn.x, keys.xKeyframes()),
                                    key(turn.y, keys.yKeyframes()),
                                    key(turn.z, keys.zKeyframes()));
                    bones[i] =
                            new BoneAnimation(
                                    bone.boneName(),
                                    rotation,
                                    bone.positionKeyFrames(),
                                    bone.scaleKeyFrames());
                }
            }
            Animation made =
                    new Animation(
                            original.name(),
                            original.length(),
                            original.loopType(),
                            bones,
                            original.usedVariables(),
                            Animation.KeyframeMarkers.EMPTY);
            AnimationPoint at = AnimationPoint.createFor(made, null, LoopType.LOOP, 0);
            return new ControllerState(
                    fades ? state.animationPoint() : at,
                    fades ? at : state.prevAnimationPoint(),
                    state.transitionTime(),
                    state.transitionTicks(),
                    state.additive(),
                    state.easingOverride(),
                    state.renderState(),
                    state.queryValues());
        }

        private void checkBones(Animation source, Set<String> actual) {
            for (BoneAnimation bone : source.boneAnimations()) {
                if (leg(bone.boneName()) != null && !actual.contains(bone.boneName())) {
                    this.failure = this.model + " gait omitted " + bone.boneName();
                }
            }
        }

        private static Keyframe[] key(float value, Keyframe[] keys) {
            Constant fixed = new Constant(value);
            return new Keyframe[] {new Keyframe(0, 0, fixed, fixed, keys[0].easingType())};
        }

        private static Map<String, Vector3f> turns(
                ControllerState state,
                Animation walk,
                @Nullable Animation run,
                double point,
                double shift,
                double mix) {
            var slow = sample(state, walk, point);
            if (run == null || mix == 0) {
                return slow;
            }
            var fast = sample(state, run, point - shift);
            fast.keySet().forEach(name -> slow.putIfAbsent(name, new Vector3f()));
            slow.forEach((name, a) -> {
                Vector3f b = fast.getOrDefault(name, new Vector3f());
                if (mix == 1) {
                    a.set(b);
                } else if (!a.equals(b)) {
                    new Quaternionf()
                            .rotationZYX(a.z, a.y, a.x)
                            .nlerp(new Quaternionf().rotationZYX(b.z, b.y, b.x), (float) mix)
                            .getEulerAnglesZYX(a);
                }
            });
            return slow;
        }

        private static Map<String, Vector3f> sample(
                ControllerState frame, Animation clip, double cycle) {
            double seconds = Math.max(1.0e-5, (cycle - Math.floor(cycle)) * clip.length());
            AnimationPoint point = AnimationPoint.createFor(clip, null, LoopType.LOOP, seconds);
            ControllerState state =
                    new ControllerState(
                            point,
                            null,
                            -1,
                            0,
                            false,
                            null,
                            frame.renderState(),
                            frame.queryValues());
            Map<String, Vector3f> turns = new HashMap<>();
            for (int i = 0; i < clip.boneAnimations().length; i++) {
                String name = clip.boneAnimations()[i].boneName();
                Vector3f turn = new Vector3f();
                for (var axis : AnimationPoint.Axis.values()) {
                    turn.setComponent(
                            axis.index,
                            AnimationProcessor.findAnimationPointValue(
                                    null,
                                    state,
                                    point,
                                    null,
                                    i,
                                    AnimationPoint.Transform.ROTATION,
                                    axis,
                                    null));
                }
                turns.put(name, turn);
            }
            return turns;
        }
    }
}
