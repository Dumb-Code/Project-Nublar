package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.CORE;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.build;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.parts;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.isLoaded;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorPartBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.AllowedTick;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.RecordingPacketListener;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.item.AdvancedGeneratorItem;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Assembly, chunk boundaries and the first burn of an Advanced Generator. */
public final class GeneratorAssemblyGameTests {
    private static final BlockPos LAST = CORE.offset(1, 1, -3);
    private static final int EDGE_REGION = 16;
    private static final int RELOAD_REGION = 17;
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private GeneratorAssemblyGameTests() {
        throw new AssertionError("No instances");
    }

    /** Only the Chassis starts a generator. The three parts above the Housing have six orders. */
    public static void theHousingNeedsTheChassisAndTheOtherThreeGoOnInAnyOrder(
            GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var all = parts(31);
        var pos = helper.absolutePos(CORE);
        for (var order :
                List.of(
                        List.of(2, 3, 4),
                        List.of(2, 4, 3),
                        List.of(3, 2, 4),
                        List.of(3, 4, 2),
                        List.of(4, 2, 3),
                        List.of(4, 3, 2))) {
            var placed = build(helper, player, CORE, 1);
            checkCells(placed, 1);
            placed.addPart(pos, all.get(1));
            int mask = 3;
            checkCells(placed, mask);
            for (int index : order) {
                placed.addPart(pos, all.get(index));
                mask |= 1 << index;
                checkCells(placed, mask);
            }
            helper.getLevel().removeBlock(pos, false);
        }

        for (var part : all.subList(1, 5)) {
            var result = AdvancedGeneratorFixtures.tryPlace(player, pos, Direction.NORTH, part);
            helper.assertFalse(result.consumesAction(), "placed " + part + " on the floor");
            assertHeld(helper, player, part, 2);
            helper.assertBlockPresent(Blocks.AIR, CORE);
        }
        helper.succeed();
    }

    /** The hit can be on any cell, including the far upper corner. */
    public static void aPartGoesOnFromEachOfThe16Cells(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var otherParts = parts(31).subList(1, 5);
        for (int i = 0; i < 16; i++) {
            var placed = build(helper, player, CORE, 1);
            for (Item part : otherParts) {
                placed.addPart(cell(placed, i), part);
            }
            checkCells(placed, 31);
            helper.getLevel().removeBlock(placed.core().getBlockPos(), false);
        }
        helper.succeed();
    }

    /** An early part names its prerequisite. A spare names the next missing part instead. */
    public static void aWrongPartGivesTheMessageAndStaysInTheHand(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var all = parts(31);
        for (Item part : all.subList(2, 5)) {
            var placed = build(helper, player, CORE, 1);
            placed.assertPartFirst(all.get(1), () -> refuse(placed, part));
            checkCells(placed, 1);
            placed.addPart(cell(placed, 0), all.get(1));
            placed.assertPartFirst(all.get(2), () -> refuse(placed, all.get(1)));
            placed.addPart(cell(placed, 0), part);
            Item next = part == all.get(2) ? all.get(3) : all.get(2);
            placed.assertPartFirst(next, () -> refuse(placed, part));
            checkCells(placed, 3 | (1 << all.indexOf(part)));
            helper.getLevel().removeBlock(placed.core().getBlockPos(), false);
        }
        helper.succeed();
    }

    /** M1: the refused click and the hover box use the same words, with the part in either hand. */
    public static void theRefusedGeneratorClickAndTheHoverBoxNameTheSamePart(
            GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var all = parts(31);
        var housing = all.subList(1, 2);
        var placed = build(helper, player, CORE, 1);
        assertBothHints(placed, Items.AIR, housing);
        for (Item early : all.subList(2, 5)) {
            assertBothHints(placed, early, housing);
        }
        placed.addPart(cell(placed, 0), all.get(1));
        assertBothHints(placed, Items.AIR, all.subList(2, 5));
        helper.succeed();
    }

    private static void assertBothHints(
            AdvancedGeneratorFixtures placed, Item held, List<Item> named) {
        var player = placed.player();
        for (InteractionHand hand : InteractionHand.values()) {
            boolean main = hand == InteractionHand.MAIN_HAND;
            player.setItemInHand(
                    InteractionHand.OFF_HAND, main ? ItemStack.EMPTY : new ItemStack(held));
            var inMainHand = main ? new ItemStack(held) : ItemStack.EMPTY;
            placed.assertHint(
                    named,
                    () -> placed.useAtWorldPosition(cell(placed, 0), Direction.UP, inMainHand));
            var lines = new ArrayList<Component>();
            var level = placed.helper().getLevel();
            var hover = (HoverInfoProvider) level.getBlockEntity(cell(placed, 15));
            hover.addHoverLines(lines::add, 0, hover.heldPart(player));
            placed.helper()
                    .assertValueEqual(
                            lines.get(1),
                            AdvancedGeneratorFixtures.hint(named)
                                    .withColor(HoverInfoProvider.FAULT_COLOUR),
                            "hover line for " + held + " in the " + hand);
        }
    }

    /** M1: a Housing that fits, with an armor stand in its place, is refused with no message. */
    public static void aBlockedGeneratorPartNamesNoPart(GameTestHelper helper) {
        var placed = build(helper, makeMenuPlayer(helper, CORE), CORE, 1);
        helper.spawn(EntityTypes.ARMOR_STAND, CORE.above());
        var sent = ((RecordingPacketListener) placed.player().connection).sent();
        sent.clear();
        refuse(placed, parts(31).get(1));
        checkCells(placed, 1);
        helper.assertTrue(
                sent.stream().noneMatch(ClientboundSystemChatPacket.class::isInstance),
                "a message for a part with no room");
        helper.succeed();
    }

    /** The next click with the last part still in a creative player's hand opens the menu. */
    public static void aSparePartOpensTheFinishedGenerator(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var placed = build(helper, player, CORE, 15);
        GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
        var console = ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE.get();
        var last = cell(placed, 15);
        placed.useAtWorldPosition(last, Direction.UP, new ItemStack(console));
        checkCells(placed, 31);
        assertHeld(helper, player, console, 1);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "menu on assembly");
        placed.useAtWorldPosition(last, Direction.UP, player.getMainHandItem());
        helper.assertTrue(
                player.containerMenu instanceof AdvancedGeneratorMenu, "no creative menu");
        assertHeld(helper, player, console, 1);
        player.closeContainer();

        GameType.SURVIVAL.updatePlayerAbilities(player.getAbilities());
        for (Item spare : parts(31).subList(1, 5)) {
            placed.useAtWorldPosition(last, Direction.UP, new ItemStack(spare));
            helper.assertTrue(
                    player.containerMenu instanceof AdvancedGeneratorMenu, "no menu for " + spare);
            assertHeld(helper, player, spare, 1);
            player.closeContainer();
        }
        helper.succeed();
    }

    /** Ordinary and sneaking roof clicks fill the sixteen cells that the ghost asks about. */
    public static void aChassisOnTheRoofFillsThePreviewCells(GameTestHelper helper) {
        var lower = AdvancedGeneratorFixtures.place(helper);
        var player = lower.player();
        var hand = InteractionHand.MAIN_HAND;
        var roof = lower.core().getBlockPos().above();
        var chassis = ItemInit.ADVANCED_GENERATOR_CHASSIS.get();
        for (boolean sneak : List.of(false, true)) {
            player.setShiftKeyDown(sneak);
            var stack = new ItemStack(chassis, 2);
            player.setItemInHand(hand, stack);
            var hit = AdvancedGeneratorFixtures.hit(roof, Direction.UP);
            var context = new BlockPlaceContext(player, hand, stack, hit);
            helper.assertTrue(AdvancedGeneratorItem.placesGenerator(stack), "no Chassis preview");
            var preview = AdvancedGeneratorItem.placementCells(context);
            helper.assertValueEqual(preview.size(), 16, "preview cells");
            helper.assertValueEqual(preview.getFirst().pos(), roof.above(), "upper core");
            var result = player.gameMode.useItemOn(player, helper.getLevel(), stack, hand, hit);
            helper.assertTrue(result.consumesAction(), "roof placement refused");
            assertHeld(helper, player, chassis, 1);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "roof opened menu");
            for (int i = 0; i < 16; i++) {
                var cell = preview.get(i);
                helper.assertTrue(cell.free(), "blocked preview at " + cell.pos());
                var state = helper.getLevel().getBlockState(cell.pos());
                helper.assertTrue(
                        state.is(BlockInit.ADVANCED_GENERATOR.get()), "missing cell " + i);
                helper.assertValueEqual(
                        state.getValue(AdvancedGeneratorBlock.CELL), i, "roof cell");
                helper.assertValueEqual(
                        state.getValue(AdvancedGeneratorBlock.PARTS), 1, "roof parts");
            }
            checkCells(lower, 31);
            helper.getLevel().removeBlock(roof.above(), false);
        }
        helper.succeed();
    }

    private static void refuse(AdvancedGeneratorFixtures placed, Item part) {
        var result =
                placed.useAtWorldPosition(cell(placed, 0), Direction.UP, new ItemStack(part, 2));
        var helper = placed.helper();
        helper.assertFalse(result.consumesAction(), "accepted " + part);
        assertHeld(helper, placed.player(), part, 2);
        helper.assertTrue(
                placed.player().containerMenu == placed.player().inventoryMenu, "part opened menu");
    }

    private static void assertHeld(
            GameTestHelper helper, ServerPlayer player, Item item, int count) {
        helper.assertTrue(
                ItemStack.matches(player.getMainHandItem(), new ItemStack(item, count)),
                "expected " + count + " of " + item + " in hand");
    }

    /** One missing column must stop the click without bringing its chunk back. */
    public static void aPartIsRefusedAndNotUsedWhileACellIsNotLoaded(GameTestHelper helper) {
        var run = SplitRun.forceLoad(helper, EDGE_REGION, GridMemoryFixtures.UNLOADED_CHUNKS_APART);
        var pos = run.away.getBlockAt(0, run.runStart.getY() + 5, 8).west();
        var rack = ItemInit.ADVANCED_GENERATOR_POWER_RACK.get();
        var placed = new AdvancedGeneratorFixtures[1];
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    try {
                        placed[0] = placeAcrossBorder(helper, pos);
                    } finally {
                        run.setAwayForced(false);
                        if (placed[0] == null) {
                            run.level.setChunkForced(run.home.x(), run.home.z(), false);
                        }
                    }
                })
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> checkUnloadedColumn(run, placed[0], rack))
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    try {
                        checkCells(placed[0], 3);
                        placed[0].addPart(pos, rack);
                        checkCells(placed[0], 7);
                    } finally {
                        run.level.removeBlock(pos, false);
                        run.setAwayForced(false);
                        run.level.setChunkForced(run.home.x(), run.home.z(), false);
                    }
                })
                .thenSucceed();
    }

    private static void checkUnloadedColumn(
            SplitRun run, AdvancedGeneratorFixtures placed, Item rack) {
        boolean checked = false;
        try {
            refuse(placed, rack);
            run.assertAwayNotLoaded();
            for (int i = 0; i < 16; i += 2) {
                checkCell(placed, i, 3);
            }
            checked = true;
        } finally {
            if (checked) {
                run.setAwayForced(true);
            } else {
                run.level.setChunkForced(run.home.x(), run.home.z(), false);
            }
        }
    }

    private static AdvancedGeneratorFixtures placeAcrossBorder(
            GameTestHelper helper, BlockPos pos) {
        var player = makeMenuPlayer(helper, CORE);
        player.setPos(Vec3.atBottomCenterOf(pos.south(2)));
        var chassis = ItemInit.ADVANCED_GENERATOR_CHASSIS.get();
        var result = AdvancedGeneratorFixtures.tryPlace(player, pos, Direction.NORTH, chassis);
        helper.assertTrue(result.consumesAction(), "Chassis at chunk border");
        assertHeld(helper, player, chassis, 1);
        var core =
                GridMemoryFixtures.blockEntityAt(helper, pos, AdvancedGeneratorBlockEntity.class);
        var placed = new AdvancedGeneratorFixtures(helper, player, core);
        placed.addPart(pos, ItemInit.ADVANCED_GENERATOR_HOUSING.get());
        checkCells(placed, 3);
        return placed;
    }

    /** A wrong last cell prevents all writes. The repaired generator survives delayed checks. */
    public static void noCellIsLostWhileAPartGoesOn(GameTestHelper helper) {
        var placed = build(helper, makeMenuPlayer(helper, CORE), CORE, 3);
        var level = helper.getLevel();
        var last = cell(placed, 15);
        var state = level.getBlockState(last);
        var rack = ItemInit.ADVANCED_GENERATOR_POWER_RACK.get();
        var wrong = state.setValue(AdvancedGeneratorBlock.CELL, 14);
        level.setBlock(last, wrong, SILENT);
        refuse(placed, rack);
        helper.assertValueEqual(level.getBlockState(last), wrong, "overwrote a foreign cell");
        level.setBlock(last, state, SILENT);
        checkCells(placed, 3);
        placed.addPart(last, rack);
        checkCells(placed, 7);
        helper.startSequence().thenExecuteAfter(3, () -> checkCells(placed, 7)).thenSucceed();
    }

    /** Both chunks leave memory. The new core still accepts the remaining parts. */
    public static void aGeneratorKeepsItsPartsAfterAReloadOfItsChunks(GameTestHelper helper) {
        var level = helper.getLevel();
        var west = GridMemoryFixtures.regionChunk(helper, RELOAD_REGION);
        var east = new ChunkPos(west.x() + 1, west.z());
        var pos = west.getBlockAt(15, helper.absolutePos(CORE).getY() + 5, 8);
        var before = new AdvancedGeneratorFixtures[1];
        Runnable ready =
                chunkWait(
                        helper,
                        () ->
                                helper.assertTrue(
                                        isLoaded(level, west)
                                                && isLoaded(level, east)
                                                && level.isPositionTickingWithEntitiesLoaded(
                                                        west.pack()),
                                        "waiting for generator chunks"));
        level.setChunkForced(west.x(), west.z(), true);
        helper.startSequence()
                .thenWaitUntil(ready)
                .thenExecute(() -> {
                    try {
                        before[0] = placeAcrossBorder(helper, pos);
                        before[0].addPart(
                                pos.east(), ItemInit.ADVANCED_GENERATOR_CONTROL_CONSOLE.get());
                        checkCells(before[0], 19);
                    } finally {
                        level.setChunkForced(west.x(), west.z(), false);
                    }
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                before[0].core().isRemoved()
                                                        && !isLoaded(level, west)
                                                        && !isLoaded(level, east),
                                                "waiting for both chunks to unload")))
                .thenExecute(() -> level.setChunkForced(west.x(), west.z(), true))
                .thenWaitUntil(ready)
                .thenExecute(() -> {
                    try {
                        checkReloaded(before[0], pos);
                    } finally {
                        level.removeBlock(pos, false);
                        level.setChunkForced(west.x(), west.z(), false);
                    }
                })
                .thenSucceed();
    }

    private static void checkReloaded(AdvancedGeneratorFixtures before, BlockPos pos) {
        var helper = before.helper();
        var core =
                GridMemoryFixtures.blockEntityAt(helper, pos, AdvancedGeneratorBlockEntity.class);
        helper.assertTrue(core != before.core(), "same core after reload");
        var placed = new AdvancedGeneratorFixtures(helper, before.player(), core);
        checkCells(placed, 19);
        placed.addPart(pos, ItemInit.ADVANCED_GENERATOR_BREAKER_UNIT.get());
        placed.addPart(pos.east(), ItemInit.ADVANCED_GENERATOR_POWER_RACK.get());
        checkCells(placed, 31);
    }

    /** Exercise player use, automated insertion and a loaded fuel slot in every unfinished set. */
    public static void anUnfinishedGeneratorTakesNoFuelMakesNoEnergyAndOpensNoScreen(
            GameTestHelper helper) {
        var working = AdvancedGeneratorFixtures.place(helper);
        checkMenuAndFuel(working);
        working.player().closeContainer();
        working.running(0);
        tick(working);
        working.assertStored(800);
        helper.getLevel().removeBlock(working.core().getBlockPos(), false);

        for (int mask : AdvancedGeneratorFixtures.PART_SETS) {
            if (mask == 31) {
                continue;
            }
            var placed = build(helper, working.player(), CORE, mask);
            var player = placed.player();
            placed.useAtWorldPosition(cell(placed, 15), Direction.UP, new ItemStack(Items.COAL, 2));
            assertHeld(helper, player, Items.COAL, 2);
            placed.useAt(CORE, Direction.UP);
            helper.assertTrue(player.containerMenu == player.inventoryMenu, "menu for " + mask);
            placed.pump();
            placed.assertState(State.OFF);
            checkRefusedFuel(placed);
            // A saved running core with a full fuel slot must not get even one burn tick.
            placed.running(0);
            tick(placed);
            helper.assertValueEqual(
                    placed.core().lastTickGameTime(),
                    helper.getLevel().getGameTime(),
                    "last tick for " + mask);
            placed.assertStored(0);
            helper.assertValueEqual(placed.core().burnTicksLeft(), 0, "burn for " + mask);
            helper.assertValueEqual(placed.core().countItem(Items.COAL), 1, "fuel for " + mask);
            helper.assertFalse(placed.core().hasFuel(), "offered fuel for " + mask);
            placed.fill();
            helper.assertValueEqual(placed.core().energyOnOfferFe(), 0, "offered FE for " + mask);
            placed.core().clearContent();
            helper.getLevel().removeBlock(placed.core().getBlockPos(), false);
        }
        helper.succeed();
    }

    private static void tick(AdvancedGeneratorFixtures placed) {
        var core = placed.core();
        AllowedTick.allow(core, placed.helper().getLevel());
        core.tick(placed.helper().getLevel(), core.getBlockPos(), core.getBlockState(), core);
    }

    private static void checkRefusedFuel(AdvancedGeneratorFixtures placed) {
        var helper = placed.helper();
        var part = helper.getBlockEntity(LAST, AdvancedGeneratorPartBlockEntity.class);
        var fuel = new ItemStack(Items.COAL);
        for (Direction side : Direction.values()) {
            var left = HopperBlockEntity.addItem(null, part.getContainer(), fuel.copy(), side);
            helper.assertTrue(ItemStack.matches(left, fuel), "hopper lost fuel at " + side);
        }
        var left = HopperBlockEntity.addItem(null, placed.core(), fuel.copy(), null);
        helper.assertTrue(ItemStack.matches(left, fuel), "unsided insertion took fuel");
        helper.assertTrue(placed.core().isEmpty(), "fuel in unfinished generator");
    }

    /** A Chassis beside the cable stays off the line, so the working engine rides and trips. */
    public static void anOverloadBesideAChassisStillRidesAndTrips(GameTestHelper helper) {
        var working = AdvancedGeneratorFixtures.place(helper);
        working.running(400);
        var cable = CORE.east(2).north();
        var other = CORE.east(3);
        var chassis = build(helper, makeMenuPlayer(helper, other), other, 1);
        helper.setBlock(cable, BlockInit.POWER_CONDUIT.get());
        // An empty Basic Generator at the left socket passes the power on to four machines.
        var west = AdvancedGeneratorFixtures.LEFT;
        PowerFlowFixtures.placeGenerator(helper, west).setSwitchedOn(false);
        var loads =
                working.consumers(
                        List.of(west.west(), west.north(), west.south(), west.above()), 250);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            var line = networkAt(helper, cable);
                            helper.assertTrue(
                                    line == networkAt(helper, CORE), "engine off the line");
                            helper.assertTrue(
                                    PowerNetworkGameTests.networkOf(helper, other) == null,
                                    "Chassis joined the line");
                            helper.assertValueEqual(line.sourceCount(), 2, "sources");
                            helper.assertValueEqual(line.demandFePerTick(), 1000, "load");
                            helper.assertValueEqual(line.supplyFePerTick(), 800, "supply");
                            assertRide(working, 200, 2);
                        })
                .thenExecuteAfter(1, () -> assertRide(working, 0, 1))
                .thenExecuteAfter(
                        1,
                        () -> {
                            working.assertState(State.TRIPPED);
                            working.assertStored(800);
                            helper.assertFalse(
                                    working.core().isOverloaded(), "ride survived the trip");
                            helper.assertFalse(
                                    networkAt(helper, cable).isPowered(), "line stayed lit");
                            for (var load : loads) {
                                helper.assertValueEqual(load.receivedFe(), 500L, "two paid feeds");
                            }
                            chassis.assertStored(0);
                        })
                .thenSucceed();
    }

    private static void assertRide(AdvancedGeneratorFixtures working, int stored, int ticksLeft) {
        var helper = working.helper();
        working.assertState(State.ON);
        working.assertStored(stored);
        helper.assertTrue(working.core().isOverloaded(), "no overload ride");
        helper.assertValueEqual(
                working.update().getLongOr("trip_at_game_time", -1),
                helper.getLevel().getGameTime() + ticksLeft,
                "trip countdown");
    }

    /** A Chassis left on a live line cannot keep the idle Sequencer lit past its 100 ticks. */
    public static void anIdleSequencerGoesDarkWhenOnlyAChassisRemains(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, CORE);
        var cable = CORE.east();
        var other = cable.north();
        build(helper, makeMenuPlayer(helper, other), other, 1);
        helper.setBlock(cable, BlockInit.POWER_CONDUIT.get());
        var generator = PowerFlowFixtures.placeGenerator(helper, cable.east());
        GridMemoryFixtures.fillBuffer(generator);
        generator.setItem(0, new ItemStack(Items.COAL, 2));
        Runnable lit =
                () ->
                        helper.assertTrue(
                                machine.isIdle() && machine.isPowered() && !machine.isDark(),
                                "idle light off");
        helper.startSequence()
                .thenWaitUntil(() -> {
                    var line = networkAt(helper, cable);
                    helper.assertValueEqual(line.sourceCount(), 1, "sources before removal");
                    helper.assertTrue(
                            line.hasEndpoint(machine.getBlockPos()) && line.isPowered(),
                            "no live line to the Sequencer");
                    lit.run();
                })
                .thenExecute(() -> {
                    helper.getLevel().removeBlock(generator.getBlockPos(), false);
                    AwayLineFixtures.assertVerdict(helper, machine.getBlockPos(), Verdict.DROP);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            var line = networkAt(helper, cable);
                            helper.assertTrue(
                                    PowerNetworkGameTests.networkOf(helper, other) == null,
                                    "Chassis joined the line");
                            helper.assertTrue(
                                    line.hasEndpoint(machine.getBlockPos()), "lost Sequencer");
                            helper.assertValueEqual(line.sourceCount(), 0, "sources after removal");
                            helper.assertFalse(line.holdsGridMemory(), "Chassis counted as away");
                            helper.assertValueEqual(line.supplyFePerTick(), 0, "Chassis supply");
                            helper.assertFalse(line.isPowered(), "line stayed lit");
                        })
                .thenExecuteFor(100, lit)
                .thenExecute(lit)
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertTrue(
                                        machine.isIdle()
                                                && machine.isDark()
                                                && !machine.isPowered(),
                                        "idle Sequencer stayed lit past five seconds"))
                .thenSucceed();
    }

    /** The last part enables ordinary menu use, fuel insertion and the 63-tick start. */
    public static void theLastPartStartsTheGenerator(GameTestHelper helper) {
        var placed = build(helper, makeMenuPlayer(helper, CORE), CORE, 27);
        checkRefusedFuel(placed);
        placed.addPart(cell(placed, 15), ItemInit.ADVANCED_GENERATOR_POWER_RACK.get());
        checkCells(placed, 31);
        checkMenuAndFuel(placed);
        placed.player().closeContainer();
        placed.startAndRun()
                .thenExecute(() -> {
                    placed.assertState(State.ON);
                    placed.assertStored(800);
                    helper.assertTrue(placed.core().isEmpty(), "coal not burned");
                })
                .thenSucceed();
    }

    private static void checkMenuAndFuel(AdvancedGeneratorFixtures placed) {
        var helper = placed.helper();
        placed.useAt(CORE, Direction.UP);
        helper.assertTrue(
                placed.player().containerMenu instanceof AdvancedGeneratorMenu, "no menu");
        var part = helper.getBlockEntity(LAST, AdvancedGeneratorPartBlockEntity.class);
        var left =
                HopperBlockEntity.addItem(
                        null, part.getContainer(), new ItemStack(Items.COAL), Direction.UP);
        helper.assertTrue(left.isEmpty(), "hopper kept coal");
        helper.assertValueEqual(placed.core().countItem(Items.COAL), 1, "coal in core");
    }

    /** The registered block item skips all four assembly clicks. */
    public static void theAssembledItemPlacesACompleteGenerator(GameTestHelper helper) {
        checkCells(AdvancedGeneratorFixtures.place(helper), 31);
        helper.succeed();
    }

    /** A saved cell without the parts property keeps its cell and loads as complete. */
    public static void aStateWithNoPartsValueIsComplete(GameTestHelper helper) {
        var block = BlockInit.ADVANCED_GENERATOR.get();
        helper.assertValueEqual(
                block.getStateDefinition().getPossibleStates().size(), 1984, "states");
        var blocks = helper.getLevel().registryAccess().lookupOrThrow(Registries.BLOCK);
        for (int i = 0; i < 16; i++) {
            var state = block.defaultBlockState().setValue(AdvancedGeneratorBlock.CELL, i);
            var tag = NbtUtils.writeBlockState(state.setValue(AdvancedGeneratorBlock.PARTS, 1));
            tag.getCompoundOrEmpty("Properties").remove("parts");
            var loaded = NbtUtils.readBlockState(blocks, tag);
            helper.assertValueEqual(loaded, state, "default state at cell " + i);
            helper.assertValueEqual(
                    loaded.getValue(AdvancedGeneratorBlock.PARTS), 31, "default mask");
        }
        helper.succeed();
    }

    /** The real kit command gives each part once, including overflow at the player's feet. */
    public static void theKitHoldsTheFiveParts(GameTestHelper helper) {
        var player = makeMenuPlayer(helper, CORE);
        var server = helper.getLevel().getServer();
        var source = server.createCommandSourceStack().withEntity(player).withSuppressedOutput();
        server.getCommands().performPrefixedCommand(source, "projectnublar machine kit");
        for (Item part : parts(31)) {
            int given = player.getInventory().countItem(part);
            given += AdvancedGeneratorBlockGameTests.count(helper, part);
            helper.assertValueEqual(given, 1, "kit count for " + part);
        }
        helper.succeed();
    }

    private static BlockPos cell(AdvancedGeneratorFixtures placed, int index) {
        return AdvancedGeneratorCells.cellPos(placed.core().getBlockPos(), Direction.NORTH, index);
    }

    private static void checkCells(AdvancedGeneratorFixtures placed, int mask) {
        for (int i = 0; i < 16; i++) {
            checkCell(placed, i, mask);
        }
    }

    private static void checkCell(AdvancedGeneratorFixtures placed, int index, int mask) {
        var helper = placed.helper();
        var level = helper.getLevel();
        var pos = cell(placed, index);
        var state = level.getBlockState(pos);
        helper.assertTrue(state.is(BlockInit.ADVANCED_GENERATOR.get()), "missing cell " + index);
        helper.assertValueEqual(
                state.getValue(AdvancedGeneratorBlock.CELL), index, "cell at " + pos);
        helper.assertValueEqual(
                state.getValue(AdvancedGeneratorBlock.PARTS), mask, "parts at " + pos);
        helper.assertValueEqual(AdvancedGeneratorBlock.isComplete(state), mask == 31, "complete");
        helper.assertTrue(
                AdvancedGeneratorBlock.findCore(level, pos, state) == placed.core(),
                "changed owner at " + pos);
    }
}
