package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.need;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryCondition;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.ExtendedBehaviour;
import net.tslat.smartbrainlib.library.object.MemoryTest;
import net.tslat.smartbrainlib.library.object.SquareRadius;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/**
 * The walk of a hunter that looks for prey. Only the brain of a species that can hunt holds it
 * ({@code SpeciesCapabilities}).
 */
public class SoloHuntRoamBehaviour <E extends Dinosaur> extends ExtendedBehaviour<E> {
    /** So many blocks round each place of a chunk that ticks are loaded: vanilla keeps 2 chunks on each side of it. */
    static final int LOADED_BLOCKS = 32;

    /** Vanilla's look at a place reads the blocks right beside it too. */
    static final int READ_BESIDE_BLOCKS = 1;

    /** The reach of a hunter near land that is not loaded, in blocks. */
    static final int NEAR_REACH = LOADED_BLOCKS - READ_BESIDE_BLOCKS;

    /** As {@link #NEAR_REACH}, for one with a home: vanilla moves its place by up to half the reach toward that. */
    static final int NEAR_REACH_WITH_HOME = NEAR_REACH * 2 / 3;

    private static final MemoryTest MEMORY_REQUIREMENTS = MemoryTest.builder(2).noMemory(MemoryModuleType.WALK_TARGET)
            .hasMemory(MemoryModuleTypeInit.HUNTING.get());

    private final Owner owner;
    protected BiFunction<E, Vec3, Float> speedModifier = (entity, targetPos) -> 1f;
    protected Predicate<E> avoidWaterPredicate = entity -> true;
    protected SquareRadius radius = new SquareRadius(10, 7);
    protected BiPredicate<E, Vec3> positionPredicate = (entity, pos) -> true;

    /**
     * Makes the walk of a hunter that looks for prey.
     *
     * @param owner whose the walk is
     */
    public SoloHuntRoamBehaviour(Owner owner) {
        this.owner = owner;
    }

    @Override
    public Set<MemoryCondition<?, ?>> getMemoryRequirements() {
        return MEMORY_REQUIREMENTS;
    }


    public SoloHuntRoamBehaviour<E> setRadius(double radius) {
        return setRadius(radius, radius);
    }


    public SoloHuntRoamBehaviour<E> setRadius(double xz, double y) {
        this.radius = new SquareRadius(xz, y);

        return this;
    }


    public SoloHuntRoamBehaviour<E> speedModifier(float modifier) {
        return speedModifier((entity, targetPos) -> modifier);
    }


    public SoloHuntRoamBehaviour<E> speedModifier(BiFunction<E, Vec3, Float> function) {
        this.speedModifier = function;

        return this;
    }


    public SoloHuntRoamBehaviour<E> walkTargetPredicate(BiPredicate<E, Vec3> predicate) {
        this.positionPredicate = predicate;

        return this;
    }


    public SoloHuntRoamBehaviour<E> dontAvoidWater() {
        return avoidWaterWhen(entity -> false);
    }


    public SoloHuntRoamBehaviour<E> avoidWaterWhen(Predicate<E> predicate) {
        this.avoidWaterPredicate = predicate;

        return this;
    }

    @Override
    protected boolean checkExtraStartConditions(ServerLevel level, E entity) {
        // Only an animal that hunts looks for prey: a young one does not. One that got up for its
        // close prey looks for no other.
        return entity.isAdult() && !BrainUtil.hasMemory(entity, MemoryModuleType.ATTACK_TARGET)
                && entity.ladderGates().closePrey() == null;
    }

    /** With no place to go to, it gives no walk. It starts only without one. */
    @Override
    protected void start(E entity) {
        this.owner.begin();
        Vec3 targetPos = getTargetPos(entity);
        if (targetPos != null && this.positionPredicate.test(entity, targetPos)) {
            float speed = this.speedModifier.apply(entity, targetPos);
            entity.setWalk(this.owner, new WalkTarget(targetPos, speed, 0));
        }
    }

    @Nullable
    protected Vec3 getTargetPos(E entity) {
        int reach = this.reachInLoadedLand(entity);
        if (this.avoidWaterPredicate.test(entity)) {
            return LandRandomPos.getPos(entity, reach, (int)this.radius.yRadius());
        }
        else {
            return DefaultRandomPos.getPos(entity, reach, (int)this.radius.yRadius());
        }
    }

    /**
     * How far the search for a place goes. Vanilla reads the blocks of each place that it tries, and loads the chunk
     * for that. So where the land in the whole reach is not loaded, the reach is a shorter one.
     */
    private int reachInLoadedLand(E entity) {
        int reach = (int)this.radius.xzRadius();
        boolean hasHome = entity.hasHome();
        int read = (hasHome ? reach + Math.ceilDiv(reach, 2) : reach) + READ_BESIDE_BLOCKS;
        BlockPos here = entity.blockPosition();
        if (entity.level().hasChunksAt(here.offset(-read, 0, -read), here.offset(read, 0, read))) {
            return reach;
        }
        return Math.min(reach, hasHome ? NEAR_REACH_WITH_HOME : NEAR_REACH);
    }
}
