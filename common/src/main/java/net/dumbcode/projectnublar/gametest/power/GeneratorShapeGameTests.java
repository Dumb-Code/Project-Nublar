package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.LargeGeneratorFixtures.CORE;

import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** Placement and movement at the first two stages of the Advanced Generator. */
public final class GeneratorShapeGameTests {
    private static final double EPSILON = 1.0e-6;

    private GeneratorShapeGameTests() {
        throw new AssertionError("No instances");
    }

    /** The player crosses the base. The same move stops at the fitted Housing. */
    public static void aPlayerWalksOnABareChassisAndCannotWalkIntoAHousing(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var placed = LargeGeneratorFixtures.build(helper, player, CORE, 1);
        var core = placed.core().getBlockPos();
        var start = Vec3.atBottomCenterOf(core).add(0, 0.25, 1);
        var step = new Vec3(0, 0, -1.5);
        player.setPos(start);
        player.move(MoverType.SELF, step);
        player.move(MoverType.SELF, new Vec3(0, -0.5, 0));
        helper.assertTrue(Math.abs(player.getZ() - core.getZ()) < EPSILON, "blocked on Chassis");
        helper.assertTrue(Math.abs(player.getY() - start.y) < EPSILON, "wrong Chassis height");

        player.setPos(start);
        placed.addPart(core, ItemInit.ADVANCED_GENERATOR_HOUSING.get());
        player.move(MoverType.SELF, step);
        double edge = player.getBoundingBox().minZ - core.getZ();
        helper.assertTrue(edge >= 9.0 / 16 && edge <= 11.0 / 16, "Housing edge " + edge);
        helper.succeed();
    }

    /** A player above the flat base does not block placement in the empty upper cells. */
    public static void aPlayerPlacesAChassisWithNoError(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var core = helper.absolutePos(CORE);
        player.setPos(Vec3.atBottomCenterOf(core).add(0, 0.25, 0));
        var result =
                LargeGeneratorFixtures.tryPlace(
                        player, core, Direction.NORTH, ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        helper.assertTrue(result.consumesAction(), "Chassis placement failed");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "Chassis left in hand");
        for (int i = 0; i < 16; i++) {
            var pos = CORE.offset(i % 2, i / 8, -(i % 8 / 2));
            var state = helper.getBlockState(pos);
            helper.assertValueEqual(state.getValue(LargeGeneratorBlock.CELL), i, "cell at " + pos);
            helper.assertValueEqual(
                    state.getValue(LargeGeneratorBlock.PARTS), 1, "parts at " + pos);
            var world = helper.absolutePos(pos);
            var collision = state.getCollisionShape(helper.getLevel(), world);
            helper.assertValueEqual(collision.isEmpty(), i >= 8, "empty collision at " + pos);
            var outline = state.getShape(helper.getLevel(), world).move(world).bounds();
            helper.assertTrue(
                    Math.abs(outline.maxY - core.getY() - 0.25) < EPSILON
                            && outline.minZ < core.getZ() - 2
                            && outline.maxZ > core.getZ() + 0.5,
                    "incomplete Chassis outline at " + pos);
        }
        helper.succeed();
    }
}
