package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/**
 * The status sprites that every machine shares (G1, G4, G6, G7): the status bar at the left of a
 * machine screen, the power icons, the frame and bars of the status panel above a machine, and
 * the hover box frame. {@code tools/gui-sprites/make_status_sprites.py} draws them into
 * {@code textures/gui/sprites/machine/}.
 *
 * <p>A screen draws the sprite ids with {@code blitSprite}. The status display draws in the world,
 * where the GUI sprite atlas is not bound, so it binds the {@code _TEXTURE} files directly. The
 * size constants equal the source images and their {@code .png.mcmeta} files
 * ({@code MachineSpriteFilesTest} checks that).
 *
 * <p>{@code client.screen.GeneratorScreen} names the three status bar ids again, because its
 * package may not use this one (a package cycle). A change of these ids changes that copy too.
 */
public final class MachineSprites {

    private static final String FOLDER = "machine/";

    /** The grey strip outside the left edge of a machine screen, nine-sliced to its height. */
    public static final Identifier STATUS_BAR = sprite("status_bar");
    /** The green of the stored energy in the status bar track; tiles. */
    public static final Identifier STATUS_BAR_FILL = sprite("status_bar_fill");
    /** The red tick at the top of the status bar track while the machine runs. */
    public static final Identifier STATUS_BAR_TICK = sprite("status_bar_tick");
    /** The power icon of a machine with power. */
    public static final Identifier POWER_ON = sprite("power_on");
    /** The power icon of a machine without power: the same bolt with a slash through it. */
    public static final Identifier POWER_OFF = sprite("power_off");
    /** The frame of the status panel above a machine, nine-sliced to its content. */
    public static final Identifier STATUS_PANEL = sprite("status_panel");
    /** The track of a progress bar on the status panel, nine-sliced to the bar length. */
    public static final Identifier PANEL_BAR_TRACK = sprite("panel_bar_track");
    /** The fill of a progress bar on the status panel; tiles. */
    public static final Identifier PANEL_BAR_FILL = sprite("panel_bar_fill");
    /** The frame of the hover box, nine-sliced to its text. */
    public static final Identifier HOVER_BOX = sprite("hover_box");

    /** The texture file of {@link #STATUS_PANEL}, for drawing in the world. */
    public static final Identifier STATUS_PANEL_TEXTURE = texture("status_panel");
    /** The texture file of {@link #PANEL_BAR_TRACK}, for drawing in the world. */
    public static final Identifier PANEL_BAR_TRACK_TEXTURE = texture("panel_bar_track");
    /** The texture file of {@link #PANEL_BAR_FILL}, for drawing in the world. */
    public static final Identifier PANEL_BAR_FILL_TEXTURE = texture("panel_bar_fill");
    /** The texture file of {@link #POWER_ON}, for drawing in the world. */
    public static final Identifier POWER_ON_TEXTURE = texture("power_on");
    /** The texture file of {@link #POWER_OFF}, for drawing in the world. */
    public static final Identifier POWER_OFF_TEXTURE = texture("power_off");

    /** Width of the status bar in GUI pixels. */
    public static final int STATUS_BAR_WIDTH = 8;
    /**
     * Distance in GUI pixels from the status bar's left, top and bottom edges to its dark track,
     * where the fill and the tick go. It is also the bar's top and bottom nine-slice border.
     */
    public static final int STATUS_BAR_TRACK_INSET = 3;
    /** Nine-slice border of the status panel frame, in source pixels. */
    public static final int PANEL_BORDER = 4;
    /** Width and height of the status panel frame image, in pixels. */
    public static final int PANEL_SOURCE_SIZE = 16;
    /** Nine-slice border of the status panel's bar track, in source pixels. */
    public static final int PANEL_BAR_TRACK_BORDER = 1;
    /** Width of the status panel's bar track image, in pixels. */
    public static final int PANEL_BAR_TRACK_SOURCE_WIDTH = 8;
    /** Height of the status panel's bar track and bar fill images, in pixels: the bar height. */
    public static final int PANEL_BAR_HEIGHT = 3;
    /** Nine-slice border of the hover box frame, in GUI pixels; also the text padding. */
    public static final int HOVER_BORDER = 4;
    /** Width and height of each power icon, in pixels. */
    public static final int POWER_ICON_SIZE = 8;

    private MachineSprites() {
        throw new AssertionError("No instances");
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc(FOLDER + name);
    }

    private static Identifier texture(String name) {
        return Constants.modLoc("textures/gui/sprites/" + FOLDER + name + ".png");
    }
}
