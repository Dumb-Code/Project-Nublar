package net.dumbcode.projectnublar.client.processor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import org.jetbrains.annotations.Nullable;

/** The two-line translation and its displayed value for one upgrade slot. */
record ProcessorUpgradeText(String key, @Nullable String amount) {
    private static final String KEY = ProcessorWidgetLooks.KEY + "tooltip.";
    private static final int MB_PER_BUCKET = 1000;
    private static final BigDecimal TICKS_PER_MINUTE = BigDecimal.valueOf(20 * 60);
    private static final BigDecimal MIN_DISPLAY_MINUTES = BigDecimal.valueOf(1, 1);

    /**
     * Returns the tooltip text for a Processor upgrade slot.
     *
     * @throws IllegalArgumentException if the Processor has no slot for this kind
     */
    static ProcessorUpgradeText forTier(UpgradeKind kind, int tier, int setting) {
        return switch (kind) {
            case TANK ->
                    tier == 0
                            ? new ProcessorUpgradeText(KEY + "tank.empty", null)
                            : new ProcessorUpgradeText(
                                    KEY + "tank.installed",
                                    Integer.toString(setting / MB_PER_BUCKET));
            case CHIP ->
                    tier == 0
                            ? new ProcessorUpgradeText(KEY + "chip.empty", null)
                            : new ProcessorUpgradeText(
                                    KEY + "chip.installed",
                                    BigDecimal.valueOf(setting)
                                            .divide(TICKS_PER_MINUTE, 1, RoundingMode.HALF_UP)
                                            .max(MIN_DISPLAY_MINUTES)
                                            .stripTrailingZeros()
                                            .toPlainString());
            case LEVELING_SENSOR, BULB, CONTAINER ->
                    throw new IllegalArgumentException("The Processor has no slot for " + kind);
        };
    }
}
