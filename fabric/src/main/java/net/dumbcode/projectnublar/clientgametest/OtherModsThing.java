package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.IncubatorBuildAndTurnClientGameTest.Bed;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachinePartBlock;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The blocks that the parts of the scene treat in the same way: a vanilla block for the control,
 * and each Nublar machine, generator, feeder and fence post. Server thread only, except {@link
 * #label}, {@link #block} and {@link #cells}.
 */
enum OtherModsThing {
    CHEST("chest", () -> Blocks.CHEST),
    FURNACE("furnace", () -> Blocks.FURNACE),
    INCUBATOR("incubator", BlockInit.INCUBATOR),
    SEQUENCER("sequencer", BlockInit.SEQUENCER),
    EGG_PRINTER("egg_printer", BlockInit.EGG_PRINTER),
    PROCESSOR("processor", BlockInit.PROCESSOR_MACHINE),
    BASIC_GENERATOR("basic_generator", () -> BlockInit.BASIC_GENERATOR.get()),
    CREATIVE_GENERATOR("creative_generator", () -> BlockInit.CREATIVE_GENERATOR.get()),
    LARGE_GENERATOR("large_generator", () -> BlockInit.LARGE_GENERATOR.get()),
    FEEDER("feeder", () -> BlockInit.CARNIVORE_FEEDER_ONE.get()),
    FENCE_POST("fence_post", () -> BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());

    /** The machines with a screen, in the order of the parts. */
    static final List<OtherModsThing> MACHINES =
            List.of(INCUBATOR, SEQUENCER, EGG_PRINTER, PROCESSOR);

    private static final int REACH_BLOCKS = 4;
    private static final int HEIGHT_BLOCKS = 5;
    private static final int FUEL = 3;
    private static final int SPARE_LEAVES = 16;
    private static final float SOUTH_YAW = 0F;

    private final String label;
    private final Supplier<Block> block;
    private final @Nullable MachineRegistration<?> machine;

    OtherModsThing(String label, Supplier<Block> block) {
        this.label = label;
        this.block = block;
        this.machine = null;
    }

    OtherModsThing(String label, MachineRegistration<?> machine) {
        this.label = label;
        this.block = () -> machine.block().get();
        this.machine = machine;
    }

    /** Returns the name in the log and in the picture names. */
    String label() {
        return this.label;
    }

    Block block() {
        return this.block.get();
    }

    boolean isNublar() {
        return this != CHEST && this != FURNACE;
    }

    /** Places the finished block, facing north, with its first cell here and no power. */
    void place(ServerLevel level, BlockPos master) {
        if (this.machine != null) {
            placeCells(level, master, this.machine);
        } else if (this == LARGE_GENERATOR) {
            placeItem(level, master);
        } else {
            level.setBlockAndUpdate(master, block().defaultBlockState());
        }
        require(level.getBlockState(master).is(block()), "No " + this.label + " at " + master);
    }

    private static void placeCells(
            ServerLevel level, BlockPos master, MachineRegistration<?> machine) {
        var definition = machine.definition();
        level.setBlockAndUpdate(
                master,
                machine.block()
                        .get()
                        .defaultBlockState()
                        .setValue(MachineBlock.FACING, Direction.NORTH)
                        .setValue(MachineBlock.PARTS, definition.fullPartsMask()));
        var shapes = new MachineShapes(definition);
        for (int cell = 1; cell < definition.cellCount(); cell++) {
            level.setBlockAndUpdate(
                    master.offset(shapes.turnedCellOffset(Direction.NORTH, cell)),
                    machine.partBlock()
                            .get()
                            .defaultBlockState()
                            .setValue(MachinePartBlock.FACING, Direction.NORTH)
                            .setValue(MachinePartBlock.CELL, cell));
        }
    }

    /** Uses the block's item on the floor, as a player does who looks south. */
    private void placeItem(ServerLevel level, BlockPos master) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
        float yaw = player.getYRot();
        ItemStack held = player.getMainHandItem();
        player.setYRot(SOUTH_YAW);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block()));
        var top = new BlockHitResult(Vec3.atCenterOf(master), Direction.UP, master.below(), false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setYRot(yaw);
    }

    /**
     * Fills the block with what a player keeps in it: the inputs, an output and the upgrades. The
     * Incubator gets three eggs of three species, a bulb, a container, a full gauge and leaves that
     * find no room in it. No machine gets power.
     */
    void fill(ServerLevel level, BlockPos master) {
        if (!(level.getBlockEntity(master) instanceof Container slots)) {
            return;
        }
        slots.clearContent();
        switch (this) {
            case CHEST -> {
                slots.setItem(5, new ItemStack(Items.COBBLESTONE, 10));
                slots.setItem(9, new ItemStack(Items.COBBLESTONE, 12));
                slots.setItem(20, new ItemStack(Items.APPLE, 3));
            }
            case FURNACE -> slots.setItem(1, new ItemStack(Items.COAL, FUEL));
            // A coal block burns for longer than a part takes, so the burn takes no second one.
            case BASIC_GENERATOR, LARGE_GENERATOR ->
                    slots.setItem(0, new ItemStack(Items.COAL_BLOCK, FUEL));
            case FEEDER -> slots.setItem(0, new ItemStack(Items.BEEF, 8));
            case INCUBATOR -> fillIncubator((IncubatorBlockEntity) slots);
            case SEQUENCER, EGG_PRINTER, PROCESSOR -> fillMachine((MachineBlockEntity) slots);
            case CREATIVE_GENERATOR, FENCE_POST -> {
                // They hold no item.
            }
        }
    }

    private void fillMachine(MachineBlockEntity machine) {
        machine.definition().rig().accept(machine);
        machine.getEnergyStorage().setEnergy(0);
        switch (this) {
            case SEQUENCER -> {
                ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), 2);
                machine.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, tube);
                ItemStack chip = new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get());
                machine.setItem(SequencerMachine.SLOT_CHIP, chip);
            }
            case EGG_PRINTER -> {
                ItemStack egg = IncubatorMachine.unincubatedEgg(EntityInit.GALLIMIMUS.get());
                machine.setItem(EggPrinterMachine.SLOT_EGG_OUTPUT, egg);
                ItemStack chip = new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get());
                machine.setItem(EggPrinterMachine.SLOT_CHIP, chip);
            }
            default ->
                    machine.setItem(
                            ProcessorBlockEntity.OUTPUT_SLOT_START, new ItemStack(Items.SAND, 5));
        }
    }

    private static void fillIncubator(IncubatorBlockEntity incubator) {
        Bed.THREE.load(incubator, MachineDye.NONE, 0, 0, 0);
        incubator.setItem(IncubatorMachine.SLOT_BULB, new ItemStack(ItemInit.HOT_BULB.get()));
        incubator.setItem(
                IncubatorMachine.SLOT_CONTAINER,
                new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
        var registries = incubator.getLevel().registryAccess();
        CompoundTag save = incubator.saveWithFullMetadata(registries);
        CompoundTag added = save.getCompoundOrEmpty(Constants.MODID);
        added.putInt("plant_matter", incubator.plantCapacity());
        added.putInt("drain", 0);
        incubator.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
        incubator.setItem(
                IncubatorMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, SPARE_LEAVES));
        incubator.setChanged();
    }

    /** Returns the cells of this block near a place, from the floor up. On either side. */
    List<BlockPos> cells(BlockGetter level, BlockPos near) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        near.offset(-REACH_BLOCKS, 0, -REACH_BLOCKS),
                        near.offset(REACH_BLOCKS, HEIGHT_BLOCKS, REACH_BLOCKS))) {
            var state = level.getBlockState(pos);
            if (state.is(block())
                    || this.machine != null && state.is(this.machine.partBlock().get())) {
                found.add(pos.immutable());
            }
        }
        return List.copyOf(found);
    }

    /** Counts the items in the block that stands here, its own items as well, by their id. */
    Map<String, Integer> items(ServerLevel level, BlockPos near, int cellsOfOne) {
        Map<String, Integer> found = new TreeMap<>();
        List<BlockPos> cells = cells(level, near);
        for (BlockPos pos : cells) {
            if (level.getBlockEntity(pos) instanceof Container slots
                    && level.getBlockState(pos).is(block())) {
                for (int slot = 0; slot < slots.getContainerSize(); slot++) {
                    add(found, slots.getItem(slot));
                }
                if (slots instanceof EggPrinterBlockEntity printer && printer.boneMeal() > 0) {
                    // The printer moves bone meal into its gauge, and its break drops that again.
                    add(found, new ItemStack(Items.BONE_MEAL, printer.boneMeal()));
                }
            }
            if (this.machine != null && level.getBlockState(pos).is(block())) {
                int placed = level.getBlockState(pos).getValue(MachineBlock.PARTS);
                for (int part = 0; part < this.machine.partItems().size(); part++) {
                    if ((placed & 1 << part) != 0) {
                        add(found, new ItemStack(this.machine.partItems().get(part).get()));
                    }
                }
            }
        }
        if (this.machine == null && cells.size() >= cellsOfOne) {
            add(found, new ItemStack(block(), cells.size() / cellsOfOne));
        }
        return found;
    }

    /** Adds a stack to a count by item id. */
    static void add(Map<String, Integer> found, ItemStack stack) {
        if (!stack.isEmpty()) {
            found.merge(id(stack), stack.getCount(), Integer::sum);
        }
    }

    /** Returns the registry id of the stack's item. */
    static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
