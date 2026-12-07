package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

class ProcessorWidgetLooksTest {
    @Test
    void theFullTubeMessageFitsExactlyIncludingItsFrame() {
        Component species = Component.literal("Tyrannosaurus");
        Component full =
                Component.translatable("gui.projectnublar.processor.message.tube", species, "34.5");
        assertEquals(
                full,
                ProcessorWidgetLooks.tubeMessage(
                        species,
                        "34.5",
                        176,
                        text -> {
                            assertEquals(full, text);
                            return 160;
                        }));
    }

    @Test
    void anOversizeTubeMessageUsesTheShortFormWithTheSameNameAndPercentage() {
        Component species = Component.literal("Tyrannosaurus");
        assertEquals(
                Component.translatable(
                        "gui.projectnublar.processor.message.tube_short", species, "34.5"),
                ProcessorWidgetLooks.tubeMessage(
                        species,
                        "34.5",
                        176,
                        text ->
                                ((TranslatableContents) text.getContents())
                                                .getKey()
                                                .endsWith("tube_short")
                                        ? 160
                                        : 161));
    }

    @Test
    void theShortFormCutsOnlyTheLongSpeciesAndKeepsTheFullPercentAndFrameInsideThePanel() {
        String species = "Brachiosaurus Altithorax";
        Component result =
                ProcessorWidgetLooks.tubeMessage(
                        Component.literal(species),
                        "12.75",
                        176,
                        ProcessorWidgetLooksTest::messageWidth);
        TranslatableContents contents = (TranslatableContents) result.getContents();
        assertEquals("gui.projectnublar.processor.message.tube_short", contents.getKey());
        String shown = ((Component) contents.getArgs()[0]).getString();
        assertEquals("Brachiosaur…", shown);
        assertEquals("12.75", contents.getArgs()[1]);
        assertTrue(messageWidth(result) + 16 <= 176);
    }

    private static int messageWidth(Component message) {
        TranslatableContents text = (TranslatableContents) message.getContents();
        String prefix = text.getKey().endsWith("tube_short") ? "Ready: " : "Tube ready: ";
        String name = ((Component) text.getArgs()[0]).getString();
        return (prefix + name + " " + text.getArgs()[1] + "%").length() * 6;
    }
}
