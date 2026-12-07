package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.client.gui.narration.ScreenNarrationCollector;
import org.junit.jupiter.api.Test;

class WaterGaugeWidgetTest {
    @Test
    void theTankReadingIsNarratedOnlyOnce() {
        WaterGaugeWidget gauge = new WaterGaugeWidget(21, 60);
        gauge.update(500, 2000, 250, 0.5F, 0);
        ScreenNarrationCollector narration = new ScreenNarrationCollector();
        narration.update(gauge::updateNarration);
        assertEquals(gauge.getMessage().getString(), narration.collectNarrationText(false));
    }
}
