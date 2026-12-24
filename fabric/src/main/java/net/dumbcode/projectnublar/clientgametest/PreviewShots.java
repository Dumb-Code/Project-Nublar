package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.jetbrains.annotations.Nullable;

/**
 * Pictures of the Edit tab's preview, cut to the preview and compared beside its player figure,
 * whose arms move with the clock. Also the clicks on rows that a list of the tab draws by name.
 * GameTest thread only.
 */
final class PreviewShots {
    /** The blocks from the player's middle to the end of its drawn arms, with a little room. */
    private static final double PLAYER_HALF_BLOCKS = 0.8;

    /** Vanilla counts a second press within 0.25 s of real time as a double-click. */
    private static final long DOUBLE_CLICK_NANOS = TimeUnit.MILLISECONDS.toNanos(300);

    private static final int MAX_TURN_TRIES = 4;
    private static final double TURN_TOLERANCE_DEGREES = 1;

    /** The room that a drag keeps from the window's sides, in GUI pixels. */
    private static final int WINDOW_ROOM = 4;

    private static final int ROW_TEXT_HEIGHT = 7;
    private static final int MAX_SCROLLS = 24;

    private PreviewShots() {
        throw new AssertionError("No instances");
    }

    /** Parks the pointer, saves a picture of the whole screen and returns the preview in it. */
    static Shot take(Playtest test, String name) {
        test.fixture.pointAtGui(2, 2);
        test.context.waitTicks(2);
        GuiEntityGroupRenderState group =
                test.context.computeOnClient(
                        client -> EditPreviewClientGameTest.preview(Playtest.frame(client)));
        ScreenRectangle box = group.bounds();
        require(box != null && group.entities().size() == 2, name + ": no animal beside a player");
        int scale = test.context.computeOnClient(client -> client.getWindow().getGuiScale());
        Path file = ClientGameTestScreenshots.capture(test.context, name);
        BufferedImage preview =
                Pictures.read(file)
                        .getSubimage(
                                box.left() * scale,
                                box.top() * scale,
                                box.width() * scale,
                                box.height() * scale);
        double middle = group.entities().getLast().x() - box.left();
        double half = PLAYER_HALF_BLOCKS * group.scale();
        return new Shot(
                file,
                preview,
                (int) Math.floor((middle - half) * scale),
                (int) Math.ceil((middle + half) * scale));
    }

    /** Returns the angle of the animal in a frame that is drawn now. */
    static double degrees(Playtest test) {
        return test.context.computeOnClient(client ->
                EditPreviewClientGameTest.degrees(
                        EditPreviewClientGameTest.preview(Playtest.frame(client))));
    }

    /**
     * Turns the animal to an angle with a drag of the left button on the preview. A press soon
     * after another click counts as a double-click, which resets the angle, so the turn is read and
     * dragged again.
     */
    static void turnTo(Playtest test, double wanted) {
        double left = Double.NaN;
        for (int attempt = 0; attempt < MAX_TURN_TRIES; attempt++) {
            left = Math.IEEEremainder(wanted - degrees(test), 360);
            if (Math.abs(left) <= TURN_TOLERANCE_DEGREES) {
                return;
            }
            long start = System.nanoTime();
            while (System.nanoTime() - start < DOUBLE_CLICK_NANOS) {
                test.context.waitTick();
            }
            EditPreviewClientGameTest.drag(test, dragPixels(test, left));
        }
        left = Math.IEEEremainder(wanted - degrees(test), 360);
        require(
                Math.abs(left) <= TURN_TOLERANCE_DEGREES,
                "The preview stays " + left + " degrees from " + wanted);
    }

    /** One degree for each GUI pixel, to the side on which the pointer stays in the window. */
    private static int dragPixels(Playtest test, double degrees) {
        return test.context.computeOnClient(client -> {
            ScreenRectangle box =
                    EditPreviewClientGameTest.preview(Playtest.frame(client)).bounds();
            require(box != null, "The preview has no picture bounds");
            int start = box.left() + box.width() / 2;
            int end = start + (int) Math.round(degrees);
            int width = client.getWindow().getGuiScaledWidth();
            if (end < WINDOW_ROOM) {
                return end - start + 360;
            }
            return end > width - WINDOW_ROOM ? end - start - 360 : end - start;
        });
    }

    /**
     * Clicks the row of an open list that shows this text, after turns of the wheel over the list
     * when the row is out of view.
     *
     * @param list the simple class name of the list
     * @param text the whole text of the row's name
     */
    static void clickRow(Playtest test, String list, String text) {
        ScreenRectangle box = test.box(list);
        test.fixture.pointAtGui(box.left() + box.width() / 2, box.top() + box.height() / 2);
        ScreenRectangle before = null;
        for (int look = 0; look < 2 * MAX_SCROLLS; look++) {
            test.context.waitTicks(2);
            ScreenRectangle row = find(test, box, text);
            // The list may still move after a turn of the wheel.
            if (row != null && row.equals(before)) {
                test.click(row);
                return;
            }
            if (row == null) {
                // The first turn goes to the top of the list, each later one a step down.
                test.context.getInput().scroll(look == 0 ? MAX_SCROLLS : -1);
            }
            before = row;
        }
        throw new IllegalStateException(list + " shows no row " + text);
    }

    /**
     * Returns the box of a whole text inside a part of the screen, or null when it is not there.
     */
    private static @Nullable ScreenRectangle find(
            Playtest test, ScreenRectangle inside, String text) {
        return test.context.computeOnClient(client -> {
            var state = Playtest.frame(client).state();
            List<ScreenRectangle> boxes = new ArrayList<>();
            state.forEachText(drawn -> boxes.add(drawn.bounds()));
            var lines = GuiProbe.text(state);
            for (int i = 0; i < lines.size(); i++) {
                ScreenRectangle box = boxes.get(i);
                if (lines.get(i).value().equals(text)
                        && box != null
                        && box.height() >= ROW_TEXT_HEIGHT
                        && SynthesisScene.inside(box, inside)) {
                    return box;
                }
            }
            return null;
        });
    }

    /**
     * A picture of the preview.
     *
     * @param file the picture of the whole screen
     * @param preview the part of it with the preview
     * @param playerLeft the first column of the player figure in {@code preview}
     * @param playerRight the column after the last one of the player figure
     */
    record Shot(Path file, BufferedImage preview, int playerLeft, int playerRight) {
        /**
         * Returns the number of pixels beside the player figure that differ from another picture of
         * the same preview by more than {@code slack} in a channel.
         */
        int changedFrom(Shot other, int slack) {
            require(
                    this.preview.getWidth() == other.preview.getWidth()
                            && this.preview.getHeight() == other.preview.getHeight(),
                    "The preview changed its size between " + other.file + " and " + this.file);
            int left = Math.min(this.playerLeft, other.playerLeft);
            int right = Math.max(this.playerRight, other.playerRight);
            int changed = 0;
            for (int x = 0; x < this.preview.getWidth(); x++) {
                if (x >= left && x < right) {
                    continue;
                }
                for (int y = 0; y < this.preview.getHeight(); y++) {
                    if (Pictures.differs(
                            this.preview.getRGB(x, y), other.preview.getRGB(x, y), slack)) {
                        changed++;
                    }
                }
            }
            return changed;
        }
    }
}
