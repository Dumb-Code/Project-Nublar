package net.dumbcode.projectnublar.gui.motion;

import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The contrast levels of machine screens (D313). Medium and high make dim text, borders, tracks and
 * lines brighter. Each level has fixed ARGB values (D309), taken from the contrast table {@code CT}
 * of the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <p>A sprite that changes with the contrast has one file per level: the standard file, and the
 * same name with {@code _medium} or {@code _high} at the end ({@link #sprite}). Faint icons, such
 * as the icon in an empty slot, are full-alpha sprites drawn with the {@link #faintIcon} colour.
 */
public enum ContrastLevel {
    /** The default level. */
    STANDARD("standard", "", 0xFF8FB3D1, 0xFF577694, 0xFF20384F, 0x99577694, 0x47FFFFFF),
    /** Brighter dim text, borders, tracks and lines. */
    MEDIUM("medium", "_medium", 0xFFB4CEE4, 0xFF7393B2, 0xFF2B4866, 0xCC7393B2, 0x66FFFFFF),
    /** The brightest dim text, borders, tracks and lines. */
    HIGH("high", "_high", 0xFFDCE9F5, 0xFFA3BDD6, 0xFF3A5D80, 0xF2A3BDD6, 0x8CFFFFFF);

    private final String configName;
    private final String spriteSuffix;
    private final int dimText;
    private final int border;
    private final int track;
    private final int line;
    private final int faintIcon;

    ContrastLevel(
            String configName,
            String spriteSuffix,
            int dimText,
            int border,
            int track,
            int line,
            int faintIcon) {
        this.configName = configName;
        this.spriteSuffix = spriteSuffix;
        this.dimText = dimText;
        this.border = border;
        this.track = track;
        this.line = line;
        this.faintIcon = faintIcon;
    }

    /**
     * Returns the level of a {@code screen.contrast} word of the client file. An unknown word or
     * null gives {@link #STANDARD}, the key's default.
     *
     * @param configName {@code standard}, {@code medium} or {@code high}
     */
    public static ContrastLevel fromConfigName(@Nullable String configName) {
        if (configName == null) {
            return STANDARD;
        }
        return switch (configName) {
            case "medium" -> MEDIUM;
            case "high" -> HIGH;
            default -> STANDARD;
        };
    }

    /** Returns the word of this level in the client file's {@code screen.contrast} key. */
    public String configName() {
        return this.configName;
    }

    /** Returns the ARGB colour of dim text, such as labels and hints. */
    public int dimText() {
        return this.dimText;
    }

    /** Returns the ARGB colour of borders. */
    public int border() {
        return this.border;
    }

    /** Returns the ARGB colour of the empty track of a bar. */
    public int track() {
        return this.track;
    }

    /** Returns the ARGB colour of divider lines. */
    public int line() {
        return this.line;
    }

    /**
     * Returns the ARGB colour to draw a faint icon with: white at 28 %, 40 % or 55 % alpha. Pass it
     * as the colour of {@code blitSprite}.
     */
    public int faintIcon() {
        return this.faintIcon;
    }

    /**
     * Returns the sprite of this level: the standard sprite itself, or its {@code _medium} or
     * {@code _high} file. This makes a new {@code Identifier} for medium and high, so resolve
     * sprites when the screen places its parts, not in each frame.
     *
     * @param standardSprite the sprite of the standard level
     */
    public Identifier sprite(Identifier standardSprite) {
        return this.spriteSuffix.isEmpty()
                ? standardSprite
                : standardSprite.withSuffix(this.spriteSuffix);
    }
}
