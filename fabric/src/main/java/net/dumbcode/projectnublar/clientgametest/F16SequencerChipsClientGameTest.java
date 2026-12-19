package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.dataticket.DataTicket;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/**
 * F1.6 scene P5: the open Sequencer shows 0, 1, 2 or 4 chips by its chip upgrade (D918, {@code
 * docs/mockups/2026-12-17-sequencer-chip-counts-approved.png}). A powered Sequencer with no inputs;
 * a creative player opens its screen, so the door swings open, and the screen is hidden on the
 * client only, so the door stays open while the camera looks in from the front. The status panel
 * and the hover box are hidden. Then the chip slot gets no chip, an iron, a gold and a diamond chip
 * in turn.
 *
 * <p>Code checks, for each chip: the client has the chip tier (0, 1, 2, 3), and the renderer's
 * hidden bones for that frame hide exactly the chips that the tier does not show: all four, the
 * last three, the last two, or none.
 *
 * <p>{@code f16_p5_chips_0}, {@code _1}, {@code _2} and {@code _4}: the Sequencer from the front
 * with its door open and its rack shelves inside. 0 chips: no red chip block; each of the four
 * sockets shows its small light blue contact. 1 chip: one red block in the first socket (top
 * shelf), three blue contacts. 2 chips: red blocks in the two sockets of the top shelf, blue
 * contacts on the middle and bottom shelves. 4 chips: red blocks in all four sockets, no blue
 * contact. Everything else (the housing, the shelves, the orange and green parts, the screens and
 * the door) looks the same in all four pictures.
 */
public final class F16SequencerChipsClientGameTest implements FabricClientGameTest {
    private static final List<String> CHIPS =
            List.of("computer_chip01", "computer_chip02", "computer_chip03", "computer_chip04");
    private static final String FRONT_VIEW =
            "execute anchored eyes run tp @p 4.0 -60 -3.2 facing 4.0 -59.2 1.0";
    private static final float PARTIAL_TICK = 1.0F;
    private static final int TIMEOUT_TICKS = 100;
    private static final DataTicket<String[]> HIDDEN_BONES =
            DataTicket.create("projectnublar_machine_hidden_bones", String[].class);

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
                            MachineChainClientGameTest.placeSequencer(
                                    server.overworld(), Fixture.MASTER));
            Fixture.waitForMachine(context, Fixture.MASTER, BlockInit.SEQUENCER.block().get());
            try (Restore readouts = scene.hideReadouts()) {
                SequencerFaultChipClientGameTest.open(fixture);
                SequencerScreen screen =
                        context.computeOnClient(SequencerFaultChipClientGameTest::screen);
                // Hide the screen on the client only: the server keeps the menu, so the door
                // stays open.
                context.runOnClient(client -> client.gui.setScreen(null));
                try {
                    waitForOpenDoor(context);
                    fixture.command(FRONT_VIEW);
                    world.getConnection().waitForClientboundPackets();
                    world.getConnection().waitForChunksRender();
                    showChips(fixture, ItemStack.EMPTY, 0, 0);
                    showChips(fixture, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()), 1, 1);
                    showChips(fixture, new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()), 2, 2);
                    showChips(fixture, new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()), 3, 4);
                } finally {
                    context.runOnClient(client -> screen.onClose());
                    fixture.sync();
                }
            }
        }
    }

    private static void waitForOpenDoor(ClientGameTestContext context) {
        context.waitFor(
                client -> {
                    SequencerBlockEntity machine = sequencer(client);
                    return machine.screenOpen()
                            && DoorSwing.angle(
                                            true,
                                            machine.screenFlipGameTime(),
                                            machine.doorAngleAtFlip(),
                                            client.level.getGameTime(),
                                            0.0F)
                                    == DoorSwing.OPEN_ANGLE;
                },
                TIMEOUT_TICKS);
    }

    /** Puts the chip in, checks the renderer's hidden chips and saves the picture. */
    private static void showChips(Fixture fixture, ItemStack chip, int tier, int shown) {
        fixture.world
                .getServer()
                .runOnServer(server -> {
                    var machine =
                            (SequencerBlockEntity)
                                    server.overworld().getBlockEntity(Fixture.MASTER);
                    machine.setItem(SequencerMachine.SLOT_CHIP, chip.copy());
                });
        fixture.sync();
        fixture.context.waitFor(
                client -> sequencer(client).tier(SequencerMachine.CHIP_UPGRADE) == tier,
                TIMEOUT_TICKS);
        fixture.context.runOnClient(client -> {
            require(sequencer(client).screenOpen(), "The door closed during the scene");
            GeneratorLookClientGameTest.requireInView(client, Fixture.MASTER);
            Set<String> hidden = hiddenChips(client);
            Set<String> expected = new HashSet<>(CHIPS.subList(shown, CHIPS.size()));
            require(
                    hidden.equals(expected),
                    "With chip tier "
                            + tier
                            + " the renderer hides "
                            + hidden
                            + ", not "
                            + expected);
        });
        fixture.context.waitTicks(2);
        fixture.capture("f16_p5_chips_" + shown);
    }

    /** The chip bones that the renderer hides in this frame. Client thread only. */
    private static Set<String> hiddenChips(Minecraft client) {
        var state =
                client.getBlockEntityRenderDispatcher()
                        .tryExtractRenderState(sequencer(client), PARTIAL_TICK, null, true);
        require(state != null, "The renderer gave no state for the Sequencer");
        String[] bones = state.getGeckolibData(HIDDEN_BONES);
        require(bones != null, "The renderer state has no hidden bones");
        Set<String> chips = new HashSet<>();
        for (String bone : bones) {
            if (CHIPS.contains(bone)) {
                chips.add(bone);
            }
        }
        return chips;
    }

    private static SequencerBlockEntity sequencer(Minecraft client) {
        require(
                client.level.getBlockEntity(Fixture.MASTER) instanceof SequencerBlockEntity,
                "Missing the Sequencer at " + Fixture.MASTER);
        return (SequencerBlockEntity) client.level.getBlockEntity(Fixture.MASTER);
    }
}
