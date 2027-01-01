package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.SteppedRaptor;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.Level;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * An adult Velociraptor whose rungs hold the behaviours that a test gives it. With {@link
 * #withNothingElse} it has these alone: it has no sensor, and it stands where it is. With {@link
 * #besideTheRealOnes} it is a real animal, and the test behaviours run beside its own.
 *
 * <p>The test opens and shuts the gate of a rung itself. The fight has none: it is due while the
 * animal has an attack target. The idle rung is always due. A gate that the test has opened or shut
 * is the test's from then on: whatever the animal itself writes into it in its brain tick, the pick
 * of the rung sees what the test wants. The gates that the test leaves alone are the animal's.
 */
final class TestRungs extends SteppedRaptor {
    /**
     * The rungs of the animal that is made now. The constructor of an animal asks for its
     * behaviours before a field of its own is set.
     */
    private static @Nullable Rungs inMaking;

    private final Rungs rungs;

    /** The gates that the test holds, and whether each is open. */
    private final Map<DinoActivity, Boolean> held = new EnumMap<>(DinoActivity.class);

    private int activityWrites;

    private TestRungs(Level level, Rungs rungs) {
        super(level);
        this.rungs = rungs;
    }

    /** Returns empty rungs for an animal that has only what the test puts into them. */
    static Rungs withNothingElse() {
        return new Rungs(false);
    }

    /** Returns empty rungs for an animal that has its own sensors and behaviours too. */
    static Rungs besideTheRealOnes() {
        return new Rungs(true);
    }

    /**
     * Makes a rung due from the next brain tick on, until {@link #shut}. It starts a tick later.
     */
    void open(DinoActivity rung) {
        this.hold(rung, true);
    }

    /** Ends a rung in the next brain tick, and keeps it from being due until {@link #open}. */
    void shut(DinoActivity rung) {
        this.hold(rung, false);
    }

    private void hold(DinoActivity rung, boolean isOpen) {
        this.held.put(rung, isOpen);
        this.writeGate(rung, isOpen);
    }

    private void writeGate(DinoActivity rung, boolean isOpen) {
        if (isOpen) {
            BrainUtil.setMemory(this, gateOf(rung), true);
        } else {
            BrainUtil.clearMemory(this, gateOf(rung));
        }
    }

    /** The pick of the rung, at the end of the brain tick. */
    @Override
    public Optional<Activity> getCurrentRelevantActivity(Predicate<Activity> canRunActivity) {
        this.held.forEach(this::writeGate);
        return super.getCurrentRelevantActivity(canRunActivity);
    }

    private static MemoryModuleType<Boolean> gateOf(DinoActivity rung) {
        return switch (rung) {
            case AVOID -> MemoryModuleTypeInit.AVOID_DUE.get();
            case HUNT -> MemoryModuleTypeInit.HUNT_DUE.get();
            case FEED -> MemoryModuleTypeInit.FEED_DUE.get();
            case REST -> MemoryModuleTypeInit.REST_DUE.get();
            case HERD_TRAVEL -> MemoryModuleTypeInit.HERD_TRAVEL_DUE.get();
            case BREED -> MemoryModuleTypeInit.BREED_DUE.get();
            case SOCIAL -> MemoryModuleTypeInit.SOCIAL_DUE.get();
            case CORE, FIGHT, IDLE -> throw new IllegalArgumentException(rung + " has no gate");
        };
    }

    /** Returns how often the byte of its activity has changed. */
    int activityWrites() {
        return this.activityWrites;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (Dinosaur.ACTIVITY.equals(accessor)) {
            this.activityWrites++;
        }
    }

    // Its brain.

    private Rungs rungs() {
        return this.rungs == null ? inMaking : this.rungs;
    }

    @Override
    public List<? extends ExtendedSensor<? extends Dinosaur>> getSensors(Dinosaur owner) {
        return this.rungs().hasRealOnes ? super.getSensors(owner) : List.of();
    }

    @Override
    public List<? extends BehaviorControl<?>> getAlwaysRunningBehaviours(Dinosaur owner) {
        return this.joined(super.getAlwaysRunningBehaviours(owner), DinoActivity.CORE);
    }

    @Override
    public List<? extends BehaviorControl<?>> getIdleBehaviours(Dinosaur owner) {
        return this.joined(super.getIdleBehaviours(owner), DinoActivity.IDLE);
    }

    @Override
    public List<? extends BehaviorControl<?>> getFightingBehaviours(Dinosaur owner) {
        return this.joined(super.getFightingBehaviours(owner), DinoActivity.FIGHT);
    }

    @Override
    protected List<BehaviorControl<? super Dinosaur>> rungBehaviours(Activity activity) {
        return joined(
                this.rungs().hasRealOnes ? super.rungBehaviours(activity) : List.of(),
                this.rungs().of(DinoActivity.of(activity)));
    }

    private List<BehaviorControl<?>> joined(
            List<? extends BehaviorControl<?>> realOnes, DinoActivity rung) {
        return joined(this.rungs().hasRealOnes ? realOnes : List.of(), this.rungs().of(rung));
    }

    private static <B> List<B> joined(List<? extends B> first, List<? extends B> second) {
        List<B> all = new ArrayList<>(first);
        all.addAll(second);
        return all;
    }

    /** What a test puts into the rungs of one animal, before it spawns it. */
    static final class Rungs {
        private final Map<DinoActivity, List<BehaviorControl<? super Dinosaur>>> own =
                new EnumMap<>(DinoActivity.class);
        private final boolean hasRealOnes;

        private Rungs(boolean hasRealOnes) {
            this.hasRealOnes = hasRealOnes;
        }

        /** Puts a behaviour into a rung, after those that are there. */
        void put(DinoActivity rung, BehaviorControl<? super Dinosaur> behaviour) {
            this.own.computeIfAbsent(rung, _ -> new ArrayList<>()).add(behaviour);
        }

        /** Puts a new recorder into a rung, after the behaviours that are there. */
        Recorder putRecorder(DinoActivity rung) {
            Recorder recorder = new Recorder();
            this.put(rung, recorder);
            return recorder;
        }

        /** Spawns the animal with its AI: it looks east, and its genome has nothing rolled. */
        TestRungs spawn(GameTestHelper helper, BlockPos pos) {
            inMaking = this;
            TestRungs animal = new TestRungs(helper.getLevel(), this);
            inMaking = null;
            GrowthGameTests.place(
                    helper, animal, pos, DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()), 1);
            animal.setNoAi(false);
            return animal;
        }

        private List<BehaviorControl<? super Dinosaur>> of(@Nullable DinoActivity rung) {
            return this.own.getOrDefault(rung, List.of());
        }
    }

    /**
     * A behaviour that only counts. It runs until the brain leaves its rung, or until a condition
     * of the test stops it ({@link #stopIf}).
     */
    static final class Recorder extends ExtendedBehaviour<Dinosaur> {
        private int starts;
        private int ticks;
        private int stops;

        Recorder() {
            this.noTimeout();
        }

        int starts() {
            return this.starts;
        }

        /** Returns in how many brain ticks it ran. It runs in the tick of its start too. */
        int ticks() {
            return this.ticks;
        }

        int stops() {
            return this.stops;
        }

        @Override
        public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
            return Set.of();
        }

        @Override
        protected void start(Dinosaur animal) {
            this.starts++;
        }

        @Override
        protected boolean shouldKeepRunning(Dinosaur animal) {
            return true;
        }

        @Override
        protected void tick(Dinosaur animal) {
            this.ticks++;
        }

        @Override
        protected void stop(Dinosaur animal) {
            this.stops++;
        }
    }
}
