package net.dumbcode.projectnublar.entity.dinosaur.ai.sensor;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.api.core.sensor.base.PredicateSensor;
import net.tslat.smartbrainlib.library.object.SquareRadius;
import net.tslat.smartbrainlib.util.BrainUtil;

import org.jetbrains.annotations.Nullable;
import java.util.List;

public class NearestFeederSensor<E extends Dinosaur> extends PredicateSensor<E, BlockState> {

    private static final List<MemoryModuleType<?>> MEMORIES = ObjectArrayList.of(
            MemoryModuleTypeInit.IS_HUNGRY.get());

protected SquareRadius radius = new SquareRadius(10, 3);
    @Override
    public List<MemoryModuleType<?>> memoriesUsed() {
        return MEMORIES;
    }

    @Override
    public SensorType<? extends ExtendedSensor<?>> type() {
        return SensorTypesInit.NEAREST_FEEDER_SENSOR.get();
    }

    public NearestFeederSensor<E> setRadius(double radius){return setRadius(radius, radius);}
    public NearestFeederSensor<E> setRadius(double xz, double y){
        this.radius = new SquareRadius(xz, y);

        return this;
    }
    /**
     * Remembers the nearest feeder in the radius that holds food, or forgets the feeder when none does. Each scan starts
     * afresh: before Task 41 the sensor kept the first feeder it ever saw, at any distance, also when it was broken or
     * empty, so animals walked to it from up to 95 blocks away. An alone lab hatchling finds only a feeder inside its
     * home ({@link LabHatchling#mayGoTo}). It reads loaded land only, so an animal at the edge of the loaded land
     * loads no chunk (F2.2).
     */
    @Override
    protected void doTick(ServerLevel level, E entity) {
        BlockPos from = entity.blockPosition().subtract(this.radius.toVec3i());
        BlockPos to = entity.blockPosition().offset(this.radius.toVec3i());
        // A block read loads the block's chunk. One test of the whole box saves a test per block.
        boolean allLoaded = level.hasChunksAt(from, to);
        @Nullable BlockPos nearestFeeder = null;
        double nearestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if ((allLoaded || level.isLoaded(pos))
                    && this.predicate().test(entity, level.getBlockState(pos))
                    && level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity feeder && !feeder.isEmpty()) {
                double distance = entity.distanceToSqr(Vec3.atCenterOf(pos));
                if (distance < nearestDistance
                        && LabHatchling.mayGoTo(entity, pos.getX() + 0.5D, pos.getZ() + 0.5D)) {
                    nearestFeeder = pos.immutable();
                    nearestDistance = distance;
                }
            }
        }
        BrainUtil.setOrClearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), nearestFeeder);
    }

}
