package net.dumbcode.projectnublar.entity.dinosaur.ai.sensor;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NearestBlock;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.api.core.sensor.base.PredicateSensor;
import net.tslat.smartbrainlib.library.object.SquareRadius;
import net.tslat.smartbrainlib.util.BrainUtil;

import java.util.List;

public class NearestWaterSourceSensor<E extends Dinosaur> extends PredicateSensor<E, BlockState> {

    private static final List<MemoryModuleType<?>> MEMORIES = ObjectArrayList.of(MemoryModuleTypeInit.HAS_FOUND_WATER.get());

protected SquareRadius radius = new SquareRadius(10, 3);
    @Override
    public List<MemoryModuleType<?>> memoriesUsed() {
        return MEMORIES;
    }

    @Override
    public SensorType<? extends ExtendedSensor<?>> type() {
        return SensorTypesInit.NEAREST_WATER_SOURCE.get();
    }

    public NearestWaterSourceSensor<E> setRadius(double radius){return setRadius(radius, radius);}
    public NearestWaterSourceSensor<E> setRadius(double xz, double y){
        this.radius = new SquareRadius(xz, y);

        return this;
    }

    /**
     * Sets the drink spot to the nearest block that passes the predicate, or clears it when no
     * block does, so the brain holds no spot longer than one scan after its water is gone. An
     * alone lab hatchling finds only water inside its home ({@link LabHatchling#mayGoTo}). Water that
     * the animal could not get to is left out ({@link FailedGoals}).
     *
     * <p>The spot to which the animal walks now stays. Along a shore another block of the same pond is nearer at each
     * scan, and each one would begin the walk again.
     */
    @Override
    protected void doTick(ServerLevel level, E entity) {
        // Before the scan replaces the old spot: a walk to it must end with its water.
        BlockPos spot = WaterSpots.keepIfWater(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        WalkTarget walk = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        if (spot != null && walk != null && walk.getTarget().currentBlockPosition().equals(spot)) {
            return;
        }

        FailedGoals failedGoals = entity.failedGoals();
        long now = level.getGameTime();
        BlockPos feet = entity.blockPosition();
        BlockPos nearestWater = NearestBlock.find(
                level,
                entity.position(),
                BoundingBox.fromCorners(feet.subtract(this.radius.toVec3i()), feet.offset(this.radius.toVec3i())),
                LevelChunkSection::hasFluid,
                state -> this.predicate().test(entity, state),
                pos -> LabHatchling.mayGoTo(entity, pos.getX() + 0.5D, pos.getZ() + 0.5D)
                        && !failedGoals.isFailedWater(pos, now));

        if (nearestWater == null) {
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        } else {
            BrainUtil.setMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get(), nearestWater);
        }
    }

}
