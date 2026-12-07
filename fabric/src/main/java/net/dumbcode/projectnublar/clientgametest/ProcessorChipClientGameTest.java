package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_FILTER;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_INPUT;
import static net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity.SLOT_TEST_TUBE;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import java.util.Map;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.clientgametest.ProcessorFrame.Chip;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;

/**
 * F1.3 P3. The click that puts in the last input starts a four-minute run, and the status chip
 * shows the time left in the frame of that click. The time here is real: the test waits two
 * seconds.
 *
 * <p>Code checks, with normal motion on: before the click the chip reads "Insert a fossil"; with no
 * game tick after the mouse button's release it reads "Processing · 4m 0s"; the run starts on the
 * server; "3m 59s" follows 20 working ticks later and "3m 58s" 20 ticks after that. In every tick
 * between, the screen draws exactly one chip text on one chip frame, both at full opacity, with the
 * same words, the same right edge and the same height. From "3m 59s" to "3m 58s" the text also
 * starts at the same place, so only the digits change.
 *
 * <p>All three pictures have templates ({@link ScreenTemplate}), with the chip as its own part.
 *
 * <p>In each picture look at the chip at the top right of the slate panel. The ring stands still in
 * the pictures only.
 *
 * <ul>
 *   <li>{@code f13_p03_click_frame.png}: a dark cyan chip with a cyan ring and the bright white
 *       text "Processing · 4m 0s". The fossil is in the slot at the top middle. The arrow under it
 *       is still dark. No slot has an amber glow.
 *   <li>{@code f13_p03_one_second_later.png}: the same chip with its right edge at the same place.
 *       It reads "Processing · 3m 59s" and is one digit wider to the left. The text is as bright as
 *       before and nothing shows through it.
 *   <li>{@code f13_p03_two_seconds_later.png}: the same chip at exactly the same place and width.
 *       It reads "Processing · 3m 58s": only the last digit differs from the picture before.
 * </ul>
 */
public final class ProcessorChipClientGameTest implements FabricClientGameTest {
    private static final Pattern RUN_TEXT = Pattern.compile("Processing · [0-9]m [0-9]{1,2}s");
    private static final int FOSSIL_ITEM = 13;
    private static final int RUN_TICKS = 4800;
    private static final int TICKS_PER_SECOND = 20;
    private static final int CHIP_RIGHT = 171;
    private static final int CHIP_TOP = 3;

    /** The ticks for the click's packet, the start of the run and the menu's answer. */
    private static final int START_MARGIN_TICKS = 10;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            scene.place(MASTER);
            scene.power(MASTER);
            scene.change(machine -> {
                machine.setItem(SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
                machine.setItem(SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
                machine.getFluidTank().fill(0, Fluids.WATER, 1000, false);
            });
            scene.give(
                    Map.of(
                            FOSSIL_ITEM,
                            ProcessorScene.fossil(
                                    EntityInit.TYRANNOSAURUS_REX.getId(), Quality.COMMON)));
            try (Restore _ = scene.hideReadouts()) {
                scene.open(MASTER, Direction.NORTH);
                startRun(scene);
            }
        }
    }

    private static void startRun(ProcessorScene scene) {
        scene.pickUp(FOSSIL_ITEM);
        scene.parkMouse();
        scene.checkFrame(frame ->
                require(
                        frame.status() == Kind.INSERT_FOSSIL
                                && frame.chip().text().equals("Insert a fossil")
                                && frame.menu().ticksLeft() == RUN_TICKS,
                        "Only the fossil must be missing before the last click, the chip is "
                                + frame.chip()));
        long clickedAt = gameTime(scene);
        scene.clickSlotInThisFrame(SLOT_INPUT);
        // The fossil's own tooltip would cover the chip.
        scene.parkMouse();
        Chip clicked = scene.frame(ProcessorFrame::chip);
        require(gameTime(scene) == clickedAt, "A game tick passed after the click");
        require(clicked.text().equals("Processing · 4m 0s"), "The click's frame has " + clicked);
        requireRunChip(clicked);
        capture(scene, "f13_p03_click_frame");

        Chip second = awaitTime(scene, clicked, "Processing · 3m 59s", RUN_TICKS - 20);
        long waited = gameTime(scene) - clickedAt;
        require(
                waited >= TICKS_PER_SECOND && waited <= TICKS_PER_SECOND + START_MARGIN_TICKS,
                "The chip took " + waited + " ticks to count the first second");
        capture(scene, "f13_p03_one_second_later");

        Chip third = awaitTime(scene, second, "Processing · 3m 58s", RUN_TICKS - 40);
        require(third.textX() == second.textX(), "The text moved from " + second + " to " + third);
        capture(scene, "f13_p03_two_seconds_later");
    }

    /**
     * Draws a frame in each game tick until the chip shows the next time. Each frame must show the
     * old time or the new one, at full opacity on the same chip.
     */
    private static Chip awaitTime(ProcessorScene scene, Chip from, String next, int ticksLeft) {
        for (int tick = 0; tick < TICKS_PER_SECOND + START_MARGIN_TICKS; tick++) {
            scene.context.waitTick();
            Chip chip = scene.frame(ProcessorFrame::chip);
            requireRunChip(chip);
            if (chip.text().equals(next)) {
                int shownAt =
                        scene.context.computeOnClient(
                                client -> ProcessorFrame.screen(client).getMenu().ticksLeft());
                require(
                        shownAt <= ticksLeft && shownAt > ticksLeft - TICKS_PER_SECOND,
                        next + " shows with " + shownAt + " ticks left");
                return chip;
            }
            require(
                    chip.text().equals(from.text()),
                    "Between " + from.text() + " and " + next + " the chip shows " + chip.text());
        }
        throw new IllegalStateException("The chip never changed to " + next);
    }

    /** Requires the chip of a run: its words, its frame, its place and no fade. */
    private static void requireRunChip(Chip chip) {
        require(
                RUN_TEXT.matcher(chip.text()).matches()
                        && chip.look().equals("chip_run")
                        && chip.ring()
                        && chip.right() == CHIP_RIGHT
                        && chip.top() == CHIP_TOP
                        && chip.solid(),
                "More than the digits changed on the chip: " + chip);
    }

    /** Takes the picture of this frame with the ring and the glows at rest. */
    private static void capture(ProcessorScene scene, String name) {
        try (Restore _ = scene.reducedMotion()) {
            scene.captureScreen(name);
        }
    }

    private static long gameTime(ProcessorScene scene) {
        return scene.world.getServer().computeOnServer(server -> server.overworld().getGameTime());
    }
}
