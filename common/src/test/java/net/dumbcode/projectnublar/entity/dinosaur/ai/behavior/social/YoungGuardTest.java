package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

class YoungGuardTest {
    private static final UUID YOUNG = new UUID(0L, 1L);
    private static final UUID SECOND = new UUID(0L, 2L);
    private static final UUID THIRD = new UUID(0L, 3L);
    private static final UUID NEAR = new UUID(0L, 11L);
    private static final UUID FAR = new UUID(0L, 12L);

    private static final List<YoungGuard.Adult> ADULTS =
            List.of(new YoungGuard.Adult(FAR, 0, 30), new YoungGuard.Adult(NEAR, 0, 10));

    private static YoungGuard.Held held(UUID id, @Nullable UUID parent, double x) {
        return new YoungGuard.Held(id, parent, x, 0);
    }

    @Test
    void theParentIsNamedFirstThenTheNearestAdult() {
        assertEquals(
                Map.of(FAR, YOUNG),
                YoungGuard.nameGuards(List.of(held(YOUNG, FAR, 0)), ADULTS),
                "the parent, although another adult is nearer");
        assertEquals(
                Map.of(NEAR, YOUNG),
                YoungGuard.nameGuards(List.of(held(YOUNG, null, 0)), ADULTS),
                "no parent in the herd: the nearest");
        assertEquals(
                Map.of(NEAR, YOUNG),
                YoungGuard.nameGuards(List.of(held(YOUNG, THIRD, 0)), ADULTS),
                "a parent that cannot go");
        assertEquals(Map.of(), YoungGuard.nameGuards(List.of(held(YOUNG, null, 0)), List.of()));
    }

    /** The leader is never in the list of the adults that can go. */
    @Test
    void whenTheParentLeadsTheHerdTheNearestOtherAdultGoes() {
        UUID leader = THIRD;
        assertEquals(
                Map.of(NEAR, YOUNG),
                YoungGuard.nameGuards(List.of(held(YOUNG, leader, 0)), ADULTS));
    }

    @Test
    void youngWithinSixteenBlocksShareOneAdult() {
        assertEquals(
                1,
                YoungGuard.nameGuards(
                                List.of(held(YOUNG, null, 0), held(SECOND, null, 16)), ADULTS)
                        .size());
        // A chain: the third is 32 blocks from the first, and 16 from the second.
        assertEquals(
                1,
                YoungGuard.nameGuards(
                                List.of(
                                        held(YOUNG, null, 0),
                                        held(THIRD, null, 32),
                                        held(SECOND, null, 16)),
                                ADULTS)
                        .size());
        assertEquals(
                Map.of(NEAR, YOUNG, FAR, SECOND),
                YoungGuard.nameGuards(
                        List.of(held(YOUNG, null, 0), held(SECOND, null, 16.1)), ADULTS),
                "two groups: each has an adult of its own");
        assertEquals(
                Map.of(FAR, SECOND),
                YoungGuard.nameGuards(
                        List.of(held(YOUNG, null, 0), held(SECOND, FAR, 5)), ADULTS),
                "the parent of one of them stays for both");
    }

    /** A fence at x 13, from z 4 to z 20, and one at z 20: the young stands inside the corner. */
    @Test
    void theWayToAYoungThatLeansOnAFenceEndsBesideTheFence() {
        Predicate<BlockPos> isFree = at -> at.getX() != 13 && at.getZ() != 20;
        BlockPos inside = new BlockPos(12, 64, 12);
        BlockPos outside = new BlockPos(14, 64, 12);
        BlockPos fence = new BlockPos(13, 64, 12);
        Vec3 post = new Vec3(0.5, 0.75, 0.5);
        assertEquals(
                inside,
                YoungGuard.besideObstacle(new Vec3(13.07, 64, 12.2), fence, post, isFree));
        assertEquals(
                outside,
                YoungGuard.besideObstacle(new Vec3(13.9, 64, 12.2), fence, post, isFree),
                "on the other side");
        assertEquals(
                inside,
                YoungGuard.besideObstacle(new Vec3(13.2, 64, 12.02), fence, post, isFree),
                "the nearest block is a fence too");
        assertEquals(
                new BlockPos(12, 64, 19),
                YoungGuard.besideObstacle(
                        new Vec3(13.1, 64, 20.1), new BlockPos(13, 64, 20), post, isFree),
                "in the corner");
        assertEquals(
                fence,
                YoungGuard.besideObstacle(new Vec3(13.07, 64, 12.2), fence, post, at -> false),
                "no free block");
        // The door fills x 13 to 13.19, and the young stands behind it.
        Vec3 door = new Vec3(0.09, 0.5, 0.5);
        assertEquals(
                outside,
                YoungGuard.besideObstacle(new Vec3(13.4, 64, 12.4), fence, door, isFree),
                "a closed door stands at the edge of its block");
    }

    @Test
    void aSlabUnderAYoungIsNoObstacleAndAFenceBesideItIsOne() {
        assertTrue(YoungGuard.isUnderfoot(Shapes.empty(), 64, 64), "air, or an open gate");
        assertTrue(YoungGuard.isUnderfoot(Shapes.box(0, 0, 0, 1, 0.5, 1), 64, 64.5), "a slab");
        assertFalse(
                YoungGuard.isUnderfoot(Shapes.box(0.375, 0, 0.375, 0.625, 1.5, 0.625), 64, 64),
                "a fence, a wall or a closed gate");
    }

    /** The adult jumped over a fence at x 13, from (12, 12) to (15, 13.5). */
    @Test
    void aYoungFartherAlongTheFenceIsStillBehindASlantedJump() {
        Vec3 middle = new Vec3(13.5, 64, 12.75);
        Vec3 way = YoungGuard.acrossObstacle(new Vec3(3, 0, 1.5));
        assertTrue(YoungGuard.isBefore(new Vec3(12.5, 64, 18), middle, way));
        assertTrue(YoungGuard.isBefore(new Vec3(12.5, 64, 6), middle, way));
        assertFalse(YoungGuard.isBefore(new Vec3(14.5, 64, 6), middle, way));

        Vec3 south = YoungGuard.acrossObstacle(new Vec3(0.5, 0, -3));
        assertTrue(YoungGuard.isBefore(new Vec3(20, 64, 13), middle, south));
        assertFalse(YoungGuard.isBefore(new Vec3(4, 64, 12), middle, south));
    }
}
