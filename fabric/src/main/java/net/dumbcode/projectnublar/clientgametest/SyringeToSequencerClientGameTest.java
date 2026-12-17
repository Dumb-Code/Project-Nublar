package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_DNA_INPUT;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_STORAGE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;

/**
 * F1.2 P3. A survival player draws cow DNA with a syringe through the client (crosshair and right
 * mouse button), puts the filled syringe into the Sequencer's sample slot with two slot clicks (as
 * a mouse click on a slot sends them) and lets the Sequencer read it onto a Hard Drive. Turbo runs
 * the job in one second, so the test does not wait the drive's full run.
 *
 * <p>Code checks: the draw gives a cow sample with a yield above 0 % (a draw of 0 % is drawn again,
 * at most three times in all); after the clicks the server's sample slot holds that syringe and the
 * inventory does not; after the run the drive holds exactly one entry, the cow, with the sample's
 * percent in hundredths, the sample slot is empty and the leftover slot holds exactly one plain
 * syringe with no DNA data and no embryo flag. On the client the open screen shows the same slots
 * and draws the drive's row "Temperate Cow".
 *
 * <p>{@code f12_p3_sequencer_cow_row.png}: the Sequencer screen on its Sequence tab. The drive's
 * list on the left has one row, "Temperate Cow". The sample slot at the bottom left ("DNA in") is
 * empty. The leftover slot at the bottom right holds one empty syringe (a clear barrel, not the
 * dark red blood sprite).
 */
public final class SyringeToSequencerClientGameTest implements FabricClientGameTest {
    private static final BlockPos MASTER = Fixture.MASTER;
    private static final BlockPos COW = new BlockPos(12, -60, 2);
    private static final int SYRINGES = 3;
    private static final int LEFT_BUTTON = 0;
    private static final int RUN_TIMEOUT_TICKS = 200;
    private static final double HUNDREDTHS_PER_FRACTION = 10_000.0;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            SyringeScene syringes = new SyringeScene(context, world);
            world.getServer()
                    .runOnServer(server -> {
                        SequencerBlockEntity sequencer =
                                MachineChainClientGameTest.placeSequencer(
                                        server.overworld(), MASTER);
                        sequencer.setItem(SLOT_STORAGE, new ItemStack(ItemInit.HARD_DRIVE.get()));
                    });
            Fixture.waitForMachine(context, MASTER, BlockInit.SEQUENCER.block().get());
            syringes.survival();
            syringes.holdSyringes(SYRINGES);
            UUID cow = syringes.spawn(EntityTypes.COW, COW);
            int slot = drawCow(syringes, cow);
            ItemStack filled = syringes.stack(slot);
            int hundredths =
                    (int)
                            Math.round(
                                    DNAData.fromStack(filled).getDnaPercentage()
                                            * HUNDREDTHS_PER_FRACTION);

            syringes.select(SyringeScene.EMPTY_HAND_SLOT);
            syringes.scene.command("tp @p 4.5 -60 -3.5 0 0");
            world.getConnection().waitForClientboundPackets();
            boolean turbo = world.getServer().computeOnServer(server -> MachineTurbo.isOn());
            try {
                SequencerFaultChipClientGameTest.open(syringes.scene.scene.machines);
                insert(syringes, slot, filled);
                world.getServer().runOnServer(server -> MachineTurbo.set(true));
                world.getServer()
                        .waitFor(
                                server -> isDone(sequencer(server.overworld())), RUN_TIMEOUT_TICKS);
            } finally {
                world.getServer().runOnServer(server -> MachineTurbo.set(turbo));
            }
            world.getServer()
                    .runOnServer(server -> checkDone(sequencer(server.overworld()), hundredths));
            context.waitFor(
                    client ->
                            client.gui.screen() instanceof SequencerScreen screen
                                    && screen.getMenu().emptyVialOutputSlot.hasItem()
                                    && !screen.getMenu().dnaInputSlot.hasItem()
                                    && WidgetSpritesClientGameTest.showsRow(
                                            client, screen, "Temperate Cow"),
                    RUN_TIMEOUT_TICKS);
            context.runOnClient(client -> {
                var menu = SequencerFaultChipClientGameTest.screen(client).getMenu();
                requireLeftover(menu.emptyVialOutputSlot.getItem());
                requireCowEntry(DriveData.fromStack(menu.storageSlot.getItem()), hundredths);
            });
            syringes.scene.parkMouse();
            syringes.context.waitTicks(2);
            syringes.scene.capture("f12_p3_sequencer_cow_row");
        }
    }

    /** Draws from the cow until a sample above 0 % comes, and returns its inventory slot. */
    private static int drawCow(SyringeScene syringes, UUID cow) {
        for (int draw = 0; draw < SYRINGES; draw++) {
            syringes.use(cow);
            List<Integer> slots =
                    syringes.slots(stack ->
                            stack.has(DataComponentInit.DNA_DATA.get())
                                    && DNAData.fromStack(stack).getEntityType() == EntityTypes.COW
                                    && DNAData.fromStack(stack).getDnaPercentage() > 0);
            if (!slots.isEmpty()) {
                int slot = slots.getFirst();
                syringes.awaitClientSlot(slot, syringes.stack(slot));
                return slot;
            }
        }
        throw new IllegalStateException(SYRINGES + " draws from the cow gave no DNA above 0 %");
    }

    /** Picks up the filled syringe and drops it on the sample slot, two clicks of the client. */
    private static void insert(SyringeScene syringes, int inventoryIndex, ItemStack filled) {
        int from = syringes.scene.inventorySlot(inventoryIndex);
        click(syringes, from);
        int to =
                syringes.context.computeOnClient(client ->
                        SequencerFaultChipClientGameTest.screen(client)
                                .getMenu()
                                .dnaInputSlot
                                .index);
        click(syringes, to);
        syringes.world
                .getServer()
                .runOnServer(server -> {
                    var machine = sequencer(server.overworld());
                    require(
                            ItemStack.matches(machine.getItem(SLOT_DNA_INPUT), filled)
                                    && syringes.player().containerMenu.getCarried().isEmpty()
                                    && syringes.player()
                                            .getInventory()
                                            .getItem(inventoryIndex)
                                            .isEmpty(),
                            "The Sequencer's sample slot holds "
                                    + machine.getItem(SLOT_DNA_INPUT)
                                    + ", not the drawn syringe");
                });
    }

    private static void click(SyringeScene syringes, int menuSlot) {
        syringes.context.runOnClient(client -> {
            var menu = client.player.containerMenu;
            client.gameMode.handleContainerInput(
                    menu.containerId, menuSlot, LEFT_BUTTON, ContainerInput.PICKUP, client.player);
        });
        syringes.scene.scene.machines.sync();
    }

    private static boolean isDone(SequencerBlockEntity machine) {
        return machine.getItem(SLOT_DNA_INPUT).isEmpty()
                && !machine.getItem(SLOT_EMPTY_VIAL_OUTPUT).isEmpty()
                && DriveData.fromStack(machine.getItem(SLOT_STORAGE)).ids().size() == 1;
    }

    private static void checkDone(SequencerBlockEntity machine, int hundredths) {
        require(machine.getItem(SLOT_DNA_INPUT).isEmpty(), "The sample slot is not empty");
        requireLeftover(machine.getItem(SLOT_EMPTY_VIAL_OUTPUT));
        requireCowEntry(DriveData.fromStack(machine.getItem(SLOT_STORAGE)), hundredths);
    }

    private static void requireLeftover(ItemStack leftover) {
        require(
                leftover.is(ItemInit.SYRINGE.get())
                        && leftover.getCount() == 1
                        && !leftover.has(DataComponentInit.DNA_DATA.get())
                        && !leftover.has(DataComponentInit.EMBRYO.get()),
                "The leftover slot holds "
                        + leftover
                        + " with "
                        + leftover.getComponents()
                        + ", not one empty syringe");
    }

    private static void requireCowEntry(DriveData drive, int hundredths) {
        require(drive.ids().size() == 1, "The drive holds " + drive.ids() + ", not one entry");
        String id = drive.ids().iterator().next();
        var entry = drive.entry(id);
        require(
                entry != null
                        && entry.entityType() == EntityTypes.COW
                        && drive.percentHundredths(id) == hundredths,
                "The drive's entry "
                        + id
                        + " is "
                        + entry
                        + ", not the cow at "
                        + hundredths
                        + " hundredths");
    }

    private static SequencerBlockEntity sequencer(BlockGetter level) {
        require(
                level.getBlockEntity(MASTER) instanceof SequencerBlockEntity,
                "Missing the Sequencer at " + MASTER);
        return (SequencerBlockEntity) level.getBlockEntity(MASTER);
    }
}
