package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.StatusBarWidget;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * F1.5 P11. Both Edit views fit the 320 px frame, including high contrast.
 *
 * <p>{@code f15_p11_basic_320} shows the donor rows, mix, effects, risk and full preview inside the
 * 320 px frame.
 *
 * <p>{@code f15_p11_advanced_320} shows the gene grid, effects, risk and full preview in the same
 * narrow frame. In both pictures the strip between the left column and the preview is the plain
 * blue frame down to the panels: no cyan line sticks out left of the preview's top edge under
 * "Basic / Advanced" (P36).
 *
 * <p>{@code f15_p11_basic_320_high} shows the narrow Basic view with high-contrast tracks and text.
 */
public final class EditNarrowClientGameTest implements FabricClientGameTest {
    private static final int FRAME_WIDTH = 320;
    private static final int FRAME_HEIGHT = 199;
    private static final int WIDE_THRESHOLD = 351;

    /** The row of the old line under the view switch: the row of the preview's top edge. */
    private static final int LINE_Y = 33;

    /** Two columns of the frame between the left column (to x 99) and the preview (from x 105). */
    private static final List<Integer> GAP_COLUMNS = List.of(100, 101);

    /** A column of the plain frame right of the preview, which ends at x 309. */
    private static final int PLAIN_X = 314;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(new WindowSize(668, 520, 2))) {
                var base = EntityInit.BRACHIOSAURUS.get();
                test.place(
                        Playtest.sample(Playtest.driveWith(EntityTypes.TURTLE), base, 0.85),
                        Playtest.genome(base, EntityTypes.TURTLE, 20));
                checkViews(test);
            }
        }
    }

    private static void checkViews(Playtest test) {
        ModConfigSpec.ConfigValue<String> contrast =
                test.context.computeOnClient(
                        client -> MachineHoverBoxClientGameTest.configValue("screen", "contrast"));
        String before = test.context.computeOnClient(client -> contrast.get());
        try {
            test.context.runOnClient(client -> contrast.set(ContrastLevel.STANDARD.configName()));
            test.openEdit();
            test.check(frame -> checkLayout(frame, false, ContrastLevel.STANDARD));
            captureWithNoLine(test, "f15_p11_basic_320");
            test.named("Advanced");
            test.check(frame -> checkLayout(frame, true, ContrastLevel.STANDARD));
            captureWithNoLine(test, "f15_p11_advanced_320");
            test.close();
            test.context.runOnClient(client -> contrast.set(ContrastLevel.HIGH.configName()));
            test.openEdit();
            test.check(frame -> checkLayout(frame, false, ContrastLevel.HIGH));
            test.capture("f15_p11_basic_320_high");
        } finally {
            test.context.runOnClient(client -> contrast.set(before));
        }
    }

    /**
     * Saves a picture and requires no line left of the preview (P36). A row of the frame has one
     * colour from edge to edge, so in the gap it has the colour of its place right of the preview.
     */
    private static void captureWithNoLine(Playtest test, String name) {
        test.fixture.pointAtGui(2, 2);
        test.context.waitTick();
        BufferedImage picture =
                Pictures.read(ClientGameTestScreenshots.capture(test.context, name));
        var place =
                test.context.computeOnClient(client -> {
                    var screen = Playtest.screen(client);
                    var frame = drawnFrame(Playtest.frame(client).state(), screen.topPos());
                    int previewLeft =
                            EditPreviewClientGameTest.preview(Playtest.frame(client)).x0() - 1;
                    int gapEnd = frame.left() + GAP_COLUMNS.getLast();
                    require(gapEnd < previewLeft, "The preview covers the gap at x " + gapEnd);
                    return new int[] {frame.left(), frame.top(), client.getWindow().getGuiScale()};
                });
        // One row over the line and one under it, so a line that moved by a pixel is found too. The
        // ring of the backdrop comes into the gap in the row after them.
        for (int row = LINE_Y - 1; row <= LINE_Y + 1; row++) {
            int plain = pixel(picture, place, PLAIN_X, row);
            for (int column : GAP_COLUMNS) {
                int found = pixel(picture, place, column, row);
                require(
                        !Pictures.differs(found, plain, Pictures.CHANGE),
                        name
                                + ": a line at x "
                                + column
                                + ", y "
                                + row
                                + " of the frame: "
                                + Integer.toHexString(found)
                                + " on "
                                + Integer.toHexString(plain));
            }
        }
    }

    /** Returns the colour at a place of the frame, in GUI pixels from its left top corner. */
    private static int pixel(BufferedImage picture, int[] place, int x, int y) {
        int scale = place[2];
        return picture.getRGB((place[0] + x) * scale, (place[1] + y) * scale) & 0xFF_FF_FF;
    }

    private static void checkLayout(
            Playtest.Frame frame, boolean advanced, ContrastLevel contrast) {
        var screen = Playtest.screen(frame.client());
        require(
                screen.width < WIDE_THRESHOLD && screen.width >= FRAME_WIDTH,
                "Expected a window in the narrow layout range");
        ScreenRectangle outer = drawnFrame(frame.state(), screen.topPos());
        require(
                outer.left() >= 0 && outer.right() <= screen.width,
                "The frame extends beyond the window");
        var widgets = Playtest.widgets(frame.client(), AbstractWidget.class);
        require(
                widgets.stream()
                                .filter(widget ->
                                        widget.getClass().getSimpleName().equals("TabButton"))
                                .count()
                        == 3,
                "A frame tab is missing");
        require(
                widgets.stream()
                        .anyMatch(widget ->
                                widget.getClass()
                                        .getSimpleName()
                                        .equals(advanced ? "GeneGrid" : "DonorRowWidget")),
                "The selected view has no grid or rows");
        checkWidgetBounds(widgets, outer, screen.width);
        var preview = EditPreviewClientGameTest.preview(frame);
        require(preview.entities().size() == 2, "The narrow preview lost a model");
        requireInside(outer, preview.bounds(), "preview picture");
        String track = contrast == ContrastLevel.HIGH ? "effect_track_high" : "effect_track";
        require(frame.count(track) == 6, "The narrow layout lost its six effect rows");
        require(
                frame.texts().stream()
                        .anyMatch(line ->
                                line.value().equals("Hatch risk")
                                        && line.colour() == contrast.dimText()),
                "The narrow layout lost the hatch risk label or its contrast");
    }

    private static void checkWidgetBounds(
            List<AbstractWidget> widgets, ScreenRectangle frame, int windowWidth) {
        var statusRoom = new ScreenRectangle(0, frame.top(), windowWidth, frame.height());
        for (var widget : widgets) {
            var box = widget.getRectangle();
            if (box.width() <= 0 || box.height() <= 0) {
                continue;
            }
            var allowed = widget instanceof StatusBarWidget ? statusRoom : frame;
            requireInside(allowed, box, widget.getClass().getSimpleName());
        }
    }

    private static ScreenRectangle drawnFrame(GuiRenderState state, int top) {
        List<BlitRenderState> halves = new ArrayList<>();
        state.forEachElement(
                element -> {
                    if (element instanceof BlitRenderState blit
                            && blit.y0() == top
                            && blit.y1() - blit.y0() == FRAME_HEIGHT) {
                        halves.add(blit);
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        halves.sort(Comparator.comparingInt(BlitRenderState::x0));
        require(halves.size() == 2, "The narrow frame must draw in two halves");
        var left = halves.getFirst();
        var right = halves.getLast();
        require(
                left.x1() == right.x0() && right.x1() - left.x0() == FRAME_WIDTH,
                "The frame halves must form a 320 px box");
        return new ScreenRectangle(left.x0(), top, FRAME_WIDTH, FRAME_HEIGHT);
    }

    private static void requireInside(ScreenRectangle frame, ScreenRectangle box, String name) {
        require(
                box != null
                        && box.left() >= frame.left()
                        && box.right() <= frame.right()
                        && box.top() >= frame.top()
                        && box.bottom() <= frame.bottom(),
                name + " extends outside the narrow frame: " + box);
    }
}
