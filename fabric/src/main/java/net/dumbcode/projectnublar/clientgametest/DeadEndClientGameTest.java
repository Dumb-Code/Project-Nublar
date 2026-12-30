package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.START;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Frame;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Model;
import net.dumbcode.projectnublar.clientgametest.GaitMixClientGameTest.Recording;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * Backing out of a blind lane and counting footfalls on the integrated server.
 *
 * <p>Each {@code f22_exit_<model>_back} shows the animal stepping tail first toward the open end,
 * with its head toward the stone. The near wall is transparent. In {@code _out} it has swung round
 * and is striding head first into open grass.
 */
public final class DeadEndClientGameTest implements FabricClientGameTest {
    private static final int LENGTH = 10;
    private static final int ROW = 12;
    private static final int LIMIT = 900;
    // GaitMix.Phase.followWalk measures blocks per tick, even between partial ticks here.
    private static final double LEAST_MOVE_BLOCKS = 0.003;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.hiddenHudView(65)) {
                TestSpecies.keepMainIdle(context);
                for (Model model : Model.values()) {
                    backOut(scene, model);
                }
                sounds(scene, Model.REX);
                sounds(scene, Model.TRIKE);
            }
        }
    }

    private static void backOut(AnimalScene scene, Model model) {
        double distance = Math.max(13, 3.5 * model.body.boxHeight);
        scene.lookFrom(START.add(10, distance * 0.6, -distance), START.add(10, 2, 0));
        int width =
                switch (model.body) {
                    case BRACHIOSAURUS -> 4;
                    case TYRANNOSAURUS, TRICERATOPS, PARASAUROLOPHUS -> 3;
                    default -> 2;
                };
        int first = ROW - width / 2;
        int last = first + width;
        scene.fill(
                new BlockPos(0, GROUND_Y, first - 1),
                new BlockPos(LENGTH, GROUND_Y + 5, last),
                Blocks.STONE);
        scene.fill(
                new BlockPos(1, GROUND_Y, first),
                new BlockPos(LENGTH, GROUND_Y + 5, last - 1),
                Blocks.AIR);
        scene.fill(
                new BlockPos(1, GROUND_Y, first - 1),
                new BlockPos(LENGTH, GROUND_Y + 5, first - 1),
                Blocks.BARRIER);
        double x = 1.3 + model.body.type().getDimensions().width() / 2;
        Vec3 start = new Vec3(x, GROUND_Y, first + width / 2.0);
        UUID id = model.spawn(scene, start, AnimalScene.WEST);
        String name = "f22_exit_" + model.file;
        try (Recording recording = new Recording(scene, id, true, false)) {
            BlockPos goal = new BlockPos(LENGTH + 15, GROUND_Y, ROW);
            scene.runOnServer(
                    id,
                    animal ->
                            BrainUtil.setMemory(
                                    animal,
                                    MemoryModuleType.WALK_TARGET,
                                    new WalkTarget(goal, 1F, 0)));
            TurnRoundClientGameTest.walkTo(scene, id, goal);
            scene.waitForClient(
                    id,
                    animal ->
                            animal.getX() > x + 2 && animal.getEntityData().get(Dinosaur.REVERSING),
                    LIMIT,
                    name + " backs");
            scene.capture(name + "_back", id);
            // A long animal can already be past the exit while it is still backing up.
            scene.waitForClient(id, DeadEndClientGameTest::facesOut, LIMIT, name + " turns out");
            double turnedAt = scene.onClient(id, Dinosaur::getX);
            scene.waitForClient(
                    id,
                    animal ->
                            animal.getX() > LENGTH + 7
                                    && animal.getX() >= turnedAt + 1
                                    && facesOut(animal)
                                    && animal.getX() - animal.xo >= LEAST_MOVE_BLOCKS
                                    && GaitMixClientGameTest.phase(animal).isWalking(),
                    LIMIT,
                    name + " leaves");
            scene.capture(name + "_out", id);
            check(recording.finish(), name);
        }
        scene.discard(id);
        scene.fill(
                new BlockPos(0, GROUND_Y, first - 1),
                new BlockPos(LENGTH, GROUND_Y + 5, last),
                Blocks.AIR);
    }

    private static boolean facesOut(Dinosaur animal) {
        return !animal.getEntityData().get(Dinosaur.REVERSING)
                && Mth.degreesDifferenceAbs(EAST, animal.yBodyRot) <= 45;
    }

    private static void check(List<Frame> frames, String name) {
        int lastBack = -1;
        int firstForward = -1;
        int markedBack = 0;
        double backed = 0;
        for (int i = 1; i < frames.size(); i++) {
            Frame before = frames.get(i - 1);
            Frame now = frames.get(i);
            double ticks = now.age() - before.age();
            if (ticks <= 0) {
                continue;
            }
            double way = now.aheadOf(before);
            double speed = way / ticks;
            if (speed <= -LEAST_MOVE_BLOCKS) {
                if (now.reversing()) {
                    markedBack++;
                }
                require(firstForward < 0, name + " reversed again at " + now.age());
                require(
                        now.walking() && now.share() == 0 && now.point() < before.point(),
                        name
                                + " backed from "
                                + before.point()
                                + " to "
                                + now.point()
                                + " at share "
                                + now.share()
                                + " tick "
                                + now.age());
                lastBack = i;
                backed -= way;
            } else if (lastBack >= 0 && firstForward < 0 && speed >= LEAST_MOVE_BLOCKS) {
                firstForward = i;
                require(
                        now.point() > before.point(),
                        name + " phase still falling at " + now.age());
            }
        }
        require(
                markedBack > 0 && backed > 2 && firstForward > lastBack,
                name + " no marked change after " + backed);
        for (int i = lastBack; i <= firstForward; i++) {
            Frame now = frames.get(i);
            Frame before = frames.get(i - 1);
            require(
                    now.age() - before.age() <= 1.001,
                    name + " missed the hand-over at " + now.age());
            if (now.age() != before.age()) {
                require(now.footMoved(before), name + " frozen foot at " + now.age());
            }
        }
    }

    // As in StepSoundGameTests, count the actual calls for the sound of the ground.
    // Forward them too. Hearing range and the number of available audio channels cannot bias it.
    private static final class Sounds {
        private int count;

        void hear(Dinosaur animal, SoundEvent sound) {
            if (sound == animal.getBlockStateOn().getSoundType().getStepSound()) {
                this.count++;
            }
        }

        UUID spawn(AnimalScene scene, Model model) {
            UUID id =
                    scene.world
                            .getServer()
                            .computeOnServer(server -> {
                                var level = server.overworld();
                                Dinosaur animal =
                                        model == Model.REX
                                                ? new TyrannosaurusRexEntity(
                                                        EntityInit.TYRANNOSAURUS_REX.get(), level) {
                                                    @Override
                                                    public void playSound(
                                                            SoundEvent sound,
                                                            float volume,
                                                            float pitch) {
                                                        hear(this, sound);
                                                        super.playSound(sound, volume, pitch);
                                                    }
                                                }
                                                : new TriceratopsEntity(
                                                        EntityInit.TRICERATOPS.get(), level) {
                                                    @Override
                                                    public void playSound(
                                                            SoundEvent sound,
                                                            float volume,
                                                            float pitch) {
                                                        hear(this, sound);
                                                        super.playSound(sound, volume, pitch);
                                                    }
                                                };
                                animal.snapTo(START.x, START.y, START.z, EAST, 0);
                                animal.setYBodyRot(EAST);
                                animal.setYHeadRot(EAST);
                                animal.prepareSpawn(model.body.cleanGenome(), 1);
                                animal.removeFreeWill();
                                require(level.addFreshEntity(animal), "No " + model);
                                return animal.getUUID();
                            });
            scene.context.waitFor(client -> client.level.getEntity(id) instanceof Dinosaur);
            BakedSkins.await(scene.context, id);
            scene.context.waitTicks(15);
            return id;
        }

        int check(AnimalScene scene, UUID id, Recording recording, String when) {
            scene.context.waitTicks(20);
            int heard = scene.onServer(id, _ -> this.count);
            int contacts = recording.contacts();
            require(
                    heard == contacts,
                    when + " gave " + heard + " sounds for " + contacts + " contacts");
            return heard;
        }
    }

    private static void sounds(AnimalScene scene, Model model) {
        scene.lookFrom(START.add(6, 6, -13), START.add(6, 2, 0));
        Sounds sounds = new Sounds();
        UUID id = sounds.spawn(scene, model);
        double pace = scene.onServer(id, animal -> animal.ownMoveControl().backPace());
        try (Recording recording = new Recording(scene, id, false, false)) {
            try (Restore _ = GaitMixClientGameTest.drive(scene, id, pace)) {
                scene.context.waitTicks(80);
            }
            int stopped = sounds.check(scene, id, recording, model + " stop");
            require(stopped > 0, model + " no sound before stop");
            double x = scene.onServer(id, Dinosaur::getX);
            scene.runOnServer(id, animal -> animal.setDeltaMovement(new Vec3(0.6, 0, 0)));
            require(
                    sounds.check(scene, id, recording, model + " push") == stopped,
                    model + " sounded on a push");
            require(scene.onServer(id, Dinosaur::getX) > x + 0.1, model + " push did not move it");
            try (Restore _ = GaitMixClientGameTest.drive(scene, id, pace)) {
                scene.context.waitTicks(60);
            }
            int resumed = sounds.check(scene, id, recording, model + " resume");
            require(resumed > stopped, model + " no new steps");
            try (Restore _ = GaitMixClientGameTest.drive(scene, id, -pace)) {
                scene.context.waitTicks(100);
            }
            int back = scene.onServer(id, _ -> sounds.count);
            require(
                    back > resumed
                            && scene.onClient(
                                    id, animal -> animal.getEntityData().get(Dinosaur.REVERSING)),
                    model + " no backward steps");
            try (Restore _ = GaitMixClientGameTest.drive(scene, id, pace)) {
                scene.context.waitTicks(70);
            }
            require(
                    sounds.check(scene, id, recording, model + " reverse to forward") > back,
                    model + " no new steps after reversing");
            List<Frame> frames = recording.finish();
            require(frames.stream().anyMatch(Frame::reversing), model + " never reversed");
        }
        scene.discard(id);
    }
}
