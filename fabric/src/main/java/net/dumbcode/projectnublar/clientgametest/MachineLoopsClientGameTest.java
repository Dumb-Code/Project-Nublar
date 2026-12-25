package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.WorkLoopSound;
import net.dumbcode.projectnublar.client.machine.WorkLoops;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The work loops that the sound engine really plays (F1.14 scene S2; audits 658, 2 and 817). The
 * test takes no picture: it reads the loop of the sound engine once in each client tick.
 *
 * <ul>
 *   <li>A Sequencer that works has exactly one loop within 20 ticks after its start, after a reload
 *       of the sounds, after a start with the Blocks volume at 0 that is then turned up, and after
 *       the player went away and came back. It has none after its work ends, or when it is gone.
 *   <li>The volume of the loop rises over 10 ticks. It is about half in the middle of the fade out
 *       and 0 at the end. Work that starts again during the fade raises the same loop. A break
 *       during the fade gives silence in the next tick.
 *   <li>The pitch of a advanced generator's loop is 0.95 with no load, 1.00 at half load and 1.05
 *       at full load, and it moves by at most 0.01 in a tick, up and down.
 * </ul>
 */
public final class MachineLoopsClientGameTest implements FabricClientGameTest {
    private static final BlockPos SEQUENCER = new BlockPos(4, -60, 0);
    private static final BlockPos GENERATOR = new BlockPos(16, -60, 0);
    private static final Vec3 NEAR = new Vec3(9, -60, -5);
    private static final Vec3 AWAY = new Vec3(600, -60, 0);

    private static final int BACK_TICKS = 20;
    private static final int WATCH_TICKS = 25;
    private static final int SYNC_TIMEOUT_TICKS = 400;
    private static final int FADE_IN_TICKS = 10;
    private static final int FADE_OUT_TICKS = 40;
    private static final int TICK_SLACK = 2;
    private static final float FADE_SLACK = 0.051F;
    private static final float FLOAT_SLACK = 0.0001F;

    /** The fade at which the work starts again, or the machine breaks. */
    private static final float IN_THE_FADE = 0.7F;

    private static final float NO_LOAD_PITCH = 0.95F;
    private static final float HALF_LOAD_PITCH = 1.00F;
    private static final float FULL_LOAD_PITCH = 1.05F;
    private static final float MOST_PITCH_STEP = 0.01F;
    private static final float PITCH_SLACK = 0.002F;

    /** The load reaches the client at the next refresh, and a whole sweep takes 10 ticks. */
    private static final int PITCH_WATCH_TICKS = 60;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            site.scene.input.stand(NEAR, Vec3.atCenterOf(SEQUENCER));
            site.server(level -> {
                MachineChainClientGameTest.placeSequencer(level, SEQUENCER);
                sequencer(level.getBlockEntity(SEQUENCER))
                        .setItem(
                                SequencerMachine.SLOT_STORAGE,
                                new ItemStack(ItemInit.HARD_DRIVE.get()));
            });
            Fixture.waitForMachine(context, SEQUENCER, BlockInit.SEQUENCER.block().get());
            try (Loops loops = new Loops(site, SEQUENCER)) {
                loops.requireNone("before the work");
                startAndEnd(loops);
                turnUpFromSilence(loops);
                reload(loops);
                goAwayAndComeBack(loops);
                startAgainInTheFade(loops);
                breakInTheFade(loops);
            }
            followTheLoad(site);
        }
    }

    private static SequencerBlockEntity sequencer(@Nullable BlockEntity entity) {
        require(entity instanceof SequencerBlockEntity, "Missing the Sequencer at " + SEQUENCER);
        return (SequencerBlockEntity) entity;
    }

    /** Puts the sample in, which starts the work, or takes it out, which ends it. */
    private static void work(Site site, boolean works) {
        site.server(level ->
                sequencer(level.getBlockEntity(SEQUENCER))
                        .setItem(
                                SequencerMachine.SLOT_DNA_INPUT,
                                works ? SequencerMachine.rigSample() : ItemStack.EMPTY));
        site.context.waitFor(
                client -> sequencer(client.level.getBlockEntity(SEQUENCER)).isActive() == works,
                SYNC_TIMEOUT_TICKS);
    }

    // The volume (audit 2).

    private static void startAndEnd(Loops loops) {
        work(loops.site, true);
        List<Float> rise = loops.fades(FADE_IN_TICKS + WATCH_TICKS);
        float before = 0;
        for (float fade : rise) {
            require(
                    fade >= before && fade - before <= 1F / FADE_IN_TICKS + FLOAT_SLACK
                            || before == 0 && fade <= 0.3F,
                    "The loop does not rise over " + FADE_IN_TICKS + " ticks: " + rise);
            before = fade;
        }
        require(
                rise.getFirst() < 1 && rise.get(FADE_IN_TICKS) == 1 && before == 1,
                "The loop is not at its full volume after " + FADE_IN_TICKS + " ticks: " + rise);
        loops.requireOne("after the start");

        WorkLoopSound sound = loops.site.context.computeOnClient(loops::playing);
        work(loops.site, false);
        List<Float> fall = loops.fades(FADE_OUT_TICKS + WATCH_TICKS);
        // The first reading comes some ticks after the end of the work. Count from full volume.
        int late = Math.round((1 - fall.getFirst()) * FADE_OUT_TICKS);
        require(late < FADE_OUT_TICKS / 2, "The fade out was read too late: " + fall);
        float middle = fall.get(FADE_OUT_TICKS / 2 - late);
        require(
                Math.abs(middle - 0.5F) <= FADE_SLACK,
                "In the middle of the fade out the volume is " + middle + ": " + fall);
        require(
                Math.abs(fall.size() + late - FADE_OUT_TICKS) <= TICK_SLACK,
                "The fade out took " + (fall.size() + late) + " ticks: " + fall);
        loops.site.context.runOnClient(client ->
                require(
                        sound.fade() == 0 && sound.isStopped(),
                        "The loop ended at the volume " + sound.fade()));
        loops.requireNone("after the end of the work");
    }

    private static void startAgainInTheFade(Loops loops) {
        WorkLoopSound sound = loops.site.context.computeOnClient(loops::playing);
        work(loops.site, false);
        loops.waitForFade(IN_THE_FADE);
        int starts = loops.sounds.size();
        work(loops.site, true);
        List<Float> fades = loops.fades(BACK_TICKS);
        require(
                fades.getFirst() > 0 && fades.getLast() == 1,
                "The loop did not come back out of its fade: " + fades);
        loops.requireOne("after a new start during the fade");
        require(
                loops.sounds.size() == starts
                        && loops.site.context.computeOnClient(loops::playing) == sound,
                "The new start during the fade made another loop");
    }

    private static void breakInTheFade(Loops loops) {
        Site site = loops.site;
        work(site, false);
        loops.waitForFade(IN_THE_FADE);
        site.server(level -> level.destroyBlock(SEQUENCER, false));
        site.context.waitFor(client -> client.level.getBlockEntity(SEQUENCER) == null);
        site.context.waitTick();
        site.context.runOnClient(client ->
                require(
                        loops.active(client) == 0,
                        "The loop of the broken machine still plays in the next tick"));
        loops.requireNone("after the break");
    }

    // One loop comes back (audit 658).

    private static void turnUpFromSilence(Loops loops) {
        ClientGameTestContext context = loops.site.context;
        double before =
                context.computeOnClient(client ->
                        client.options.getSoundSourceOptionInstance(SoundSource.BLOCKS).get());
        setBlocksVolume(context, 0);
        try {
            work(loops.site, true);
            context.waitTicks(WATCH_TICKS);
        } finally {
            setBlocksVolume(context, before);
        }
        require(before > 0, "The Blocks volume was 0 from the start");
        loops.awaitOne("after a start at the volume 0 that was turned up");
        context.runOnClient(client ->
                require(loops.playing(client).fade() == 1, "The loop is not at full volume"));
    }

    private static void setBlocksVolume(ClientGameTestContext context, double volume) {
        context.runOnClient(client ->
                client.options.getSoundSourceOptionInstance(SoundSource.BLOCKS).set(volume));
    }

    private static void reload(Loops loops) {
        WorkLoopSound old = loops.site.context.computeOnClient(loops::playing);
        // F3 + T and a new sound device end in this call.
        loops.site.context.runOnClient(client -> client.getSoundManager().reload());
        loops.awaitOne("after a reload of the sounds");
        require(
                loops.site.context.computeOnClient(loops::playing) != old,
                "The reload did not stop the old loop, so this proves nothing");
    }

    private static void goAwayAndComeBack(Loops loops) {
        Site site = loops.site;
        SequencerBlockEntity owner =
                site.context.computeOnClient(
                        client -> sequencer(client.level.getBlockEntity(SEQUENCER)));
        site.context.runOnClient(client ->
                require(
                        !owner.isRemoved() && WorkLoops.playing(owner) != null,
                        "No live Sequencer loop before leaving " + SEQUENCER));
        site.scene.input.stand(AWAY, AWAY.add(1, 1, 0));
        // The view can lose the chunk before the sound's owner is removed.
        site.context.waitFor(client -> owner.isRemoved(), SYNC_TIMEOUT_TICKS);
        site.context.waitTick();
        site.context.runOnClient(client ->
                require(
                        WorkLoops.playing(owner) == null && loops.active(client) == 0,
                        "A loop survived the tick after removal at " + SEQUENCER));
        site.scene.input.stand(NEAR, Vec3.atCenterOf(SEQUENCER));
        site.context.waitFor(
                client ->
                        client.level.getBlockEntity(SEQUENCER)
                                        instanceof SequencerBlockEntity machine
                                && machine != owner
                                && machine.isActive(),
                SYNC_TIMEOUT_TICKS);
        loops.awaitOne("after the player came back");
    }

    // The pitch (audit 817).

    private static void followTheLoad(Site site) {
        AdvancedGeneratorFixtures generator = site.place(GENERATOR, Direction.SOUTH);
        site.server(level -> generator.fuel(8));
        site.start(generator);
        site.waitAge(GENERATOR, Site.RUNNING_AGE);
        int full = NublarConfig.advancedOutputFePerTick();
        try (Loops loops = new Loops(site, GENERATOR)) {
            burnOn(loops, generator);
            requirePitch(loops, NO_LOAD_PITCH, "with no load");
            TestConsumerBlockEntity load = site.load(generator, full / 2);
            burnOn(loops, generator);
            requirePitch(loops, HALF_LOAD_PITCH, "at half load");
            site.server(level -> load.setRatedDrawFePerTick(full));
            burnOn(loops, generator);
            requirePitch(loops, FULL_LOAD_PITCH, "at full load");
            site.server(level -> load.setRatedDrawFePerTick(full / 2));
            burnOn(loops, generator);
            requirePitch(loops, HALF_LOAD_PITCH, "back at half load");
            site.server(level ->
                    level.setBlockAndUpdate(load.getBlockPos(), Blocks.AIR.defaultBlockState()));
            burnOn(loops, generator);
            requirePitch(loops, NO_LOAD_PITCH, "with no load again");
        }
    }

    /** Empties the buffer: a generator with a full one burns no fuel, so it has no loop. */
    private static void burnOn(Loops loops, AdvancedGeneratorFixtures generator) {
        require(
                NublarConfig.advancedBufferFe()
                        > NublarConfig.advancedOutputFePerTick() * (PITCH_WATCH_TICKS + BACK_TICKS),
                "The buffer is full before the end of the reading");
        loops.site.server(level -> generator.core().buffer().setEnergy(0));
        loops.site.context.waitFor(client -> loops.playing(client) != null, BACK_TICKS);
    }

    /** Requires the pitch to reach this value and to stay, in steps of at most 0.01. */
    private static void requirePitch(Loops loops, float wanted, String when) {
        List<Float> pitches = new ArrayList<>();
        for (int tick = 0; tick < PITCH_WATCH_TICKS; tick++) {
            pitches.add(
                    loops.site.context.computeOnClient(client -> {
                        WorkLoopSound sound = loops.playing(client);
                        require(sound != null, "The generator has no loop " + when);
                        return sound.shownPitch();
                    }));
            loops.site.context.waitTick();
        }
        for (int i = 1; i < pitches.size(); i++) {
            require(
                    Math.abs(pitches.get(i) - pitches.get(i - 1)) <= MOST_PITCH_STEP + FLOAT_SLACK,
                    "The pitch jumps " + when + ": " + pitches);
        }
        require(
                Math.abs(pitches.getLast() - wanted) <= PITCH_SLACK,
                "The pitch " + when + " is not " + wanted + ": " + pitches);
    }

    /** Every work loop that the sound engine got for one block since the start of this probe. */
    private static final class Loops implements SoundEventListener, AutoCloseable {
        private final Site site;
        private final BlockPos owner;

        /** Client thread only while a tick runs. */
        private final List<WorkLoopSound> sounds = new ArrayList<>();

        Loops(Site site, BlockPos owner) {
            this.site = site;
            this.owner = owner;
            site.context.runOnClient(client -> {
                WorkLoopSound now = playing(client);
                if (now != null) {
                    this.sounds.add(now);
                }
                client.getSoundManager().addListener(this);
            });
        }

        @Override
        public void onPlaySound(SoundInstance sound, WeighedSoundEvents event, float range) {
            if (sound instanceof WorkLoopSound loop) {
                this.sounds.add(loop);
            }
        }

        /** Returns the loop of the owner, or null. Client thread only. */
        @Nullable
        WorkLoopSound playing(Minecraft client) {
            BlockEntity entity = client.level.getBlockEntity(this.owner);
            return entity == null ? null : WorkLoops.playing(entity);
        }

        /** Returns how many loops the sound engine plays now. Client thread only. */
        int active(Minecraft client) {
            return (int)
                    this.sounds.stream()
                            .distinct()
                            .filter(sound ->
                                    !sound.isStopped() && client.getSoundManager().isActive(sound))
                            .count();
        }

        void awaitOne(String when) {
            try {
                this.site.context.waitFor(client -> playing(client) != null, BACK_TICKS);
            } catch (AssertionError timeout) {
                throw new AssertionError("No loop in " + BACK_TICKS + " ticks " + when, timeout);
            }
            requireOne(when);
        }

        /** Requires exactly one loop in each tick of a time that is longer than a check. */
        void requireOne(String when) {
            for (int tick = 0; tick < WATCH_TICKS; tick++) {
                this.site.context.runOnClient(client ->
                        require(
                                playing(client) != null && active(client) == 1,
                                active(client) + " loops play " + when));
                this.site.context.waitTick();
            }
        }

        void requireNone(String when) {
            for (int tick = 0; tick < WATCH_TICKS; tick++) {
                this.site.context.runOnClient(client ->
                        require(
                                playing(client) == null && active(client) == 0,
                                active(client) + " loops play " + when));
                this.site.context.waitTick();
            }
        }

        /** Returns the volume of the loop in each tick, until it ends or this many ticks passed. */
        List<Float> fades(int ticks) {
            List<Float> fades = new ArrayList<>();
            for (int tick = 0; tick < ticks; tick++) {
                Float fade =
                        this.site.context.computeOnClient(client -> {
                            WorkLoopSound sound = playing(client);
                            return sound == null ? null : (Float) sound.fade();
                        });
                if (fade == null) {
                    break;
                }
                fades.add(fade);
                this.site.context.waitTick();
            }
            require(!fades.isEmpty(), "No loop plays, so there is no volume to read");
            return fades;
        }

        void waitForFade(float fade) {
            this.site.context.waitFor(
                    client -> {
                        WorkLoopSound sound = playing(client);
                        require(sound != null, "The loop ended before the volume " + fade);
                        return sound.fade() <= fade;
                    },
                    FADE_OUT_TICKS);
        }

        @Override
        public void close() {
            this.site.context.runOnClient(client -> client.getSoundManager().removeListener(this));
        }
    }
}
