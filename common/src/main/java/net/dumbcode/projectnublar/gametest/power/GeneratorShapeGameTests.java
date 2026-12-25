package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.block.AdvancedGeneratorCells.toWorld;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;

import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.RecordingPacketListener;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Placement, movement and breaking at the Advanced Generator. */
public final class GeneratorShapeGameTests {
    private static final double EPSILON = 1.0e-6;

    private GeneratorShapeGameTests() {
        throw new AssertionError("No instances");
    }

    /** The player crosses the base. The same move stops at the fitted Housing. */
    public static void aPlayerWalksOnABareChassisAndCannotWalkIntoAHousing(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var placed = AdvancedGeneratorFixtures.build(helper, player, CORE, 1);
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

    /** Each part waits for a clear space. A body in an old part cannot stop the next click. */
    public static void aGeneratorChecksOnlyTheSpaceOfTheNewPart(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var clear = AdvancedGeneratorFixtures.build(helper, player, CORE, 31);
        var core = clear.core().getBlockPos();
        helper.assertTrue(helper.getLevel().removeBlock(core, false), "remove clear assembly");

        var placed = AdvancedGeneratorFixtures.build(helper, player, CORE, 1);
        var outside = player.position();
        var onChassis = toWorld(core, Direction.NORTH, 0, 4, 0);
        var housing = ItemInit.ADVANCED_GENERATOR_HOUSING.get();
        player.setPos(onChassis);
        refuse(placed, housing, 1);
        player.setPos(outside);
        var pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, CORE.north());
        pig.setPos(onChassis);
        refuse(placed, housing, 1);
        // The hatch extends above the two solid layers. Only the outline reaches this pig.
        pig.setPos(toWorld(core, Direction.NORTH, 0, 32, -16));
        placed.addPart(core, housing);
        checkParts(placed, 3);

        // Keep the pig inside the old collision to catch a check of the whole new machine.
        pig.setPos(onChassis);
        checkFitting(
                placed,
                3,
                ItemInit.ADVANCED_GENERATOR_POWER_RACK.get(),
                toWorld(core, Direction.NORTH, 20, 16, -12),
                7);
        checkFitting(
                placed,
                7,
                ItemInit.ADVANCED_GENERATOR_BREAKER_UNIT.get(),
                toWorld(core, Direction.NORTH, 20, 16, 8),
                15);
        checkFitting(
                placed,
                15,
                ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE.get(),
                toWorld(core, Direction.NORTH, 0, 16, 31),
                31);
        helper.succeed();
    }

    // At this height only the new panel reaches the player. The sockets are below the feet.
    private static void checkFitting(
            AdvancedGeneratorFixtures placed, int before, Item part, Vec3 feet, int after) {
        var core = placed.core().getBlockPos();
        var outside = placed.player().position();
        placed.player().setPos(feet);
        refuse(placed, part, before);
        placed.player().setPos(outside);
        placed.addPart(core, part);
        checkParts(placed, after);
    }

    private static void refuse(AdvancedGeneratorFixtures placed, Item part, int mask) {
        var helper = placed.helper();
        var player = placed.player();
        var sent = ((RecordingPacketListener) player.connection).sent();
        int start = sent.size();
        var result =
                placed.useAtWorldPosition(
                        placed.core().getBlockPos(), Direction.UP, new ItemStack(part, 2));
        helper.assertValueEqual(result, InteractionResult.FAIL, "obstructed " + part);
        helper.assertTrue(
                ItemStack.matches(player.getMainHandItem(), new ItemStack(part, 2)),
                "changed stack of " + part);
        for (var packet : sent.subList(start, sent.size())) {
            helper.assertFalse(
                    packet instanceof ClientboundSystemChatPacket chat && chat.overlay(),
                    "unexpected part warning for " + part);
        }
        checkParts(placed, mask);
    }

    private static void checkParts(AdvancedGeneratorFixtures placed, int mask) {
        var helper = placed.helper();
        for (int i = 0; i < 16; i++) {
            var cell =
                    AdvancedGeneratorCells.cellPos(placed.core().getBlockPos(), Direction.NORTH, i);
            var state = helper.getLevel().getBlockState(cell);
            helper.assertValueEqual(
                    state.getValue(AdvancedGeneratorBlock.PARTS), mask, "cell " + i);
        }
    }

    /** Mining a far upper cell sends 64 chips at that cell and leaves no second break effect. */
    public static void breakingAGeneratorSendsOneBurstAtTheBrokenCell(GameTestHelper helper) {
        var placed = AdvancedGeneratorFixtures.place(helper);
        var level = helper.getLevel();
        var core = placed.core().getBlockPos();
        var target = AdvancedGeneratorCells.cellPos(core, Direction.NORTH, 15);
        var state = level.getBlockState(target);
        var center = Vec3.atCenterOf(target);
        placed.player().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        var witness = makeMenuPlayer(helper, CORE);
        var listener = (RecordingPacketListener) witness.connection;
        // Particle packets use the level list. Sound and level events use the server list,
        // which NeoForge makes read-only.
        var online = level.getServer().getPlayerList().getPlayers();
        boolean hearSound = "Fabric".equals(Services.PLATFORM.getPlatformName());
        level.players().add(witness);
        try {
            if (hearSound) {
                online.add(witness);
            }
            helper.assertTrue(placed.player().gameMode.destroyBlock(target), "break upper cell");
        } finally {
            level.players().remove(witness);
            if (hearSound) {
                online.remove(witness);
            }
        }
        checkChips(helper, listener, state, center);
        if (hearSound) {
            checkBreakSound(helper, listener, state, center);
        }
        for (int i = 0; i < 16; i++) {
            var cell = AdvancedGeneratorCells.cellPos(core, Direction.NORTH, i);
            helper.assertTrue(level.isEmptyBlock(cell), "cell left after mining " + i);
        }
        helper.succeed();
    }

    private static void checkChips(
            GameTestHelper helper,
            RecordingPacketListener listener,
            BlockState state,
            Vec3 center) {
        int bursts = 0;
        for (var packet : listener.sent()) {
            if (packet instanceof ClientboundLevelParticlesPacket burst
                    && burst.getParticle() instanceof BlockParticleOption chip) {
                bursts++;
                helper.assertValueEqual(chip.getType(), ParticleTypes.BLOCK, "chip type");
                helper.assertValueEqual(chip.getState(), state, "chip block");
                helper.assertValueEqual(burst.getCount(), 64, "chips");
                helper.assertValueEqual(
                        new Vec3(burst.getX(), burst.getY(), burst.getZ()), center, "chip centre");
            }
            helper.assertFalse(
                    packet instanceof ClientboundLevelEventPacket event
                            && event.getType() == LevelEvent.PARTICLES_DESTROY_BLOCK,
                    "extra break effect over the whole outline");
        }
        helper.assertValueEqual(bursts, 1, "chip bursts");
    }

    private static void checkBreakSound(
            GameTestHelper helper,
            RecordingPacketListener listener,
            BlockState state,
            Vec3 center) {
        int sounds = 0;
        for (var packet : listener.sent()) {
            if (packet instanceof ClientboundSoundPacket sound
                    && sound.getSound().value() == state.getSoundType().getBreakSound()) {
                sounds++;
                helper.assertValueEqual(
                        new Vec3(sound.getX(), sound.getY(), sound.getZ()),
                        new Vec3(asSent(center.x), asSent(center.y), asSent(center.z)),
                        "sound centre");
            }
        }
        helper.assertValueEqual(sounds, 1, "break sounds");
    }

    /** The sound packet holds eighths of a block and gives them back as a float. */
    private static double asSent(double coordinate) {
        return (int) (coordinate * 8) / 8.0F;
    }

    /** A player above the flat base does not block placement in the empty upper cells. */
    public static void aPlayerPlacesAChassisWithNoError(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var core = helper.absolutePos(CORE);
        player.setPos(Vec3.atBottomCenterOf(core).add(0, 0.25, 0));
        var result =
                AdvancedGeneratorFixtures.tryPlace(
                        player, core, Direction.NORTH, ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        helper.assertTrue(result.consumesAction(), "Chassis placement failed");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "Chassis left in hand");
        for (int i = 0; i < 16; i++) {
            var pos = CORE.offset(i % 2, i / 8, -(i % 8 / 2));
            var state = helper.getBlockState(pos);
            helper.assertValueEqual(
                    state.getValue(AdvancedGeneratorBlock.CELL), i, "cell at " + pos);
            helper.assertValueEqual(
                    state.getValue(AdvancedGeneratorBlock.PARTS), 1, "parts at " + pos);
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
