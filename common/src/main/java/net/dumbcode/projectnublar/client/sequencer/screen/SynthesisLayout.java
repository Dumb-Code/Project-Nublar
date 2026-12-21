package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.minecraft.client.gui.navigation.ScreenRectangle;

/**
 * The Synthesis tab in GUI pixels from the frame's top left corner (D915 and D934).
 *
 * @param narrow true for the 320 px frame
 */
record SynthesisLayout(boolean narrow) {
    static final int ITEM_INSET = 1;
    static final int EMBRYO_SIZE = 128;
    static final float EMBRYO_CENTRE_X = 64.5F;
    static final float EMBRYO_CENTRE_Y = 63.5F;
    static final int STRIP_U = 111;
    static final int RIGHT_U = STRIP_U + EMBRYO_SIZE;
    static final int STRIP_BOTTOM_V = 164;
    static final int WELL_U = 48;
    static final int WELL_V = 36;
    static final int ARROW_U = 351;
    static final int ARROW_V = 136;
    static final int TEXTURE_WIDTH = 479;
    static final int TEXTURE_HEIGHT = SequencerFrameLayout.HEIGHT;
    static final int BEGIN_HEIGHT = 12;
    static final int BEGIN_TEXT_WIDTH = 46;
    static final int BEGIN_TEXT_INSET = 2;
    static final int TICK_HEIGHT = 12;
    static final int TICK_RISE = 2;
    static final int TEXT_HEIGHT = 9;

    /** The least room between a tank's name and its amount on the same line. */
    static final int NAME_GAP = 4;

    private static final int WELL_SIZE = 18;
    private static final int TRACK_HEIGHT = 10;
    private static final int STATUS_LEFT = 6;
    private static final int STATUS_TOP = 20;
    private static final int CHIP_ROOM = 18;
    private static final int GAP = 2;
    private static final int RISK_RIGHT = 343;

    enum Tank {
        WATER,
        SUGAR,
        BONE_MATTER,
        PLANT_MATTER
    }

    private static boolean right(Tank tank) {
        return tank == Tank.BONE_MATTER || tank == Tank.PLANT_MATTER;
    }

    private static int row(Tank tank) {
        return tank == Tank.SUGAR || tank == Tank.PLANT_MATTER ? 70 : 0;
    }

    private int fillWidth() {
        return this.narrow ? 84 : 96;
    }

    ScreenRectangle track(Tank tank) {
        int x = right(tank) ? (this.narrow ? 226 : 244) : 8;
        return new ScreenRectangle(x, 67 + row(tank), fillWidth() + 2, TRACK_HEIGHT);
    }

    ScreenRectangle fill(Tank tank) {
        ScreenRectangle track = track(tank);
        return new ScreenRectangle(
                track.left() + 1, track.top() + 1, fillWidth(), TRACK_HEIGHT - 2);
    }

    ScreenRectangle well(Tank tank) {
        ScreenRectangle track = track(tank);
        return well(track.left() + (track.width() - WELL_SIZE) / 2, 36 + row(tank));
    }

    private static ScreenRectangle well(int left, int top) {
        return new ScreenRectangle(left, top, WELL_SIZE, WELL_SIZE);
    }

    int nameTop(Tank tank) {
        return 57 + row(tank);
    }

    /** The Upgrades box leaves no room under Sugar. Fit both names on the left instead. */
    boolean amountBelow(Tank tank, int nameWidth, int widestAmount) {
        return right(tank) && nameWidth + NAME_GAP + widestAmount > fillWidth();
    }

    int amountRight(Tank tank) {
        return track(tank).right();
    }

    int amountTop(Tank tank, boolean below) {
        return below ? 80 + row(tank) : nameTop(tank);
    }

    int stripX() {
        return this.narrow ? 95 : STRIP_U;
    }

    ScreenRectangle embryo() {
        return new ScreenRectangle(stripX(), 36, EMBRYO_SIZE, EMBRYO_SIZE);
    }

    int centreX() {
        return stripX() + EMBRYO_SIZE / 2;
    }

    ScreenRectangle motionArea() {
        int width =
                this.narrow ? SequencerFrameLayout.NARROW_WIDTH : SequencerFrameLayout.WIDE_WIDTH;
        return new ScreenRectangle(4, 21, width - 8, 183 - 21);
    }

    ScreenRectangle status() {
        return new ScreenRectangle(
                STATUS_LEFT, STATUS_TOP, begin().left() - GAP - STATUS_LEFT, StatusChip.HEIGHT);
    }

    int statusTextWidth() {
        return status().width() - CHIP_ROOM;
    }

    ScreenRectangle begin() {
        return new ScreenRectangle(this.narrow ? 132 : 140, 20, 70, BEGIN_HEIGHT);
    }

    int riskRight() {
        return this.narrow ? 312 : RISK_RIGHT;
    }

    /** SummaryLine draws at the wide frame's right edge in both frames. */
    int riskOffset() {
        return riskRight() - RISK_RIGHT;
    }

    int riskTop() {
        return 22;
    }

    ScreenRectangle input() {
        return well(stripX() + 17, 168);
    }

    ScreenRectangle output() {
        return well(stripX() + 93, 168);
    }

    ScreenRectangle arrow() {
        return new ScreenRectangle(stripX() + 48, 171, 33, 11);
    }

    int countdownCentreX() {
        return centreX() + 1;
    }

    int countdownTop() {
        return 187;
    }

    ScreenRectangle upgrades() {
        return new ScreenRectangle(8, 155, 98, 24);
    }

    ScreenRectangle upgradesText() {
        return new ScreenRectangle(13, 163, chipWell().left() - GAP - 13, TEXT_HEIGHT);
    }

    ScreenRectangle chipWell() {
        return well(64, 158);
    }

    ScreenRectangle tankWell() {
        return well(85, 158);
    }

    int messageTop() {
        return 136;
    }
}
