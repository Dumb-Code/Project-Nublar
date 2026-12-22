package net.dumbcode.projectnublar.entity.dinosaur.ai.sensor;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WaterSpots;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.level.block.state.BlockState;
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
     * alone lab hatchling finds only water inside its home ({@link LabHatchling#mayGoTo}).
     */
    @Override
    protected void doTick(ServerLevel level, E entity) {
        // Before the scan replaces the old spot: a walk to it must end with its water.
        WaterSpots.keepIfWater(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());

        BlockPos from = entity.blockPosition().subtract(this.radius.toVec3i());
        BlockPos to = entity.blockPosition().offset(this.radius.toVec3i());
        // A block read loads the block's chunk. One test of the whole box saves a test per block.
        boolean allLoaded = level.hasChunksAt(from, to);
        BlockPos nearestWater = null;
        double nearestDistance = Double.MAX_VALUE;

        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if ((allLoaded || level.isLoaded(pos))
                    && this.predicate().test(entity, level.getBlockState(pos))) {
                double distance = pos.distToCenterSqr(entity.position());
                if (distance < nearestDistance
                        && LabHatchling.mayGoTo(entity, pos.getX() + 0.5D, pos.getZ() + 0.5D)) {
                    nearestWater = pos.immutable();
                    nearestDistance = distance;
                }
            }
        }

        if (nearestWater == null) {
            BrainUtil.clearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
        } else {
            BrainUtil.setMemory(entity, MemoryModuleTypeInit.HAS_FOUND_WATER.get(), nearestWater);
        }
    }

}
