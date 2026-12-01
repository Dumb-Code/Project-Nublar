package net.dumbcode.projectnublar.api.fossil;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * How well a fossil is preserved. It is the {@code quality} block state of a fossil ore and it
 * sets the DNA yield of the mined fossil.
 *
 * <p>Each quality has its own overlay folder. Poor shows the Common bone broken in two
 * unless an artist supplies a replacement.
 */
public enum Quality implements StringRepresentable {
    FRAGMENTED("fragmented", 1, ChatFormatting.GRAY, "fragmented"),
    POOR("poor", 2, ChatFormatting.WHITE, "poor"),
    COMMON("common", 3, ChatFormatting.GREEN, "fossilized"),
    PRISTINE("pristine", 4, ChatFormatting.DARK_PURPLE, "fresh");

    static final List<Quality> BY_RANK = List.of(values());

    private final String name;
    private final int value;
    private final ChatFormatting color;
    private final String artFolder;

    Quality(String name, int value, ChatFormatting color, String artFolder) {
        this.name = name;
        this.value = value;
        this.color = color;
        this.artFolder = artFolder;
    }

    /** Returns the saved quality name. */
    public String getName() {
        return name;
    }

    /** Returns the quality's rank from Fragmented to Pristine. */
    public int getValue() {
        return value;
    }

    /** Returns the next higher tier, with Pristine as the ceiling. */
    public Quality up() {
        return this == PRISTINE ? this : BY_RANK.get(value);
    }

    /** Returns the next lower tier, with Fragmented as the floor. */
    public Quality down() {
        return this == FRAGMENTED ? this : BY_RANK.get(value - 2);
    }

    /** Returns the text colour used for this quality. */
    public ChatFormatting getColor() {
        return color;
    }

    /** The overlay texture folder of this quality. */
    public String artFolder() {
        return artFolder;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The quality with this name, or null (old saves can hold the removed {@code none}). */
    public static @Nullable Quality byName(String name) {
        for (Quality quality : values()) {
            if (quality.name.equals(name)) {
                return quality;
            }
        }
        return null;
    }
}
