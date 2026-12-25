package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorRules;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One work loop on the client thread.
 *
 * @param owner the block entity that controls the loop
 * @param event the sound event to play
 * @param pos the sound position in the level
 * @param working whether the owner is doing work now
 * @param targetPitch the pitch for the current load
 */
record WorkLoop(
        BlockEntity owner,
        SoundEvent event,
        Vec3 pos,
        BooleanSupplier working,
        WorkLoop.FloatSupplier targetPitch) {
    private static final FloatSupplier NORMAL_PITCH = () -> 1.0F;

    WorkLoop {
        Objects.requireNonNull(owner);
        Objects.requireNonNull(event);
        Objects.requireNonNull(pos);
        Objects.requireNonNull(working);
        Objects.requireNonNull(targetPitch);
    }

    static @Nullable WorkLoop of(MachineBlockEntity machine) {
        Supplier<SoundEvent> event = machine.definition().sounds().loop();
        if (event == null || !machine.isActive()) {
            return null;
        }
        return new WorkLoop(
                machine,
                event.get(),
                Vec3.atCenterOf(machine.getBlockPos()),
                machine::isActive,
                NORMAL_PITCH);
    }

    static @Nullable WorkLoop of(GeneratorBlockEntity generator) {
        Identifier run = GeneratorSounds.runEvent(generator);
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(run);
        if (event == null) {
            return null;
        }
        FloatSupplier pitch =
                GeneratorRules.ADVANCED.sounds().run().equals(run)
                        ? () -> loadPitch(generator)
                        : NORMAL_PITCH;
        return new WorkLoop(
                generator,
                event,
                GeneratorSounds.loopPos(generator),
                () -> GeneratorSounds.isLoopOn(generator),
                pitch);
    }

    private static float loadPitch(GeneratorBlockEntity generator) {
        return LoopPitch.target(generator.loadDemandFePerTick(), generator.loadSupplyFePerTick());
    }

    @FunctionalInterface
    interface FloatSupplier {
        float getAsFloat();
    }
}
