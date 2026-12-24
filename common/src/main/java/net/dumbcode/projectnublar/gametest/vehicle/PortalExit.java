package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The far end of a portal in a GameTest: a place in another dimension, most often 200 blocks up in
 * empty air, with the nine chunks around it. A test builds there what it needs. Each exit is at the
 * coordinates of its test, and the next test there clears what a failed one has left.
 */
final class PortalExit {
    /**
     * The lowest block in the middle of the lit portal inside the test, across the way to the
     * south.
     */
    static final BlockPos GATE = new BlockPos(12, 1, 14);

    private static final int HEIGHT = 200;

    private final GameTestHelper helper;

    /** The other dimension. */
    final ServerLevel level;

    /** The block of vanilla's place, on which all of {@link #fill} counts. */
    private final BlockPos middle;

    /** Vanilla's place. */
    final Vec3 place;

    private final Portal portal;

    PortalExit(GameTestHelper helper, ResourceKey<Level> dimension, BlockPos middle) {
        this.helper = helper;
        level = helper.getLevel().getServer().getLevel(dimension);
        helper.assertTrue(level != null, "the server has no " + dimension);
        this.middle = middle;
        place = Vec3.atBottomCenterOf(middle);
        portal = new PortalTo(level, place);
        // What a failed test has left here.
        clear();
    }

    /** The middle of a chunk of the End at the coordinates of the test. */
    static PortalExit inTheEnd(GameTestHelper helper) {
        ChunkPos chunk = ChunkPos.containing(helper.absolutePos(new BlockPos(12, 1, 12)));
        return new PortalExit(helper, Level.END, chunk.getBlockAt(8, HEIGHT, 8));
    }

    /**
     * Two lit portals: one inside the test at {@link #GATE}, and one here on a floor, where vanilla
     * leads from there: at an eighth of its place.
     */
    static PortalExit inTheNether(GameTestHelper helper) {
        BlockPos gate = helper.absolutePos(GATE);
        BlockPos foot = BlockPos.containing(gate.getX() / 8.0, HEIGHT, gate.getZ() / 8.0);
        PortalExit exit = new PortalExit(helper, Level.NETHER, foot);
        putOutLeftovers(helper.getLevel(), gate);
        putOutLeftovers(exit.level, foot);
        lightGate(helper.getLevel(), gate, Blocks.NETHER_PORTAL);
        exit.floor(Blocks.STONE);
        lightGate(exit.level, foot, Blocks.NETHER_PORTAL);
        return exit;
    }

    /** Fills a part of the three times three chunks, seen from the block of vanilla's place. */
    void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, Block block) {
        BlockState state = block.defaultBlockState();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        middle.offset(fromX, fromY, fromZ), middle.offset(toX, toY, toZ))) {
            if (level.getBlockState(pos) != state) {
                set(level, pos, state);
            }
        }
    }

    /** Lays a floor on whose top vanilla's place is. */
    void floor(Block block) {
        fill(-24, -1, -24, 23, -1, 23, block);
    }

    AABB area() {
        return new AABB(middle).inflate(32.0);
    }

    /** Takes away the vehicles and every block, and lets the world unload. */
    void clear() {
        for (VehicleEntity left : level.getEntitiesOfClass(VehicleEntity.class, area())) {
            left.discard();
        }
        fill(-24, -4, -24, 23, 9, 23, Blocks.AIR);
        force(false);
    }

    /** Stands a vehicle in a portal that leads here, for one tick. */
    void send(VehicleEntity vehicle) {
        vehicle.setAsInsidePortal(portal, vehicle.blockPosition());
    }

    /** Returns the vehicle that has come out here, or fails while it has not. */
    VehicleEntity arrived(VehicleEntity left) {
        helper.assertTrue(left.isRemoved(), "the vehicle did not go");
        if (level.getEntity(left.getUUID()) instanceof VehicleEntity there) {
            return there;
        }
        throw helper.assertionException(Component.literal("the vehicle did not come out"));
    }

    /** Fails until the vehicle has come out here and has ticked for some time. */
    void arrivedFor(VehicleEntity left, int ticks) {
        int soFar = arrived(left).tickCount;
        helper.assertTrue(soFar >= ticks, "it has ticked " + soFar + " times here");
    }

    void assertAt(VehicleEntity there, Vec3 wayFromVanillasPlace) {
        VehiclePortalGameTests.assertPlace(helper, there, place.add(wayFromVanillasPlace));
    }

    /**
     * Parks a finished vehicle with an id on vanilla's place. It has its sections at once: the
     * chunk can still wait for its neighbours, and until then no entity in it ticks.
     */
    VehicleEntity park(VehicleKind kind, UUID id) {
        VehicleEntity parked = kind.entityType().create(level, EntitySpawnReason.COMMAND);
        if (parked == null) {
            throw helper.assertionException(Component.literal("no vehicle was made: " + kind));
        }
        parked.snapTo(place.x, place.y, place.z, 0.0F, 0.0F);
        parked.completeParts();
        parked.setUUID(id);
        helper.assertTrue(level.addFreshEntity(parked), "no vehicle is parked at the exit");
        parked.ensureSections();
        return parked;
    }

    void force(boolean loaded) {
        ChunkPos chunk = ChunkPos.containing(middle);
        level.setChunkForced(chunk.x(), chunk.z(), loaded);
    }

    void assertTicks() {
        helper.assertTrue(
                level.isPositionTickingWithEntitiesLoaded(ChunkPos.pack(middle)),
                "the chunk of the exit does not tick yet");
    }

    // ---- Lit portals ----

    /**
     * Builds a frame of obsidian across the way to the south, 7 blocks wide and 3 high inside, and
     * fills it.
     *
     * @param foot the lowest block in the middle of the opening
     */
    private static void lightGate(ServerLevel level, BlockPos foot, Block inside) {
        BlockState fill = inside.defaultBlockState();
        if (fill.hasProperty(NetherPortalBlock.AXIS)) {
            fill = fill.setValue(NetherPortalBlock.AXIS, Direction.Axis.X);
        }
        for (int across = -4; across <= 4; across++) {
            for (int up = -1; up <= 3; up++) {
                if (Math.abs(across) == 4 || up == -1 || up == 3) {
                    set(level, foot.offset(across, up, 0), Blocks.OBSIDIAN.defaultBlockState());
                }
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(foot.offset(-3, 0, 0), foot.offset(3, 2, 0))) {
            set(level, pos, fill);
        }
    }

    /**
     * Puts out each portal that a test has left behind by failing: vanilla looks for the nearest
     * one up to 128 blocks around.
     */
    private static void putOutLeftovers(ServerLevel level, BlockPos around) {
        List<BlockPos> lit =
                level.getPoiManager()
                        .getInSquare(
                                type -> type.is(PoiTypes.NETHER_PORTAL),
                                around,
                                128,
                                PoiManager.Occupancy.ANY)
                        .map(PoiRecord::getPos)
                        .toList();
        lit.forEach(pos -> set(level, pos, Blocks.AIR.defaultBlockState()));
    }

    /** Puts both portals out and clears this place. */
    void putOut() {
        lightGate(helper.getLevel(), helper.absolutePos(GATE), Blocks.AIR);
        clear();
    }

    /** With no word to the blocks beside it, so that a portal needs no order of its blocks. */
    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** A portal that leads where a test wants, with what a Nether portal's exit gives. */
    record PortalTo(ServerLevel level, Vec3 place) implements Portal {
        @Override
        public TeleportTransition getPortalDestination(
                ServerLevel currentLevel, Entity entity, BlockPos portalEntryPos) {
            return new TeleportTransition(
                    level,
                    place,
                    Vec3.ZERO,
                    0.0F,
                    0.0F,
                    Relative.union(Relative.DELTA, Relative.ROTATION),
                    TeleportTransition.PLAY_PORTAL_SOUND.then(
                            TeleportTransition.PLACE_PORTAL_TICKET));
        }
    }
}
