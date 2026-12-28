package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.GeneratorLookClientGameTest.Scene;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.gametest.power.TestConsumerBlockEntity;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Placeholder copper conduit at its joins and endpoints.
 *
 * <p>{@code f111_p11_copper_joins}: a thin copper straight run leads to a T-joint and a corner. The
 * cables meet without gaps or missing textures. One arm reaches the generator and one reaches the
 * Test Machine. The foreground branch runs into the redstone-lamp face of the test consumer.
 *
 * <p>Golden template: the picture compares the conduit, its three endpoints and the Test Machine's
 * status panel, which stays at "No power" and 0 % because the generator has no fuel, and the panel
 * alone. The hand is left out. The part {@code generator_joint} shows the arm running into the
 * generator with no gap (D555).
 *
 * <p>{@code f14b_p11_generator_north}: a side-on close-up of the conduit and the north face of the
 * generator, with the arm entering the casing at the centre of the shot. {@code
 * f14b_p11_generator_east}: the same close-up at the east face, with the copper core and its arm
 * visible from the side. {@code f14b_p11_generator_south}: the core and arm next to the south face,
 * with no gap at the centre of the shot. {@code f14b_p11_generator_west}: the core and arm next to
 * the west face, with no gap at the centre of the shot.
 */
public final class ConduitLookClientGameTest implements FabricClientGameTest {
    private static final BlockPos STRAIGHT = Fixture.MASTER;
    private static final BlockPos JUNCTION = STRAIGHT.east();
    private static final BlockPos CORNER = JUNCTION.east();
    private static final BlockPos BRANCH = JUNCTION.north();
    private static final BlockPos CONSUMER = BRANCH.north();
    private static final BlockPos MACHINE = CORNER.south();
    private static final BlockPos GENERATOR = STRAIGHT.west();
    // The flight that Scene.view turns on widens the field of view by half the remaining step
    // each tick. Every compared frame comes some ticks after the capture, so the view must settle.
    private static final int FOV_SETTLE_TICKS = 10;
    // The Test Machine goes dark at the dead line and smokes: its last puff comes at tick 20 and
    // lives for 100 ticks at most.
    private static final int SMOKE_TICKS = 125;
    private static final double JOINT_FROM_GENERATOR_CENTRE = 0.45;
    private static final double JOINT_SIDE_DISTANCE = 1.55;
    private static final double CAMERA_TOWARD_CONDUIT = 0.65;
    private static final double CAMERA_ABOVE_JOINT = 0.32;
    private static final Region CONDUIT_SCENE = new Region(280, 76, 260, 280);
    // The same frame gives the same pixels in each run. A 3 px gap where the arm meets the
    // generator (D555) differs by 0.0011 here, well under a panel's tolerance.
    private static final float JOINT_TOLERANCE = 0.0002F;
    private static final List<Part> SCENE_PARTS =
            List.of(
                    new Part("status_panel", new Region(292, 87, 118, 46)),
                    new Part("generator_joint", new Region(450, 215, 30, 35), JOINT_TOLERANCE));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            checkJoins(context);
        }
        // The F1.11 tests run after RelogKeepsDeadAndDayClientGameTest reports, and this is the
        // last of them that compares templates.
        ClientGameTestScreenshots.reportMismatches(context);
    }

    private static void checkJoins(ClientGameTestContext context) {
        try (var world = Fixture.createWorld(context)) {
            Scene scene = new Scene(context, world);
            scene.line(STRAIGHT, 3);
            scene.line(BRANCH, 1);
            scene.place(CONSUMER, PowerTestInit.CONSUMER.get());
            scene.place(GENERATOR, BlockInit.BASIC_GENERATOR.get());
            scene.machines.assemble(MACHINE);
            scene.view(4.5, -56, -4.5, 4.8, -59.7, 0.4);
            context.waitTicks(SMOKE_TICKS);
            context.runOnClient(ConduitLookClientGameTest::checkScene);
            ClientGameTestScreenshots.captureAndCompare(
                    context, "f111_p11_copper_joins", CONDUIT_SCENE, SCENE_PARTS);
            checkGeneratorSides(scene);
        }
    }

    private static void checkGeneratorSides(Scene scene) {
        BlockPos generator = GENERATOR.east(12).above();
        scene.place(generator.below(), Blocks.SMOOTH_STONE);
        scene.place(generator, BlockInit.BASIC_GENERATOR.get());
        boolean hudWasHidden = scene.context.computeOnClient(client -> client.gui.hud.isHidden());
        if (!hudWasHidden) {
            scene.context.runOnClient(client -> client.gui.hud.toggle());
        }
        try {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos conduit = generator.relative(side);
                scene.place(conduit, BlockInit.POWER_CONDUIT.get());
                captureJoint(scene, generator, conduit, side);
                scene.place(conduit, Blocks.AIR);
            }
        } finally {
            if (!hudWasHidden) {
                scene.context.runOnClient(client -> client.gui.hud.toggle());
            }
        }
    }

    private static void captureJoint(
            Scene scene, BlockPos generator, BlockPos conduit, Direction side) {
        Vec3 joint = Vec3.atCenterOf(generator).relative(side, JOINT_FROM_GENERATOR_CENTRE);
        Vec3 eye =
                joint.relative(side.getClockWise(), JOINT_SIDE_DISTANCE)
                        .relative(side, CAMERA_TOWARD_CONDUIT)
                        .add(0, CAMERA_ABOVE_JOINT, 0);
        float eyeHeight = scene.context.computeOnClient(client -> client.player.getEyeHeight());
        scene.view(eye.x, eye.y - eyeHeight, eye.z, joint.x, joint.y, joint.z);
        scene.context.waitTicks(FOV_SETTLE_TICKS);
        scene.context.runOnClient(client -> {
            GeneratorLookClientGameTest.generator(client.level, generator);
            GeneratorLookClientGameTest.requireInView(client, generator);
            requireArms(client, conduit, Set.of(side.getOpposite()));
            var state = client.level.getBlockState(conduit);
            for (Direction arm : Direction.values()) {
                require(
                        state.getValue(ConduitBlock.GENERATOR_BY_DIRECTION.get(arm))
                                == (arm == side.getOpposite()),
                        "Wrong Basic Generator arm toward " + arm + " at " + conduit);
            }
        });
        ClientGameTestScreenshots.captureAndCompare(
                scene.context,
                "f14b_p11_generator_" + side.getName(),
                new Region(260, 199, 298, 148),
                List.of(new Part("joint", new Region(378, 210, 97, 69), JOINT_TOLERANCE)));
    }

    private static void checkScene(Minecraft client) {
        require(
                client.level.getBlockState(GENERATOR).is(BlockInit.BASIC_GENERATOR.get())
                        && Fixture.machine(client.level, MACHINE).isAssembled(),
                "The conduit endpoints must be a Basic Generator and an assembled Test Machine");
        GeneratorLookClientGameTest.generator(client.level, GENERATOR);
        GeneratorLookClientGameTest.requireInView(client, GENERATOR);
        GeneratorLookClientGameTest.requireInView(client, MACHINE);
        require(
                client.level.getBlockState(CONSUMER).is(PowerTestInit.CONSUMER.get())
                        && client.level.getBlockEntity(CONSUMER) instanceof TestConsumerBlockEntity,
                "The foreground conduit must end at the test consumer");
        GeneratorLookClientGameTest.requireInView(client, CONSUMER);
        GeneratorLookClientGameTest.requireTexturedModel(client, CONSUMER);
        requireArms(client, STRAIGHT, Set.of(Direction.WEST, Direction.EAST));
        requireArms(client, JUNCTION, Set.of(Direction.WEST, Direction.EAST, Direction.NORTH));
        requireArms(client, CORNER, Set.of(Direction.WEST, Direction.SOUTH));
        requireArms(client, BRANCH, Set.of(Direction.NORTH, Direction.SOUTH));
    }

    private static void requireArms(Minecraft client, BlockPos pos, Set<Direction> expected) {
        var state = client.level.getBlockState(pos);
        require(
                state.is(BlockInit.POWER_CONDUIT.get())
                        && client.level.getBlockEntity(pos) instanceof ConduitBlockEntity,
                "Missing conduit at " + pos);
        for (Direction side : Direction.values()) {
            require(
                    state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side))
                            == expected.contains(side),
                    "Unexpected conduit arm toward " + side + " at " + pos);
        }
        GeneratorLookClientGameTest.requireInView(client, pos);
        GeneratorLookClientGameTest.requireTexturedModel(client, pos);
    }
}
