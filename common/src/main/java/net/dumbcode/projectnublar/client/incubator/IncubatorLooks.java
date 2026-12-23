package net.dumbcode.projectnublar.client.incubator;

import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * The files of the Incubator's lights by its lamp tier and its body dye, and the colours of its
 * dyed glass. On a light blue body the screen is royal blue, so that it stands out.
 */
final class IncubatorLooks {
    /** The colour that draws no pass. */
    private static final int NO_TINT = 0;

    /** The closest to the approved picture over the 16 dyes. The other machines have 77. */
    private static final int GLASS_ALPHA = 115;

    private static final int GLINT_ALPHA = 105;

    /** The share of white in a glint, which keeps it lighter than the dyed glass around it. */
    private static final double GLINT_WHITE = 0.94;

    private static final List<Identifier> GLOWS = glows("");
    private static final List<Identifier> ROYAL_BLUE_GLOWS = glows("_royal_blue");
    private static final List<Identifier> LIT_SHADE = List.of(file("shade_royal_blue"));
    private static final List<Identifier> DARK_SHADE = List.of(file("shade_royal_blue_dark"));

    private IncubatorLooks() {
        throw new AssertionError("No instances");
    }

    /** Returns one of the Incubator's block textures. */
    static Identifier file(String name) {
        return Constants.modLoc("textures/block/incubator_" + name + ".png");
    }

    /** Returns the glow files of the lamp tiers, from the base lamp to the hot bulb. */
    private static List<Identifier> glows(String suffix) {
        return Stream.of("base", "warm", "warmer", "hot")
                .map(lamp -> file("glow_" + lamp + suffix))
                .toList();
    }

    /** Returns whether the screen would blend into a body of this colour. */
    static boolean hasRoyalBlueScreen(@Nullable DyeColor bodyDye) {
        return bodyDye == DyeColor.LIGHT_BLUE;
    }

    /**
     * Returns the glow of the lamp in the colour of its bulb, with the glow of the screen.
     *
     * @param lampTier the tier of the bulb, 0 for the base lamp to 3 for the hot bulb
     */
    static Identifier glowMask(int lampTier, @Nullable DyeColor bodyDye) {
        return (hasRoyalBlueScreen(bodyDye) ? ROYAL_BLUE_GLOWS : GLOWS).get(lampTier);
    }

    /** Returns the constant list of files that change the colour of the screen. */
    static List<Identifier> overlays(@Nullable DyeColor bodyDye, boolean dark) {
        if (!hasRoyalBlueScreen(bodyDye)) {
            return List.of();
        }
        return dark ? DARK_SHADE : LIT_SHADE;
    }

    /** Returns the see-through colour of the dome, or zero for no dye. */
    static int glassColour(@Nullable DyeColor glassDye) {
        return glassDye == null
                ? NO_TINT
                : ARGB.color(GLASS_ALPHA, glassDye.getTextureDiffuseColor());
    }

    /** Returns the colour of the glints on the dyed dome, or zero for no dye. */
    static int glintColour(@Nullable DyeColor glassDye) {
        if (glassDye == null) {
            return NO_TINT;
        }
        int dye = glassDye.getTextureDiffuseColor();
        return ARGB.color(
                GLINT_ALPHA,
                whitened(ARGB.red(dye)),
                whitened(ARGB.green(dye)),
                whitened(ARGB.blue(dye)));
    }

    private static int whitened(int channel) {
        return (int) Math.round(channel + (255 - channel) * GLINT_WHITE);
    }
}
