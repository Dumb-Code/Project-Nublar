package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

/**
 * The test roads of the night scenes. The vehicles stand at {@link #START_Z} and look to high z, so
 * higher x is at their left. Each road has its own x and is made by its own method.
 */
final class NightRoads {
    /** The middles of the six roads. */
    static final double FLAT_X = 0.5;

    static final double UNEVEN_X = 40.5;
    static final double CLIMB_X = 80.5;
    static final double WALL_X = 120.5;
    static final double BANK_X = 160.5;

    /** As the flat road, the wood road has its middle at the border of two chunk sections. */
    static final double WOOD_X = 192.5;

    static final double START_Z = 0.5;

    /** The flat road goes from here to {@link #ROAD_END}. */
    private static final int ROAD_START = -40;

    static final int ROAD_END = 330;

    /**
     * Where the path blocks, the slabs, the stairs and the higher part of the uneven road begin.
     */
    static final int PATH_Z = 5;

    static final int SLAB_Z = 8;
    static final int STAIR_Z = 13;
    static final int KERB_Z = 18;

    /** The climb ends here, on a level top. */
    static final int HILL_TOP_Z = 44;

    /** The wall is one block thick and five blocks high. */
    static final int WALL_Z = 11;

    /** A hill across the road begins here. Each row of blocks has its height here. */
    static final int BANK_Z = 12;

    private static final int[] BANK_HEIGHTS = {1, 2, 3, 4, 5, 5, 4, 3, 2, 1};

    /** The land of the wood is 12 blocks higher: its surface is at the border of two sections. */
    static final int WOOD_GROUND = VehicleScene.GROUND_Y + 12;

    private static final int WOOD_HALF_WIDTH = 26;
    private static final int WOOD_END = 220;

    /** How far the trees stand to the sides of the road, and from one to the next. */
    private static final int[] TREES_LEFT = {-20, -12, 12, 20};

    private static final int TREE_STEP = 8;

    /** The mod builds a section once more 20 ticks after its light has changed. */
    static final int MENDED_TICKS = 30;

    private static final int HALF_WIDTH = 12;
    private static final int LANE_END = 72;
    private static final int GROUND = VehicleScene.GROUND_Y;
    private static final int SYNC_LIMIT_TICKS = 60;

    private NightRoads() {
        throw new AssertionError("No instances");
    }

    // ---- The roads ----

    static void flat(VehicleScene scene) {
        scene.floor(Blocks.STONE, -HALF_WIDTH, ROAD_START, HALF_WIDTH, ROAD_END);
    }

    private static void lane(VehicleScene scene, double middle) {
        int x = (int) middle;
        scene.floor(Blocks.STONE, x - HALF_WIDTH, -20, x + HALF_WIDTH, LANE_END);
    }

    static void uneven(VehicleScene scene) {
        lane(scene, UNEVEN_X);
        int x = (int) UNEVEN_X;
        row(scene, Blocks.DIRT_PATH.defaultBlockState(), x, GROUND - 1, PATH_Z, PATH_Z);
        row(scene, slab(), x, GROUND, SLAB_Z, SLAB_Z);
        BlockState stairs =
                Blocks.STONE_STAIRS
                        .defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.SOUTH);
        row(scene, stairs, x, GROUND, STAIR_Z, STAIR_Z);
        row(scene, Blocks.STONE.defaultBlockState(), x, GROUND, KERB_Z, LANE_END);
        BlockState fence = Blocks.OAK_FENCE.defaultBlockState();
        scene.box(fence, x + 4, GROUND, 10, x + 4, GROUND, 10);
        scene.box(Blocks.SNOW.defaultBlockState(), x - 6, GROUND, 10, x - 4, GROUND, 10);
    }

    /** Half a block up for each block ahead, then the level top of the hill. */
    static void climb(VehicleScene scene) {
        lane(scene, CLIMB_X);
        BlockState stone = Blocks.STONE.defaultBlockState();
        int x = (int) CLIMB_X;
        for (int z = 0; z < HILL_TOP_Z; z++) {
            int full = GROUND + z / 2;
            scene.box(stone, x - 8, GROUND, z, x + 8, full - 1, z);
            row(scene, z % 2 == 0 ? slab() : stone, x, full, z, z);
        }
        scene.box(stone, x - 8, GROUND, HILL_TOP_Z, x + 8, hillTop() - 1, LANE_END);
    }

    /** Returns the height of what stands on the top of the hill. */
    static int hillTop() {
        return GROUND + HILL_TOP_Z / 2;
    }

    static void wall(VehicleScene scene) {
        lane(scene, WALL_X);
        setWall(scene, Blocks.STONE.defaultBlockState(), HALF_WIDTH);
    }

    /** Sets the wall from its right end to this many blocks left of the middle of the road. */
    static void setWall(VehicleScene scene, BlockState block, int leftEnd) {
        int x = (int) WALL_X;
        scene.box(block, x - HALF_WIDTH, GROUND, WALL_Z, x + leftEnd, GROUND + 4, WALL_Z);
    }

    /** A hill of whole steps lies across the road, and the level road goes on behind it. */
    static void bank(VehicleScene scene) {
        lane(scene, BANK_X);
        BlockState stone = Blocks.STONE.defaultBlockState();
        int x = (int) BANK_X;
        for (int row = 0; row < BANK_HEIGHTS.length; row++) {
            int z = BANK_Z + row;
            scene.box(stone, x - 8, GROUND, z, x + 8, GROUND + BANK_HEIGHTS[row] - 1, z);
        }
    }

    /** A level road through a wood. No tree is on the road or grows over it. */
    static void wood(VehicleScene scene) {
        int x = (int) WOOD_X;
        int land = WOOD_GROUND - 1;
        BlockState stone = Blocks.STONE.defaultBlockState();
        // This also loads the chunks.
        scene.floor(Blocks.STONE, x - WOOD_HALF_WIDTH, ROAD_START, x + WOOD_HALF_WIDTH, WOOD_END);
        scene.box(
                stone, x - WOOD_HALF_WIDTH, land, ROAD_START, x + WOOD_HALF_WIDTH, land, WOOD_END);
        // Leaves that wither would make the game build sections during a count.
        BlockState leaves =
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        BlockState log = Blocks.OAK_LOG.defaultBlockState();
        for (int z = ROAD_START + TREE_STEP / 2; z < WOOD_END; z += TREE_STEP) {
            for (int left : TREES_LEFT) {
                int tree = x + left;
                int crown = WOOD_GROUND + 3;
                scene.box(leaves, tree - 2, crown, z - 2, tree + 2, crown + 2, z + 2);
                scene.box(log, tree, WOOD_GROUND, z, tree, crown + 1, z);
            }
        }
    }

    private static BlockState slab() {
        return Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    /** Lays one block over the width of the light. */
    static void row(VehicleScene scene, BlockState block, int x, int y, int z0, int z1) {
        scene.box(block, x - 8, y, z0, x + 8, y, z1);
    }

    // ---- The parts of a scene ----

    /**
     * Runs a part of a night scene that the next parts do not need. In every case the vehicles, the
     * animals and the guests are gone afterwards, so a part that breaks off leaves nothing in the
     * way of the next one.
     */
    static void part(VehicleScene scene, String name, Runnable steps) {
        scene.part(name, steps);
        scene.part("clearing the road after " + name, () -> clear(scene));
    }

    private static void clear(VehicleScene scene) {
        scene.releaseAll();
        scene.ownView(CameraType.FIRST_PERSON);
        scene.change(level -> {
            scene.input.player().stopRiding();
            List<Entity> left = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof VehicleEntity || entity instanceof Animal) {
                    left.add(entity);
                }
            }
            left.forEach(Entity::discard);
        });
        scene.sendAllHome();
        scene.until(
                "the road is empty",
                SYNC_LIMIT_TICKS,
                client -> {
                    for (Entity entity : client.level.entitiesForRendering()) {
                        if (entity instanceof VehicleEntity || entity instanceof Animal) {
                            return false;
                        }
                    }
                    return !client.player.isPassenger();
                });
    }

    // ---- What stands on the roads ----

    /** Brings the player near and places a vehicle that looks to high z. */
    static UUID place(VehicleScene scene, VehicleKind kind, Vec3 at) {
        scene.stand(at.add(6, 0, 0), at);
        scene.settle();
        return scene.place(kind, at, 0, 1);
    }

    /** Waits until the lights of a vehicle are on or off, and until their light has settled. */
    static void awaitLights(VehicleScene scene, UUID id, boolean areOn) {
        // The server looks once per second whether it is dark; the light then comes in five ticks.
        scene.until(
                "the lights are " + (areOn ? "on" : "off"),
                SYNC_LIMIT_TICKS,
                client ->
                        VehicleScene.vehicle(client.level, id).flag(VehicleEntity.LIGHTS) == areOn);
        scene.context.waitTicks(10);
    }

    /**
     * Brings the player near, places an animal that stands still and waits until the client sees
     * it.
     */
    static UUID animal(VehicleScene scene, EntityType<? extends Mob> type, Vec3 at, float yaw) {
        scene.stand(at.add(6, 0, 0), at);
        UUID id =
                scene.world
                        .getServer()
                        .computeOnServer(server -> {
                            var level = server.overworld();
                            Mob made = type.create(level, EntitySpawnReason.COMMAND);
                            require(made != null, "Could not make a " + type);
                            made.snapTo(at.x, at.y, at.z, yaw, 0);
                            made.setNoAi(true);
                            made.setSilent(true);
                            require(level.addFreshEntity(made), type + " did not come to " + at);
                            return made.getUUID();
                        });
        scene.until(
                "the client sees the animal",
                SYNC_LIMIT_TICKS,
                client -> client.level.getEntity(id) != null);
        return id;
    }

    /** Returns the light blocks of the client's level round the player's x, between two rows. */
    static List<BlockPos> lightBlocks(VehicleScene scene, int fromZ, int toZ) {
        return lightBlocks(scene, GROUND, fromZ, toZ);
    }

    /** As {@link #lightBlocks(VehicleScene, int, int)}, for a road at another height. */
    static List<BlockPos> lightBlocks(VehicleScene scene, int ground, int fromZ, int toZ) {
        return scene.context.computeOnClient(client -> {
            List<BlockPos> found = new ArrayList<>();
            int x = client.player.getBlockX();
            for (BlockPos pos :
                    BlockPos.betweenClosed(x - 20, ground - 1, fromZ, x + 20, ground + 6, toZ)) {
                if (client.level.getBlockState(pos).is(Blocks.LIGHT)) {
                    found.add(pos.immutable());
                }
            }
            return found;
        });
    }
}
