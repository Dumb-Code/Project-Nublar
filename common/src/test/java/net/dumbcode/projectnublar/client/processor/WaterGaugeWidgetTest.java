package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class WaterGaugeWidgetTest {
    @Test
    void theTankReadingIsNarratedOnlyOnce() {
        WaterGaugeWidget gauge = new WaterGaugeWidget(21, 60);
        gauge.update(500, 2000, 250, 0.5F, 0);
        gauge.setFocused(true);
        ScreenNarrationCollector narration = new ScreenNarrationCollector();
        narration.update(gauge::updateNarration);
        assertEquals(gauge.getMessage().getString(), narration.collectNarrationText(false));
    }

    @Test
    void theGaugeHasNoVanillaTooltipEvenWithKeyboardFocus() throws ReflectiveOperationException {
        WaterGaugeWidget gauge = new WaterGaugeWidget(21, 60);
        gauge.setFocused(true);
        gauge.update(500, 2000, 250, 0.5F, 0);
        // 26.2 exposes a tooltip setter on AbstractWidget but only the holder has a getter.
        var tooltipField = AbstractWidget.class.getDeclaredField("tooltip");
        tooltipField.setAccessible(true);
        assertNull(((WidgetTooltipHolder) tooltipField.get(gauge)).get());
    }

    @Test
    void theReadingIsReusedUntilTheRealAmountOrCapacityChanges() {
        WaterGaugeWidget gauge = new WaterGaugeWidget(21, 60);
        gauge.update(500, 2000, 250, 0, 0);
        Component first = gauge.getMessage();
        assertEquals(Component.translatable("gui.projectnublar.processor.water", 500, 2000), first);
        gauge.update(500, 2000, 250, 0.5F, 1);
        assertSame(first, gauge.getMessage());
        gauge.update(750, 2000, 250, 0.5F, 2);
        Component filled = gauge.getMessage();
        assertNotSame(first, filled);
        assertEquals(
                Component.translatable("gui.projectnublar.processor.water", 750, 2000), filled);
        gauge.update(750, 3000, 250, 0.5F, 3);
        assertNotSame(filled, gauge.getMessage());
        assertEquals(
                Component.translatable("gui.projectnublar.processor.water", 750, 3000),
                gauge.getMessage());
    }
}
