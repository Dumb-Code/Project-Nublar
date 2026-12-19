package net.dumbcode.projectnublar.config;

import java.util.Objects;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The {@code colors} block of the server file ({@link NublarConfig#SERVER_FILE}): how the layers of
 * a clone get their colours, and how strongly a donor tints them (D924). The server sends the file
 * to each client, so the Edit tab's preview and the hatch read the same values. {@link
 * NublarConfig#colours()} gives the one instance.
 *
 * <p>Three values decide whether a species can give each layer its own shade: the {@link Shades}.
 * The game does not read them from the file at once: {@code ColourConfigCheck} of the species data
 * first tests them, then publishes the ones to use ({@link #useShades}), which are the defaults
 * when one of the mod's own species cannot do it with the values of the file. Until then the ones
 * before stay in use, so no hatch reads an untested value.
 *
 * <p>Thread-safe: the server thread or the file watcher's thread publishes the shade values in one
 * write of an immutable record, and the server thread and, in single player, the client thread read
 * them.
 */
public final class ColourConfig {
    private final ModConfigSpec.DoubleValue donorTintStrength;
    private final ModConfigSpec.DoubleValue familyChance;
    private final ModConfigSpec.IntValue familyHueSpan;
    private final ModConfigSpec.IntValue lightnessStep;
    private final ModConfigSpec.DoubleValue minDifference;
    private final ModConfigSpec.IntValue maxDraws;
    private volatile Shades shades = Shades.DEFAULTS;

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
     * Returns the values that the game uses as one immutable value, for the pure colour rules: the
     * published shade values ({@link #useShades}) and the other values of the file; {@link
     * ColourGates#DEFAULTS} while no server file is loaded. Make it once per rule run, not per
     * frame.
     */
    public ColourGates gates() {
        ColourGates configured = configured();
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return configured;
        }
        Shades used = shades;
        return new ColourGates(
                configured.familyChance(),
                used.familyHueSpan(),
                used.lightnessStep(),
                used.minDifference(),
                configured.maxDraws(),
                configured.donorTintStrength());
    }

    /**
     * Publishes the shade values that {@link #gates} gives from now on. Only {@code
     * ColourConfigCheck} of the species data calls it, after its test of the file's values.
     *
     * @param used the tested values
     * @throws NullPointerException if {@code used} is null
     */
    public void useShades(Shades used) {
        shades = Objects.requireNonNull(used, "used");
    }

    /**
     * Returns the values of the config file itself, tested or not; {@link ColourGates#DEFAULTS}
     * while no server file is loaded. Only the check of these values reads them; every colour rule
     * reads {@link #gates}.
     */
    public ColourGates configured() {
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

    /**
     * The values that decide whether a species can give each colour layer its own shade. Immutable.
     *
     * @param minDifference {@link ColourGates#minDifference()}
     * @param familyHueSpan {@link ColourGates#familyHueSpan()}
     * @param lightnessStep {@link ColourGates#lightnessStep()}
     */
    public record Shades(double minDifference, int familyHueSpan, int lightnessStep) {
        /** The shade values of {@link ColourGates#DEFAULTS}. */
        public static final Shades DEFAULTS = of(ColourGates.DEFAULTS);

        /** Returns the shade values of a whole {@code colors} block. */
        public static Shades of(ColourGates gates) {
            return new Shades(gates.minDifference(), gates.familyHueSpan(), gates.lightnessStep());
        }
    }
}
