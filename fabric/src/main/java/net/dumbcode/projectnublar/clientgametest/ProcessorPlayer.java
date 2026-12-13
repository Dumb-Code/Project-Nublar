package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.LinkedHashMap;
import java.util.Map;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A player at a Fossil Processor: opens its screen with a right-click on its front and moves stacks
 * between the inventory and the machine with the mouse. The machine's front faces north, so the
 * player stands north of it. GameTest thread only.
 */
final class ProcessorPlayer {
    /** The main inventory slots that hold a run's inputs before they go in. */
    static final int FILTER_INDEX = 20;

    static final int TUBE_INDEX = 21;
    static final int FOSSIL_INDEX = 22;
    static final int WATER_INDEX = 23;

    /** An empty main inventory slot for a stack taken out of the machine. */
    static final int TAKEN_INDEX = 30;

    private static final double STAND_OFF_BLOCKS = 3.0;

    final PlayerInput input;
    final ProcessorScene scene;

    ProcessorPlayer(PlayerInput input, ProcessorScene scene) {
        this.input = input;
        this.scene = scene;
    }

    /** Returns where the player stands to use the machine: three blocks north of the master. */
    static Vec3 front(BlockPos master) {
        return Vec3.atBottomCenterOf(master).add(0, 0, -STAND_OFF_BLOCKS);
    }

    /** Returns true for a hit on one of the twelve cells of the Processor at the master. */
    static boolean isCell(BlockHitResult hit, BlockPos master) {
        BlockPos pos = hit.getBlockPos();
        return pos.getX() >= master.getX() - 1
                && pos.getX() <= master.getX()
                && pos.getY() >= master.getY()
                && pos.getY() <= master.getY() + 2
                && pos.getZ() >= master.getZ()
                && pos.getZ() <= master.getZ() + 1;
    }

    /** Right-clicks the machine's front with the stack in the hand. */
    void rightClick(BlockPos master) {
        this.input.useAt(
                front(master),
                PlayerInput.faceCentre(master.above(), Direction.NORTH),
                hit -> isCell(hit, master));
    }

    /** Opens the machine's screen with a right-click of an empty hand slot. */
    void open(BlockPos master, int emptyHotbarSlot) {
        require(
                this.input.stack(emptyHotbarSlot).isEmpty(),
                "Hotbar slot " + emptyHotbarSlot + " is not empty");
        this.input.select(emptyHotbarSlot);
        rightClick(master);
        this.input.context.waitForScreen(ProcessorScreen.class);
        this.input.context.waitFor(client ->
                client.gui.screen() instanceof ProcessorScreen screen
                        && screen.getMenu().machine().getBlockPos().equals(master));
        this.scene.parkMouse();
    }

    /**
     * Puts an Iron Filter, a test tube, the fossil and a water bucket into the player's inventory,
     * opens the machine and moves each into its slot with the mouse, then closes the screen. With
     * {@code fossil} empty no fossil goes in; with {@code filter} false no filter.
     */
    void load(BlockPos master, int emptyHotbarSlot, ItemStack fossil, boolean filter) {
        Map<Integer, ItemStack> stacks = new LinkedHashMap<>();
        if (filter) {
            stacks.put(FILTER_INDEX, new ItemStack(ItemInit.IRON_FILTER.get()));
        }
        stacks.put(TUBE_INDEX, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        if (!fossil.isEmpty()) {
            stacks.put(FOSSIL_INDEX, fossil);
        }
        stacks.put(WATER_INDEX, new ItemStack(Items.WATER_BUCKET));
        this.input.put(stacks);
        open(master, emptyHotbarSlot);
        if (filter) {
            this.scene.moveToMachine(FILTER_INDEX, ProcessorBlockEntity.SLOT_FILTER);
        }
        this.scene.moveToMachine(TUBE_INDEX, ProcessorBlockEntity.SLOT_TEST_TUBE);
        if (!fossil.isEmpty()) {
            this.scene.moveToMachine(FOSSIL_INDEX, ProcessorBlockEntity.SLOT_INPUT);
        }
        this.scene.moveToMachine(WATER_INDEX, ProcessorBlockEntity.SLOT_WATER);
        this.input.closeScreen();
        this.input
                .world
                .getServer()
                .runOnServer(server -> {
                    ProcessorBlockEntity machine =
                            ProcessorScene.machine(server.overworld(), master);
                    require(
                            machine.getItem(ProcessorBlockEntity.SLOT_TEST_TUBE)
                                            .is(ItemInit.TEST_TUBE_ITEM.get())
                                    && machine.getItem(ProcessorBlockEntity.SLOT_FILTER).isEmpty()
                                            != filter
                                    && machine.getItem(ProcessorBlockEntity.SLOT_INPUT).isEmpty()
                                            == fossil.isEmpty(),
                            "The clicks did not load the Processor at " + master);
                });
    }

    /**
     * Opens the machine and takes the whole fossil stack back to the inventory with the mouse. The
     * screen stays open.
     */
    void takeFossil(BlockPos master, int emptyHotbarSlot) {
        require(
                this.input.stack(TAKEN_INDEX).isEmpty(),
                "Inventory slot " + TAKEN_INDEX + " is not empty");
        open(master, emptyHotbarSlot);
        this.scene.clickSlot(ProcessorScene.Panel.PROCESSOR, ProcessorBlockEntity.SLOT_INPUT);
        this.scene.clickSlot(ProcessorScene.Panel.PROCESSOR, this.scene.inventorySlot(TAKEN_INDEX));
        this.scene.parkMouse();
        this.input
                .world
                .getServer()
                .runOnServer(server ->
                        require(
                                ProcessorScene.machine(server.overworld(), master)
                                        .getItem(ProcessorBlockEntity.SLOT_INPUT)
                                        .isEmpty(),
                                "The clicks left a fossil in the Processor at " + master));
    }

    /** A common Tyrannosaurus ribcage, a fossil that a run takes. */
    static ItemStack fossil() {
        return ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON);
    }
}
