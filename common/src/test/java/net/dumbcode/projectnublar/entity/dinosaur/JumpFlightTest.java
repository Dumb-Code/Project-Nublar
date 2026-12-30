package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** A jump turns no body: a yaw of 0 looks to higher z, and the jump goes to higher x too. */
class JumpFlightTest {
    /** The way of each step ahead and to the side, in blocks. */
    private static final double STEP = 0.2;

    private BareDinosaur animal;
    private JumpFlight flight;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void beginTheJump() {
        this.animal = BareDinosaur.make();
        this.animal.level = BareDinosaur.withoutConstructor(Air.class);
        AABB box = new AABB(-0.4, 0, -0.4, 0.4, 1, 0.4);
        this.animal.setBoundingBox(box);
        this.flight =
                new JumpFlight(
                        List.of(box, box.move(STEP, 0.3, STEP), box.move(2 * STEP, 0.5, 2 * STEP)));
    }

    @Test
    void noStepOfTheFlightTurnsTheBody() {
        Vec3 step = this.flight.motion(this.animal);
        this.animal.standAt(step.x, step.y, step.z);
        assertTrue(this.flight.afterMove(this.animal));
        assertEquals(0, this.animal.getYRot());
    }

    /** Something stops it half-way: the flight is over, and the body stands from there on. */
    @Test
    void theStepThatEndsTheFlightGivesNoTurn() {
        Vec3 step = this.flight.motion(this.animal);
        this.animal.standAt(step.x / 2, step.y, step.z / 2);
        assertFalse(this.flight.afterMove(this.animal), "the flight goes on");
        assertEquals(0, this.animal.getYRot());
    }

    /** Something has come into the way of the flight: the body stays where it is. */
    @Test
    void aBlockedStepGivesNoTurn() {
        this.flight.motion(this.animal);
        assertFalse(this.flight.afterMove(this.animal), "the flight goes on");
        assertEquals(0, this.animal.getYRot());
    }

    /** A world with nothing in it. */
    private static final class Air extends ServerLevel {
        private Air() {
            super(null, null, null, null, null, null, false, 0, null, false);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return Blocks.AIR.defaultBlockState();
        }
    }
}
