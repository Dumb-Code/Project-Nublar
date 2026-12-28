package net.dumbcode.projectnublar.entity.dinosaur.ai.sensor;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NearestBlock;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.sensing.SensorType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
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
     * Remembers the nearest open feeder in the radius that holds food of the animal's diet. When there is none, it
     * remembers the nearest one with its lid shut, or forgets the feeder when there is none of these too. A feeder that
     * the animal could not get to is left out ({@link FailedGoals}). Each scan starts afresh: before Task 41 the sensor
     * kept the first feeder it ever saw, at any distance, also when it was broken or empty, so animals walked to it from
     * up to 95 blocks away. An alone lab hatchling finds only a feeder inside its home ({@link LabHatchling#mayGoTo}).
     * It reads loaded land only, so it loads no chunk.
     */
    @Override
    protected void doTick(ServerLevel level, E entity) {
        BlockPos nearestFeeder = this.nearest(level, entity, true);
        if (nearestFeeder == null) {
            nearestFeeder = this.nearest(level, entity, false);
        }
        BrainUtil.setOrClearMemory(entity, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get(), nearestFeeder);
    }

    private @Nullable BlockPos nearest(ServerLevel level, E entity, boolean isOpen) {
        FailedGoals failedGoals = entity.failedGoals();
        long now = level.getGameTime();
        BlockPos feet = entity.blockPosition();
        return NearestBlock.find(
                level,
                entity.position(),
                BoundingBox.fromCorners(feet.subtract(this.radius.toVec3i()), feet.offset(this.radius.toVec3i())),
                _ -> true,
                state -> this.predicate().test(entity, state),
                pos -> LabHatchling.mayGoTo(entity, pos.getX() + 0.5D, pos.getZ() + 0.5D)
                        && !failedGoals.isFailedFeeder(pos, now)
                        && level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity feeder
                        && feeder.shouldDisplayFood == isOpen && feeder.holdsFoodFor(entity));
    }

}
