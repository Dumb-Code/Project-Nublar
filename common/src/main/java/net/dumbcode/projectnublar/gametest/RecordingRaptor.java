package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A Velociraptor that keeps its sounds, which nobody hears, and counts its synced writes. */
final class RecordingRaptor extends CarnivoreDinosaur {
    private final List<SoundPlayed> sounds = new ArrayList<>();
    private int syncedWrites;
    private int statusWrites;

    RecordingRaptor(Level level) {
        super(EntityInit.VELOCIRAPTOR.get(), level, 1);
    }

    /** Returns the sounds that this animal played, the first one first. */
    List<SoundPlayed> sounds() {
        return Collections.unmodifiableList(this.sounds);
    }

    /** Returns how often a synced value of this animal changed since {@link #forgetWrites}. */
    int syncedWrites() {
        return this.syncedWrites;
    }

    /** Returns how often one of the two status bytes changed since {@link #forgetWrites}. */
    int statusWrites() {
        return this.statusWrites;
    }

    void forgetWrites() {
        this.syncedWrites = 0;
        this.statusWrites = 0;
    }

    @Override
    public void playSound(SoundEvent sound, float volume, float pitch) {
        this.sounds.add(new SoundPlayed(sound, volume, pitch));
    }

    /** The species has no idle sound yet; any sound will do. */
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.FOX_AMBIENT;
    }

    /** Open for the test. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState blockState) {
        super.playStepSound(pos, blockState);
    }

    /** Open for the test. */
    @Override
    protected void doPush(Entity other) {
        super.doPush(other);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        this.syncedWrites++;
        if (Dinosaur.URGENT_NEED.equals(accessor) || Dinosaur.ACTIVITY.equals(accessor)) {
            this.statusWrites++;
        }
    }

    @Override
    public float adultScaleOffset() {
        return 0.6F;
    }

    @Override
    public EntityDimensions correctedBaseBox() {
        return EntityDimensions.scalable(0.67F, 2.1F);
    }

    @Override
    public EntityDimensions modelBounds() {
        return EntityDimensions.scalable(10.35F, 3.49F);
    }

    /** A sound that the animal played. */
    record SoundPlayed(SoundEvent sound, float volume, float pitch) {}
}
