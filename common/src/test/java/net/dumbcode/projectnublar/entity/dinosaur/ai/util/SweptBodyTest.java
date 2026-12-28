package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The ways of a body at given blocks. The floor is stone at y -1, so the feet are at 0. Yaw 0 looks
 * to higher z, and a yaw that grows turns to lower x.
 */
class SweptBodyTest {
    private static final double TINY = 1.0E-6;

    /** The bend of the smallest circle of a Triceratops. */
    private static final double BEND = 0.25;

    /** What a Triceratops can do on its way. */
    private static final Limits TRICERATOPS =
            new Limits(4, Math.PI / 120, Math.toRadians(10), 1.8 / 400, 2.5 / 400, 0.0279);

    private static final BlockFilter LEAVES_PASS =
            state -> state.is(Blocks.OAK_LEAVES) ? BlockFilter.Pass.PASS : BlockFilter.Pass.SOLID;

    private World world;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void makeFloor() {
        this.world = new World();
        this.world.fill(-8, -1, -8, 8, -1, 24, Blocks.STONE);
    }

    // The trunk.

    @Test
    void aPostBesideTheCurveStopsIt() {
        assertFalse(this.turnsPastAPost(0.1, 0.2), "with room for 0.2 blocks");
        assertTrue(this.turnsPastAPost(0.21, 0.2), "the post is farther away than the room");
        assertFalse(this.turnsPastAPost(-0.12, 0), "the trunk goes through the post");
    }

    /** Its trunk may even swing a little into the post. */
    @Test
    void withNoMarginItPasses() {
        assertTrue(this.turnsPastAPost(0.1, 0));
        assertTrue(this.turnsPastAPost(-0.08, 0));
        assertFalse(this.turnsPastAPost(-0.08, 0.01), "that is for no margin only");
    }

    /**
     * An adult Triceratops turns to lower x for 15 ticks, past a post on that side. The front of
     * its trunk comes nearest to the post at the end.
     *
     * @param gap the free space between the trunk and the post at the end, in blocks
     * @param margin the room that the test asks for
     */
    private boolean turnsPastAPost(double gap, double margin) {
        double speed = 0.1;
        double yaw = 15 * speed * BEND;
        double wayX = (1 - Math.cos(yaw)) / BEND + Math.sin(yaw) * 1.17 + 1.67 / 2;
        this.makeFloor();
        this.world.fill(-1, 0, -8, -1, 3, 24, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, wayX + gap, 0.5);
        SweptBody body = new SweptBody(animal);
        Pose at = animal.pose(0);
        for (int tick = 1; tick <= 15; tick++) {
            double now = tick * speed * BEND;
            Pose to =
                    new Pose(
                            animal.x - (1 - Math.cos(now)) / BEND,
                            animal.z + Math.sin(now) / BEND,
                            now,
                            speed,
                            BEND);
            if (!body.isFree(at, to, margin)) {
                return false;
            }
            at = to;
        }
        return true;
    }

    /** Its hips lie 0.15 blocks in a long wall, and it goes away from the wall at a slant. */
    @Test
    void aTrunkThatTouchesAWallMayLeaveIt() {
        this.world.fill(1, 0, -8, 1, 3, 24, Blocks.STONE);
        assertTrue(this.leavesTheWall(0.5));
        // Here its hips come to the next block of the wall.
        assertTrue(this.leavesTheWall(1.6));

        // Its chest comes 0.13 blocks into the row of a post that it does not touch yet. That is
        // less deep than it lies in the wall, and still it is another block.
        this.world.fill(-3, 0, 3, -3, 3, 3, Blocks.STONE);
        assertTrue(this.leavesTheWall(1.06), "the post is too far to the side");
        this.world.fill(-1, 0, 3, -1, 3, 3, Blocks.STONE);
        assertFalse(this.leavesTheWall(1.06), "it leaves the wall into a post");
    }

    private boolean leavesTheWall(double z) {
        double yaw = Math.toRadians(20);
        double x = 1.15 - 1.67 / 2 - 0.51 * Math.sin(yaw);
        Animal animal = Animal.triceratops(this.world, x, z);
        double way = 0.14;
        Pose to = new Pose(x - way * Math.sin(yaw), z + way * Math.cos(yaw), yaw, way, TINY);
        return new SweptBody(animal).isFree(animal.pose(yaw), to, 0);
    }

    /**
     * It goes along the wall, and each step turns it a little more away. That swings its hips into
     * the wall: 0.1 blocks at a yaw of 0.197.
     */
    @Test
    void itMayNotGoDeeper() {
        this.world.fill(1, 0, -8, 1, 3, 24, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, 0.2, 0.5);
        SweptBody body = new SweptBody(animal);
        // The second one touches the wall with its movement box too, 0.004 blocks deep.
        for (double x : new double[] {0.2, 0.279}) {
            Pose at = new Pose(x, 0.5, 0, 0, 0);
            int steps = 0;
            while (steps < 20) {
                Pose to = new Pose(x, at.z() + 0.1, at.yaw() + 0.01, 0.1, 0.1);
                if (!body.isFree(at, to, 0)) {
                    break;
                }
                at = to;
                steps++;
            }
            assertEquals(19, steps, "it swings 0.1 blocks into the wall, in however many steps");
            // As deep as before is no deeper.
            assertTrue(body.isFree(at, new Pose(x, at.z() + 0.1, at.yaw(), 0.1, BEND), 0));
        }

        assertFalse(
                body.isFree(animal.pose(0), new Pose(0.2, 0.6, 0.025, 0.1, BEND), 0.2),
                "with a margin it does not swing into a block");
        assertTrue(body.isFree(animal.pose(0), new Pose(0.2, 0.6, 0, 0.1, BEND), 0.2));
    }

    /** A post stands ahead of the chest: a long step may not take it deeper in than a short one. */
    @Test
    void theChestDoesNotGoIntoAPostAhead() {
        this.world.fill(1, 0, 3, 1, 6, 3, Blocks.STONE);
        Animal animal = new Animal(this.world, 0.45, 1.04, 1.56F, 3.81F);
        animal.spine = spine(1.25, -0.26, 1.51, 1.8, 3.81);
        SweptBody body = new SweptBody(animal);
        for (double step : new double[] {0.05, 0.1, 0.19}) {
            Pose to = new Pose(0.45, 1.04 + step, step * 0.2, step, 0.2);
            assertEquals(step < 0.1, body.isFree(animal.pose(0), to, 0), "step " + step);
        }
    }

    /**
     * An adult of each wide species stands in its lane beside a wall, or with its side at the wall,
     * and turns away on its smallest circle.
     */
    @Test
    void aBodyBesideAWallMayTurnAwayFromIt() {
        this.world.fill(2, 0, -8, 2, 6, 24, Blocks.STONE);
        this.assertTurnsAway(Animal.triceratops(this.world, 1, 0), 4);
        this.assertTurnsAway(Animal.triceratops(this.world, 2 - 1.45 / 2, 0), 4);
        this.assertTurnsAway(Animal.brachiosaurus(this.world, 0.5, 0), 6);
    }

    private void assertTurnsAway(Animal animal, double radius) {
        SweptBody body = new SweptBody(animal);
        Pose at = animal.pose(0);
        for (double yaw = 0.02; yaw < 1.5; yaw += 0.02) {
            double x = animal.x - radius * (1 - Math.cos(yaw));
            double z = animal.z + radius * Math.sin(yaw);
            Pose to = new Pose(x, z, yaw, 0.02 * radius, 1 / radius);
            assertTrue(body.isFree(at, to, 0), "width " + animal.width + " at yaw " + yaw);
            at = to;
        }
    }

    /** The movement box has 0.075 blocks to the block, and the trunk goes 0.035 into it. */
    @Test
    void aStraightIntervalIgnoresTheTrunk() {
        this.world.fill(1, 0, 3, 1, 3, 3, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, 0.2, 0.5);
        SweptBody body = new SweptBody(animal);
        assertTrue(body.isFree(animal.pose(0), new Pose(0.2, 3.5, 0, 0.1, 0), 0.2));
        assertFalse(body.isFree(animal.pose(0), new Pose(0.2, 3.5, 0, 0.1, TINY), 0.2));
    }

    /**
     * The planner's own curves go to a place far ahead and a little to the side, up a block and
     * down again. Their straight part has a bend of some 1e-17, and the trunk of both animals
     * begins lower than the block is high.
     */
    @Test
    void aRealCurveLeadsUpAndDownAStep() {
        this.world.fill(-8, 0, 4, 8, 0, 9, Blocks.STONE);
        this.assertGoesOverTheBlocks(Animal.triceratops(this.world, 0.7, 0), TRICERATOPS, 0.08);
        this.assertGoesOverTheBlocks(
                Animal.velociraptor(this.world, 0.7, 0),
                new Limits(2, Math.PI / 28, Math.toRadians(10), 11.2 / 400, 15.7 / 400, 0.029),
                0.145);
    }

    private void assertGoesOverTheBlocks(Animal animal, Limits limits, double pace) {
        SweptBody body = new SweptBody(animal);
        Pose at = animal.pose(0);
        Curve curve = CurveStep.curveTo(at, 0.5, 16, Double.NaN, pace, 0, limits, false);
        double highest = 0;
        int roundedBends = 0;
        while (!CurveStep.isAtEnd(curve, at)) {
            Pose to = CurveStep.along(curve, at, limits);
            assertTrue(body.isFree(at, to, 0.2), "width " + animal.width + ", from " + at);
            highest = Math.max(highest, body.feetAt(to));
            roundedBends += to.bend() != 0 && Math.abs(to.bend()) < 1.0E-12 ? 1 : 0;
            at = to;
        }
        assertEquals(1, highest, TINY);
        assertEquals(0, body.feetAt(at), TINY);
        assertTrue(roundedBends > 0, "the curve has no rounded bend");
    }

    /** A body of three columns goes between two panes 3.875 apart, with a trunk 3.4 wide. */
    @Test
    void theTrunkIsNoWiderThanTheBlocksOfItsBox() {
        BlockState pane =
                Blocks.GLASS_PANE
                        .defaultBlockState()
                        .setValue(IronBarsBlock.NORTH, true)
                        .setValue(IronBarsBlock.SOUTH, true);
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 2, 0, 6, 8)) {
            this.world.put(-2, pos.getY(), pos.getZ(), pane);
            this.world.put(2, pos.getY(), pos.getZ(), pane);
        }
        Animal animal = new Animal(this.world, 0.5, 0, 2.37F, 5.74F);
        animal.spine = spine(0.2, -0.2, 3.6, 1.72, 5.74);
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.5, 0.5, 0, 0.5, TINY);
        assertTrue(body.isFree(animal.pose(0), to, 0.2), "with its room the trunk needs 3.4");
        assertFalse(body.isFree(animal.pose(0), to, 0.45));
    }

    // The way of the movement box.

    /** The pane stands across the way, half-way between the two poses. */
    @Test
    void aThinPaneBetweenTwoPosesIsFound() {
        Animal animal = Animal.velociraptor(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.5, 2.5, 0, 0, 0);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        BlockState pane =
                Blocks.GLASS_PANE
                        .defaultBlockState()
                        .setValue(IronBarsBlock.EAST, true)
                        .setValue(IronBarsBlock.WEST, true);
        for (int y = 0; y < 3; y++) {
            this.world.put(0, y, 1, pane);
        }
        assertFalse(body.isFree(animal.pose(0), to, 0));
    }

    /** The game moves a body along one axis after the other, so it needs the whole corner. */
    @Test
    void aBlockAtTheCornerOfASlantedWayIsFound() {
        Animal animal = Animal.triceratops(this.world, 0.2, 0.6);
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.4, 0.8, 0, 0, 0);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        // The box is 0.075 blocks beside the block at first, and 0.075 past it at the end.
        this.world.fill(1, 0, -1, 1, 2, -1, Blocks.STONE);
        assertTrue(body.isFree(animal.pose(0), animal.pose(0), 0), "it does not touch the block");
        assertFalse(body.isFree(animal.pose(0), to, 0));
    }

    /** The real body touches the wall and slides into line. */
    @Test
    void aBodyAsWideAsItsGapMayBeALittleBesideTheLine() {
        this.world.fill(-8, 0, 3, -1, 3, 8, Blocks.STONE);
        this.world.fill(2, 0, 3, 8, 3, 8, Blocks.STONE);
        for (double beside : new double[] {-0.004, 0, 0.004}) {
            Animal animal = new Animal(this.world, 1 + beside, 0.5, 2, 2.6F);
            Pose to = new Pose(animal.x, 6, 0, 0, 0);
            assertTrue(new SweptBody(animal).isFree(animal.pose(0), to, 0), "beside " + beside);
        }
        Animal animal = new Animal(this.world, 1.006, 0.5, 2, 2.6F);
        Pose to = new Pose(1.006, 6, 0, 0, 0);
        assertFalse(new SweptBody(animal).isFree(animal.pose(0), to, 0));
    }

    /** A gate closes 0.1 blocks behind its front, or a block is set 0.05 blocks into its side. */
    @Test
    void aBodyInABlockMayLeaveItAndNotGoDeeper() {
        for (Animal animal : Animal.each(this.world)) {
            double half = animal.width / 2.0;
            this.world.fill(-3, 0, 4, 3, 0, 4, Blocks.OAK_FENCE_GATE);
            animal.z = 4.375 + 0.1 - half;
            SweptBody body = new SweptBody(animal);
            Pose at = animal.pose(0);
            String name = "width " + animal.width;
            assertTrue(body.isFree(at, new Pose(0.5, animal.z - 1, 0, 0, 0), 0), name + " back");
            assertTrue(body.isFree(at, new Pose(0.52, animal.z, 0, 0, 0), 0), name + " along");
            assertTrue(body.isFree(at, at, 0), name + " stays");
            assertFalse(body.isFree(at, new Pose(0.5, animal.z + 0.02, 0, 0, 0), 0), name + " on");

            // A second block that it does not touch yet stops it on its way out.
            this.world.fill(-3, 0, 0, 3, 3, 0, Blocks.STONE);
            assertFalse(body.isFree(at, new Pose(0.5, 1 + half - 0.1, 0, 0, 0), 0), name);
            this.world.fill(-3, 0, 0, 3, 3, 0, Blocks.AIR);
        }

        this.makeFloor();
        Animal animal = Animal.triceratops(this.world, 1.05 - 1.45 / 2, 0.5);
        this.world.fill(1, 0, 0, 1, 0, 0, Blocks.STONE);
        SweptBody body = new SweptBody(animal);
        Pose away = new Pose(animal.x - 0.3, 0.5, 0, 0, 0);
        assertTrue(body.isFree(animal.pose(0), away, 0));
        assertEquals(0, body.feetAt(away), TINY, "it does not climb on the block");
        assertFalse(body.isFree(animal.pose(0), new Pose(animal.x + 0.05, 0.5, 0, 0, 0), 0));
    }

    /** Its side lies in a wall. The game stops it at the next block of the wall. */
    @Test
    void aBodyInAWallMayNotWalkAlongIt() {
        this.world.fill(1, 0, -8, 1, 3, 24, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, 1.05 - 1.45 / 2, 0.5);
        SweptBody body = new SweptBody(animal);
        Pose at = animal.pose(0);
        Pose on = new Pose(animal.x, 1.4, 0, 0, 0);
        assertTrue(body.isFree(at, new Pose(animal.x, 1.2, 0, 0, 0), 0), "beside the same block");
        assertFalse(body.isFree(at, on, 0), "to the next block");
        assertTrue(body.isFree(at, new Pose(animal.x - 0.06, 0.6, 0, 0, 0), 0), "out of the wall");
        this.world.fill(1, 0, 2, 1, 3, 24, Blocks.AIR);
        assertTrue(body.isFree(at, on, 0), "there is no next block");
    }

    /** A species that goes through leaves finds no block in them, and no ground. */
    @Test
    void theFilterOfTheAnimalSaysWhatABlockIs() {
        this.world.fill(-8, 0, 3, 8, 3, 4, Blocks.OAK_LEAVES);
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        Pose straight = new Pose(0.5, 6, 0, 0, 0);
        Pose turning = new Pose(0.5, 1.2, 0.1, 0.2, BEND);
        assertFalse(body.isFree(animal.pose(0), straight, 0));
        assertFalse(body.isFree(animal.pose(0), turning, 0), "the trunk is in the leaves");
        animal.filter = LEAVES_PASS;
        assertTrue(body.isFree(animal.pose(0), straight, 0));
        assertTrue(body.isFree(animal.pose(0), turning, 0));

        this.world.fill(-8, 0, 3, 8, 3, 4, Blocks.AIR);
        this.world.fill(-8, -1, 3, 8, -1, 12, Blocks.OAK_LEAVES);
        assertFalse(body.isFree(animal.pose(0), straight, 0), "it falls through the leaves");
        animal.filter = BlockFilter.VANILLA;
        assertTrue(body.isFree(animal.pose(0), straight, 0));
    }

    /** It wades in water one block deep, with its feet a block below the pads. */
    @Test
    void aBodyThatBreaksLilyPadsGoesThroughThem() {
        this.world.fill(-8, -1, -8, 8, -1, 24, Blocks.WATER);
        this.world.fill(-8, -2, -8, 8, -2, 24, Blocks.STONE);
        this.world.fill(-8, 0, 3, 8, 0, 24, Blocks.LILY_PAD);
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        animal.y = -1;
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.5, 6, 0, 0, 0);
        Pose turning = new Pose(0.5, 1.2, 0.1, 0.2, BEND);
        withWaterTag(() -> {
            assertFalse(body.isFree(animal.pose(0), to, 0));
            assertFalse(body.isFree(animal.pose(0), turning, 0), "the trunk is at the pads");
            animal.covers = state -> state.is(Blocks.LILY_PAD);
            assertTrue(body.isFree(animal.pose(0), to, 0));
            assertTrue(body.isFree(animal.pose(0), turning, 0));
            assertEquals(-1, body.feetAt(to), TINY);
        });
    }

    /** Runs a check with vanilla's tag of water, which a unit test does not load. */
    private static void withWaterTag(Runnable check) {
        Map<TagKey<Fluid>, List<Holder<Fluid>>> before = new HashMap<>();
        BuiltInRegistries.FLUID
                .getTags()
                .forEach(tag -> before.put(tag.key(), tag.stream().toList()));
        Map<TagKey<Fluid>, List<Holder<Fluid>>> tags = new HashMap<>(before);
        tags.put(
                FluidTags.WATER,
                List.of(
                        Fluids.WATER.builtInRegistryHolder(),
                        Fluids.FLOWING_WATER.builtInRegistryHolder()));
        bindTags(tags);
        try {
            check.run();
        } finally {
            bindTags(before);
        }
    }

    private static void bindTags(Map<TagKey<Fluid>, List<Holder<Fluid>>> tags) {
        BuiltInRegistries.FLUID
                .prepareTagReload(new TagLoader.LoadResult<>(Registries.FLUID, tags))
                .apply();
    }

    @Test
    void aGapInTheFloorBetweenTwoPosesIsFound() {
        this.world.fill(-8, -1, 2, 8, -1, 2, Blocks.AIR);
        Animal small = Animal.velociraptor(this.world, 0.5, 0.5);
        Pose behind = new Pose(0.5, 4.5, 0, 0, 0);
        assertFalse(new SweptBody(small).isFree(small.pose(0), behind, 0));

        // The search leads a body of two columns over a gap of one block, and never of two.
        Animal wide = Animal.triceratops(this.world, 1, 1);
        assertTrue(new SweptBody(wide).isFree(wide.pose(0), new Pose(1, 5, 0, 0, 0), 0));
        // The middle column of a body of three needs ground at each node.
        Animal widest = Animal.brachiosaurus(this.world, 0.5, 0.5);
        assertFalse(new SweptBody(widest).isFree(widest.pose(0), behind, 0));
        this.world.fill(-8, -1, 3, 8, -1, 3, Blocks.AIR);
        assertFalse(new SweptBody(wide).isFree(wide.pose(0), new Pose(1, 6, 0, 0, 0), 0));
    }

    /** Its middle may go to the edge of a cliff, as at a path node, and not past it. */
    @Test
    void theMiddleOfTheBodyStaysOverTheGround() {
        this.world.fill(1, -1, -8, 8, -1, 24, Blocks.AIR);
        Animal animal = Animal.triceratops(this.world, 0.2, 0.5);
        SweptBody body = new SweptBody(animal);
        assertTrue(body.isFree(animal.pose(0), new Pose(1, 0.5, 0, 0, 0), 0));
        assertFalse(body.isFree(animal.pose(0), new Pose(1.1, 0.5, 0, 0, 0), 0));
    }

    /** The ground ends at 1, and a push took its middle past that. */
    @Test
    void aBodyPastAnEdgeMayGoBackOrAlongIt() {
        this.world.fill(1, -1, -8, 8, -1, 24, Blocks.AIR);
        for (double past : new double[] {0.02, 0.3}) {
            for (Animal animal : Animal.each(this.world)) {
                animal.x = 1 + past;
                SweptBody body = new SweptBody(animal);
                Pose at = animal.pose(0);
                String name = "width " + animal.width + ", past " + past;
                assertTrue(body.isFree(at, new Pose(animal.x, 3, 0, 0, 0), 0), name + " along");
                Pose back = new Pose(animal.x - 1.5, 0.5, 0, 0, 0);
                assertTrue(body.isFree(at, back, 0), name + " back");
                assertEquals(0, body.feetAt(back), TINY);
                Pose out = new Pose(animal.x + 0.01, 0.5, 0, 0, 0);
                assertFalse(body.isFree(at, out, 0), name + " out");
            }
        }

        // With a ledge one block lower under its middle it is not past an edge.
        this.world.fill(1, -2, -8, 1, -2, 24, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, 1.7, 0.5);
        SweptBody body = new SweptBody(animal);
        assertTrue(body.isFree(animal.pose(0), new Pose(1.99, 0.5, 0, 0, 0), 0));
        // It leaves the upper ground for the ledge, but not with its middle past the ledge.
        assertFalse(body.isFree(animal.pose(0), new Pose(2.03, 0.5, 0, 0, 0), 0));
    }

    /** The test world throws at each read of land that is not loaded. */
    @Test
    void unloadedLandIsNotFree() {
        this.world.unloaded.add(new ChunkPos(0, 1));
        Animal animal = Animal.velociraptor(this.world, 4.5, 13.5);
        SweptBody body = new SweptBody(animal);
        assertTrue(body.isFree(animal.pose(0), new Pose(4.5, 14.5, 0, 0, 0), 0));
        assertFalse(body.isFree(animal.pose(0), new Pose(4.5, 16.5, 0, 0, 0), 0));
        // The front of the trunk reaches farther than the box.
        Animal wide = Animal.triceratops(this.world, 4.5, 13);
        assertTrue(new SweptBody(wide).isFree(wide.pose(0), new Pose(4.5, 13.1, 0, 0, 0), 0));
        assertFalse(new SweptBody(wide).isFree(wide.pose(0), new Pose(4.5, 13.1, 0, 0, TINY), 0));
    }

    // The floor.

    @Test
    void aSlabAStairAndAFullStepArePassable() {
        BlockState stair =
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.SOUTH);
        this.assertGoesUpAndDown(Blocks.SMOOTH_STONE_SLAB.defaultBlockState(), 0.5);
        this.assertGoesUpAndDown(stair, 1);
        this.assertGoesUpAndDown(Blocks.STONE.defaultBlockState(), 1);
        this.assertGoesUpAndDown(Blocks.MOSS_CARPET.defaultBlockState(), 1.0 / 16);
    }

    /** A block of a kind lies across the way, and behind it the ground is as high as its top. */
    private void assertGoesUpAndDown(BlockState edge, double height) {
        this.makeFloor();
        for (int x = -8; x <= 8; x++) {
            this.world.put(x, 0, 3, edge);
            for (int z = 4; z <= 12; z++) {
                boolean isFull = height == 1;
                this.world.put(x, 0, z, isFull ? Blocks.STONE.defaultBlockState() : edge);
            }
        }
        for (Animal animal : Animal.each(this.world)) {
            SweptBody body = new SweptBody(animal);
            Pose end = this.walk(body, animal.pose(0), 0.2, 40);
            assertEquals(height, body.feetAt(end), TINY, edge + " up, width " + animal.width);
            Pose back = this.walk(body, end, -0.2, 40);
            assertEquals(0, body.feetAt(back), TINY, edge + " down, width " + animal.width);
        }
    }

    /** Goes along z in equal steps, each of which must be free. Returns the last pose. */
    private Pose walk(SweptBody body, Pose from, double step, int steps) {
        Pose at = from;
        for (int i = 0; i < steps; i++) {
            Pose to = new Pose(at.x(), at.z() + step, 0, step, 0);
            assertTrue(body.isFree(at, to, 0.2), "from " + at + " at " + body.feetAt(at));
            at = to;
        }
        return at;
    }

    @Test
    void aStepAboveItsStepHeightIsNot() {
        this.world.fill(-8, 0, 3, 8, 0, 12, Blocks.STONE);
        this.world.fill(-8, 1, 3, 8, 1, 12, Blocks.SMOOTH_STONE_SLAB);
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        Pose to = new Pose(0.5, 4, 0, 0, 0);
        assertFalse(new SweptBody(animal).isFree(animal.pose(0), to, 0));
        animal.step = 1.5;
        assertTrue(new SweptBody(animal).isFree(animal.pose(0), to, 0));

        // No step leads onto a fence, however high the body steps.
        this.world.fill(-8, 0, 3, 8, 0, 3, Blocks.OAK_FENCE);
        this.world.fill(-8, 1, 3, 8, 1, 3, Blocks.AIR);
        animal.step = 2.5;
        assertFalse(new SweptBody(animal).isFree(animal.pose(0), to, 0));
    }

    /** The game lifts the whole body before it moves it to the side. */
    @Test
    void aStepNeedsRoomOverThePlaceThatItLeaves() {
        this.world.fill(-8, 0, 3, 8, 0, 12, Blocks.STONE);
        this.world.fill(-8, 3, 0, 8, 3, 2, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        assertTrue(body.isFree(animal.pose(0), new Pose(0.5, 2.2, 0, 0, 0), 0));
        assertFalse(body.isFree(animal.pose(0), new Pose(0.5, 2.6, 0, 0, 0), 0));

        // A hatchling fits under a top slab and on the block behind it, but not through the slab.
        BlockState slab =
                Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        this.world.fill(-8, 3, 0, 8, 3, 2, Blocks.AIR);
        Animal small = new Animal(this.world, 0.5, 2.5, 0.17F, 0.38F);
        Pose onTop = new Pose(0.5, 3.2, 0, 0, 0);
        assertTrue(new SweptBody(small).isFree(small.pose(0), onTop, 0));
        this.world.put(0, 0, 2, slab);
        assertFalse(new SweptBody(small).isFree(small.pose(0), onTop, 0));
    }

    /** The low half of the stair lies before the high one. */
    @Test
    void onAStairTheBodyStandsOnThePartUnderIt() {
        BlockState stair =
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.SOUTH);
        this.world.put(0, 0, 3, stair);
        this.world.fill(0, 0, 4, 0, 0, 6, Blocks.STONE);
        Animal animal = Animal.velociraptor(this.world, 0.5, 4.5);
        animal.y = 1;
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.5, 3.1, 0, 0, 0);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        assertEquals(0.5, body.feetAt(to), TINY);
    }

    /** It stands on the edge of a terrace: its front is over the ground one block below. */
    @Test
    void frontAndRearAtTwoHeightsStillPass() {
        this.world.fill(-8, 0, -8, 8, 0, 2, Blocks.STONE);
        for (Animal animal : Animal.each(this.world)) {
            animal.y = 1;
            animal.z = 2.9;
            SweptBody body = new SweptBody(animal);
            Pose to = new Pose(0.5, 3.1, 0.05, 0.2, BEND);
            assertTrue(body.isFree(animal.pose(0), to, 0.2), "width " + animal.width);
            assertEquals(1, body.feetAt(to), TINY, "a part of it is still on the terrace");
        }
    }

    /**
     * It goes down 3 blocks. As for the path search that is a number of rows: the slab in the row
     * of the ground lies 3.5 blocks deep, and a block in the next row is too deep.
     */
    @Test
    void aDropIsAsDeepAsItGoesDown() {
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        body.mayDropTo(-20, 0);
        Pose to = new Pose(0.5, 5, 0, 0, 0);
        this.makeCliff(-4, Blocks.STONE);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        assertEquals(-3, body.feetAt(to), TINY);
        this.makeCliff(-4, Blocks.SMOOTH_STONE_SLAB);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        assertEquals(-3.5, body.feetAt(to), TINY);
        this.makeCliff(-5, Blocks.STONE);
        assertFalse(body.isFree(animal.pose(0), to, 0));
        animal.drop = 4;
        assertTrue(body.isFree(animal.pose(0), to, 0));

        // From a carpet the way down is a little longer.
        animal.drop = 3;
        animal.y = 1.0 / 16;
        this.makeCliff(-4, Blocks.STONE);
        assertTrue(body.isFree(animal.pose(0), to, 0));
    }

    /** With no plan it goes down one step, also when it goes down more than that. */
    @Test
    void onlyAPlannedDropIsDeeperThanAStep() {
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.5, 5, 0, 0, 0);
        this.makeCliff(-2, Blocks.STONE);
        assertTrue(body.isFree(animal.pose(0), to, 0), "one block");
        this.makeCliff(-3, Blocks.STONE);
        assertFalse(body.isFree(animal.pose(0), to, 0), "two blocks");

        // The next places of the path say how deep it may go.
        body.mayDropTo(-1, 0);
        assertFalse(body.isFree(animal.pose(0), to, 0));
        body.mayDropTo(-2, 0);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        // It heads along the line over the edge, but may turn a little.
        for (double bend : new double[] {-BEND, 0, BEND}) {
            for (int side = -1; side <= 1; side += 2) {
                Pose near = new Pose(0.5, 5, Math.toRadians(side * 9.9), 0.1, bend);
                assertTrue(body.isFree(animal.pose(near.yaw()), near, 0), "near " + near);
                Pose off = new Pose(0.5, 5, Math.toRadians(side * 20), 0.1, bend);
                assertFalse(body.isFree(animal.pose(off.yaw()), off, 0), "off the line " + off);
            }
        }
        body.mayDropTo(-2, 2 * Math.PI);
        assertTrue(body.isFree(animal.pose(0), to, 0), "a whole turn is the same line");
        body.mayDropTo(-2, Math.PI);
        assertFalse(body.isFree(animal.pose(0), to, 0), "the line goes the other way");
        body.mayDropTo(SweptBody.NO_DROP, 0);
        assertFalse(body.isFree(animal.pose(0), to, 0));
    }

    /** The planner's own curve comes over the edge with a small bend and a small angle. */
    @Test
    void aRealCurveFromBesideTheLineTakesThePlannedDrop() {
        this.makeCliff(-4, Blocks.STONE);
        for (Animal animal : Animal.each(this.world)) {
            for (double beside : new double[] {-0.25, 0.02, 0.1}) {
                animal.x = 0.5 + beside;
                SweptBody body = new SweptBody(animal);
                body.mayDropTo(-3, 0);
                Pose at = animal.pose(0);
                Curve curve =
                        CurveStep.curveTo(at, 0.5, 12, Double.NaN, 0.08, 0, TRICERATOPS, false);
                while (!CurveStep.isAtEnd(curve, at)) {
                    Pose to = CurveStep.along(curve, at, TRICERATOPS);
                    assertTrue(body.isFree(at, to, 0), "width " + animal.width + ", to " + to);
                    at = to;
                }
                assertEquals(-3, body.feetAt(at), TINY);
            }
        }
    }

    /** From z 3 on the ground lies in another row. */
    private void makeCliff(int row, Block block) {
        this.world.fill(-8, -8, 3, 8, -1, 24, Blocks.AIR);
        this.world.fill(-8, row, 3, 8, row, 24, block);
    }

    /** The planner tests its kept curve between two parts of a look at another way. */
    @Test
    void twoChainsOfPosesKeepTheirOwnFloors() {
        this.world.fill(2, 0, -8, 8, 0, 24, Blocks.STONE);
        Animal animal = Animal.velociraptor(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        body.resetTested();
        Pose start = animal.pose(0);
        Pose high = new Pose(3.5, 0.5, 0, 0, 0);
        assertTrue(body.isFree(start, high, 0));

        // The animal walks on, onto a block, and tests its next steps from there.
        this.world.fill(0, 0, 1, 0, 0, 1, Blocks.STONE);
        animal.z = 1.5;
        animal.y = 1;
        this.walk(body, animal.pose(0), -0.01, 60);
        assertEquals(1, body.feetAt(high), TINY);
        assertEquals(0, body.feetAt(start), TINY, "the look begins at the place of the reset");
        assertEquals(1, body.feetAt(animal.pose(0)), TINY, "the animal has its own height");
        assertTrue(body.isFree(high, new Pose(3.5, 1.5, 0, 0, 0), 0));
    }

    // Hazards and water.

    @Test
    void aHazardIsNoWayUnlessTheBodyTouchesOne() {
        this.world.fill(-8, -1, 3, 8, -1, 4, Blocks.MAGMA_BLOCK);
        Animal animal = Animal.velociraptor(this.world, 0.5, 1.5);
        SweptBody body = new SweptBody(animal);
        assertTrue(body.isFree(animal.pose(0), new Pose(0.5, 2.5, 0, 0, 0), 0));
        assertFalse(body.isFree(animal.pose(0), new Pose(0.5, 3.5, 0, 0, 0), 0));
        animal.z = 3.5;
        assertTrue(body.isFree(animal.pose(0), new Pose(0.5, 5.5, 0, 0, 0), 0));
    }

    @Test
    void waterIsAWay() {
        this.world.fill(-8, -1, 3, 8, -1, 12, Blocks.WATER);
        this.world.fill(-8, -2, 3, 8, -2, 12, Blocks.STONE);
        Animal animal = Animal.triceratops(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        Pose to = new Pose(0.5, 5.5, 0, 0, 0);
        assertTrue(body.isFree(animal.pose(0), to, 0));
        assertEquals(-1, body.feetAt(to), TINY, "it wades on the ground");

        // Where it swims nothing has to carry it.
        this.world.fill(-8, -9, 3, 8, -2, 12, Blocks.WATER);
        assertFalse(body.isFree(animal.pose(0), to, 0));
        animal.swims = true;
        assertTrue(body.isFree(animal.pose(0), to, 0));
        assertEquals(0, body.feetAt(to), TINY);
    }

    // The tested space.

    /** A block that fills the gap has to open the way again, and it lies under the feet. */
    @Test
    void theTestedBoxHoldsWhatStoppedTheBody() {
        this.world.fill(-8, -1, 2, 8, -1, 3, Blocks.AIR);
        Animal animal = Animal.velociraptor(this.world, 0.5, 0.5);
        SweptBody body = new SweptBody(animal);
        body.resetTested();
        assertFalse(body.isFree(animal.pose(0), new Pose(0.5, 4.5, 0, 0, 0), 0));
        assertTrue(body.testedBox().intersects(new BlockPos(0, -1, 2)));
        assertFalse(body.testedBox().intersects(new BlockPos(0, -1, 8)));
        assertFalse(body.testedBox().intersects(new BlockPos(3, 0, 1)));

        long tests = body.boxTests();
        assertTrue(tests > 0);
        body.resetTested();
        assertFalse(body.testedBox().intersects(new BlockPos(0, -1, 2)));
        assertEquals(tests, body.boxTests(), "the count goes on");
    }

    private static BodySpine spine(
            double front, double rear, double side, double bottom, double top) {
        return new BodySpine(
                0,
                0,
                0,
                0,
                0,
                new TrunkBox(front, side, bottom, top),
                new TrunkBox(rear, side, bottom, top));
    }

    /** A body with the numbers of a species. It stands where a test puts it. */
    private static final class Animal implements SweptBody.Body {
        private final World world;
        private double x;
        private double y;
        private double z;
        private final float width;
        private final float height;
        private double step = 1;
        private double drop = 3;
        private BodySpine spine;
        private boolean swims;
        private BlockFilter filter = BlockFilter.VANILLA;
        private Predicate<BlockState> covers = state -> false;

        Animal(World world, double x, double z, float width, float height) {
            this.world = world;
            this.x = x;
            this.z = z;
            this.width = width;
            this.height = height;
            this.spine = BodySpine.ofBox(width, height);
        }

        static Animal velociraptor(World world, double x, double z) {
            Animal animal = new Animal(world, x, z, 0.67F, 1.53F);
            animal.spine = SweptBodyTest.spine(0.43, -0.15, 0.57, 0.67, 1.53);
            return animal;
        }

        static Animal triceratops(World world, double x, double z) {
            Animal animal = new Animal(world, x, z, 1.45F, 2.81F);
            animal.spine = SweptBodyTest.spine(1.17, -0.51, 1.67, 0.9, 2.81);
            return animal;
        }

        static Animal brachiosaurus(World world, double x, double z) {
            Animal animal = new Animal(world, x, z, 2.37F, 5.74F);
            animal.spine = SweptBodyTest.spine(1.69, -1.09, 2.77, 1.72, 5.74);
            animal.step = 2.5;
            return animal;
        }

        /** Returns a body of one, of two and of three columns, all at the same place. */
        static List<Animal> each(World world) {
            return List.of(
                    velociraptor(world, 0.5, 0.5),
                    triceratops(world, 0.5, 0.5),
                    brachiosaurus(world, 0.5, 0.5));
        }

        Pose pose(double yaw) {
            return new Pose(this.x, this.z, yaw, 0, 0);
        }

        @Override
        public CollisionGetter level() {
            return this.world;
        }

        @Override
        public @Nullable Entity entity() {
            return null;
        }

        @Override
        public double x() {
            return this.x;
        }

        @Override
        public double y() {
            return this.y;
        }

        @Override
        public double z() {
            return this.z;
        }

        @Override
        public float width() {
            return this.width;
        }

        @Override
        public float height() {
            return this.height;
        }

        @Override
        public double step() {
            return this.step;
        }

        @Override
        public double drop() {
            return this.drop;
        }

        @Override
        public AABB trunkAt(boolean isFront, double x, double feet, double z, double yaw) {
            TrunkBox box = isFront ? this.spine.front() : this.spine.rear();
            return Trunk.boxAt(box, 1, x, feet, z, yaw);
        }

        @Override
        public double trunkReach() {
            return Trunk.reach(this.spine, 1);
        }

        @Override
        public BlockFilter filter() {
            return this.filter;
        }

        @Override
        public Predicate<BlockState> covers() {
            return this.covers;
        }

        /** The electric fences do not exist in a unit test, so two blocks stand for all fences. */
        @Override
        public boolean refusesStep(AABB zone) {
            return BlockPos.betweenClosedStream(zone)
                    .map(this.world::getBlockState)
                    .anyMatch(
                            state -> state.is(Blocks.OAK_FENCE) || state.is(Blocks.OAK_FENCE_GATE));
        }

        @Override
        public boolean swimsAt(double x, double y, double z) {
            return this.swims;
        }
    }

    /** A small world of blocks; every other place is air. */
    private static final class World implements CollisionGetter {
        private final Set<ChunkPos> unloaded = new HashSet<>();
        private final Map<BlockPos, BlockState> states = new HashMap<>();

        void put(int x, int y, int z, BlockState state) {
            this.states.put(new BlockPos(x, y, z), state);
        }

        void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
            for (BlockPos pos : BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)) {
                this.states.put(pos.immutable(), block.defaultBlockState());
            }
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            assertFalse(this.unloaded.contains(ChunkPos.containing(pos)), "it loads a chunk");
            return this.states.getOrDefault(pos.immutable(), Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return this.getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public WorldBorder getWorldBorder() {
            return new WorldBorder();
        }

        @Override
        public @Nullable BlockGetter getChunkForCollisions(int chunkX, int chunkZ) {
            return this.unloaded.contains(new ChunkPos(chunkX, chunkZ)) ? null : this;
        }

        @Override
        public List<VoxelShape> getEntityCollisions(@Nullable Entity source, AABB testArea) {
            return List.of();
        }

        @Override
        public int getHeight() {
            return 384;
        }

        @Override
        public int getMinY() {
            return -64;
        }
    }
}
