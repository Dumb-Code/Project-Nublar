package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.SequencerBlockEntity.DATA_SEQUENCING_PER_MILLE;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SEQUENCE_TASK;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_DNA_INPUT;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT;
import static net.dumbcode.projectnublar.block.entity.SequencerMachine.SLOT_STORAGE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture.MASTER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Part;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;

import java.util.List;

/**
 * The Sequencer's elapsed server ticks with each standard drive and turbo off.
 *
 * <p>{@code f14b_p10_hard_drive_running} and {@code f14b_p10_ssd_running} show "Sequencing 50%"
 * halfway through the run. {@code f14b_p10_hard_drive_done} and {@code f14b_p10_ssd_done} show the
 * green "Done" chip, one empty vial and the Tyrannosaurus DNA row on the left.
 */
public final class SequencerDriveTimeClientGameTest implements FabricClientGameTest {
    private static final int HARD_DRIVE_TICKS = 400;
    private static final int SSD_TICKS = 200;
    private static final int HALFWAY_PER_MILLE = 500;
    private static final int SAMPLE_PERCENT_HUNDREDTHS = 4_000;
    private static final int SYNC_TIMEOUT_TICKS = 80;
    private static final int DRIVE_ROW_TIMEOUT_TICKS = 200;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            ProcessorScene scene = new ProcessorScene(context, world);
            world.getServer()
                    .runOnServer(server ->
                            MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER));
            SequencerFaultChipClientGameTest.open(fixture);
            try (Restore _ = scene.reducedMotion();
                    Restore _ = scene.frozenTicks()) {
                measure(fixture, ItemInit.HARD_DRIVE.get(), HARD_DRIVE_TICKS, "hard_drive");
                measure(fixture, ItemInit.SSD.get(), SSD_TICKS, "ssd");
            }
        }
    }

    private static void measure(Fixture fixture, Item drive, int durationTicks, String name) {
        var server = fixture.world.getServer();
        long start =
                server.computeOnServer(game -> {
                    var level = game.overworld();
                    SequencerBlockEntity machine = sequencer(level);
                    require(
                            !MachineTurbo.isOn()
                                    && level.tickRateManager().isFrozen()
                                    && machine.getItem(SLOT_DNA_INPUT).isEmpty()
                                    && machine.tasks().get(SEQUENCE_TASK).progressTicks() == 0,
                            "Timing requires an idle Sequencer and frozen ticks with turbo off");
                    ProcessorScene.charge(machine);
                    machine.setItem(SLOT_EMPTY_VIAL_OUTPUT, ItemStack.EMPTY);
                    machine.setItem(SLOT_STORAGE, new ItemStack(drive));
                    DNAData dna = new DNAData();
                    dna.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
                    dna.setDnaPercentage(0.4);
                    ItemStack sample = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
                    dna.saveTo(sample);
                    machine.setItem(SLOT_DNA_INPUT, sample);
                    return level.getGameTime();
                });

        int halfway = durationTicks / 2;
        step(fixture, start, 1);
        checkInProgress(fixture, drive, 1);
        step(fixture, start + 1, halfway - 1);
        checkInProgress(fixture, drive, halfway);
        captureChip(fixture, "Sequencing 50%", "f14b_p10_" + name + "_running");
        step(fixture, start + halfway, durationTicks - halfway - 1);
        checkInProgress(fixture, drive, durationTicks - 1);
        step(fixture, start + durationTicks - 1, 1);
        server.runOnServer(game -> {
            var machine = sequencer(game.overworld());
            var leftover = machine.getItem(SLOT_EMPTY_VIAL_OUTPUT);
            var stored = DriveData.fromStack(machine.getItem(SLOT_STORAGE));
            require(
                    machine.getItem(SLOT_STORAGE).is(drive)
                            && machine.getItem(SLOT_DNA_INPUT).isEmpty()
                            && leftover.is(ItemInit.TEST_TUBE_ITEM.get())
                            && leftover.getCount() == 1
                            && stored.ids().size() == 1
                            && stored.percentHundredths(stored.ids().iterator().next())
                                    == SAMPLE_PERCENT_HUNDREDTHS,
                    "The Sequencer did not finish " + drive + " on tick " + durationTicks);
        });
        captureChip(fixture, "Done", "f14b_p10_" + name + "_done");
    }

    private static void step(Fixture fixture, long before, int ticks) {
        var server = fixture.world.getServer();
        server.runCommand("tick step " + ticks);
        server.waitFor(
                game -> game.overworld().getGameTime() >= before + ticks,
                ticks + SYNC_TIMEOUT_TICKS);
        long after = server.computeOnServer(game -> game.overworld().getGameTime());
        require(
                after == before + ticks,
                "The server advanced " + (after - before) + " ticks instead of " + ticks);
        fixture.world.getConnection().waitForClientboundPackets();
    }

    private static void checkInProgress(Fixture fixture, Item drive, int ticks) {
        fixture.world
                .getServer()
                .runOnServer(server -> {
                    var machine = sequencer(server.overworld());
                    var task = machine.tasks().get(SEQUENCE_TASK);
                    require(
                            task.running()
                                    && task.progressTicks() == ticks
                                    && machine.getItem(SLOT_STORAGE).is(drive)
                                    && machine.getItem(SLOT_DNA_INPUT).getCount() == 1
                                    && machine.getItem(SLOT_EMPTY_VIAL_OUTPUT).isEmpty(),
                            "Expected "
                                    + drive
                                    + " to be working with no result at tick "
                                    + ticks
                                    + ", found progress "
                                    + task.progressTicks());
                });
    }

    private static void captureChip(Fixture fixture, String words, String screenshot) {
        boolean running = words.startsWith("Sequencing");
        fixture.context.waitFor(
                client -> {
                    if (!(client.gui.screen() instanceof SequencerScreen screen)) {
                        return false;
                    }
                    var menu = screen.getMenu();
                    boolean slotsMatch =
                            running
                                    ? menu.getDataSlot(DATA_SEQUENCING_PER_MILLE)
                                                    == HALFWAY_PER_MILLE
                                            && menu.emptyVialOutputSlot.getItem().isEmpty()
                                    : menu.dnaInputSlot.getItem().isEmpty()
                                            && menu.emptyVialOutputSlot.getItem().getCount() == 1;
                    return slotsMatch
                            && GuiProbe.text(GuiProbe.screen(client, screen, 2, 2)).stream()
                                    .anyMatch(line -> line.value().equals(words));
                },
                SYNC_TIMEOUT_TICKS);
        if (!running) {
            waitForDriveRow(fixture, screenshot);
        }
        if (running) {
            ClientGameTestScreenshots.captureAndCompare(
                    fixture.context,
                    screenshot,
                    new Region(560, 80, 198, 26),
                    List.of(new Part("helix", new Region(187, 338, 486, 54))));
        } else {
            ClientGameTestScreenshots.captureAndCompare(
                    fixture.context,
                    screenshot,
                    new Region(661, 80, 98, 26),
                    List.of(new Part("species_row", new Region(148, 126, 289, 36))));
        }
    }

    private static void waitForDriveRow(Fixture fixture, String screenshot) {
        try {
            fixture.context.waitFor(
                    client -> {
                        if (!(client.gui.screen() instanceof SequencerScreen screen)) {
                            return false;
                        }
                        var menu = screen.getMenu();
                        var drive = DriveData.fromStack(menu.storageSlot.getItem());
                        return drive.ids().size() == 1
                                && WidgetSpritesClientGameTest.showsRow(
                                        client, screen, "Tyrannosaurus");
                    },
                    DRIVE_ROW_TIMEOUT_TICKS);
        } catch (AssertionError timeout) {
            throw new IllegalStateException(
                    screenshot + ": the drive holds 1 entry but the list shows none", timeout);
        }
    }

    private static SequencerBlockEntity sequencer(BlockGetter level) {
        require(
                level.getBlockEntity(MASTER) instanceof SequencerBlockEntity machine
                        && machine.isAssembled(),
                "Missing the assembled Sequencer at " + MASTER);
        return (SequencerBlockEntity) level.getBlockEntity(MASTER);
    }
}
