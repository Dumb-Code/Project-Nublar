package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_CHIP_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ScreenTemplate.ScreenPart;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

/**
 * F1.3 P4. What the mouse shows on the running Processor screen: nothing on the arrow, the amount
 * on the water gauge and two lines on each upgrade slot. The run stands still at its middle.
 *
 * <p>Code checks: with the mouse on the filled, glowing arrow the screen draws no text that it does
 * not draw with the mouse off the panel; the gauge adds exactly "500mB / 2000mB" and each upgrade
 * slot exactly its two lines, all in the Nublar hover frame and not in the vanilla one; the
 * half-worn filter has half a wear bar.
 *
 * <p>All seven pictures have templates ({@link ScreenTemplate}), with the box of the text as its
 * own part.
 *
 * <p>Every picture shows the running screen: a cyan "Processing" chip with the time left ("2m 0s"
 * and "1m 30s" with the iron chip), the upper half of the arrow light with a soft cyan glow, some
 * water at the bottom of the gauge and the filter at the top left. Under the filter is its wear
 * bar: a yellow line over about half of a black line. The Nublar hover frame is a dark blue box
 * with a cyan border and white text; the vanilla frame is near black with a purple border. The
 * screenshot does not draw the mouse arrow.
 *
 * <ul>
 *   <li>{@code f13_p04_arrow.png}: the mouse is on the arrow at the top middle. There is no box or
 *       text beside the arrow or over it.
 *   <li>{@code f13_p04_gauge.png}, mock-up {@code step5_gauge_tooltip}: the Nublar hover frame at
 *       the gauge on the left reads "500mB / 2000mB" on one line.
 *   <li>{@code f13_p04_tank_slot_empty.png}: the Nublar hover frame at the upper slot at the bottom
 *       right reads "Tank slot" and, below it, "More water". The slot has only its grey outline.
 *   <li>{@code f13_p04_chip_slot_empty.png}: the same frame at the slot below it reads "Chip slot"
 *       and "Faster runs".
 *   <li>{@code f13_p04_tank_installed.png}, mock-up {@code step5_tank_tooltip}: an iron tank is in
 *       its slot. The frame reads "Iron Tank Upgrade" and "3 buckets of water".
 *   <li>{@code f13_p04_chip_installed.png}: an iron chip is in its slot. The frame reads "Iron
 *       Computer Chip" and "3 min per run".
 *   <li>{@code f13_p04_carried_over_tank.png}: a gold tank hangs on the mouse pointer over the slot
 *       with the iron tank. The frame beside it still reads "Iron Tank Upgrade" and "3 buckets of
 *       water". Both lines are readable: the gold tank does not cover them.
 * </ul>
 */
public final class ProcessorTooltipsClientGameTest implements FabricClientGameTest {
    private static final int CARRIED_ITEM = 9;
    private static final int HALF_WORN = 75;
    private static final int HALF_RUN = 2400;

    /** One tick past the middle of the shorter run with the iron chip. */
    private static final int CHIP_RUN = 1801;

    private static final int HALF_ARROW_ROWS = 10;
    private static final int FULL_WEAR_BAR = 13;

    // The boxes inside their frames' round corners.
    private static final ScreenPart EMPTY_TANK_TEXT = new ScreenPart("tooltip", 154, 81, 60, 22);
    private static final ScreenPart EMPTY_CHIP_TEXT = new ScreenPart("tooltip", 154, 102, 66, 22);
    private static final ScreenPart TANK_TEXT = new ScreenPart("tooltip", 154, 81, 100, 22);
    private static final ScreenPart CHIP_TEXT = new ScreenPart("tooltip", 154, 102, 100, 22);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.place(MASTER);
            scene.power(MASTER);
            scene.give(Map.of(CARRIED_ITEM, new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get())));
            scene.change(machine -> {
                ItemStack filter = new ItemStack(ItemInit.IRON_FILTER.get());
                filter.setDamageValue(HALF_WORN);
                machine.setItem(SLOT_FILTER, filter);
                machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
                machine.setItem(
                        SLOT_INPUT,
                        ProcessorScene.fossil(
                                EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
                machine.getFluidTank().fill(0, Fluids.WATER, 500, false);
            });
            world.getServer()
                    .waitFor(server ->
                            server.overworld().getBlockEntity(MASTER)
                                            instanceof ProcessorBlockEntity machine
                                    && ProcessorFixtures.progress(machine) > 0);
            try (Restore _ = scene.hideReadouts();
                    Restore _ = scene.reducedMotion();
                    Restore _ = scene.frozenTicks()) {
                scene.advanceRunTo(HALF_RUN);
                scene.open(MASTER, Direction.NORTH);
                scene.context.waitFor(client ->
                        client.gui.screen() instanceof ProcessorScreen screen
                                && screen.getMenu().ticksLeft() == HALF_RUN);
                scene.checkFrame(ProcessorTooltipsClientGameTest::checkRun);
                hoverRunParts(scene);
                hoverUpgradeSlots(scene);
            }
        }
    }

    private static void checkRun(ProcessorFrame frame) {
        require(
                frame.chip().text().equals("Processing · 2m 0s")
                        && frame.arrowGlows()
                        && frame.arrowRows() == HALF_ARROW_ROWS,
                "The run must be at its middle, the chip is "
                        + frame.chip()
                        + " and the arrow has "
                        + frame.arrowRows()
                        + " rows");
        ItemStack filter = frame.menu().getSlot(SLOT_FILTER).getItem();
        require(
                filter.getDamageValue() == HALF_WORN
                        && filter.isBarVisible()
                        && filter.getBarWidth() > FULL_WEAR_BAR / 3
                        && filter.getBarWidth() < FULL_WEAR_BAR * 2 / 3,
                "The half-worn filter has a wear bar of " + filter.getBarWidth() + " pixels");
    }

    private static void hoverRunParts(ProcessorScene scene) {
        requireHover(scene, new Place(87, 49), List.of());
        scene.captureScreen("f13_p04_arrow");
        // The same check finds the gauge's text, so the empty result on the arrow has a meaning.
        requireHover(scene, new Place(30, 84), List.of("500mB / 2000mB"));
        scene.checkFrame(frame -> frame.requireHoverFrame("The text of the gauge"));
        scene.captureScreen("f13_p04_gauge", new ScreenPart("tooltip", 40, 69, 84, 14));
    }

    private static void hoverUpgradeSlots(ProcessorScene scene) {
        hoverSlot(
                scene,
                SLOT_TANK_UPGRADE,
                List.of("Tank slot", "More water"),
                "f13_p04_tank_slot_empty",
                EMPTY_TANK_TEXT);
        hoverSlot(
                scene,
                SLOT_CHIP_UPGRADE,
                List.of("Chip slot", "Faster runs"),
                "f13_p04_chip_slot_empty",
                EMPTY_CHIP_TEXT);
        install(scene, SLOT_TANK_UPGRADE, ItemInit.IRON_TANK_UPGRADE.get());
        hoverSlot(
                scene,
                SLOT_TANK_UPGRADE,
                List.of("Iron Tank Upgrade", "3 buckets of water"),
                "f13_p04_tank_installed",
                TANK_TEXT);
        install(scene, SLOT_CHIP_UPGRADE, ItemInit.IRON_COMPUTER_CHIP.get());
        // The chip counts from the next paid tick. The share of the work stays.
        scene.advanceRunTo(CHIP_RUN);
        hoverSlot(
                scene,
                SLOT_CHIP_UPGRADE,
                List.of("Iron Computer Chip", "3 min per run"),
                "f13_p04_chip_installed",
                CHIP_TEXT);

        scene.pickUp(CARRIED_ITEM);
        hoverSlot(
                scene,
                SLOT_TANK_UPGRADE,
                List.of("Iron Tank Upgrade", "3 buckets of water"),
                "f13_p04_carried_over_tank",
                TANK_TEXT);
        scene.context.runOnClient(client ->
                require(
                        ProcessorFrame.screen(client)
                                .getMenu()
                                .getCarried()
                                .is(ItemInit.GOLD_TANK_UPGRADE.get()),
                        "The pointer lost the gold tank before the picture"));
    }

    private static void install(ProcessorScene scene, int slot, Item upgrade) {
        scene.change(machine -> machine.setItem(slot, new ItemStack(upgrade)));
        scene.context.waitFor(client ->
                client.gui.screen() instanceof ProcessorScreen screen
                        && screen.getMenu().getSlot(slot).getItem().is(upgrade));
    }

    private static void hoverSlot(
            ProcessorScene scene, int slot, List<String> lines, String picture, ScreenPart box) {
        Place middle =
                scene.context.computeOnClient(client -> {
                    var target = ProcessorFrame.screen(client).getMenu().getSlot(slot);
                    return new Place(target.x + 8, target.y + 8);
                });
        requireHover(scene, middle, lines);
        scene.checkFrame(frame -> frame.requireHoverFrame("The text of slot " + slot));
        scene.captureScreen(picture, box);
    }

    /** Puts the mouse on a place and requires exactly these lines more than with it away. */
    private static void requireHover(ProcessorScene scene, Place place, List<String> lines) {
        scene.parkMouse();
        ProcessorFrame away = scene.context.computeOnClient(ProcessorFrame::new);
        scene.pointAt(Panel.PROCESSOR, place.x(), place.y());
        // A tooltip with a delay would show by then.
        scene.context.waitTicks(20);
        List<String> shown = scene.frame(frame -> frame.linesNotIn(away));
        require(
                shown.equals(lines),
                "The mouse at " + place + " shows " + shown + ", expected " + lines);
    }

    /** A place in GUI pixels from the panel's corner. */
    private record Place(int x, int y) {}
}
