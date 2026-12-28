package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.edgeMaster;
import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorBlockGameTests.dropsAtEdge;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.blockEntityAt;

import java.util.List;
import net.dumbcode.projectnublar.block.AdvancedGeneratorBlock;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorPartBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.gametest.machine.AllowedTick;
import net.dumbcode.projectnublar.gametest.machine.DyedItemGameTests;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachinePartBlockEntity;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember.Readiness;
import net.dumbcode.projectnublar.power.api.PowerLine;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** A lab saved and placed by vanilla, including the interval before its first tick. */
public final class TurnedLabGameTests {
    private static final BlockPos START = new BlockPos(1, 1, 1);
    private static final BlockPos SIZE = new BlockPos(10, 3, 5);
    private static final BlockPos CORE = START.offset(8, 0, 3);
    private static final BlockPos COPY = new BlockPos(12, 1, 12);
    private static final BlockPos PRINTER = START.east();
    private static final MachineDye PAINT = new MachineDye(DyeColor.BLUE, null);
    private static final MachineDye BOTH = new MachineDye(DyeColor.BLUE, DyeColor.RED);
    private static final String GENERATOR_NAME = "Lab supply";
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private TurnedLabGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the lab with NONE and NONE. */
    public static void turnedLabPlainNoRotation(GameTestHelper helper) {
        copyLab(helper, Mirror.NONE, Rotation.NONE);
    }

    /** Checks the lab with NONE and CLOCKWISE_90. */
    public static void turnedLabPlainClockwise90(GameTestHelper helper) {
        copyLab(helper, Mirror.NONE, Rotation.CLOCKWISE_90);
    }

    /** Checks the lab with NONE and CLOCKWISE_180. */
    public static void turnedLabPlainHalfTurn(GameTestHelper helper) {
        copyLab(helper, Mirror.NONE, Rotation.CLOCKWISE_180);
    }

    /** Checks the lab with NONE and COUNTERCLOCKWISE_90. */
    public static void turnedLabPlainCounterclockwise90(GameTestHelper helper) {
        copyLab(helper, Mirror.NONE, Rotation.COUNTERCLOCKWISE_90);
    }

    /** Checks the lab with LEFT_RIGHT and NONE. */
    public static void turnedLabLeftRightNoRotation(GameTestHelper helper) {
        copyLab(helper, Mirror.LEFT_RIGHT, Rotation.NONE);
    }

    /** Checks the lab with LEFT_RIGHT and CLOCKWISE_90. */
    public static void turnedLabLeftRightClockwise90(GameTestHelper helper) {
        copyLab(helper, Mirror.LEFT_RIGHT, Rotation.CLOCKWISE_90);
    }

    /** Checks the lab with LEFT_RIGHT and CLOCKWISE_180. */
    public static void turnedLabLeftRightHalfTurn(GameTestHelper helper) {
        copyLab(helper, Mirror.LEFT_RIGHT, Rotation.CLOCKWISE_180);
    }

    /** Checks the lab with LEFT_RIGHT and COUNTERCLOCKWISE_90. */
    public static void turnedLabLeftRightCounterclockwise90(GameTestHelper helper) {
        copyLab(helper, Mirror.LEFT_RIGHT, Rotation.COUNTERCLOCKWISE_90);
    }

    /** Checks the lab with FRONT_BACK and NONE. */
    public static void turnedLabFrontBackNoRotation(GameTestHelper helper) {
        copyLab(helper, Mirror.FRONT_BACK, Rotation.NONE);
    }

    /** Checks the lab with FRONT_BACK and CLOCKWISE_90. */
    public static void turnedLabFrontBackClockwise90(GameTestHelper helper) {
        copyLab(helper, Mirror.FRONT_BACK, Rotation.CLOCKWISE_90);
    }

    /** Checks the lab with FRONT_BACK and CLOCKWISE_180. */
    public static void turnedLabFrontBackHalfTurn(GameTestHelper helper) {
        copyLab(helper, Mirror.FRONT_BACK, Rotation.CLOCKWISE_180);
    }

    /** Checks the lab with FRONT_BACK and COUNTERCLOCKWISE_90. */
    public static void turnedLabFrontBackCounterclockwise90(GameTestHelper helper) {
        copyLab(helper, Mirror.FRONT_BACK, Rotation.COUNTERCLOCKWISE_90);
    }

    // The original fits in 10 by 5 blocks. Reserve a separate 10 by 10 square for all turns.
    private record Placement(BlockPos origin, Mirror mirror, Rotation rotation) {
        BlockPos at(BlockPos original) {
            return origin.offset(
                    StructureTemplate.transform(
                            original.subtract(START), mirror, rotation, BlockPos.ZERO));
        }

        Direction facing(Direction original) {
            return rotation.rotate(mirror.mirror(original));
        }
    }

    private static void copyLab(GameTestHelper helper, Mirror mirror, Rotation rotation) {
        var processor = ProcessorFixtures.place(helper, START.offset(1, 0, 3));
        var sequencer = SequencerGameTests.placeAssembled(helper, START.offset(3, 0, 3));
        var printer = EggPrinterFixtures.place(helper, START.offset(5, 0, 3));
        var incubator = IncubatorFixtures.place(helper, START.offset(7, 0, 3));
        var machines =
                List.of(
                        prepare(
                                helper,
                                processor,
                                ProcessorBlockEntity.SLOT_FILTER,
                                ItemInit.IRON_FILTER.get()),
                        prepare(
                                helper,
                                sequencer,
                                SequencerMachine.SLOT_STORAGE,
                                ItemInit.HARD_DRIVE.get()),
                        prepare(
                                helper,
                                printer,
                                EggPrinterMachine.SLOT_SYRINGE_OUTPUT,
                                ItemInit.SYRINGE.get()),
                        prepare(
                                helper,
                                incubator,
                                IncubatorMachine.SLOT_BULB,
                                ItemInit.WARM_BULB.get()));
        placeGenerator(helper);
        PowerNetworkGameTests.placeRun(helper, START.south(2), 8);
        // The fixture sets bare blocks. Give the template the arms that a placed cable has.
        var level = helper.getLevel();
        for (int x = 0; x < 8; x++) {
            var pos = helper.absolutePos(START.offset(x, 0, 2));
            var cable = Block.updateFromNeighbourShapes(level.getBlockState(pos), level, pos);
            level.setBlock(pos, cable, SILENT);
        }

        var template = capture(helper, START, SIZE);
        BlockPos end =
                StructureTemplate.transform(
                        SIZE.offset(-1, -1, -1), mirror, rotation, BlockPos.ZERO);
        BlockPos origin =
                helper.absolutePos(COPY)
                        .offset(-Math.min(0, end.getX()), 0, -Math.min(0, end.getZ()));
        var placement = new Placement(origin, mirror, rotation);
        place(helper, template, placement);
        helper.startSequence()
                .thenExecuteAfter(
                        20,
                        () -> {
                            var core = checkGenerator(helper, placement);
                            for (var machine : machines) {
                                machine.check(helper, placement);
                            }
                            checkCables(helper, placement);
                            helper.assertEntityNotPresent(EntityTypes.ITEM);
                            helper.assertTrue(MachineTurbo.isOn(), "missing turbo environment");
                            core.toggleSwitch();
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                generator(helper, placement).burnTicksLeft() > 0,
                                "engine did not start"))
                .thenExecute(() -> {
                    for (var machine : machines) {
                        machine.start(helper, placement);
                    }
                })
                .thenWaitUntil(() -> {
                    for (var machine : machines) {
                        machine.checkOutput(helper, placement);
                    }
                    helper.assertTrue(
                            generator(helper, placement).countItem(Items.COAL) < 5, "no fuel used");
                    helper.assertEntityNotPresent(EntityTypes.ITEM);
                })
                .thenSucceed();
    }

    private static StructureTemplate capture(GameTestHelper helper, BlockPos from, BlockPos size) {
        var template = new StructureTemplate();
        template.fillFromWorld(helper.getLevel(), helper.absolutePos(from), size, false, List.of());
        return template;
    }

    private static void place(GameTestHelper helper, StructureTemplate template, Placement copy) {
        var settings =
                new StructurePlaceSettings().setMirror(copy.mirror()).setRotation(copy.rotation());
        var level = helper.getLevel();
        helper.assertTrue(
                template.placeInWorld(
                        level,
                        copy.origin(),
                        copy.origin(),
                        settings,
                        level.getRandom(),
                        Block.UPDATE_ALL),
                "template placement failed");
    }

    private static Sample prepare(
            GameTestHelper helper, MachineBlockEntity machine, int slot, Item item) {
        machine.setItem(slot, new ItemStack(item));
        machine.getEnergyStorage().setEnergy(237);
        var dye = machine instanceof EggPrinterBlockEntity ? BOTH : PAINT;
        var name = machine.definition().name();
        var tag = machine.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putString("CustomName", name);
        if (machine.definition() == SequencerMachine.DEFINITION) {
            tag.store(MachineDye.BODY_KEY, DyeColor.CODEC, DyeColor.BLUE);
        } else {
            var added = tag.getCompoundOrEmpty("projectnublar");
            dye.save(added);
            tag.put("projectnublar", added);
        }
        GridMemoryFixtures.load(helper, machine, tag);
        helper.assertValueEqual(machine.dye(), dye, "original dye");
        helper.assertTrue(Component.literal(name).equals(machine.getCustomName()), "original name");
        BlockPos original = START.offset(machine.getBlockPos().subtract(helper.absolutePos(START)));
        return new Sample(original, machine, slot, item, dye);
    }

    private record Sample(
            BlockPos original, MachineBlockEntity source, int slot, Item item, MachineDye dye) {
        BlockPos master(Placement copy) {
            return copy.at(copy.mirror() == Mirror.NONE ? original : original.west());
        }

        MachineBlockEntity machine(GameTestHelper helper, Placement copy) {
            return blockEntityAt(helper, master(copy), MachineBlockEntity.class);
        }

        void check(GameTestHelper helper, Placement copy) {
            var machine = machine(helper, copy);
            var definition = source.definition();
            helper.assertTrue(
                    machine.definition() == definition, "wrong machine at " + master(copy));
            helper.assertValueEqual(machine.partsMask(), source.partsMask(), "placed parts");
            helper.assertValueEqual(
                    machine.getBlockState().getValue(MachineBlock.FACING),
                    copy.facing(Direction.NORTH),
                    "machine front");
            for (int cell = 0; cell < definition.cellCount(); cell++) {
                var offset = definition.cellOffset(cell);
                BlockPos pos =
                        copy.at(original.offset(-offset.getX(), offset.getY(), offset.getZ()));
                var level = helper.getLevel();
                helper.assertTrue(
                        master(copy)
                                .equals(
                                        MachineBlock.findMaster(
                                                level, pos, level.getBlockState(pos))),
                        "wrong master from " + pos);
                if (!pos.equals(master(copy))) {
                    var part = blockEntityAt(helper, pos, MachinePartBlockEntity.class);
                    helper.assertTrue(part.master() == machine, "wrong part owner at " + pos);
                    checkTaken(helper, part);
                }
            }
            helper.assertTrue(
                    ItemStack.matches(machine.getItem(slot), new ItemStack(item)),
                    "lost stack in " + definition.name());
            helper.assertValueEqual(machine.dye(), dye, "body and glass");
            helper.assertValueEqual(machine.getEnergyStorage().getEnergy(), 237, "stored FE");
            helper.assertTrue(
                    Component.literal(definition.name()).equals(machine.getCustomName()),
                    "lost machine name");
            BlockPos part = copy.at(copy.mirror() == Mirror.NONE ? original.west() : original);
            checkMenu(helper, machine, master(copy), part);
        }

        void start(GameTestHelper helper, Placement copy) {
            var machine = machine(helper, copy);
            machine.setItem(slot, ItemStack.EMPTY);
            machine.definition().rig().accept(machine);
            // The rig fills the buffer. Only the copied generator may pay for this run.
            machine.getEnergyStorage().setEnergy(0);
            if (machine instanceof EggPrinterBlockEntity printer) {
                printer.queueRolls(new float[] {0.99F});
            } else if (machine instanceof IncubatorBlockEntity incubator) {
                incubator.queueRolls(new float[] {0.99F});
            }
        }

        void checkOutput(GameTestHelper helper, Placement copy) {
            var machine = machine(helper, copy);
            if (machine instanceof ProcessorBlockEntity) {
                helper.assertTrue(
                        machine.getItem(ProcessorBlockEntity.OUTPUT_SLOT_START)
                                .is(ItemInit.TEST_TUBE_ITEM.get()),
                        "no DNA tube");
            } else if (machine instanceof EggPrinterBlockEntity) {
                helper.assertTrue(
                        machine.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT)
                                .is(ItemInit.UNINCUBATED_EGG.get()),
                        "no printed egg");
            } else if (machine instanceof IncubatorBlockEntity) {
                helper.assertValueEqual(
                        machine.countItem(ItemInit.INCUBATED_EGG.get()), 1, "incubated eggs");
            } else {
                var vial = machine.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
                helper.assertTrue(
                        !vial.isEmpty()
                                && machine.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                        "sample not sequenced");
            }
        }
    }

    private static void checkMenu(
            GameTestHelper helper, MachineBlockEntity machine, BlockPos master, BlockPos part) {
        var player = use(helper, part);
        helper.assertTrue(
                player.containerMenu instanceof MachineMenu menu
                        && menu.machine() == machine
                        && menu.machine().getBlockPos().equals(master),
                "wrong menu at " + part);
        player.closeContainer();
    }

    private static ServerPlayer use(GameTestHelper helper, BlockPos pos) {
        var player = makeMenuPlayer(helper, COPY);
        player.setPos(Vec3.atCenterOf(pos.south(2)));
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        player.gameMode.useItemOn(
                player, helper.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        return player;
    }

    private static AdvancedGeneratorBlockEntity placeGenerator(GameTestHelper helper) {
        var placed =
                AdvancedGeneratorFixtures.place(
                        helper, makeMenuPlayer(helper, CORE), CORE, Direction.NORTH);
        var core = placed.core();
        var tag = core.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putString("CustomName", GENERATOR_NAME);
        GridMemoryFixtures.load(helper, core, tag);
        core.setDye(PAINT);
        var left =
                HopperBlockEntity.addItem(null, core, new ItemStack(Items.COAL, 3), Direction.UP);
        helper.assertTrue(left.isEmpty(), "original generator refused fuel");
        helper.assertValueEqual(core.countItem(Items.COAL), 3, "original fuel");
        core.setItem(3, new ItemStack(Items.COAL, 2));
        return core;
    }

    private static AdvancedGeneratorBlockEntity generator(GameTestHelper helper, Placement copy) {
        BlockPos pos = copy.at(copy.mirror() == Mirror.NONE ? CORE : CORE.east());
        return blockEntityAt(helper, pos, AdvancedGeneratorBlockEntity.class);
    }

    private static AdvancedGeneratorBlockEntity checkGenerator(
            GameTestHelper helper, Placement copy) {
        var core = generator(helper, copy);
        var level = helper.getLevel();
        helper.assertValueEqual(
                core.getBlockState().getValue(AdvancedGeneratorBlock.FACING),
                copy.facing(Direction.NORTH),
                "generator front");
        for (int cell = 0; cell < 16; cell++) {
            BlockPos pos = copy.at(AdvancedGeneratorCells.cellPos(CORE, Direction.NORTH, cell));
            helper.assertTrue(
                    AdvancedGeneratorBlock.findCore(level, pos, level.getBlockState(pos)) == core,
                    "wrong core from " + pos);
            if (!pos.equals(core.getBlockPos())) {
                checkTaken(
                        helper, blockEntityAt(helper, pos, AdvancedGeneratorPartBlockEntity.class));
            }
        }
        helper.assertTrue(
                Component.literal(GENERATOR_NAME).equals(core.getCustomName()), "lost name");
        helper.assertValueEqual(core.dye(), PAINT, "generator paint");
        helper.assertTrue(
                ItemStack.matches(core.getItem(0), new ItemStack(Items.COAL, 3)),
                "lost first fuel stack");
        helper.assertTrue(
                ItemStack.matches(core.getItem(3), new ItemStack(Items.COAL, 2)),
                "lost last fuel stack");
        var player = use(helper, copy.at(CORE.north()));
        helper.assertTrue(
                player.containerMenu instanceof AdvancedGeneratorMenu menu
                        && menu.getSlot(0).container == core,
                "wrong generator menu");
        player.closeContainer();
        return core;
    }

    private static void checkCables(GameTestHelper helper, Placement copy) {
        Direction towardCore = copy.facing(Direction.EAST);
        for (int x = 0; x < 8; x++) {
            var original = START.offset(x, 0, 2);
            var pos = copy.at(original);
            var state = helper.getLevel().getBlockState(pos);
            helper.assertTrue(state.getBlock() instanceof ConduitBlock, "missing cable at " + pos);
            // Compare with the turn alone. A shape update can repair an incorrect transform.
            var turned =
                    helper.getBlockState(original).mirror(copy.mirror()).rotate(copy.rotation());
            helper.assertTrue(state == turned, "cable needed a shape update at " + pos);
            helper.assertTrue(
                    state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(towardCore)),
                    "missing arm at " + pos);
            var socket = ConduitBlock.GENERATOR_BY_DIRECTION.get(towardCore);
            helper.assertFalse(state.getValue(socket), "extended arm at " + pos);
        }
    }

    /** The two bottom cells west of the Processor master arrive first, even with no turn. */
    public static void aTemplateWithNoTurnKeepsEveryPartCell(GameTestHelper helper) {
        var source = ProcessorFixtures.place(helper, START.east());
        var sample =
                prepare(
                        helper,
                        source,
                        ProcessorBlockEntity.SLOT_FILTER,
                        ItemInit.IRON_FILTER.get());
        var copy = new Placement(helper.absolutePos(COPY), Mirror.NONE, Rotation.NONE);
        place(helper, capture(helper, START, new BlockPos(2, 3, 2)), copy);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            sample.check(helper, copy);
                            helper.assertEntityNotPresent(EntityTypes.ITEM);
                        })
                .thenSucceed();
    }

    private static StructureTemplate printerTemplate(GameTestHelper helper, int parts) {
        preparePrinter(helper, parts);
        return capture(helper, START, new BlockPos(2, 1, 1));
    }

    private static EggPrinterBlockEntity preparePrinter(GameTestHelper helper, int parts) {
        var printer = EggPrinterFixtures.place(helper, PRINTER);
        prepare(helper, printer, EggPrinterMachine.SLOT_SYRINGE_OUTPUT, ItemInit.SYRINGE.get());
        printer.setItem(
                EggPrinterMachine.SLOT_EGG_OUTPUT,
                new ItemStack(ItemInit.CRACKED_ARTIFICIAL_EGG.get()));
        helper.setBlock(PRINTER, printer.getBlockState().setValue(MachineBlock.PARTS, parts));
        return printer;
    }

    private static BlockPos mirrorPrinter(GameTestHelper helper, int parts) {
        var master = helper.absolutePos(COPY);
        mirrorPrinter(helper, printerTemplate(helper, parts), master);
        checkPending(helper, master);
        return master;
    }

    private static EggPrinterBlockEntity mirrorPrinter(
            GameTestHelper helper, StructureTemplate template, BlockPos master) {
        place(helper, template, new Placement(master, Mirror.LEFT_RIGHT, Rotation.NONE));
        return blockEntityAt(helper, master, EggPrinterBlockEntity.class);
    }

    private static void checkPending(GameTestHelper helper, BlockPos master) {
        var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
        var player = use(helper, master);
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "opened before handover");
        var left = insert(printer);
        helper.assertValueEqual(left.getCount(), 1, "refused bone meal");
        helper.assertTrue(
                printer.getItem(EggPrinterMachine.SLOT_BONE_MEAL).isEmpty(),
                "pending printer took an item");
    }

    private static ItemStack insert(EggPrinterBlockEntity printer) {
        return HopperBlockEntity.addItem(
                null, printer, new ItemStack(Items.BONE_MEAL), Direction.UP);
    }

    private static void checkPrinter(GameTestHelper helper, BlockPos master, int parts) {
        var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
        helper.assertValueEqual(printer.partsMask(), parts, "restored parts");
        helper.assertValueEqual(printer.dye(), BOTH, "restored colours");
        helper.assertValueEqual(printer.getEnergyStorage().getEnergy(), 237, "restored FE");
        helper.assertValueEqual(printer.countItem(ItemInit.SYRINGE.get()), 1, "syringes");
        helper.assertValueEqual(
                printer.countItem(ItemInit.CRACKED_ARTIFICIAL_EGG.get()), 1, "eggs");
        checkTaken(helper, blockEntityAt(helper, master.east(), MachinePartBlockEntity.class));
    }

    private static void checkTaken(GameTestHelper helper, BlockEntity part) {
        var tag = part.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertFalse(
                tag.getCompoundOrEmpty("projectnublar").contains("handover"),
                "data still at " + part.getBlockPos());
    }

    /** An idle printer on a dead line stays lit for five seconds on the saved charge. */
    public static void aMirroredPrinterToldDarkLosesPowerAfterFiveSeconds(GameTestHelper helper) {
        var template = idlePrinter(helper, PowerLine.LIT);
        var printer = mirrorPrinter(helper, template, helper.absolutePos(COPY));
        printer.powerLineChanged(PowerLine.DARK);
        // Step only this machine. The network reports the line once, before the first tick.
        for (int i = 0; i < 100; i++) {
            tickPrinter(helper, printer);
            helper.assertTrue(printer.isPowered() && !printer.isDark(), "early blackout at " + i);
        }
        tickPrinter(helper, printer);
        helper.assertTrue(printer.isDark() && !printer.isPowered(), "kept the saved live line");
        helper.succeed();
    }

    /** The latest line clears a saved power fault even when no FE entered the buffer. */
    public static void aMirroredPrinterToldLiveClearsItsSavedFault(GameTestHelper helper) {
        var template = idlePrinter(helper, PowerLine.DARK);
        var printer = mirrorPrinter(helper, template, helper.absolutePos(COPY));
        printer.powerLineChanged(PowerLine.DARK);
        printer.powerLineChanged(PowerLine.LIT);
        tickPrinter(helper, printer);
        helper.assertValueEqual(printer.getEnergyStorage().getEnergy(), 0, "empty buffer");
        helper.assertTrue(printer.isPowered() && !printer.isDark(), "kept the saved fault");
        helper.succeed();
    }

    /** Only an explicit disconnection can clear the saved dark line before the first tick. */
    public static void aMirroredPrinterDistinguishesNoLineFromNoReport(GameTestHelper helper) {
        var template = idlePrinter(helper, PowerLine.DARK);
        var master = helper.absolutePos(COPY);
        var silent = mirrorPrinter(helper, template, master);
        tickPrinter(helper, silent);
        helper.assertTrue(silent.isDark(), "lost the saved line without a report");

        var disconnected = mirrorPrinter(helper, template, master.south(3));
        disconnected.powerLineChanged(PowerLine.NONE);
        tickPrinter(helper, disconnected);
        helper.assertFalse(disconnected.isDark(), "ignored a disconnection");
        helper.succeed();
    }

    private static StructureTemplate idlePrinter(GameTestHelper helper, PowerLine line) {
        var printer = EggPrinterFixtures.place(helper, PRINTER);
        // A placed printer starts with a full buffer.
        printer.getEnergyStorage().setEnergy(0);
        if (line == PowerLine.LIT) {
            helper.assertValueEqual(printer.fill(237), 237, "charge before capture");
        }
        printer.powerLineChanged(line);
        tickPrinter(helper, printer);
        helper.assertTrue(printer.isIdle(), "printer has a job");
        helper.assertValueEqual(printer.isPowered(), line == PowerLine.LIT, "saved light");
        helper.assertValueEqual(printer.isDark(), line == PowerLine.DARK, "saved fault");
        return capture(helper, START, new BlockPos(2, 1, 1));
    }

    private static void tickPrinter(GameTestHelper helper, EggPrinterBlockEntity printer) {
        AllowedTick.allow(printer, helper.getLevel());
        MachineBlockEntity.serverTick(
                helper.getLevel(), printer.getBlockPos(), printer.getBlockState(), printer);
    }

    /** Both water tanks refuse a pipe until the mirrored master has its saved contents. */
    public static void mirroredWaterTanksWaitForHandover(GameTestHelper helper) {
        var processor = ProcessorFixtures.place(helper, START.offset(1, 0, 3));
        var sequencer = SequencerGameTests.placeAssembled(helper, START.offset(3, 0, 3));
        for (MachineBlockEntity machine : List.of(processor, sequencer)) {
            var tank = machine.getFluidTank();
            helper.assertValueEqual(tank.fill(0, Fluids.WATER, 250, false), 250, "original water");
        }
        var copy = new Placement(helper.absolutePos(COPY), Mirror.LEFT_RIGHT, Rotation.NONE);
        place(helper, capture(helper, START, new BlockPos(4, 3, 5)), copy);
        for (int x : List.of(0, 2)) {
            var master = copy.at(START.offset(x, 0, 3));
            var machine = blockEntityAt(helper, master, MachineBlockEntity.class);
            var part = blockEntityAt(helper, master.east(), MachinePartBlockEntity.class);
            var pipe = part.getFluidTank();
            helper.assertTrue(machine.isAssembled(), "unfinished copy");
            helper.assertTrue(pipe == machine.getFluidTank(), "part has a different tank");
            helper.assertFalse(pipe.canFill(0, Fluids.WATER), "offered water before handover");
            helper.assertValueEqual(pipe.fill(0, Fluids.WATER, 50, true), 0, "simulated fill");
            helper.assertValueEqual(pipe.fill(0, Fluids.WATER, 50, false), 0, "early fill");
            helper.assertFalse(pipe.canDrain(0, Fluids.WATER), "offered a drain");
            helper.assertValueEqual(pipe.drain(0, Fluids.WATER, 50, false), 0, "early drain");
            AllowedTick.allow(machine, helper.getLevel());
            MachineBlockEntity.serverTick(
                    helper.getLevel(), master, machine.getBlockState(), machine);
            helper.assertValueEqual(pipe.getAmount(0), 250, "saved water");
            helper.assertTrue(pipe.canFill(0, Fluids.WATER), "held view still blocked");
            helper.assertValueEqual(pipe.fill(0, Fluids.WATER, 50, false), 50, "late fill");
            helper.assertValueEqual(machine.getFluidTank().getAmount(0), 300, "water after fill");
            checkTaken(helper, part);
        }
        helper.succeed();
    }

    /** Neither a network nor an outside cable can pay into the temporary empty buffer. */
    public static void aMirroredPrinterRefusesEnergyUntilHandover(GameTestHelper helper) {
        var template = printerTemplate(helper, 15);
        var original = helper.getBlockEntity(PRINTER, EggPrinterBlockEntity.class);
        checkFill(helper, original, helper.absolutePos(START));

        var master = helper.absolutePos(COPY);
        placeHalf(helper, template, master, master);
        var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
        helper.assertTrue(helper.getLevel().getBlockState(master.east()).isAir(), "source present");
        helper.assertFalse(printer.getEnergyStorage().canFill(), "cable input mid-placement");
        placeHalf(helper, template, master, master.east());
        var source = blockEntityAt(helper, master.east(), MachinePartBlockEntity.class);
        helper.assertValueEqual(printer.roomFe(), 0, "room before handover");
        helper.assertValueEqual(printer.fill(5), 0, "network fill before handover");
        var cable = source.getEnergyStorage();
        helper.assertFalse(cable.canFill(), "offered a cable input before handover");
        helper.assertValueEqual(cable.fill(7, true), 0, "simulated cable fill");
        helper.assertValueEqual(cable.fill(7, false), 0, "cable fill before handover");
        helper.assertValueEqual(printer.getEnergyStorage().getEnergy(), 0, "pending FE");
        tickPrinter(helper, printer);
        checkPrinter(helper, master, 15);
        checkFill(helper, printer, master.east());
        helper.succeed();
    }

    private static void checkFill(
            GameTestHelper helper, EggPrinterBlockEntity printer, BlockPos part) {
        helper.assertValueEqual(printer.fill(5), 5, "network fill");
        var cable = blockEntityAt(helper, part, MachinePartBlockEntity.class).getEnergyStorage();
        helper.assertValueEqual(cable.fill(7, true), 7, "simulated cable fill");
        helper.assertValueEqual(cable.fill(7, false), 7, "cable fill");
        helper.assertValueEqual(printer.getEnergyStorage().getEnergy(), 249, "charge after fills");
    }

    /** A second save writes empty master keys. The source still has the original contents. */
    public static void aMirroredMachineSavedBeforeItsFirstTickKeepsItsContents(
            GameTestHelper helper) {
        BlockPos master = mirrorPrinter(helper, 3);
        var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
        var part = blockEntityAt(helper, master.east(), MachinePartBlockEntity.class);
        var registries = helper.getLevel().registryAccess();
        CompoundTag empty = printer.saveWithFullMetadata(registries);
        CompoundTag full = part.saveWithFullMetadata(registries);
        helper.assertTrue(empty.contains("slot_count"), "new master had no save keys");
        helper.assertTrue(
                full.getCompoundOrEmpty("projectnublar").contains("handover"), "no saved handover");
        reload(helper, printer, empty);
        reload(helper, part, full);
        checkPending(helper, master);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            checkPrinter(helper, master, 3);
                            helper.assertEntityNotPresent(EntityTypes.ITEM);
                        })
                .thenSucceed();
    }

    private static void reload(GameTestHelper helper, BlockEntity entity, CompoundTag tag) {
        var level = helper.getLevel();
        var pos = entity.getBlockPos();
        level.removeBlockEntity(pos);
        var loaded =
                BlockEntity.loadStatic(pos, entity.getBlockState(), tag, level.registryAccess());
        helper.assertTrue(loaded != null, "could not reload " + pos);
        level.setBlockEntity(loaded);
    }

    /** The first half of a template cannot force the chunk that holds the second half. */
    public static void aMirroredMachineWhoseSourceCellLoadsLaterWaitsAndThenTakesItsContents(
            GameTestHelper helper) {
        var template = printerTemplate(helper, 15);
        var level = helper.getLevel();
        var chunks = level.getChunkSource();
        var master = edgeMaster(level, helper.absolutePos(START), Direction.EAST);
        var source = master.east();
        int x = SectionPos.blockToSectionCoord(source.getX());
        int z = SectionPos.blockToSectionCoord(source.getZ());
        var old = level.getBlockState(master);
        helper.assertTrue(old.isAir(), "occupied master position");
        try {
            placeHalf(helper, template, master, master);
            var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
            helper.assertTrue(chunks.getChunkNow(x, z) == null, "source already loaded");
            checkPending(helper, master);
            helper.assertValueEqual(printer.fill(5), 0, "network fill with source away");
            helper.assertValueEqual(
                    printer.getEnergyStorage().fill(7, false), 0, "cable fill with source away");
            var drops = Block.getDrops(printer.getBlockState(), level, master, printer);
            helper.assertValueEqual(drops.size(), 4, "parts known before handover");
            for (int i = 0; i < 4; i++) {
                var plain = new ItemStack(BlockInit.EGG_PRINTER.partItems().get(i).get());
                helper.assertTrue(ItemStack.matches(drops.get(i), plain), "plain part " + i);
            }
            // Give the new master a payable job. An empty idle machine would also do no work.
            printer.definition().rig().accept(printer);
            AllowedTick.allow(printer, level);
            MachineBlockEntity.serverTick(level, master, printer.getBlockState(), printer);
            helper.assertValueEqual(EggPrinterFixtures.progress(printer), 0, "work while waiting");
            helper.assertValueEqual(printer.edgeChecks(), 0, "ran work checks");
            helper.assertTrue(chunks.getChunkNow(x, z) == null, "master loaded the source");
            level.getChunk(x, z);
            var previous = level.getBlockState(source);
            helper.assertTrue(previous.isAir(), "occupied source position");
            try {
                placeHalf(helper, template, master, source);
                AllowedTick.allow(printer, level);
                MachineBlockEntity.serverTick(level, master, printer.getBlockState(), printer);
                checkPrinter(helper, master, 15);
                printer.removeItem(EggPrinterMachine.SLOT_SYRINGE_OUTPUT, 1);
                AllowedTick.allow(printer, level);
                MachineBlockEntity.serverTick(level, master, printer.getBlockState(), printer);
                helper.assertValueEqual(
                        printer.countItem(ItemInit.SYRINGE.get()), 0, "second take");
                helper.assertTrue(insert(printer).isEmpty(), "still refused after takeover");
                helper.assertValueEqual(printer.countItem(Items.BONE_MEAL), 1, "accepted item");
            } finally {
                level.setBlock(source, previous, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
            }
        } finally {
            level.setBlock(master, old, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        }
        helper.succeed();
    }

    /**
     * The line of a mirrored printer may replay it as soon as it has the contents of the original.
     * They are of now, so the printer owes no time for them, whatever its clock said.
     */
    public static void prepareReplayTakesAHandoverAndGivesUpTheTime(GameTestHelper helper) {
        var master = mirrorPrinter(helper, 15);
        var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
        long now = helper.getLevel().getGameTime();
        printer.setAwayClockForTests(now - 36_000);
        helper.assertValueEqual(printer.prepareReplay(), Readiness.READY, "with its source");
        checkPrinter(helper, master, 15);
        helper.assertValueEqual(printer.awayClock(), now, "the clock after the take");
        helper.succeed();
    }

    /** A line waits for the chunk of the source, and the question does not load it. */
    public static void prepareReplayWaitsForAHandoverSource(GameTestHelper helper) {
        var template = printerTemplate(helper, 15);
        var level = helper.getLevel();
        var chunks = level.getChunkSource();
        var master = edgeMaster(level, helper.absolutePos(START), Direction.EAST);
        var source = master.east();
        int x = SectionPos.blockToSectionCoord(source.getX());
        int z = SectionPos.blockToSectionCoord(source.getZ());
        helper.assertTrue(level.getBlockState(master).isAir(), "occupied master position");
        try {
            placeHalf(helper, template, master, master);
            var printer = blockEntityAt(helper, master, EggPrinterBlockEntity.class);
            helper.assertValueEqual(printer.prepareReplay(), Readiness.WAIT, "with no source");
            helper.assertTrue(chunks.getChunkNow(x, z) == null, "the question loaded the source");
            level.getChunk(x, z);
            helper.assertTrue(level.getBlockState(source).isAir(), "occupied source position");
            placeHalf(helper, template, master, source);
            helper.assertValueEqual(printer.prepareReplay(), Readiness.READY, "with its source");
            checkPrinter(helper, master, 15);
        } finally {
            var air = Blocks.AIR.defaultBlockState();
            if (chunks.getChunkNow(x, z) != null) {
                level.setBlock(source, air, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
            }
            level.setBlock(master, air, Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
        }
        helper.succeed();
    }

    private static void placeHalf(
            GameTestHelper helper, StructureTemplate template, BlockPos master, BlockPos cell) {
        var settings =
                new StructurePlaceSettings()
                        .setMirror(Mirror.LEFT_RIGHT)
                        .setKnownShape(true)
                        .setBoundingBox(new BoundingBox(cell));
        var level = helper.getLevel();
        helper.assertTrue(
                template.placeInWorld(level, master, master, settings, level.getRandom(), SILENT),
                "missing half " + cell);
    }

    /** A plain printer with its west cell away still drops the installed base and body. */
    public static void anUnmirroredPrinterKeepsItsLootAtAChunkEdge(GameTestHelper helper) {
        var drops = dropsAtEdge(helper, preparePrinter(helper, 9), Direction.WEST);
        var parts = BlockInit.EGG_PRINTER.partItems();
        var base = new ItemStack(parts.get(0).get());
        base.set(DataComponentInit.BODY_DYE.get(), DyeColor.BLUE);
        var body = new ItemStack(parts.get(3).get());
        body.set(DataComponentInit.BODY_DYE.get(), DyeColor.BLUE);
        body.set(DataComponentInit.GLASS_DYE.get(), DyeColor.RED);
        helper.assertValueEqual(drops.size(), 2, "installed parts");
        helper.assertTrue(ItemStack.matches(drops.get(0), base), "blue base");
        helper.assertTrue(ItemStack.matches(drops.get(1), body), "blue body with red glass");
        helper.succeed();
    }

    /** A plain generator with its east cell away still drops all parts and a named chassis. */
    public static void anUnmirroredGeneratorKeepsItsLootAtAChunkEdge(GameTestHelper helper) {
        var drops = dropsAtEdge(helper, placeGenerator(helper), Direction.EAST);
        var parts = AdvancedGeneratorFixtures.parts(31);
        helper.assertValueEqual(drops.size(), 5, "installed parts");
        for (int i = 0; i < 5; i++) {
            var expected = new ItemStack(parts.get(i));
            expected.set(DataComponentInit.BODY_DYE.get(), DyeColor.BLUE);
            if (i == 0) {
                expected.set(DataComponents.CUSTOM_NAME, Component.literal(GENERATOR_NAME));
            }
            helper.assertTrue(ItemStack.matches(drops.get(i), expected), "generator part " + i);
        }
        helper.succeed();
    }

    /** The running engine can supply the line after its neighbour restores a kept trip. */
    public static void aMirroredGeneratorPowersTheLineBesideAKeptTrip(GameTestHelper helper) {
        checkRestoredSupply(helper, 200, State.ON);
    }

    /** A real overload trips the restored engine only after the network counts its supply. */
    public static void aMirroredGeneratorTripsWhenTheRestoredLineOverloads(GameTestHelper helper) {
        checkRestoredSupply(helper, 300, State.TRIPPED);
    }

    // Each case has its own batch because it steps the level's network manager twice. The second
    // step is the next tick: a line feeds once for each game time.
    private static void checkRestoredSupply(GameTestHelper helper, int draw, State expected) {
        var first = AdvancedGeneratorFixtures.place(helper);
        first.running(0);
        first.core().setTripped(true);
        var second = AdvancedGeneratorFixtures.beside(helper);
        second.running(0);
        var template =
                capture(helper, AdvancedGeneratorFixtures.CORE.north(3), new BlockPos(4, 2, 4));
        var copy = new Placement(helper.absolutePos(COPY), Mirror.FRONT_BACK, Rotation.NONE);
        place(helper, template, copy);

        // The two engines touch. Mirroring the four columns puts the new cores at -1 and -3.
        BlockPos tripPos = COPY.west().south(3);
        BlockPos enginePos = tripPos.west(2);
        var trip = helper.getBlockEntity(tripPos, AdvancedGeneratorBlockEntity.class);
        var engine = helper.getBlockEntity(enginePos, AdvancedGeneratorBlockEntity.class);
        // An empty Basic Generator at the free socket passes the power on to three machines.
        BlockPos side = AdvancedGeneratorFixtures.socketNeighbour(enginePos, Direction.NORTH, 2);
        var branch = PowerFlowFixtures.placeGenerator(helper, side);
        branch.setSwitchedOn(false);
        var loads = second.consumers(List.of(side.west(), side.north(), side.south()), draw);

        var level = helper.getLevel();
        AllowedTick.allow(branch, level);
        branch.tick(level, branch.getBlockPos(), branch.getBlockState(), branch);
        var manager = PowerNetworkManager.get(level);
        AllowedTick.allow(trip, level);
        trip.tick(level, trip.getBlockPos(), trip.getBlockState(), trip);
        helper.assertTrue(trip.staysTripped(), "missing kept trip");
        helper.assertTrue(engine.isHandoverPending(), "second engine already loaded");
        manager.tick(level);
        var network = PowerFlowFixtures.networkAt(helper, enginePos);
        boolean overload = expected == State.TRIPPED;
        helper.assertValueEqual(network.sourceCount(), 3, "sources on the line");
        helper.assertValueEqual(network.demandFePerTick(), overload ? 900 : 600, "line draw");
        helper.assertValueEqual(network.supplyFePerTick(), 0, "supply before handover");

        PowerFlowFixtures.runPowerTick(
                level,
                () -> {
                    branch.tick(level, branch.getBlockPos(), branch.getBlockState(), branch);
                    trip.tick(level, trip.getBlockPos(), trip.getBlockState(), trip);
                    engine.tick(level, engine.getBlockPos(), engine.getBlockState(), engine);
                    helper.assertValueEqual(
                            engine.breakerState(), State.ON, "breaker before recount");
                    helper.assertValueEqual(
                            GeneratorSounds.tripEvents(engine), 0, "early trip sound");
                    helper.assertValueEqual(engine.buffer().getEnergy(), 800, "first burn");
                    helper.assertValueEqual(
                            engine.energyOnOfferFe(), 0, "lost the hold before recount");
                });
        network = PowerFlowFixtures.networkAt(helper, enginePos);
        helper.assertValueEqual(network.supplyFePerTick(), 800, "restored supply");
        helper.assertTrue(trip.staysTripped(), "neighbour lost its trip");
        helper.assertValueEqual(engine.breakerState(), expected, "breaker after recount");
        helper.assertValueEqual(GeneratorSounds.tripEvents(engine), overload ? 1 : 0, "trips");
        long delivered = 0;
        for (var load : loads) {
            delivered += load.receivedFe();
        }
        helper.assertValueEqual(delivered, overload ? 0L : 800L, "delivered FE");
        helper.assertValueEqual(
                engine.buffer().getEnergy(), overload ? 800 : 0, "charge after feed");
        helper.succeed();
    }

    /** A stopped engine keeps its charge off a tripped network until the hold ends. */
    public static void aMirroredGeneratorKeepsAnEarlyHold(GameTestHelper helper) {
        var original = placeGenerator(helper);
        original.buffer().setEnergy(421);
        helper.assertTrue(original.energyOnOfferFe() > 0, "no offer before hold");
        var core = generator(helper, mirrorGenerator(helper));
        core.setTripped(true);
        AllowedTick.allow(core, helper.getLevel());
        core.tick(helper.getLevel(), core.getBlockPos(), core.getBlockState(), core);
        helper.assertFalse(core.isTripped(), "stopped engine tripped");
        helper.assertValueEqual(core.energyOnOfferFe(), 0, "lost the hold");
        core.setTripped(false);
        helper.assertTrue(core.energyOnOfferFe() > 0, "hold did not end");
        helper.succeed();
    }

    /** A ride and the network display survive the load. The empty offer releases no saved FE. */
    public static void aMirroredGeneratorKeepsAnEarlyRide(GameTestHelper helper) {
        var original = placeGenerator(helper);
        original.buffer().setEnergy(428);
        original.leaveForOutside(7);
        // A generator gives to the outside only in a tick that its line allowed.
        AllowedTick.allow(original, helper.getLevel());
        helper.assertValueEqual(original.buffer().drain(7, false), 7, "original share");
        helper.assertValueEqual(original.buffer().getEnergy(), 421, "original charge");

        var core = generator(helper, mirrorGenerator(helper));
        var level = helper.getLevel();
        var storage = core.buffer();
        helper.assertValueEqual(storage.fill(7, false), 0, "generator took cable power");
        core.setRiding(true);
        core.setTripped(false);
        core.showTripIn(80);
        core.showLoad(90, 60);
        core.showLineLoss(10);
        core.leaveForOutside(0);
        AllowedTick.allow(core, level);
        core.tick(level, core.getBlockPos(), core.getBlockState(), core);
        helper.assertTrue(core.isOverloaded(), "lost the ride");
        var shown = core.getUpdateTag(level.registryAccess());
        helper.assertValueEqual(
                shown.getLongOr("trip_at_game_time", 0L), level.getGameTime() + 80, "trip time");
        helper.assertValueEqual(core.loadDemandFePerTick(), 90, "demand");
        helper.assertValueEqual(core.loadSupplyFePerTick(), 60, "supply");
        helper.assertValueEqual(shown.getIntOr("synced_line_loss", 0), 10, "line loss");
        helper.assertValueEqual(storage.drain(7, false), 0, "released unoffered FE");
        helper.assertValueEqual(storage.getEnergy(), 421, "saved FE");
        core.leaveForOutside(7);
        helper.assertValueEqual(storage.drain(7, false), 7, "released share");
        helper.assertValueEqual(storage.getEnergy(), 414, "FE after release");
        helper.succeed();
    }

    /** Level.destroyBlock gets the master's loot before removal can restore its two parts. */
    public static void earlyPrinterLootAtTheMasterKeepsPartsAndDye(GameTestHelper helper) {
        checkEarlyPrinterLoot(helper, false);
    }

    /** The source cell must use the same two painted parts before its own removal. */
    public static void earlyPrinterLootAtTheSourceKeepsPartsAndDye(GameTestHelper helper) {
        checkEarlyPrinterLoot(helper, true);
    }

    private static void checkEarlyPrinterLoot(GameTestHelper helper, boolean source) {
        BlockPos master = helper.absolutePos(COPY);
        mirrorPrinter(helper, printerTemplate(helper, 9), master);
        BlockPos pos = source ? master.east() : master;
        helper.assertTrue(helper.getLevel().destroyBlock(pos, true), "failed to destroy " + pos);
        helper.assertBlockPresent(Blocks.AIR, COPY);
        helper.assertBlockPresent(Blocks.AIR, COPY.east());
        var items = BlockInit.EGG_PRINTER.partItems();
        var base = DyedItemGameTests.takeDrop(helper, items.get(0).get());
        helper.assertTrue(base.get(DataComponentInit.BODY_DYE.get()) == DyeColor.BLUE, "base dye");
        checkDrops(helper, items.get(1).get(), 0);
        checkDrops(helper, items.get(2).get(), 0);
        var body = DyedItemGameTests.takeDrop(helper, items.get(3).get());
        helper.assertTrue(body.get(DataComponentInit.GLASS_DYE.get()) == DyeColor.RED, "glass dye");
        checkDrops(helper, ItemInit.SYRINGE.get(), 1);
        checkDrops(helper, ItemInit.CRACKED_ARTIFICIAL_EGG.get(), 1);
        helper.succeed();
    }

    /** Core loot must copy the dye and name before the block entity drops its fuel. */
    public static void earlyGeneratorLootAtTheCoreKeepsDyeAndName(GameTestHelper helper) {
        checkEarlyGeneratorLoot(helper, CORE.east());
    }

    /** The old core holds the handover when the loot table runs. */
    public static void earlyGeneratorLootAtTheSourceKeepsDyeAndName(GameTestHelper helper) {
        checkEarlyGeneratorLoot(helper, CORE);
    }

    /** An ordinary part has no handover of its own. Its loot still belongs to the core. */
    public static void earlyGeneratorLootAtAnotherCellKeepsDyeAndName(GameTestHelper helper) {
        checkEarlyGeneratorLoot(helper, CORE.north());
    }

    private static void checkEarlyGeneratorLoot(GameTestHelper helper, BlockPos original) {
        placeGenerator(helper);
        var copy = mirrorGenerator(helper);
        BlockPos pos = copy.at(original);
        helper.assertTrue(helper.getLevel().destroyBlock(pos, true), "failed to destroy " + pos);
        checkGeneratorRemoved(helper, copy);
        var drop = DyedItemGameTests.takeDrop(helper, ItemInit.ADVANCED_GENERATOR_CHASSIS.get());
        helper.assertTrue(drop.get(DataComponentInit.BODY_DYE.get()) == DyeColor.BLUE, "core dye");
        helper.assertTrue(
                Component.literal(GENERATOR_NAME).equals(drop.get(DataComponents.CUSTOM_NAME)),
                "core name");
        helper.succeed();
    }

    /** Breaking the new master drops the old inventory once. */
    public static void aMirroredMachineWhoseMasterIsBrokenBeforeItsFirstTickDropsItsContentsOnce(
            GameTestHelper helper) {
        breakPrinter(helper, false);
    }

    /** Breaking the source transfers the inventory before the master drops it. */
    public static void
            aMirroredMachineWhoseSourceCellIsBrokenBeforeItsFirstTickDropsItsContentsOnce(
                    GameTestHelper helper) {
        breakPrinter(helper, true);
    }

    private static void breakPrinter(GameTestHelper helper, boolean source) {
        BlockPos master = mirrorPrinter(helper, 3);
        breakCell(helper, source ? master.east() : master);
        helper.startSequence()
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertBlockPresent(Blocks.AIR, COPY);
                            helper.assertBlockPresent(Blocks.AIR, COPY.east());
                            checkDrops(helper, ItemInit.SYRINGE.get(), 1);
                            checkDrops(helper, ItemInit.CRACKED_ARTIFICIAL_EGG.get(), 1);
                            var items = BlockInit.EGG_PRINTER.partItems();
                            for (int i = 0; i < 4; i++) {
                                checkDrops(helper, items.get(i).get(), i < 2 ? 1 : 0);
                            }
                        })
                .thenSucceed();
    }

    /** Breaking the new core before its first tick drops the two fuel stacks once. */
    public static void
            aMirroredAdvancedGeneratorWhoseCoreIsBrokenBeforeItsFirstTickDropsItsContentsOnce(
                    GameTestHelper helper) {
        breakGenerator(helper, false);
    }

    /** Breaking the source cell before the core ticks drops the two fuel stacks once. */
    public static void
            aMirroredAdvancedGeneratorWhoseSourceCellIsBrokenBeforeItsFirstTickDropsItsContentsOnce(
                    GameTestHelper helper) {
        breakGenerator(helper, true);
    }

    private static Placement mirrorGenerator(GameTestHelper helper) {
        var copy = new Placement(helper.absolutePos(COPY), Mirror.FRONT_BACK, Rotation.NONE);
        place(helper, capture(helper, START, SIZE), copy);
        return copy;
    }

    private static void breakGenerator(GameTestHelper helper, boolean source) {
        placeGenerator(helper).buffer().setEnergy(421);
        var copy = mirrorGenerator(helper);
        if (source) {
            var registries = helper.getLevel().registryAccess();
            var part = blockEntityAt(helper, copy.at(CORE), AdvancedGeneratorPartBlockEntity.class);
            var empty = generator(helper, copy);
            reload(helper, empty, empty.saveWithFullMetadata(registries));
            reload(helper, part, part.saveWithFullMetadata(registries));
        }
        var core = generator(helper, copy);
        var player = use(helper, copy.at(CORE));
        helper.assertTrue(player.containerMenu == player.inventoryMenu, "opened before takeover");
        var left = HopperBlockEntity.addItem(null, core, new ItemStack(Items.COAL), Direction.UP);
        helper.assertValueEqual(left.getCount(), 1, "fuel taken before takeover");
        helper.assertTrue(core.isEmpty(), "pending core holds fuel");
        breakCell(helper, source ? copy.at(CORE) : core.getBlockPos());
        helper.assertValueEqual(core.buffer().getEnergy(), 421, "FE at removal");
        helper.assertValueEqual(core.dye(), PAINT, "paint at removal");
        helper.assertTrue(
                Component.literal(GENERATOR_NAME).equals(core.getCustomName()),
                "name lost at removal");
        helper.startSequence()
                .thenExecuteAfter(2, () -> checkGeneratorRemoved(helper, copy))
                .thenSucceed();
    }

    private static void checkGeneratorRemoved(GameTestHelper helper, Placement copy) {
        for (int i = 0; i < 16; i++) {
            var pos = copy.at(AdvancedGeneratorCells.cellPos(CORE, Direction.NORTH, i));
            helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "left " + pos);
        }
        checkDrops(helper, Items.COAL, 5);
        checkDrops(helper, BlockInit.ADVANCED_GENERATOR.get().asItem(), 0);
        for (Item part : AdvancedGeneratorFixtures.parts(31)) {
            checkDrops(helper, part, 1);
        }
    }

    private static void breakCell(GameTestHelper helper, BlockPos pos) {
        var player = makeMenuPlayer(helper, COPY);
        player.setPos(Vec3.atCenterOf(pos.south(2)));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        helper.assertTrue(player.gameMode.destroyBlock(pos), "break failed at " + pos);
    }

    private static void checkDrops(GameTestHelper helper, Item item, int expected) {
        helper.assertValueEqual(
                AdvancedGeneratorBlockGameTests.count(helper, item), expected, "drops of " + item);
    }

    /** An assembled item accepts a hopper transfer and a use on the part in the placement tick. */
    public static void aMachineThatAPlayerPlacesOpensAndTakesItemsAtOnce(GameTestHelper helper) {
        var printer = EggPrinterFixtures.place(helper, PRINTER);
        checkMenu(helper, printer, helper.absolutePos(PRINTER), helper.absolutePos(START));
        helper.assertTrue(insert(printer).isEmpty(), "hopper kept the bone meal");
        helper.assertValueEqual(printer.countItem(Items.BONE_MEAL), 1, "bone meal in printer");
        helper.succeed();
    }
}
