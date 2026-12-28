package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Machines that a player built from parts of different colours, for {@link
 * DyedItemsClientGameTest}. GameTest thread only.
 */
final class MixedDyePictures {
    private static final MachineDye BLUE = new MachineDye(DyeColor.BLUE, null);
    private static final MachineDye PRINTER =
            new MachineDye(DyeColor.ORANGE, null).withBody(EggPrinterMachine.BODY, DyeColor.CYAN);
    private static final MachineDye FIVE_COLOURS =
            new MachineDye(DyeColor.RED, null)
                    .withBody(AdvancedGeneratorParts.HOUSING, DyeColor.YELLOW)
                    .withBody(AdvancedGeneratorParts.POWER_RACK, DyeColor.BLUE)
                    .withBody(AdvancedGeneratorParts.BREAKER_UNIT, DyeColor.WHITE)
                    .withBody(AdvancedGeneratorParts.CONTROL_CONSOLE, DyeColor.MAGENTA);

    /** From west to east, in front of the place of the Sequencer. */
    private static final Mixed INCUBATOR =
            new Mixed(
                    new BlockPos(0, -60, -10),
                    BLUE.withBody(IncubatorMachine.ARM_BASE, DyeColor.RED),
                    BlockInit.INCUBATOR.partItems());

    private static final Mixed LIT_PRINTER =
            new Mixed(new BlockPos(4, -60, -10), PRINTER, BlockInit.EGG_PRINTER.partItems());
    private static final Mixed DARK_PRINTER =
            new Mixed(new BlockPos(7, -60, -10), PRINTER, BlockInit.EGG_PRINTER.partItems());
    private static final Mixed GENERATOR =
            new Mixed(new BlockPos(11, -60, -10), FIVE_COLOURS, ItemInit.ADVANCED_GENERATOR_PARTS);
    private static final Mixed SEQUENCER =
            new Mixed(
                    MASTER,
                    BLUE.withBody(SequencerMachine.DOOR, DyeColor.RED),
                    BlockInit.SEQUENCER.partItems());

    /** The Incubator is the highest and most northern of the row, and the generator the longest. */
    private static final AABB ROW =
            new AABB(-1.25, -60, -10.85, 8, -57.95, -8.85)
                    .minmax(AdvancedGeneratorCells.footprint(GENERATOR.master(), Direction.SOUTH));

    private static final Vec3 FRONT = new Vec3(-0.35, 0.4, -1);
    private static final Vec3 BACK = new Vec3(0.35, 0.4, 1);
    private static final WindowSize WINDOW = new WindowSize(1600, 600, 2);
    private static final int TIMEOUT_TICKS = 200;

    /** Longer than the housing light of a machine takes to change. */
    private static final int LIGHT_TICKS = 40;

    private MixedDyePictures() {
        throw new AssertionError("No instances");
    }

    /** Saves the row from both sides, then the Sequencer while its door swings. */
    static void take(EggScene scene) {
        scene.input.command("gamerule minecraft:advance_time false");
        try (Restore _ = scene.processor.hideReadouts()) {
            try (Restore _ = scene.processor.window(WINDOW);
                    Restore _ = scene.narrowView()) {
                showRow(scene);
            }
            scene.input.gameMode(GameType.CREATIVE);
            build(scene, SEQUENCER);
            scene.processor.scene.place(MASTER.east(), BlockInit.CREATIVE_GENERATOR.get());
            F14dWorldLooksClientGameTest.doors(
                    scene.processor.scene.machines, DyeColor.BLUE, "f115_m2_red_door_");
        }
    }

    private static void showRow(EggScene scene) {
        scene.input.gameMode(GameType.CREATIVE);
        for (Mixed machine : List.of(INCUBATOR, LIT_PRINTER, DARK_PRINTER, GENERATOR)) {
            build(scene, machine);
        }
        scene.onServer(level -> {
            for (Mixed lit : List.of(INCUBATOR, LIT_PRINTER)) {
                ProcessorScene.charge((MachineBlockEntity) level.getBlockEntity(lit.master()));
            }
            return null;
        });
        scene.context.waitFor(
                client ->
                        drawsWithPower(client.level, INCUBATOR, true)
                                && drawsWithPower(client.level, LIT_PRINTER, true)
                                && drawsWithPower(client.level, DARK_PRINTER, false),
                TIMEOUT_TICKS);
        scene.context.waitTicks(LIGHT_TICKS);
        scene.input.gameMode(GameType.SPECTATOR);
        scene.look(ROW, FRONT);
        scene.picture("f115_m2_mixed_front");
        scene.look(ROW, BACK);
        scene.picture("f115_m2_mixed_back");
    }

    private static boolean drawsWithPower(BlockGetter level, Mixed machine, boolean powered) {
        return level.getBlockEntity(machine.master()) instanceof MachineBlockEntity owner
                && owner.isPowered() == powered
                && owner.getBlockState().getValue(MachineBlock.ANIMATED);
    }

    /** Builds a machine from its coloured parts and waits until the client has all colours. */
    private static void build(EggScene scene, Mixed machine) {
        scene.onServer(level -> {
            machine.build(level);
            return null;
        });
        scene.context.waitFor(client -> machine.isOn(client.level), TIMEOUT_TICKS);
    }

    /**
     * One machine that takes the colour of each part from the part's item.
     *
     * @param master the cell of the first part
     * @param dye the colours. That of a part without paint is on its item only
     * @param parts the part items in build order
     */
    private record Mixed(
            BlockPos master, MachineDye dye, List<? extends Supplier<? extends Item>> parts) {
        /** Uses each part as a player who looks south. The first one stands on the floor. */
        void build(ServerLevel level) {
            var player = level.getServer().getPlayerList().getPlayers().getFirst();
            player.setYRot(Direction.SOUTH.toYRot());
            for (int part = 0; part < parts.size(); part++) {
                BlockPos clicked = part == 0 ? master.below() : master;
                var top =
                        new BlockHitResult(
                                Vec3.upFromBottomCenterOf(clicked, 1),
                                Direction.UP,
                                clicked,
                                false);
                var stack = new ItemStack(parts.get(part).get());
                stack.set(DataComponentInit.BODY_DYE.get(), dye.body(part));
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                var result = stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
                require(result.consumesAction(), stack + " did not go on at " + master);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        }

        boolean isOn(BlockGetter level) {
            return switch (level.getBlockEntity(master)) {
                case MachineBlockEntity owner -> owner.isAssembled() && owner.dye().equals(dye);
                case GeneratorBlockEntity owner -> owner.dye().equals(dye);
                case null, default -> false;
            };
        }
    }
}
