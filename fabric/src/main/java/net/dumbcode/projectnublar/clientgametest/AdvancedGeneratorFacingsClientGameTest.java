package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.clientgametest.AdvancedGeneratorStatesClientGameTest.Site;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures;
import net.dumbcode.projectnublar.power.rule.AdvancedGeneratorDisplay;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * F1.11b S2. A working Advanced Generator in each facing with a conduit at both ports, at an upper
 * side cell, above, below and at both short ends, then two generators side by side. Only the
 * conduits at the ports have an arm to the generator, and only the load at a port gets power. A
 * second load stands behind the conduit at the plain end and gets none.
 *
 * <ul>
 *   <li>{@code f111b_s2_facing_north}, {@code _east}, {@code _south} and {@code _west}: each from
 *       behind on its right. The same model in each, centred on its cells, with the pump side, the
 *       right port and its arm. The five conduits at the other places have no arm to the hull.
 *   <li>{@code f111b_s2_joint_port}: the plain arm ends on the port, with no gap and no overlap.
 *   <li>{@code f111b_s2_joint_display_end} and {@code f111b_s2_joint_plain_end}: the two short ends
 *       from the side, each with a conduit that has no arm to the generator.
 *   <li>{@code f111b_s2_pair}: two working generators side by side, with their roofs.
 *   <li>{@code f111b_s2_core_away} and {@code f111b_s2_core_away_removed}: the plain end in view
 *       and the core out of it, with the generator and without it. The code compares the two.
 * </ul>
 */
public final class AdvancedGeneratorFacingsClientGameTest implements FabricClientGameTest {
    /** Two blocks above the floor, so that a conduit fits below. */
    private static final Map<Direction, BlockPos> CORES = cores();

    private static final BlockPos PAIR_LEFT = new BlockPos(4, -60, -18);
    private static final BlockPos PAIR_RIGHT = new BlockPos(2, -60, -18);
    private static final BlockPos CORE_AWAY = new BlockPos(20, -60, -20);
    private static final int LOAD_FE = 400;
    private static final double AWAY_PICTURE_SHARE = 0.8;
    private static final int AWAY_CHANGED_PIXELS = 5000;
    private static final int CAMERA_SETTLE_TICKS = 5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            Site site = new Site(context, world);
            try (Restore _ = site.scene.processor.window(Site.WINDOW);
                    Restore _ = site.scene.narrowView()) {
                site.scene.input.gameMode(GameType.SPECTATOR);
                build(site);
                facings(site);
                joints(site);
                site.expect(PAIR_LEFT, "Working", 99, 25);
                site.expect(PAIR_RIGHT, "Working", 99, 25);
                site.look(
                        Site.footprints(Direction.SOUTH, PAIR_LEFT, PAIR_RIGHT),
                        new Vec3(-0.4, 1.1, -1));
                site.still("f111b_s2_pair");
                coreAway(site);
            }
        }
    }

    private static Map<Direction, BlockPos> cores() {
        Map<Direction, BlockPos> cores = new LinkedHashMap<>();
        cores.put(Direction.NORTH, new BlockPos(0, -58, 0));
        cores.put(Direction.EAST, new BlockPos(10, -58, -2));
        cores.put(Direction.SOUTH, new BlockPos(22, -58, -3));
        cores.put(Direction.WEST, new BlockPos(33, -58, 0));
        return Map.copyOf(cores);
    }

    private static void build(Site site) {
        List<AdvancedGeneratorFixtures> generators = new ArrayList<>();
        CORES.forEach((facing, core) -> {
            AdvancedGeneratorFixtures generator = site.place(core, facing);
            for (Joint joint : joints(core, facing)) {
                site.scene.processor.scene.place(joint.conduit(), BlockInit.POWER_CONDUIT.get());
            }
            site.load(generator, fedLoad(core, facing), LOAD_FE);
            site.load(generator, unfedLoad(core, facing), LOAD_FE);
            generators.add(generator);
        });
        AdvancedGeneratorFixtures left = site.place(PAIR_LEFT, Direction.SOUTH);
        generators.add(left);
        generators.add(site.place(PAIR_RIGHT, Direction.SOUTH));
        site.load(left, LOAD_FE);
        generators.add(site.place(CORE_AWAY, Direction.EAST));

        site.server(level -> {
            for (AdvancedGeneratorFixtures generator : generators) {
                generator.fuel(1);
                generator.fill();
            }
        });
        site.start(generators.toArray(AdvancedGeneratorFixtures[]::new));
        site.waitAge(CORE_AWAY, Site.RUNNING_AGE);
        site.freezeAtBlink(CORE_AWAY);
    }

    /** Returns the place under the conduit at the left port. */
    private static BlockPos fedLoad(BlockPos core, Direction facing) {
        return Site.socket(core, facing, AdvancedGeneratorCells.PORT_LEFT_CELL).below();
    }

    /** Returns the place behind the conduit at the plain end. */
    private static BlockPos unfedLoad(BlockPos core, Direction facing) {
        return AdvancedGeneratorCells.cellPos(core, facing, 6).relative(facing, 2);
    }

    /** Lists a conduit at both ports, an upper side cell, the top, the bottom and both ends. */
    private static List<Joint> joints(BlockPos core, Direction facing) {
        Direction right = facing.getClockWise();
        Direction left = right.getOpposite();
        return List.of(
                joint(core, facing, AdvancedGeneratorCells.PORT_RIGHT_CELL, right, true),
                joint(core, facing, AdvancedGeneratorCells.PORT_LEFT_CELL, left, true),
                joint(core, facing, 12, left, false),
                joint(core, facing, 12, Direction.UP, false),
                joint(core, facing, 5, Direction.DOWN, false),
                joint(core, facing, 1, facing.getOpposite(), false),
                joint(core, facing, 6, facing, false));
    }

    private static Joint joint(
            BlockPos core, Direction facing, int cell, Direction side, boolean atPort) {
        BlockPos conduit = AdvancedGeneratorCells.cellPos(core, facing, cell).relative(side);
        return new Joint(conduit, side.getOpposite(), atPort);
    }

    private static void facings(Site site) {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos core = CORES.get(facing);
            site.context.runOnClient(client -> {
                require(
                        AdvancedGeneratorDisplay.portLampsShown(Site.reading(client, core)),
                        "The generator to the " + facing + " is not working");
                for (Joint joint : joints(core, facing)) {
                    joint.check(client);
                }
            });
            site.server(level -> {
                var fed = Site.consumer(level, fedLoad(core, facing));
                var unfed = Site.consumer(level, unfedLoad(core, facing));
                require(
                        fed.receivedFe() > 0 && fed.isPowered(),
                        "The load at the port got " + fed.receivedFe() + " FE to the " + facing);
                require(
                        unfed.receivedFe() == 0 && !unfed.isPowered(),
                        "The load at the end got " + unfed.receivedFe() + " FE to the " + facing);
            });
            site.look(
                    AdvancedGeneratorCells.footprint(core, facing).inflate(1),
                    toward(facing, 0.9, 0.6, 0.8));
            site.still("f111b_s2_facing_" + facing.getName());
        }
    }

    /** Returns a camera direction from its parts to the generator's right, up and rear. */
    private static Vec3 toward(Direction facing, double right, double up, double rear) {
        return Vec3.ZERO
                .relative(facing.getClockWise(), right)
                .add(0, up, 0)
                .relative(facing.getOpposite(), rear);
    }

    private static void joints(Site site) {
        Direction facing = Direction.SOUTH;
        BlockPos core = CORES.get(facing);
        site.look(
                Site.part(core, facing, new Vec3(12, 0, 0), new Vec3(32, 16, 16)),
                toward(facing, 0.4, 0.35, 1));
        site.still("f111b_s2_joint_port");
        site.look(
                Site.part(core, facing, new Vec3(0, 0, 20), new Vec3(16, 16, 48)),
                toward(facing, 1, 0.25, 0.15));
        site.still("f111b_s2_joint_display_end");
        site.look(
                Site.part(core, facing, new Vec3(-16, 0, -48), new Vec3(0, 16, -20)),
                toward(facing, -1, 0.25, -0.15));
        site.still("f111b_s2_joint_plain_end");
    }

    private static void coreAway(Site site) {
        Direction facing = Direction.EAST;
        Vec3 eye = AdvancedGeneratorCells.toWorld(CORE_AWAY, facing, 48, 20, -20);
        Vec3 target = AdvancedGeneratorCells.toWorld(CORE_AWAY, facing, 0, 16, -24);
        double eyeHeight =
                site.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        site.scene.input.stand(eye.subtract(0, eyeHeight, 0), target);
        site.world.getConnection().waitForChunksRender();
        site.context.waitTicks(CAMERA_SETTLE_TICKS);
        site.context.runOnClient(client -> {
            var view = client.gameRenderer.mainCamera().getCullFrustum();
            BlockPos end = AdvancedGeneratorCells.cellPos(CORE_AWAY, facing, 7);
            require(
                    !view.isVisible(new AABB(CORE_AWAY)) && view.isVisible(new AABB(end)),
                    "Expected the core out of view and the plain end in view");
        });
        Path there = site.still("f111b_s2_core_away");
        site.act(level -> level.removeBlock(CORE_AWAY, false));
        site.context.waitFor(client -> client.level.getBlockState(CORE_AWAY).isAir());
        Path gone = site.still("f111b_s2_core_away_removed");
        Site.requireDrawn(there, gone, AWAY_PICTURE_SHARE, AWAY_CHANGED_PIXELS);
        site.thaw();
    }

    /**
     * A conduit beside a generator.
     *
     * @param conduit the conduit's place
     * @param side the side toward the generator
     * @param atPort whether the conduit touches the port, the only place with an arm
     */
    private record Joint(BlockPos conduit, Direction side, boolean atPort) {
        void check(Minecraft client) {
            var state = client.level.getBlockState(conduit);
            require(
                    state.is(BlockInit.POWER_CONDUIT.get())
                            && state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side)) == atPort,
                    "The arm " + side + " of " + conduit + " must be " + atPort + ": " + state);
            require(
                    !state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(side)),
                    "The long arm of the Basic Generator at " + conduit + ": " + state);
        }
    }
}
