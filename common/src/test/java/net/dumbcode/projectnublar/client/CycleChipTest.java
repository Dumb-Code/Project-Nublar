package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.gui.widget.CycleChip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** The gender chip of the gene control ("Male", "Female", "Random") and a one-value chip. */
class CycleChipTest {
    private static final int GLFW_KEY_ENTER = 257;

    private final List<Integer> changes = new ArrayList<>();

    private CycleChip chip(String... labels) {
        List<CycleChip.Entry> entries = new ArrayList<>();
        for (String label : labels) {
            entries.add(new CycleChip.Entry(Component.literal(label), 0xFFFFFFFF, null));
        }
        CycleChip chip =
                new CycleChip(
                        new CycleChip.Look(id("chip"), id("chip_light"), 0x17FFFFFF),
                        entries,
                        changes::add);
        chip.setRectangle(60, CycleChip.HEIGHT, 280, 90);
        return chip;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("projectnublar", "test/" + path);
    }

    private static MouseButtonEvent mouse() {
        return new MouseButtonEvent(290, 95, new MouseButtonInfo(0, 0));
    }

    @Test
    void aClickStepsToTheNextValueAndSendsItsPlace() {
        CycleChip chip = chip("Male", "Female", "Random");

        chip.onClick(mouse(), false);

        assertEquals(1, chip.index());
        assertEquals("Female", chip.getMessage().getString());
        assertEquals(List.of(1), changes);
    }

    @Test
    void enterStepsLikeAClick() {
        CycleChip chip = chip("Male", "Female", "Random");

        assertTrue(chip.keyPressed(new KeyEvent(GLFW_KEY_ENTER, 0, 0)));

        assertEquals(1, chip.index());
        assertEquals(List.of(1), changes);
    }

    @Test
    void afterTheLastValueTheChipStepsBackToTheFirst() {
        CycleChip chip = chip("Male", "Female", "Random");
        chip.setIndex(2);

        chip.onClick(mouse(), false);

        assertEquals(0, chip.index());
        assertEquals("Male", chip.getMessage().getString());
        assertEquals(List.of(0), changes, "setIndex of the page sends nothing");
    }

    @Test
    void aChipWithOneValueIsAPlainButton() {
        CycleChip chip = chip("Reset Gene");

        chip.onClick(mouse(), false);
        chip.onClick(mouse(), false);

        assertEquals(0, chip.index());
        assertEquals(List.of(0, 0), changes);
    }
}
