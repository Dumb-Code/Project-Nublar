package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.OUTPUT_SLOT_START;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TANK_UPGRADE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_WATER;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.ClientGameTestScreenshots.Region;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.ProcessorFrame.Chip;
import net.dumbcode.projectnublar.clientgametest.ProcessorFrame.Label;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Map;

/**
 * F1.3 P2. The Processor screen in the six steps of the approved mock-up. The player carries each
 * input from the inventory to its slot with the mouse, in the order filter, water, test tube,
 * fossil. The machine has power and an iron tank upgrade, as in the mock-up.
 *
 * <p>Code checks per step: the status of the client menu; the water amount; the chip's text, frame,
 * place and full opacity; exactly one slot glow at the slot needed next, or on the finished tube;
 * the one amber label; the notch colour; the faint fossil icon; no title. A glow on an upgrade slot
 * fails each step.
 *
 * <p>Compare each picture with the mock-up picture of the same step in {@code
 * build/playtest/F1.3/mockup/}. Every picture shows the slate panel in the middle, the grey player
 * inventory below it and a green energy bar along the panel's left edge, with no title and no
 * "Inventory" text. These differences from the mock-up are right: no mouse arrow, no tube in the
 * hotbar, the energy bar and the real item icons. Nothing lies right of the panel (D531). The glows
 * and the ring stand still (reduced motion).
 *
 * <p>All seven pictures have templates ({@link ScreenTemplate}): the panel, the chip, each slot
 * with its glow and its label, the gauge, the arrow, the grid and the upgrade slots, and where it
 * shows, the message. A judge looks only at a picture that differs from its template.
 *
 * <ul>
 *   <li>{@code f13_p02_step1_empty.png}, mock-up {@code step1_empty}: the filter slot (top left)
 *       has a soft amber glow with the amber word "Filter" to its right. The chip at the top right
 *       has an amber warning icon and reads "Insert a filter". The gauge is empty and its small
 *       notch near the bottom is amber. The fossil slot (top middle) shows a faint bone icon. No
 *       other slot glows. An iron tank is in the upper slot at the bottom right.
 *   <li>{@code f13_p02_step2_filter_in.png}, mock-up {@code step2_filter_in}: the filter is in its
 *       slot with a green wear bar. The bucket slot below it has the only glow, with the amber word
 *       "Water". The chip reads "Add water". The notch is still amber.
 *   <li>{@code f13_p02_step3_water_in.png}, mock-up {@code step3_water_in}: an empty bucket is in
 *       the bucket slot and the gauge is one third full of blue water, with a light grey notch. The
 *       test tube slot (right) has the only glow, with the amber words "Test tube" below it. The
 *       chip reads "Insert a test tube". A dark message with a blue bar at the bottom edge of the
 *       slate panel reads "+1000 mB water".
 *   <li>{@code f13_p02_step4_tube_in.png}, mock-up {@code step4_tube_in}: an empty test tube is in
 *       its slot. The fossil slot has the only glow, with the amber word "Fossil" to its right. The
 *       chip reads "Insert a fossil". No message shows.
 *   <li>{@code f13_p02_step5_running.png}, mock-up {@code step5_running}: the fossil is in its
 *       slot. The chip is dark cyan with a cyan ring and reads "Processing · 3m 32s". The arrow has
 *       a soft cyan glow and its first few rows are light. No slot glows and there is no amber word
 *       and no message.
 *   <li>{@code f13_p02_running_narrow.png}: the same running screen in a window whose GUI is only
 *       320 x 240 pixels (the smallest one that the game supports). The whole panel, the energy bar
 *       and the chip are inside the window and nothing overlaps.
 *   <li>{@code f13_p02_step6_done.png}, mock-up {@code step6_done}: the first grid slot holds a DNA
 *       tube and has a soft green glow; the second holds sand. The chip is green with a check mark
 *       and reads "Done". The arrow is dark, with no glow and no light row. The fossil slot is
 *       empty with its faint icon and the test tube slot is empty. The gauge is one quarter full.
 *       The message with a green bar reads "Ready: Tyrannosaurus 12%" (11.5 % rounded to a whole
 *       percent, D545; wear does not lower the boost, D556; the mock-up's longer text does not fit
 *       this species name).
 *   <li>{@code f14b_p03_no_filter_hover.png}: the crosshair targets the Processor and the world
 *       hover box reads "No filter".
 * </ul>
 */
public final class ProcessorScreenFlowClientGameTest implements FabricClientGameTest {
    private static final int FILTER_ITEM = 10;
    private static final int BUCKET_ITEM = 11;
    private static final int TUBE_ITEM = 12;
    private static final int FOSSIL_ITEM = 13;

    /** The wear of the mock-up's filter: 14 % of 150 runs. */
    private static final int FILTER_DAMAGE = 21;

    /** The progress of "3m 32s" left in a run of four minutes. */
    private static final int PREVIEW_PROGRESS = 560;

    private static final int PREVIEW_TICKS_LEFT = 4240;
    private static final int CHIP_RIGHT = 171;
    private static final int CHIP_TOP = 3;
    private static final int MESSAGE_TIMEOUT_TICKS = 100;
    private static final WindowSize SMALLEST = new WindowSize(640, 480, 2);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.place(MASTER);
            scene.power(MASTER);
            scene.change(machine ->
                    machine.setItem(
                            SLOT_TANK_UPGRADE, new ItemStack(ItemInit.IRON_TANK_UPGRADE.get())));
            ItemStack filter = new ItemStack(ItemInit.IRON_FILTER.get());
            filter.setDamageValue(FILTER_DAMAGE);
            scene.give(
                    Map.of(
                            FILTER_ITEM,
                            filter,
                            BUCKET_ITEM,
                            new ItemStack(Items.WATER_BUCKET),
                            TUBE_ITEM,
                            new ItemStack(ItemInit.TEST_TUBE_ITEM.get()),
                            FOSSIL_ITEM,
                            ProcessorScene.fossil(
                                    EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON)));
            try (Restore _ = scene.hideReadouts();
                    Restore _ = scene.reducedMotion();
                    Restore _ = scene.onlySand()) {
                scene.open(MASTER, Direction.NORTH);
                fillInputs(scene);
                showRun(scene);
                showResult(scene);
            }
            checkNoFilterHover(scene);
        }
    }

    private static void checkNoFilterHover(ProcessorScene scene) {
        scene.close();
        scene.change(machine -> {
            machine.setItem(SLOT_FILTER, ItemStack.EMPTY);
            machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
            machine.setItem(
                    SLOT_INPUT,
                    ProcessorScene.fossil(EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON));
        });
        scene.world
                .getServer()
                .waitFor(
                        server ->
                                server.overworld().getBlockEntity(MASTER)
                                                instanceof ProcessorBlockEntity machine
                                        && machine.issueMask() == 1 << MachineIssue.NO_FILTER.bit(),
                        80);
        scene.open(MASTER, Direction.NORTH);
        scene.close();
        ModConfigSpec.BooleanValue setting =
                scene.context.computeOnClient(client ->
                        MachineHoverBoxClientGameTest.configValue("hover_box", "enabled"));
        boolean before = scene.context.computeOnClient(client -> setting.get());
        try {
            scene.context.runOnClient(client -> setting.set(true));
            scene.context.waitFor(ProcessorScreenFlowClientGameTest::showsNoFilterHover, 80);
            scene.captureAndCompare("f14b_p03_no_filter_hover", new Region(434, 247, 190, 75));
        } finally {
            scene.context.runOnClient(client -> setting.set(before));
        }
    }

    private static boolean showsNoFilterHover(Minecraft client) {
        GuiRenderState state = new GuiRenderState();
        HoverBoxOverlay.extract(
                new GuiGraphicsExtractor(client, state, 0, 0), client.getDeltaTracker());
        return GuiProbe.hasSprite(client, state, MachineSprites.HOVER_BOX)
                && GuiProbe.text(state).stream().anyMatch(line -> line.value().equals("No filter"));
    }

    private static void fillInputs(ProcessorScene scene) {
        checkStep(
                scene,
                new Step(
                        Kind.INSERT_FILTER,
                        "Insert a filter",
                        SLOT_FILTER,
                        new Label("Filter", 43, 23, false),
                        0));
        scene.captureScreen("f13_p02_step1_empty");

        scene.moveToMachine(FILTER_ITEM, SLOT_FILTER);
        checkStep(
                scene,
                new Step(
                        Kind.ADD_WATER,
                        "Add water",
                        SLOT_WATER,
                        new Label("Water", 43, 44, false),
                        0));
        scene.captureScreen("f13_p02_step2_filter_in");

        scene.moveToMachine(BUCKET_ITEM, SLOT_WATER);
        scene.context.waitFor(client ->
                client.gui.screen() instanceof ProcessorScreen screen
                        && screen.getMenu().waterMb() == 1000
                        && screen.getMenu().getSlot(SLOT_WATER).getItem().is(Items.BUCKET));
        checkStep(
                scene,
                new Step(
                        Kind.INSERT_TEST_TUBE,
                        "Insert a test tube",
                        SLOT_TEST_TUBE,
                        new Label("Test tube", 145, 62, true),
                        1000));
        scene.checkFrame(frame -> {
            require(frame.waterRows() == 15, "1000 of 3000 mB must fill 15 of the 46 rows");
            frame.requireMessage("+1000 mB water", "message_bar_water");
        });
        scene.captureScreen("f13_p02_step3_water_in", ScreenTemplate.MESSAGE);

        scene.moveToMachine(TUBE_ITEM, SLOT_TEST_TUBE);
        scene.context.waitFor(
                client ->
                        client.gui.screen() instanceof ProcessorScreen screen
                                && new ProcessorFrame(client, screen).hasNoMessage(),
                MESSAGE_TIMEOUT_TICKS);
        checkStep(
                scene,
                new Step(
                        Kind.INSERT_FOSSIL,
                        "Insert a fossil",
                        SLOT_INPUT,
                        new Label("Fossil", 101, 23, false),
                        1000));
        scene.captureScreen("f13_p02_step4_tube_in");
    }

    private static void checkStep(ProcessorScene scene, Step step) {
        scene.checkFrame(frame -> {
            require(
                    frame.status() == step.kind(),
                    "Expected " + step.kind() + ", the menu gives " + frame.status());
            require(
                    frame.menu().waterMb() == step.waterMb() && frame.menu().tankMb() == 3000,
                    "Wrong tank reading " + frame.menu().waterMb() + " / " + frame.menu().tankMb());
            requireChip(frame, step.chip(), "chip_warn");
            frame.requireChipIcon("icon_warn");
            var slot = frame.menu().getSlot(step.slot());
            frame.requireOnlyGlow("glow_slot_warn", slot.x, slot.y);
            frame.requireOnlyLabel(step.label());
            require(
                    frame.hasAmberNotch() == (step.waterMb() < 250),
                    "The notch has the wrong colour at " + step.waterMb() + " mB");
            require(frame.showsFossilIcon(), "The empty fossil slot lacks its icon");
            frame.requireNoTitle();
        });
    }

    private static void requireChip(ProcessorFrame frame, String text, String look) {
        Chip chip = frame.chip();
        require(
                chip.text().equals(text)
                        && chip.look().equals(look)
                        && chip.ring() == look.equals("chip_run")
                        && chip.right() == CHIP_RIGHT
                        && chip.top() == CHIP_TOP
                        && chip.solid(),
                "Expected the chip \"" + text + "\" as " + look + ", found " + chip);
    }

    private static void showRun(ProcessorScene scene) {
        scene.moveToMachine(FOSSIL_ITEM, SLOT_INPUT);
        scene.world
                .getServer()
                .waitFor(server ->
                        server.overworld().getBlockEntity(MASTER)
                                        instanceof ProcessorBlockEntity machine
                                && ProcessorFixtures.progress(machine) > 0);
        try (Restore _ = scene.frozenTicks()) {
            scene.advanceRunTo(PREVIEW_PROGRESS);
            scene.context.waitFor(client ->
                    client.gui.screen() instanceof ProcessorScreen screen
                            && screen.getMenu().ticksLeft() == PREVIEW_TICKS_LEFT);
            scene.checkFrame(ProcessorScreenFlowClientGameTest::checkRun);
            scene.captureScreen("f13_p02_step5_running");
            try (Restore _ = scene.window(SMALLEST)) {
                scene.parkMouse();
                scene.checkFrame(ProcessorScreenFlowClientGameTest::checkRun);
                scene.context.runOnClient(
                        ProcessorScreenFlowClientGameTest::requirePanelInSmallestWindow);
                scene.captureScreen("f13_p02_running_narrow");
            }
        }
    }

    private static void checkRun(ProcessorFrame frame) {
        require(frame.status() == Kind.PROCESSING, "The menu gives " + frame.status());
        requireChip(frame, "Processing · 3m 32s", "chip_run");
        require(
                frame.arrowGlows() && frame.arrowRows() == 3,
                "The arrow must glow with 3 of its 19 rows filled, not " + frame.arrowRows());
        frame.requireNoSlotGlow();
        frame.requireNoLabel();
        require(!frame.showsFossilIcon(), "The fossil icon lies under the fossil");
        require(!frame.hasAmberNotch(), "The notch is amber with water for more than one run");
        frame.requireNoTitle();
    }

    private static void requirePanelInSmallestWindow(Minecraft client) {
        var screen = ProcessorFrame.screen(client);
        var corner = Panel.PROCESSOR.corner(client);
        require(
                screen.width == 320
                        && screen.height == 240
                        && corner.x() >= 0
                        && corner.y() >= 0
                        && corner.y() + Panel.PROCESSOR.height() <= screen.height,
                "The panel leaves the window of " + screen.width + " x " + screen.height);
        var bar =
                screen.children().stream()
                        .filter(StatusBarWidget.class::isInstance)
                        .map(StatusBarWidget.class::cast)
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("No energy bar"));
        require(
                bar.visible
                        && bar.getX() >= 0
                        && bar.getX() + bar.getWidth() <= corner.x()
                        && bar.getY() + bar.getHeight() <= screen.height,
                "The energy bar leaves the window or covers the panel");
    }

    private static void showResult(ProcessorScene scene) {
        scene.finishRun();
        scene.context.waitFor(client ->
                client.gui.screen() instanceof ProcessorScreen screen
                        && screen.getMenu().waterMb() == 750
                        && screen.getMenu()
                                .getSlot(OUTPUT_SLOT_START + 1)
                                .getItem()
                                .is(Items.SAND));
        scene.checkFrame(frame -> {
            require(frame.status() == Kind.DONE, "The menu gives " + frame.status());
            requireChip(frame, "Done", "chip_ok");
            frame.requireAtRest();
            frame.requireOnlyGlow("glow_slot_ok", 59, 66);
            frame.requireNoLabel();
            frame.requireMessage("Ready: Tyrannosaurus 12%", "message_bar_ok");
            require(
                    frame.menu().getSlot(SLOT_FILTER).getItem().getDamageValue()
                            == FILTER_DAMAGE + 1,
                    "The run did not wear the filter by one");
            require(frame.showsFossilIcon(), "The empty fossil slot lacks its icon");
            frame.requireNoTitle();
        });
        scene.captureScreen("f13_p02_step6_done", ScreenTemplate.MESSAGE);
    }

    /**
     * One of the four steps with a missing input.
     *
     * @param kind the status that the menu gives
     * @param chip the chip's text
     * @param slot the slot that glows
     * @param label the amber label
     * @param waterMb the water in the tank
     */
    private record Step(Kind kind, String chip, int slot, Label label, int waterMb) {}
}
