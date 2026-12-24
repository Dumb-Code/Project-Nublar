package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarSpace;
import net.dumbcode.projectnublar.entity.vehicle.rule.Footprint;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The search for the place at which a vehicle comes out of a portal, in made worlds. Water and lava
 * need the game's tags, so {@code VehiclePortalGameTests} looks after them.
 */
class VehiclePortalTest {
    /** The first block of the middle chunk; nine chunks around it are the world of the search. */
    private static final int CORNER = 16_000;

    private static final int GROUND = 70;
    private static final float[] TURNS = {0.0F, 90.0F, 180.0F, 270.0F};

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    // ---- Random worlds ----

    /** The mover has the last word in the game, so the search must not offer what it refuses. */
    @Test
    void aPlaceInARandomWorldIsFreeAndCarriesTheVehicleForTheMoverToo() {
        Random random = new Random(20);
        int found = 0;
        for (int world = 0; world < 100; world++) {
            Case scene = Case.random(random, true);
            VehiclePortal.Place place = scene.search();
            if (place == null) {
                continue;
            }
            found++;
            CarSpace space = scene.solidsNear(place.position());
            CarSpace.Boxes boxes = new CarSpace.Boxes();
            boxes.set(scene.outline(), scene.yaw + place.turn());
            space.at(place.position().x, place.position().y, place.position().z);
            assertTrue(space.isFree(boxes, CarSpace.EDGE), "not free: " + scene + place);
            assertTrue(space.stands(boxes), "does not stand: " + scene + place);
        }
        assertTrue(found >= 50, "only " + found + " of 100 worlds have a place");
    }

    /** The same rules, written down in the slow and simple way, over every place in reach. */
    @Test
    void noNearerPlaceIsMissed() {
        Random random = new Random(178);
        int found = 0;
        for (int world = 0; world < 12; world++) {
            Case scene = Case.random(random, false);
            VehiclePortal.Place place = scene.search();
            double nearest = scene.nearestByHand();
            if (place == null) {
                assertEquals(Double.POSITIVE_INFINITY, nearest, "a place was missed: " + scene);
            } else {
                found++;
                assertEquals(
                        nearest,
                        place.position().distanceToSqr(scene.middle),
                        1.0E-6,
                        "the squared distance: " + scene + place);
            }
        }
        assertTrue(found >= 4 && found < 12, found + " of 12 worlds have a place");
    }

    // ---- One rule each ----

    /** The hood of the open Jeep is 1.75 high and passes. A head on the rear seat is at 2.6. */
    @Test
    void underACeilingOfTwoBlocksThereIsNoRoomForTheHeadsInAnOpenJeep() {
        for (int variation = 1; variation <= 3; variation++) {
            assertNull(
                    room(2).with(VehicleSpec.JEEP, variation).search(), "variation " + variation);
            VehiclePortal.Place place = room(3).with(VehicleSpec.JEEP, variation).search();
            assertNotNull(place, "variation " + variation);
            assertEquals(new Vec3(CORNER + 8.5, GROUND, CORNER + 8.5), place.position());
        }
    }

    /** Each seat counts by itself, also with nobody on it. */
    @Test
    void aBlockAtTheHeadOfOneSeatIsEnoughToTurnTheJeep() {
        // Yaw 0 looks along z, and left is east: the passenger beside the driver sits at 7.93, 8.07
        // from the corner. Turned by 90 degrees he sits at 8.93, 7.93.
        BlockPos block = new BlockPos(CORNER + 7, GROUND + 2, CORNER + 8);
        Case scene =
                new Case(
                        pos -> pos.getY() < GROUND || pos.equals(block),
                        VehicleSpec.JEEP,
                        1,
                        new Vec3(CORNER + 8.5, GROUND, CORNER + 8.5),
                        0.0F);
        VehiclePortal.Place place = scene.search();
        assertNotNull(place);
        assertEquals(scene.middle, place.position());
        assertEquals(90.0F, place.turn());
    }

    /** A trench 5 blocks wide from north to south; the truck comes to it from the side. */
    @Test
    void aTruckIsTurnedWhereOnlyATurnedPlaceIsFree() {
        Case scene =
                new Case(
                        pos -> {
                            int side = pos.getX() - CORNER - 8;
                            return pos.getY() < GROUND || Math.abs(side) > 2;
                        },
                        VehicleSpec.TRUCK,
                        1,
                        new Vec3(CORNER + 8.5, GROUND, CORNER + 8.5),
                        90.0F);
        VehiclePortal.Place place = scene.search();
        assertNotNull(place);
        assertEquals(scene.middle, place.position());
        assertEquals(90.0F, place.turn());
    }

    @Test
    void whereAnotherVehicleStandsThereIsNoRoom() {
        Case scene = room(30).with(VehicleSpec.JEEP, 1);
        VehiclePortal.ExitBlocks blocks = scene.read();
        // As wide and as long as a parked Jeep on the same place.
        blocks.close(
                new AABB(
                        CORNER + 7.03,
                        GROUND + 0.5,
                        CORNER + 5.41,
                        CORNER + 9.97,
                        GROUND + 1.75,
                        CORNER + 11.3));
        VehiclePortal.Place place = scene.searchIn(blocks);
        assertNotNull(place);
        assertEquals(3.0, place.position().distanceTo(scene.middle), 1.0E-6);
        assertEquals(scene.middle.z, place.position().z, "it stands behind and not beside");
    }

    /** Rock with a flat room in it, some blocks high. */
    private static Case room(int height) {
        return new Case(
                pos -> pos.getY() < GROUND || pos.getY() >= GROUND + height,
                VehicleSpec.JEEP,
                1,
                new Vec3(CORNER + 8.5, GROUND, CORNER + 8.5),
                0.0F);
    }

    // ---- The made world ----

    /** Whether a block is rock. */
    @FunctionalInterface
    private interface Rock {
        boolean at(BlockPos pos);
    }

    /** One world with one vehicle that comes out in it. */
    private static final class Case implements BlockGetter {
        private static final BlockState AIR = Blocks.AIR.defaultBlockState();

        private final Rock rock;
        private final VehicleSpec spec;
        private final int variation;
        private final Vec3 middle;
        private final float yaw;

        /** Slabs and fences among the rock of a random world. */
        private @Nullable Rock slab;

        private @Nullable Rock fence;

        Case(Rock rock, VehicleSpec spec, int variation, Vec3 middle, float yaw) {
            this.rock = rock;
            this.spec = spec;
            this.variation = variation;
            this.middle = middle;
            this.yaw = yaw;
        }

        Case with(VehicleSpec otherSpec, int otherVariation) {
            return new Case(rock, otherSpec, otherVariation, middle, yaw);
        }

        /** Rock with caves: one wave along each axis, with bumps. */
        static Case random(Random random, boolean mixed) {
            double[] east = wave(random);
            double[] up = wave(random);
            double[] south = wave(random);
            double share = -0.9 + random.nextDouble() * 1.3;
            boolean truck = random.nextBoolean();
            Case scene =
                    new Case(
                            pos -> height(east, up, south, pos) < share,
                            truck ? VehicleSpec.TRUCK : VehicleSpec.JEEP,
                            truck ? 1 : 1 + random.nextInt(3),
                            new Vec3(
                                    CORNER + random.nextDouble() * 16.0,
                                    GROUND,
                                    CORNER + random.nextInt(16) + 0.5),
                            random.nextInt(4) == 0 ? 0.0F : random.nextFloat() * 360.0F - 180.0F);
            if (mixed) {
                scene.slab = pos -> height(east, up, south, pos) < share + 0.08;
                scene.fence = pos -> height(east, up, south, pos) < share + 0.1;
            }
            return scene;
        }

        private static double height(double[] east, double[] up, double[] south, BlockPos pos) {
            return east[Math.floorMod(pos.getX(), 64)]
                    + up[Math.floorMod(pos.getY(), 64)]
                    + south[Math.floorMod(pos.getZ(), 64)];
        }

        private static double[] wave(Random random) {
            double length = 1.0 + random.nextDouble() * 3.0;
            double start = random.nextDouble() * 6.0;
            double[] wave = new double[64];
            for (int i = 0; i < wave.length; i++) {
                wave[i] = Math.sin(start + i / length) + random.nextDouble() * 0.3;
            }
            return wave;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            if (rock.at(pos)) {
                return Blocks.STONE.defaultBlockState();
            }
            if (slab != null && slab.at(pos)) {
                return Blocks.STONE_SLAB.defaultBlockState();
            }
            return fence != null && fence.at(pos) ? Blocks.OAK_FENCE.defaultBlockState() : AIR;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public int getHeight() {
            return 256;
        }

        @Override
        public int getMinY() {
            return 0;
        }

        // ---- The search ----

        VehiclePortal.ExitBlocks read() {
            VehiclePortal.ExitBlocks blocks = new VehiclePortal.ExitBlocks(middle);
            for (int x = CORNER - 16; x <= CORNER + 16; x += 16) {
                for (int z = CORNER - 16; z <= CORNER + 16; z += 16) {
                    blocks.readChunk(this, this, x, z, CollisionContext.empty());
                }
            }
            return blocks;
        }

        @Nullable
        VehiclePortal.Place search() {
            return searchIn(read());
        }

        @Nullable
        VehiclePortal.Place searchIn(VehiclePortal.ExitBlocks blocks) {
            return VehiclePortal.nearestPlace(
                    blocks,
                    VehiclePortal.stances(spec, variation, middle, yaw),
                    middle,
                    Double.POSITIVE_INFINITY,
                    place -> true);
        }

        // ---- The checks ----

        CarSpace.Outline outline() {
            return CarSpace.Outline.of(
                    spec.length(), spec.bodyWidth(), spec.nose(), this::solidTop);
        }

        private double solidTop(double forward) {
            return spec.topAt(forward, spec.closedRoof(variation, spec.allParts()));
        }

        /** Returns every solid box that a vehicle at a place can touch. */
        CarSpace solidsNear(Vec3 place) {
            CarSpace space = new CarSpace();
            BlockPos at = BlockPos.containing(place);
            for (BlockPos pos :
                    BlockPos.betweenClosed(at.offset(-12, -2, -12), at.offset(12, 5, 12))) {
                VoxelShape shape = getBlockState(pos).getCollisionShape(this, pos);
                double x = pos.getX();
                double y = pos.getY();
                double z = pos.getZ();
                shape.forAllBoxes((minX, minY, minZ, maxX, maxY, maxZ) ->
                        space.addSolid(x + minX, y + minY, z + minZ, x + maxX, y + maxY, z + maxZ));
            }
            return space;
        }

        /** Returns the squared distance of the nearest place, or infinity when there is none. */
        double nearestByHand() {
            double nearest = Double.POSITIVE_INFINITY;
            for (float turn : TURNS) {
                int boxes =
                        Footprint.boxesAlong(spec.length())
                                * Footprint.boxesAlong(spec.bodyWidth());
                double[] east = new double[boxes];
                double[] south = new double[boxes];
                Footprint.boxes(
                        spec.length(), spec.bodyWidth(), spec.nose(), yaw + turn, east, south);
                double[] left = new double[boxes];
                double[] forward = new double[boxes];
                Footprint.boxes(spec.length(), spec.bodyWidth(), spec.nose(), 0.0, left, forward);
                double[] tops = new double[boxes];
                for (int box = 0; box < boxes; box++) {
                    tops[box] = solidTop(forward[box]);
                }
                for (int x = -16; x <= 16; x++) {
                    for (int z = -16; z <= 16; z++) {
                        for (int y = -8; y <= 8; y++) {
                            double distance = x * x + y * y + z * z;
                            Vec3 place = middle.add(x, y, z);
                            if (x * x + z * z <= 256
                                    && distance < nearest
                                    && fitsByHand(place, east, south, tops)
                                    && ridersFit(place, yaw + turn)
                                    && wheelsHaveGround(place, yaw + turn)) {
                                nearest = distance;
                            }
                        }
                    }
                }
            }
            return nearest;
        }

        private boolean fitsByHand(Vec3 place, double[] east, double[] south, double[] tops) {
            boolean stands = false;
            for (int box = 0; box < tops.length; box++) {
                double x = place.x + east[box];
                double z = place.z + south[box];
                if (touchesRock(x, place.y, z, 1.0, tops[box])) {
                    return false;
                }
                stands |= touchesRock(x, place.y - 1.0, z, 1.0, 1.0);
            }
            return stands;
        }

        private boolean ridersFit(Vec3 place, float at) {
            for (int seat = 0; seat < spec.seats().size(); seat++) {
                VehicleSpec.Point cushion = spec.seats().get(seat);
                double x = place.x + VehicleSpec.offsetX(cushion.forward(), cushion.left(), at);
                double z = place.z + VehicleSpec.offsetZ(cushion.forward(), cushion.left(), at);
                // A player is 1.8 high and sits 0.6 below the top of the cushion.
                double head = spec.seatUp(seat, variation) - 0.6 + 1.8;
                if (touchesRock(x, place.y, z, 0.6, head)) {
                    return false;
                }
            }
            return true;
        }

        /** Whether a standing box has rock in it, or is outside the nine chunks. */
        private boolean touchesRock(double x, double y, double z, double width, double height) {
            double half = width / 2.0 - 0.031;
            for (int blockX = Mth.floor(x - half); blockX <= Mth.floor(x + half); blockX++) {
                for (int blockZ = Mth.floor(z - half); blockZ <= Mth.floor(z + half); blockZ++) {
                    if (blockX < CORNER - 16
                            || blockX >= CORNER + 32
                            || blockZ < CORNER - 16
                            || blockZ >= CORNER + 32) {
                        return true;
                    }
                    for (int blockY = Mth.floor(y); blockY < y + height - 0.03; blockY++) {
                        if (rock.at(new BlockPos(blockX, blockY, blockZ))) {
                            return true;
                        }
                    }
                }
            }
            return false;
        }

        private boolean wheelsHaveGround(Vec3 place, float at) {
            for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
                double forward = spec.wheelForward()[wheel];
                double left = spec.wheelLeft()[wheel];
                BlockPos under =
                        BlockPos.containing(
                                place.x + VehicleSpec.offsetX(forward, left, at),
                                place.y,
                                place.z + VehicleSpec.offsetZ(forward, left, at));
                // At most 3 blocks of air, then rock.
                if (!rock.at(under.below(1))
                        && !rock.at(under.below(2))
                        && !rock.at(under.below(3))
                        && !rock.at(under.below(4))) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public String toString() {
            return spec.length()
                    + " long, variation "
                    + variation
                    + ", "
                    + middle
                    + ", yaw "
                    + yaw
                    + ", ";
        }
    }
}
