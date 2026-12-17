package net.dumbcode.projectnublar.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The {@code colors} block of the server file ({@link NublarConfig#SERVER_FILE}): how the layers of
 * a clone get their colours, and how strongly a donor tints them (D924). The server sends the file
 * to each client, so the Edit tab's preview and the hatch read the same values. {@link
 * NublarConfig#colours()} gives the one instance.
 */
public final class ColourConfig {
    private final ModConfigSpec.DoubleValue donorTintStrength;
    private final ModConfigSpec.DoubleValue familyChance;
    private final ModConfigSpec.IntValue familyHueSpan;
    private final ModConfigSpec.IntValue lightnessStep;
    private final ModConfigSpec.DoubleValue minDifference;
    private final ModConfigSpec.IntValue maxDraws;

    /**
     * Defines the {@code colors} block in the server spec. The server holder of {@link
     * NublarConfig} calls it once.
     */
    ColourConfig(ModConfigSpec.Builder builder) {
        ColourGates gates = ColourGates.DEFAULTS;
        builder.push("colors");
        donorTintStrength =
                builder.comment(
                                "How far, 0 to 1, a donor at editing.donor_max_share or more",
                                "shifts each layer that the player did not color to the donor's",
                                "color. A lower share shifts it less; 0 is no tint. Tuned in",
                                "playtest.")
                        .defineInRange("donor_tint_strength", gates.donorTintStrength(), 0.0, 1.0);
        familyChance =
                builder.comment(
                                "The chance, 0 to 1, that a layer of a color family hatches in a",
                                "color that matches its lead layer.")
                        .defineInRange("family_chance", gates.familyChance(), 0.0, 1.0);
        familyHueSpan =
                builder.comment(
                                "How far in degrees, each way, the hue of a matching color can be",
                                "from the hue of the lead layer.")
                        .defineInRange("family_hue_span", gates.familyHueSpan(), 0, 180);
        lightnessStep =
                builder.comment(
                                "How far in lightness points (HSL), each way, a matching color can",
                                "be from the lead layer.")
                        .defineInRange("lightness_step", gates.lightnessStep(), 1, 50);
        minDifference =
                builder.comment(
                                "The least difference (delta E 2000) between the colors of two",
                                "layers of one animal, so that no two have the same shade.")
                        .defineInRange("min_difference", gates.minDifference(), 1.0, 10.0);
        maxDraws =
                builder.comment(
                                "How many times a clone draws the color of a layer, at most, to",
                                "reach min_difference. After that the game shifts the first color.")
                        .defineInRange("max_draws", gates.maxDraws(), 1, 64);
        builder.pop();
    }

    /**
     * Returns the values of the file as one immutable value, for the pure colour rules; {@link
     * ColourGates#DEFAULTS} while no server file is loaded. Make it once per rule run, not per
     * frame.
     */
    public ColourGates gates() {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return ColourGates.DEFAULTS;
        }
        return new ColourGates(
                familyChance.getAsDouble(),
                familyHueSpan.getAsInt(),
                lightnessStep.getAsInt(),
                minDifference.getAsDouble(),
                maxDraws.getAsInt(),
                donorTintStrength.getAsDouble());
    }
}
