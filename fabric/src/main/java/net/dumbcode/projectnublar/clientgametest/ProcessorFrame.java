package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.client.processor.ProcessorScreen;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Panel;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus.Kind;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.ColoredRectangleRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The draw commands of one frame of the open Processor screen, with the mouse where it is. Every
 * place is in GUI pixels from the panel's top-left corner, as the plan and the approved mock-up
 * give them. Client thread only.
 */
final class ProcessorFrame {
    private static final int OPAQUE_WHITE = 0xFFFFFFFF;
    private static final int WATER_COLOUR = 0xFF3F76E4;
    private static final int CHIP_TEXT_Y = 5;
    private static final int MESSAGE_TEXT_Y = 130;
    private static final int SLOT_GLOW_CLEARANCE = 4;
    private static final int SLOT_GLOW_SIZE = 24;
    private static final int GAUGE_X = 21;
    private static final int GAUGE_BOTTOM = 106;
    private static final int ARROW_X = 82;
    private static final int ARROW_Y = 40;
    private static final int ARROW_WIDTH = 11;
    private static final int ALPHA_SHIFT = 24;
    private static final Set<String> LABELS = Set.of("Filter", "Water", "Test tube", "Fossil");
    private static final List<String> CHIP_LOOKS =
            List.of("chip_warn", "chip_run", "chip_ok", "chip_fault");

    private final Minecraft client;
    private final ProcessorScreen screen;
    private final GuiRenderState state;
    private final List<DrawnText> texts;
    private final int left;
    private final int top;

    /** Draws the open Processor screen once, apart from the window. */
    ProcessorFrame(Minecraft client) {
        this(client, screen(client));
    }

    ProcessorFrame(Minecraft client, ProcessorScreen screen) {
        this.client = client;
        this.screen = screen;
        var corner = Panel.PROCESSOR.corner(screen);
        this.left = corner.x();
        this.top = corner.y();
        var window = client.getWindow();
        this.state =
                GuiProbe.screen(
                        client,
                        this.screen,
                        (int) client.mouseHandler.getScaledXPos(window),
                        (int) client.mouseHandler.getScaledYPos(window));
        this.texts = GuiProbe.text(this.state);
    }

    /** Returns the open Processor screen. */
    static ProcessorScreen screen(Minecraft client) {
        require(
                client.gui.screen() instanceof ProcessorScreen,
                "Expected the Fossil Processor screen, found " + client.gui.screen());
        return (ProcessorScreen) client.gui.screen();
    }

    ProcessorMenu menu() {
        return this.screen.getMenu();
    }

    /**
     * Returns the status that the rule gives for the slots, the water and the issues of the client
     * menu.
     */
    Kind status() {
        ProcessorMenu menu = menu();
        boolean dnaTube = false;
        int end = ProcessorBlockEntity.OUTPUT_SLOT_START + ProcessorBlockEntity.OUTPUT_SLOT_COUNT;
        for (int slot = ProcessorBlockEntity.OUTPUT_SLOT_START; slot < end; slot++) {
            dnaTube |= menu.getSlot(slot).getItem().has(DataComponentInit.DNA_DATA.get());
        }
        return ProcessorStatus.of(
                menu.getSlot(ProcessorBlockEntity.SLOT_FILTER).hasItem(),
                menu.waterMb() >= menu.waterPerRunMb(),
                menu.getSlot(ProcessorBlockEntity.SLOT_TEST_TUBE).hasItem(),
                menu.getSlot(ProcessorBlockEntity.SLOT_INPUT).hasItem(),
                dnaTube,
                menu.data(MachineMenu.DATA_ISSUES));
    }

    /** Returns whether a text of the frame has these words in it. */
    boolean mentions(String words) {
        return this.texts.stream().anyMatch(drawn -> drawn.value().contains(words));
    }

    private boolean shows(String text) {
        return this.texts.stream().anyMatch(drawn -> drawn.value().equals(text));
    }

    /** Requires a panel with no machine name and no inventory label. */
    void requireNoTitle() {
        require(
                !shows("Fossil Processor") && !shows("Inventory"),
                "The panel draws a title or an inventory label");
    }

    /** Returns the one status chip of the frame. A cross-fade would draw two texts or frames. */
    Chip chip() {
        List<DrawnText> found =
                this.texts.stream().filter(text -> text.y() - this.top == CHIP_TEXT_Y).toList();
        List<String> looks = CHIP_LOOKS.stream().filter(look -> !sprites(look).isEmpty()).toList();
        require(
                found.size() == 1 && looks.size() == 1,
                "Expected one status chip, found the texts " + found + " on the frames " + looks);
        DrawnText text = found.getFirst();
        List<BlitRenderState> frame = sprites(looks.getFirst());
        return new Chip(
                text.value(),
                looks.getFirst(),
                !sprites("icon_run_ring").isEmpty(),
                text.x() - this.left,
                frame.stream().mapToInt(BlitRenderState::x1).max().orElseThrow() - this.left,
                frame.stream().mapToInt(BlitRenderState::y0).min().orElseThrow() - this.top,
                text.colour() == OPAQUE_WHITE
                        && frame.stream().allMatch(piece -> piece.color() == OPAQUE_WHITE));
    }

    /** Requires exactly one slot glow on the panel: this sprite, around the slot at this place. */
    void requireOnlyGlow(String sprite, int slotX, int slotY) {
        List<BlitRenderState> glows = slotGlows();
        require(
                glows.size() == 1 && sprites(sprite).size() == 1,
                "Expected one slot glow, " + sprite + ", found " + glows.size() + " glows");
        BlitRenderState glow = glows.getFirst();
        int x = glow.x0() - this.left + SLOT_GLOW_CLEARANCE;
        int y = glow.y0() - this.top + SLOT_GLOW_CLEARANCE;
        require(
                x == slotX
                        && y == slotY
                        && glow.x1() - glow.x0() == SLOT_GLOW_SIZE
                        && glow.y1() - glow.y0() == SLOT_GLOW_SIZE
                        && glow.color() >>> ALPHA_SHIFT > 0,
                "The glow is around the slot at "
                        + x
                        + ", "
                        + y
                        + ", not at "
                        + slotX
                        + ", "
                        + slotY);
    }

    void requireNoSlotGlow() {
        require(slotGlows().isEmpty(), "A slot glows while no input is needed");
    }

    private List<BlitRenderState> slotGlows() {
        List<BlitRenderState> glows = new ArrayList<>(sprites("glow_slot_warn"));
        glows.addAll(sprites("glow_slot_ok"));
        return glows;
    }

    /** Requires exactly one input label on the panel, at this place. */
    void requireOnlyLabel(Label label) {
        List<DrawnText> labels = labels();
        int x = label.centred() ? label.x() - this.client.font.width(label.text()) / 2 : label.x();
        require(
                labels.size() == 1
                        && labels.getFirst().value().equals(label.text())
                        && labels.getFirst().x() - this.left == x
                        && labels.getFirst().y() - this.top == label.y(),
                "Expected only the label " + label + ", found " + labels);
    }

    void requireNoLabel() {
        require(labels().isEmpty(), "An input label shows while no input is needed: " + labels());
    }

    private List<DrawnText> labels() {
        return this.texts.stream().filter(text -> LABELS.contains(text.value())).toList();
    }

    /** Returns whether the faint fossil icon shows in the fossil slot. */
    boolean showsFossilIcon() {
        return !sprites("slot_fossil").isEmpty();
    }

    /** Returns the height of the water in the gauge in GUI pixels, 0 to 46. */
    int waterRows() {
        int[] rows = {0};
        this.state.forEachElement(
                element -> {
                    if (element instanceof ColoredRectangleRenderState water
                            && water.col1() == WATER_COLOUR
                            && Math.min(water.x0(), water.x1()) - this.left == GAUGE_X
                            && Math.max(water.y0(), water.y1()) - this.top == GAUGE_BOTTOM) {
                        rows[0] = Math.abs(water.y0() - water.y1());
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        return rows[0];
    }

    /** Returns whether the one-run notch of the gauge is amber; it is light grey otherwise. */
    boolean hasAmberNotch() {
        boolean amber = !sprites("gauge_notch_low").isEmpty();
        require(amber == sprites("gauge_notch").isEmpty(), "Expected one notch on the gauge");
        return amber;
    }

    /** Returns the filled height of the progress arrow in GUI pixels, 0 to 19. */
    int arrowRows() {
        int[] rows = {0};
        this.state.forEachElement(
                element -> {
                    if (element instanceof BlitRenderState blit
                            && blit.x0() - this.left == ARROW_X
                            && blit.y0() - this.top == ARROW_Y
                            && blit.x1() - blit.x0() == ARROW_WIDTH) {
                        rows[0] = blit.y1() - blit.y0();
                    }
                },
                GuiRenderState.TraverseRange.ALL);
        return rows[0];
    }

    boolean arrowGlows() {
        return !sprites("glow_arrow").isEmpty();
    }

    /** Requires a machine at rest after its run: no glow or fill on the arrow, and no fault tab. */
    void requireAtRest() {
        require(
                !arrowGlows() && arrowRows() == 0,
                "The arrow glows or has " + arrowRows() + " filled rows after the run");
        requireNoFaultTab();
    }

    /** Returns the event message at its resting place. Needs reduced motion: no slide. */
    Optional<String> message() {
        List<DrawnText> found = this.texts.stream().filter(this::isMessageText).toList();
        require(found.size() <= 1, "More than one event message shows: " + found);
        require(
                found.isEmpty() == sprites("message").isEmpty(),
                "The event message and its frame do not show together");
        return found.stream().map(DrawnText::value).findFirst();
    }

    /** Returns true when both the event message text and its frame are absent. */
    boolean hasNoMessage() {
        return this.texts.stream().noneMatch(this::isMessageText) && sprites("message").isEmpty();
    }

    private boolean isMessageText(DrawnText text) {
        return text.y() - this.top == MESSAGE_TEXT_Y;
    }

    /** Requires the event message with the coloured bar of its kind, inside the panel's width. */
    void requireMessage(String text, String bar) {
        Optional<String> shown = message();
        require(
                shown.filter(text::equals).isPresent(),
                "Expected the message \"" + text + "\", found " + shown);
        require(!sprites(bar).isEmpty(), "The message lacks its bar " + bar);
        require(
                sprites("message").stream()
                        .allMatch(piece ->
                                piece.x0() >= this.left
                                        && piece.x1() <= this.left + Panel.PROCESSOR.width()),
                "The message is wider than the panel");
    }

    /**
     * Returns the lines that this frame draws and the other one does not, from top to bottom: the
     * tooltip at this frame's mouse, when the other frame has its mouse off the panel.
     */
    List<String> linesNotIn(ProcessorFrame other) {
        List<DrawnText> added = new ArrayList<>(this.texts);
        added.removeAll(other.texts);
        return added.stream()
                .sorted(Comparator.comparingInt(DrawnText::y))
                .map(DrawnText::value)
                .toList();
    }

    /** Requires this frame's tooltip in the Nublar hover frame, not in the vanilla one. */
    void requireHoverFrame(String what) {
        MachineScreenClientGameTest.requireHoverFrame(this.client, this.state, what);
    }

    /** Requires that nothing lies right of the panel: a fault shows no tab there (D531). */
    void requireNoFaultTab() {
        GuiProbe.requireNothingRightOf(
                this.screen, this.state, this.left + Panel.PROCESSOR.width());
    }

    /** Requires the visible icon sprite of the current chip. */
    void requireChipIcon(String icon) {
        require(!sprites(icon).isEmpty(), "The status chip is missing its " + icon + " icon");
    }

    /** Requires the screen's narration to name this text, such as the chip's fault. */
    void requireNarration(String text) {
        String narration = GuiProbe.narration(this.screen);
        require(
                narration.contains(text),
                "The narration \"" + narration + "\" does not name \"" + text + "\"");
    }

    private List<BlitRenderState> sprites(String name) {
        return GuiProbe.blits(this.client, this.state, Constants.modLoc("processor/" + name));
    }

    /**
     * The status chip of a frame.
     *
     * @param text the chip's text
     * @param look the name of its frame sprite
     * @param ring whether its icon is the run ring
     * @param textX the left edge of the text
     * @param right the right edge of the frame
     * @param top the top edge of the frame
     * @param solid whether the text and the frame are drawn at full opacity
     */
    record Chip(
            String text, String look, boolean ring, int textX, int right, int top, boolean solid) {}

    /**
     * The amber label of the input that is needed next.
     *
     * @param text the label
     * @param x its left edge, or its middle when it is centred
     * @param y its top edge
     * @param centred whether {@code x} is its middle
     */
    record Label(String text, int x, int y, boolean centred) {}
}
