package net.dumbcode.projectnublar.block.entity;

import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells.SmokeVent;
import net.dumbcode.projectnublar.particle.DustPuffOptions;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Phase;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Reading;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay.Vent;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Fractional puff counts and display reading for one Advanced Generator. Client game thread only.
 */
final class AdvancedGeneratorSmoke {
    /** Guess for the slowest puff, in blocks per tick. */
    private static final double MIN_PUFF_SPEED = 0.04;

    /** Guess for the fastest puff, in blocks per tick. */
    private static final double MAX_PUFF_SPEED = 0.07;

    /** Guess for the smallest puff scale. */
    private static final float MIN_PUFF_SCALE = 1.2F;

    /** Guess for the largest puff scale. */
    private static final float MAX_PUFF_SCALE = 2.0F;

    private final Reading reading = new Reading();
    private float roofPuffs;
    private float leftPuffs;
    private float rightPuffs;

    void tick(AdvancedGeneratorBlockEntity core, Level level, BlockState state) {
        if (!core.isSyncedBurning()) {
            return;
        }
        core.read(reading, 0);
        Phase phase = AdvancedGeneratorDisplay.phase(reading);
        BlockPos pos = core.getBlockPos();
        Direction facing = state.getValue(AdvancedGeneratorBlock.FACING);
        roofPuffs = emitPuffs(level, pos, facing, phase, Vent.ROOF, roofPuffs);
        leftPuffs = emitPuffs(level, pos, facing, phase, Vent.LEFT, leftPuffs);
        rightPuffs = emitPuffs(level, pos, facing, phase, Vent.RIGHT, rightPuffs);
    }

    private static float emitPuffs(
            Level level, BlockPos pos, Direction facing, Phase phase, Vent vent, float pending) {
        pending +=
                AdvancedGeneratorDisplay.smokePuffsPerSecond(phase, vent)
                        / SharedConstants.TICKS_PER_SECOND;
        while (pending >= 1) {
            SmokeVent outlet = AdvancedGeneratorCells.vent(vent);
            puff(level, pos, facing, outlet, AdvancedGeneratorDisplay.smokeArgb(phase));
            pending--;
        }
        return pending;
    }

    private static void puff(
            Level level, BlockPos core, Direction facing, SmokeVent vent, int argb) {
        var random = level.getRandom();
        double speed = Mth.nextDouble(random, MIN_PUFF_SPEED, MAX_PUFF_SPEED);
        float scale = Mth.nextFloat(random, MIN_PUFF_SCALE, MAX_PUFF_SCALE);
        // offsetRandom takes the full span, giving each axis a sample from -1 to 1.
        Vec3 pos = startPoint(core, facing, vent, Vec3.ZERO.offsetRandom(random, 2));
        Vec3 motion = velocity(facing, vent, speed);
        level.addParticle(
                new DustPuffOptions(argb, scale),
                pos.x(),
                pos.y(),
                pos.z(),
                motion.x(),
                motion.y(),
                motion.z());
    }

    static Vec3 startPoint(BlockPos core, Direction facing, SmokeVent vent, Vec3 sample) {
        Vec3 center = vent.center();
        Vec3 half = vent.halfSize();
        return AdvancedGeneratorCells.toWorld(
                core,
                facing,
                center.x() + half.x() * sample.x(),
                center.y() + half.y() * sample.y(),
                center.z() + half.z() * sample.z());
    }

    static Vec3 velocity(Direction facing, SmokeVent vent, double speed) {
        Vec3 direction = vent.direction();
        double scale = speed / direction.length();
        // Positive model X points right and negative Z points forward.
        Direction right = facing.getClockWise();
        return new Vec3(
                (direction.x() * right.getStepX() - direction.z() * facing.getStepX()) * scale,
                direction.y() * scale,
                (direction.x() * right.getStepZ() - direction.z() * facing.getStepZ()) * scale);
    }
}
