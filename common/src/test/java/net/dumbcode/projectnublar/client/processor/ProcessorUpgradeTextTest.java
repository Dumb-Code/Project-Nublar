package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntUnaryOperator;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class ProcessorUpgradeTextTest {
    private static final String KEY = "gui.projectnublar.processor.tooltip.";

    @Test
    void emptySlotsExplainTheirPurposeWithoutReadingATierSetting() {
        TestBootstrap.ensure();
        IntUnaryOperator unexpected = tier -> fail("Empty slot requested tier " + tier);
        assertEquals(
                Component.translatable(KEY + "tank.empty"),
                new ProcessorScreen.UpgradeTooltip(UpgradeKind.TANK, unexpected)
                        .text(ItemStack.EMPTY));
        assertEquals(
                Component.translatable(KEY + "chip.empty"),
                new ProcessorScreen.UpgradeTooltip(UpgradeKind.CHIP, unexpected)
                        .text(ItemStack.EMPTY));
    }

    @Test
    void tanksUseTheirOwnConfiguredCapacityInBuckets() {
        assertEquals(
                new ProcessorUpgradeText(KEY + "tank.installed", "3"),
                ProcessorUpgradeText.forTier(UpgradeKind.TANK, 1, 3000));
        assertEquals(
                new ProcessorUpgradeText(KEY + "tank.installed", "7"),
                ProcessorUpgradeText.forTier(UpgradeKind.TANK, 2, 7000));
    }

    @Test
    void chipsUseTheirOwnRunTimeInMinutesWithAtMostOneDecimal() {
        assertEquals(
                new ProcessorUpgradeText(KEY + "chip.installed", "3"),
                ProcessorUpgradeText.forTier(UpgradeKind.CHIP, 1, 3600));
        assertEquals(
                new ProcessorUpgradeText(KEY + "chip.installed", "1.5"),
                ProcessorUpgradeText.forTier(UpgradeKind.CHIP, 2, 1800));
        assertEquals(
                new ProcessorUpgradeText(KEY + "chip.installed", "0.9"),
                ProcessorUpgradeText.forTier(UpgradeKind.CHIP, 3, 1020));
    }

    @Test
    void theLevelingSensorIsRefused() {
        IllegalArgumentException error =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> ProcessorUpgradeText.forTier(UpgradeKind.LEVELING_SENSOR, 1, 3600));
        assertTrue(error.getMessage().contains("LEVELING_SENSOR"), error.getMessage());
    }

    @Test
    void theBulbAndTheContainerAreRefused() {
        for (UpgradeKind kind : new UpgradeKind[] {UpgradeKind.BULB, UpgradeKind.CONTAINER}) {
            IllegalArgumentException error =
                    assertThrows(
                            IllegalArgumentException.class,
                            () -> ProcessorUpgradeText.forTier(kind, 1, 3600));
            assertTrue(error.getMessage().contains(kind.name()), error.getMessage());
        }
    }

    @Test
    void reloadingTheTierSettingRefreshesTheTooltipForTheSameStack() {
        TestBootstrap.ensure();
        for (var defaults :
                BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(
                        VanillaRegistries.createLookup())) {
            defaults.apply();
        }
        AtomicInteger reads = new AtomicInteger();
        AtomicInteger ticks = new AtomicInteger(3600);
        ProcessorScreen.UpgradeTooltip cache =
                new ProcessorScreen.UpgradeTooltip(
                        UpgradeKind.CHIP,
                        tier -> {
                            assertEquals(1, tier);
                            reads.incrementAndGet();
                            return ticks.get();
                        });
        ItemStack stack = new ItemStack(Items.IRON_INGOT);
        Component original = cache.textForTier(stack, 1);
        assertEquals(
                Component.translatable(KEY + "chip.installed", stack.getHoverName(), "3"),
                original);
        assertSame(original, cache.textForTier(stack, 1));
        ticks.set(1800);
        Component refreshed = cache.textForTier(stack, 1);
        assertEquals(
                Component.translatable(KEY + "chip.installed", stack.getHoverName(), "1.5"),
                refreshed);
        assertSame(refreshed, cache.textForTier(stack, 1));
        assertEquals(4, reads.get());
        cache.textForTier(ItemStack.EMPTY, 0);
        cache.textForTier(ItemStack.EMPTY, 0);
        assertEquals(4, reads.get());
    }

    @Test
    void aPositiveRunBelowHalfATenthOfAMinuteStillShowsOneTenth() {
        assertEquals("0.1", ProcessorUpgradeText.forTier(UpgradeKind.CHIP, 1, 1).amount());
        assertEquals("0.1", ProcessorUpgradeText.forTier(UpgradeKind.CHIP, 1, 59).amount());
    }
}
