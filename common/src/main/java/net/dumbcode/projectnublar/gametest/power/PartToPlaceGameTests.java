package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.standAt;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.hit;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.item.GeneratorBlockItem;
import net.dumbcode.projectnublar.item.PartToPlace;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.AdventureModePredicate;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The part that the ghost shows ({@link PartToPlace}), and then the real click with the same items
 * on the same block: the world changes only where a part was named.
 */
public final class PartToPlaceGameTests {
    private static final BlockPos PLACE = new BlockPos(5, 1, 5);

    /** The player stands north of the builds, which grow away from him. */
    private static final int BLOCKS_NORTH = -4;

    /** How far from the place, and how high, a click of these tests can change a block. */
    private static final int REACH = 5;

    private static final int HEIGHT = 8;

    private PartToPlaceGameTests() {
        throw new AssertionError("No instances");
    }

    /** A Processor grows from its Base with parts from either hand. */
    public static void theHandThatPlacesAndTheMachineUnderTheAim(GameTestHelper helper) {
        var click = new Click(helper);
        BlockPos floor = click.place.below();
        click.hold(processor(ProcessorMachine.BASE), ItemStack.EMPTY);
        click.expect(floor, Direction.NORTH, null, "a Base on a side face");
        click.hold(processor(ProcessorMachine.BODY), ItemStack.EMPTY);
        click.expect(floor, Direction.UP, null, "a Body on the floor");
        click.hold(ItemStack.EMPTY, processor(ProcessorMachine.BASE));
        click.expect(
                floor,
                Direction.UP,
                click.part(InteractionHand.OFF_HAND, ProcessorMachine.BASE, null, floor),
                "a Base in the off hand");

        BlockPos master = click.place;
        BlockPos cell = master.above();
        click.hold(incubator(IncubatorMachine.NEST), ItemStack.EMPTY);
        click.expect(cell, Direction.UP, null, "a part of another machine");
        click.hold(incubator(IncubatorMachine.BASE), ItemStack.EMPTY);
        click.expect(cell, Direction.UP, null, "a Base on an unfinished machine");
        click.hold(new ItemStack(Items.STICK), processor(ProcessorMachine.BODY));
        click.expect(
                cell,
                Direction.UP,
                click.part(InteractionHand.OFF_HAND, ProcessorMachine.BODY, master, master),
                "a Body beside a stick");
        click.hold(processor(ProcessorMachine.LID), processor(ProcessorMachine.TANKS));
        click.expect(
                cell,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, ProcessorMachine.LID, master, master),
                "a part in each hand");
        click.hold(processor(ProcessorMachine.TANKS), ItemStack.EMPTY);
        click.expect(
                cell,
                Direction.NORTH,
                click.part(InteractionHand.MAIN_HAND, ProcessorMachine.TANKS, master, master),
                "the Tanks on a side face");
        helper.succeed();
    }

    /** A machine or a generator that opens its menu takes the click from the first piece. */
    public static void noFirstPieceWhereTheClickOpensAMenu(GameTestHelper helper) {
        var click = new Click(helper);
        ProcessorFixtures.place(helper, PLACE);
        BlockPos master = click.place;
        BlockPos top = master.above(2);
        click.hold(incubator(IncubatorMachine.BASE), ItemStack.EMPTY);
        click.expect(top, Direction.UP, null, "a Base on another finished machine");
        click.hold(ItemStack.EMPTY, processor(ProcessorMachine.BASE));
        click.expect(top, Direction.UP, null, "its own Base in the off hand");
        click.hold(chassis(), ItemStack.EMPTY);
        click.expect(top, Direction.UP, null, "a Chassis on a finished machine");
        click.hold(processor(ProcessorMachine.BASE), ItemStack.EMPTY);
        click.expect(
                top,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, master, master),
                "its own Base, which the machine passes on");

        BlockPos second = PLACE.east(6);
        ProcessorFixtures.place(helper, second);
        master = helper.absolutePos(second);
        click.player.setShiftKeyDown(true);
        click.hold(incubator(IncubatorMachine.BASE), ItemStack.EMPTY);
        click.expect(
                master.above(2),
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, master, master),
                "a Base of a player who sneaks");
        helper.succeed();
    }

    /** The same on the Basic Generator and on the Advanced Generator, finished and unfinished. */
    public static void noFirstPieceOnAGeneratorThatTakesTheClick(GameTestHelper helper) {
        var click = new Click(helper);
        helper.setBlock(PLACE, BlockInit.BASIC_GENERATOR.get());
        click.hold(processor(ProcessorMachine.BASE), ItemStack.EMPTY);
        click.expect(click.place, Direction.UP, null, "a Base on a Basic Generator");
        helper.destroyBlock(PLACE);

        BlockPos floor = click.place.below();
        click.hold(chassis(), ItemStack.EMPTY);
        click.expect(
                floor,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, null, floor),
                "a Chassis");
        BlockPos core = click.place;
        BlockPos top = click.topOf(core);
        click.hold(ItemStack.EMPTY, processor(ProcessorMachine.BASE));
        click.expect(top, Direction.UP, null, "a Base in the off hand on a Chassis");
        for (int part = AdvancedGeneratorParts.HOUSING;
                part < AdvancedGeneratorParts.COUNT;
                part++) {
            click.hold(generator(part), ItemStack.EMPTY);
            click.expect(
                    top,
                    Direction.UP,
                    click.part(InteractionHand.MAIN_HAND, part, core, core),
                    "part " + part + " of the generator");
        }
        click.hold(processor(ProcessorMachine.BASE), ItemStack.EMPTY);
        click.expect(top, Direction.UP, null, "a Base on a finished generator");
        click.hold(new ItemStack(BlockInit.ADVANCED_GENERATOR.get()), ItemStack.EMPTY);
        click.expect(top, Direction.UP, null, "a whole generator on a finished one");
        click.hold(chassis(), ItemStack.EMPTY);
        click.expect(
                top,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, core, core),
                "a Chassis, which the generator passes on");
        helper.succeed();
    }

    /** In adventure mode an item places only on the blocks that it names. */
    public static void aPartInAdventureModeNeedsItsBlock(GameTestHelper helper) {
        var click = new Click(helper);
        GameType.ADVENTURE.updatePlayerAbilities(click.player.getAbilities());
        BlockPos floor = click.place.below();
        click.hold(processor(ProcessorMachine.BASE), ItemStack.EMPTY);
        click.expect(floor, Direction.UP, null, "a Base in adventure mode");
        click.hold(
                on(click.state(floor).getBlock(), processor(ProcessorMachine.BASE)),
                ItemStack.EMPTY);
        click.expect(
                floor,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, ProcessorMachine.BASE, null, floor),
                "a Base that may go on the floor");

        BlockPos master = click.place;
        click.hold(processor(ProcessorMachine.BODY), ItemStack.EMPTY);
        click.expect(master, Direction.UP, null, "a Body in adventure mode");
        click.hold(
                on(click.state(master).getBlock(), processor(ProcessorMachine.BODY)),
                ItemStack.EMPTY);
        click.expect(
                master,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, ProcessorMachine.BODY, master, master),
                "a Body that may go on the Processor");
        helper.succeed();
    }

    /** The Basic and the Creative Generator go on every face of a block, from either hand. */
    public static void aGeneratorOfOneBlockGoesOnEveryFace(GameTestHelper helper) {
        var click = new Click(helper);
        BlockPos floor = click.place.below();
        click.hold(basicGenerator(), ItemStack.EMPTY);
        click.expect(
                floor,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, null, floor),
                "a Basic Generator on the floor");

        BlockPos generator = click.place;
        click.hold(basicGenerator(), ItemStack.EMPTY);
        click.expect(generator, Direction.NORTH, null, "one on a generator that opens its screen");
        click.player.setShiftKeyDown(true);
        click.expect(
                generator,
                Direction.NORTH,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, null, generator),
                "one on a side of another one, of a player who sneaks");
        click.player.setShiftKeyDown(false);

        helper.setBlock(PLACE.east(3), Blocks.STONE);
        BlockPos stone = click.place.east(3);
        var creative = new ItemStack(BlockInit.CREATIVE_GENERATOR.get());
        click.hold(new ItemStack(Items.STICK), creative);
        click.expect(
                stone,
                Direction.EAST,
                click.part(InteractionHand.OFF_HAND, PartToPlace.FIRST, null, stone),
                "a Creative Generator in the off hand on a side of a stone");
        helper.succeed();
    }

    /** The answer that colours the ghost of a generator is that of the click. */
    public static void aGeneratorFitsWhereTheClickPlacesIt(GameTestHelper helper) {
        var click = new Click(helper);
        BlockPos floor = click.place.below();
        var stand = helper.spawn(EntityTypes.ARMOR_STAND, PLACE);
        click.expectRoom(hit(floor, Direction.UP), false, "where an armor stand stands");
        stand.discard();

        BlockPos stone = click.place.east(3);
        helper.setBlock(PLACE.east(3), Blocks.STONE);
        helper.setBlock(PLACE.east(4), Blocks.STONE);
        click.expectRoom(hit(stone, Direction.EAST), false, "in the place of a stone");

        var level = helper.getLevel();
        BlockPos highest = click.place.atY(level.getMaxY());
        level.setBlockAndUpdate(highest, Blocks.STONE.defaultBlockState());
        click.expectRoom(hit(highest, Direction.UP), false, "over the build height");
        level.removeBlock(highest, false);

        helper.setBlock(PLACE, Blocks.SNOW);
        click.expectRoom(hit(click.place, Direction.UP), true, "in the place of thin snow");
        click.expectRoom(hit(stone, Direction.UP), true, "on a stone");
        helper.succeed();
    }

    /** The two finished machines of the creative tab place nothing for a survival player. */
    public static void aFinishedMachineGoesDownInCreativeModeOnly(GameTestHelper helper) {
        var finished = BlockInit.PROCESSOR_MACHINE.assembledItem().get();
        var upgraded = BlockInit.PROCESSOR_MACHINE.maxUpgradedItem().get();
        var survival = new Click(helper);
        BlockPos floor = survival.place.below();
        for (Item machine : List.of(finished, upgraded)) {
            survival.hold(new ItemStack(machine), ItemStack.EMPTY);
            survival.expect(floor, Direction.UP, null, machine + " in survival mode");
        }

        var creative =
                new Click(helper, (ServerPlayer) helper.makeMockServerPlayer(GameType.CREATIVE));
        var stack = new ItemStack(finished);
        creative.hold(stack, ItemStack.EMPTY);
        creative.expect(floor, Direction.NORTH, null, "a finished machine on a side face");
        var context =
                new BlockPlaceContext(
                        creative.player,
                        InteractionHand.MAIN_HAND,
                        stack,
                        hit(floor, Direction.UP));
        helper.setBlock(PLACE.above(), Blocks.STONE);
        helper.assertFalse(
                finished.placement(context).fits(), "a finished machine fits around a stone");
        helper.setBlock(PLACE.above(), Blocks.AIR);
        var placement = finished.placement(context);
        helper.assertTrue(placement.fits(), "a finished machine has no room on free ground");
        creative.expect(
                floor,
                Direction.UP,
                creative.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, null, floor),
                "a finished machine");
        helper.assertValueEqual(
                creative.state(placement.master()).getValue(MachineBlock.PARTS),
                placement.state().getValue(MachineBlock.PARTS),
                "the parts of the ghost and of the machine");

        creative.hold(ItemStack.EMPTY, new ItemStack(upgraded));
        BlockPos beside = floor.east(6);
        creative.expect(
                beside,
                Direction.UP,
                creative.part(InteractionHand.OFF_HAND, PartToPlace.FIRST, null, beside),
                "an upgraded machine in the off hand");
        helper.succeed();
    }

    /** A dye that the generator takes, or a block, leaves the part in the off hand no turn. */
    public static void noPartInTheOffHandWhenTheMainHandUsesTheClick(GameTestHelper helper) {
        var click = new Click(helper);
        BlockPos floor = click.place.below();
        click.hold(chassis(), ItemStack.EMPTY);
        click.expect(
                floor,
                Direction.UP,
                click.part(InteractionHand.MAIN_HAND, PartToPlace.FIRST, null, floor),
                "a Chassis");
        BlockPos core = click.place;
        BlockPos top = click.topOf(core);
        ItemStack housing = generator(AdvancedGeneratorParts.HOUSING);
        var dye = new ItemStack(Items.DYE.pick(DyeColor.RED), 2);
        click.hold(dye, housing);
        click.expect(top, Direction.UP, null, "a Housing beside a dye");
        click.hold(dye, chassis());
        click.expect(top, Direction.UP, null, "a Chassis beside a dye");

        click.hold(new ItemStack(Blocks.STONE), housing);
        BlockHitResult aim = hit(top, Direction.UP);
        helper.assertTrue(
                PartToPlace.at(click.player, aim) == null, "a Housing beside a stone shows");
        click.use(aim);
        helper.assertTrue(click.state(top.above()).is(Blocks.STONE), "no stone on the Chassis");
        helper.assertValueEqual(housing.getCount(), 1, "the Housing in the off hand");
        helper.getLevel().removeBlock(top.above(), false);

        click.player.setShiftKeyDown(true);
        click.hold(dye, housing);
        click.expect(
                top,
                Direction.UP,
                click.part(InteractionHand.OFF_HAND, AdvancedGeneratorParts.HOUSING, core, core),
                "a Housing beside a dye of a player who sneaks");
        helper.succeed();
    }

    private static ItemStack basicGenerator() {
        return new ItemStack(BlockInit.BASIC_GENERATOR.get());
    }

    private static ItemStack processor(int part) {
        return new ItemStack(BlockInit.PROCESSOR_MACHINE.partItems().get(part).get());
    }

    private static ItemStack incubator(int part) {
        return new ItemStack(BlockInit.INCUBATOR.partItems().get(part).get());
    }

    private static ItemStack generator(int part) {
        return new ItemStack(ItemInit.ADVANCED_GENERATOR_PARTS.get(part).get());
    }

    private static ItemStack chassis() {
        return generator(AdvancedGeneratorParts.CHASSIS);
    }

    /** Lets a stack go on one block in adventure mode. */
    private static ItemStack on(Block block, ItemStack stack) {
        var predicate = BlockPredicate.Builder.block().of(BuiltInRegistries.BLOCK, block).build();
        stack.set(DataComponents.CAN_PLACE_ON, new AdventureModePredicate(List.of(predicate)));
        return stack;
    }

    /** A player who looks south at the place. All positions are in the world. */
    private static final class Click {
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final BlockPos place;

        /** Takes a survival player who can open a menu. */
        Click(GameTestHelper helper) {
            this(helper, makeMenuPlayer(helper, PLACE));
        }

        Click(GameTestHelper helper, ServerPlayer player) {
            this.helper = helper;
            this.player = player;
            this.place = helper.absolutePos(PLACE);
            standAt(helper, player, PLACE, BLOCKS_NORTH);
            player.setYRot(Direction.SOUTH.toYRot());
        }

        void hold(ItemStack inMainHand, ItemStack inOffHand) {
            player.setItemInHand(InteractionHand.MAIN_HAND, inMainHand);
            player.setItemInHand(InteractionHand.OFF_HAND, inOffHand);
        }

        BlockState state(BlockPos pos) {
            return helper.getLevel().getBlockState(pos);
        }

        PartToPlace part(
                InteractionHand hand, int part, @Nullable BlockPos owner, BlockPos stands) {
            return new PartToPlace(hand, part, owner, state(stands));
        }

        /** Returns the highest cell of the same block over a cell. */
        BlockPos topOf(BlockPos cell) {
            BlockPos top = cell;
            while (state(top.above()).is(state(cell).getBlock())) {
                top = top.above();
            }
            return top;
        }

        /** Requires the named part, and a click that changes a block only when there is one. */
        void expect(BlockPos pos, Direction face, @Nullable PartToPlace expected, String what) {
            BlockHitResult aim = hit(pos, face);
            PartToPlace named = PartToPlace.at(player, aim);
            helper.assertTrue(
                    expected == null ? named == null : expected.equals(named),
                    what + " names " + named + ", not " + expected);
            List<BlockState> before = blocks();
            use(aim);
            helper.assertValueEqual(
                    !before.equals(blocks()), expected != null, "a changed block after " + what);
            if (player.containerMenu != player.inventoryMenu) {
                player.closeContainer();
            }
        }

        /** Requires that a Basic Generator fits, and that the click places it, or neither. */
        void expectRoom(BlockHitResult aim, boolean room, String where) {
            ItemStack stack = basicGenerator();
            hold(stack, ItemStack.EMPTY);
            var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, aim);
            BlockPos cell = context.getClickedPos();
            helper.assertValueEqual(
                    ((GeneratorBlockItem) stack.getItem()).fits(context),
                    room,
                    "the room for a generator " + where);
            use(aim);
            helper.assertValueEqual(
                    state(cell).is(BlockInit.BASIC_GENERATOR.get()), room, "a generator " + where);
        }

        /** Gives each hand its turn, as the client does for one click. */
        private void use(BlockHitResult aim) {
            for (InteractionHand hand : InteractionHand.values()) {
                InteractionResult result =
                        player.gameMode.useItemOn(
                                player, helper.getLevel(), player.getItemInHand(hand), hand, aim);
                if (result.consumesAction() || result instanceof InteractionResult.Fail) {
                    return;
                }
            }
        }

        private List<BlockState> blocks() {
            List<BlockState> states = new ArrayList<>();
            BlockPos low = place.offset(-REACH, 0, -REACH);
            for (BlockPos pos :
                    BlockPos.betweenClosed(low, place.offset(2 * REACH, HEIGHT, REACH))) {
                states.add(state(pos));
            }
            return states;
        }
    }
}
