package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.InputType;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

/** The species list of the Sequence tab: its rows, its selection and how it scrolls. */
class SpeciesListTest {
    private static final double TOLERANCE = 1e-9;

    /** 30 rows of 16 px and 2 px of room at each end, in the 100 px of the panel. */
    private static final int MAX_OFFSET_OF_30 = 30 * 16 + 4 - 100;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void fullMotion() {
        MotionSettings.setSource(MotionSettings.DEFAULTS);
    }

    private static DriveData add(
            DriveData drive, EntityType<?> type, @Nullable String variant, double fraction) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setVariant(variant);
        sample.setDnaPercentage(fraction);
        return drive.withSample(sample);
    }

    private static SpeciesList list(DriveData drive) {
        SpeciesList list = new SpeciesList(() -> {});
        list.show(drive, String::length);
        return list;
    }

    private static SpeciesList focusedSpecies() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 0.3);
        SpeciesList list = list(add(drive, EntityTypes.COW, null, 0.5));
        list.place(10, 20, false, ContrastLevel.STANDARD, text -> text.length() * 100);
        list.setFocused(true);
        list.updateKeyboardFocus(InputType.KEYBOARD_ARROW);
        assertTrue(list.keyPressed(new KeyEvent(GLFW.GLFW_KEY_DOWN, 0, 0)));
        list.prepareFrame(0, 0, 12, 23, 1);
        return list;
    }

    @Test
    void theKeyboardRowIsTheRowOfTheCursor() {
        SpeciesList list = focusedSpecies();
        assertSame(list.rows().get(1), list.keyboardRow());
        assertNotNull(list.focusTip());
        assertEquals("Pig", list.focusTip().text().getString());
        assertEquals(new ScreenRectangle(11, 38, 140, 16), list.focusTip().row());
        assertSame(list.focusTip(), list.focusTip());
        list.setFocused(false);
        assertNull(list.focusTip());
    }

    @Test
    void aRowThatIsNotCutGivesNoFocusTip() {
        SpeciesList list = focusedSpecies();
        assertNotNull(list.focusTip());
        list.fitRows(String::length);
        assertNull(list.focusTip());
    }

    @Test
    void withTheMouseAsLastInputThereIsNoFocusTip() {
        SpeciesList list = focusedSpecies();
        assertNotNull(list.focusTip());
        // Moving over Cow leaves the arrow key's light on Pig until a mouse button is used.
        list.prepareFrame(0, 0, 18, 24, 1);
        assertEquals("Cow", list.tooltip().getString());
        assertTrue(list.isLit(list.selected()));
        list.updateKeyboardFocus(InputType.MOUSE);
        assertFalse(list.isLit(list.selected()));
        assertNull(list.focusTip());
        assertFalse(list.keyPressed(new KeyEvent(GLFW.GLFW_KEY_LEFT_SHIFT, 0, 0)));
        assertFalse(list.isLit(list.selected()));
        list.updateKeyboardFocus(InputType.KEYBOARD_TAB);
        assertTrue(list.isLit(list.selected()));
    }

    @Test
    void aFocusedRowScrolledOutOfViewGivesNoTip() {
        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        DriveData drive = DriveData.EMPTY;
        for (EntityType<?> type :
                List.of(
                        EntityTypes.CAT,
                        EntityTypes.CHICKEN,
                        EntityTypes.COW,
                        EntityTypes.HORSE,
                        EntityTypes.PARROT,
                        EntityTypes.PIG,
                        EntityTypes.SHEEP,
                        EntityTypes.WOLF)) {
            drive = add(drive, type, null, 0.5);
        }
        SpeciesList list = list(drive);
        list.place(10, 20, false, ContrastLevel.STANDARD, text -> text.length() * 100);
        list.setFocused(true);
        list.updateKeyboardFocus(InputType.KEYBOARD_TAB);
        assertEquals(new ScreenRectangle(11, 22, 140, 16), list.focusTip().row());

        assertTrue(list.mouseScrolled(12, 23, 0, -1));
        assertEquals(new ScreenRectangle(11, 20, 140, 2), list.focusTip().row());
        assertTrue(list.mouseScrolled(12, 23, 0, -1));
        assertSame(list.rows().getFirst(), list.keyboardRow());
        assertTrue(list.showsKeyboardFocus());
        assertNull(list.focusTip());

        list.select(list.rows().getLast());
        assertEquals(new ScreenRectangle(11, 102, 140, 16), list.focusTip().row());
        assertTrue(list.mouseScrolled(12, 23, 0, 1));
        assertEquals(new ScreenRectangle(11, 118, 140, 2), list.focusTip().row());
        assertTrue(list.mouseScrolled(12, 23, 0, 1));
        assertNull(list.focusTip());
    }

    private static ListScroll thirtyRows() {
        ListScroll scroll = new ListScroll(100);
        scroll.setRowCount(30);
        return scroll;
    }

    @Test
    void thirtyEntriesScrollThroughTheirWholeHeight() {
        ListScroll scroll = thirtyRows();

        assertTrue(scroll.canScroll());
        assertEquals(MAX_OFFSET_OF_30, scroll.maxOffset());
        scroll.setRowCount(6);
        assertFalse(scroll.canScroll(), "six rows fit the panel");
        assertEquals(0, scroll.maxOffset());
    }

    @Test
    void aWheelStepMovesByOneRowAndStopsAtTheEnds() {
        ListScroll scroll = thirtyRows();

        scroll.wheel(-1);
        assertEquals(16, scroll.target(), TOLERANCE);
        scroll.wheel(-100);
        assertEquals(MAX_OFFSET_OF_30, scroll.target(), TOLERANCE);
        scroll.wheel(1);
        assertEquals(MAX_OFFSET_OF_30 - 16, scroll.target(), TOLERANCE);
        scroll.wheel(100);
        assertEquals(0, scroll.target(), TOLERANCE);
    }

    @Test
    void scrollingEasesToItsNewPlaceAndNeverPassesIt() {
        ListScroll scroll = thirtyRows();
        scroll.wheel(-3);

        assertEquals(0, scroll.offset(), TOLERANCE, "the move starts at the old place");
        scroll.step(0.05);
        assertTrue(scroll.offset() > 0 && scroll.offset() < 48, "offset " + scroll.offset());
        scroll.step(0.25);
        assertTrue(scroll.offset() <= 48, "offset " + scroll.offset());
        scroll.step(2);
        assertEquals(48, scroll.offset(), TOLERANCE);

        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        scroll.wheel(1);
        assertEquals(32, scroll.offset(), TOLERANCE, "reduced motion moves at once");
    }

    @Test
    void theThumbFollowsTheOffset() {
        ListScroll scroll = thirtyRows();

        assertEquals(21, scroll.thumbHeight(), "100 x 100 / 484");
        assertEquals(1, scroll.thumbTop(0));
        assertEquals(1 + (98 - 21) / 2, scroll.thumbTop(MAX_OFFSET_OF_30 / 2.0), 1);
        assertEquals(100 - 1 - 21, scroll.thumbTop(MAX_OFFSET_OF_30));
        scroll.setRowCount(1_000);
        assertEquals(12, scroll.thumbHeight(), "a long list keeps a thumb that can be grabbed");
    }

    @Test
    void aBarDragPutsTheThumbUnderThePointer() {
        ListScroll scroll = thirtyRows();

        scroll.dragTo(50);
        assertEquals(MAX_OFFSET_OF_30 / 2.0, scroll.target(), TOLERANCE);
        scroll.dragTo(-40);
        assertEquals(0, scroll.target(), TOLERANCE);
        scroll.dragTo(400);
        assertEquals(MAX_OFFSET_OF_30, scroll.target(), TOLERANCE);
    }

    @Test
    void aHiddenRowScrollsIntoView() {
        ListScroll scroll = thirtyRows();

        scroll.reveal(3);
        assertEquals(0, scroll.target(), TOLERANCE, "row 3 shows already");
        scroll.reveal(10);
        assertEquals(11 * 16 + 4 - 100, scroll.target(), TOLERANCE);
        scroll.reveal(0);
        assertEquals(0, scroll.target(), TOLERANCE);
    }

    /** The shipped English for the labels, over the game's own names of the animals. */
    private static void inShippedEnglish(Runnable test) throws IOException {
        Language game = Language.getInstance();
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream =
                SpeciesListTest.class.getResourceAsStream(
                        "/assets/projectnublar/lang/en_us.json")) {
            assertNotNull(stream);
            Language.loadFromJson(stream, texts::put);
        }
        Language.inject(
                new Language() {
                    @Override
                    public String getOrDefault(String key, String fallback) {
                        return texts.getOrDefault(key, game.getOrDefault(key, fallback));
                    }

                    @Override
                    public boolean has(String key) {
                        return texts.containsKey(key) || game.has(key);
                    }

                    @Override
                    public boolean isDefaultRightToLeft() {
                        return false;
                    }

                    @Override
                    public FormattedCharSequence getVisualOrder(FormattedText text) {
                        return game.getVisualOrder(text);
                    }
                });
        try {
            test.run();
        } finally {
            Language.inject(game);
        }
    }

    @Test
    void theRowsAreSortedByNameAndAVariantIsPartOfTheName() throws IOException {
        inShippedEnglish(SpeciesListTest::checkSortedNames);
    }

    private static void checkSortedNames() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 0.3);
        drive = add(drive, EntityTypes.PARROT, "red_blue", 0.2);
        drive = add(drive, EntityTypes.CAT, "minecraft:tabby", 0.4);
        drive = add(drive, EntityTypes.COW, null, 0.5);

        List<SpeciesRow> rows = list(drive).rows();

        assertEquals(
                List.of("Cow", "Pig", "Red Parrot", "Tabby Cat"),
                rows.stream().map(row -> row.name().getString()).toList());
        SpeciesRow cat = rows.getLast();
        assertNull(cat.cutText(), "a short name is whole");
        cat.fit(text -> 100 * text.length());
        assertEquals("Tabby Cat", cat.cutText().getString(), "a cut name shows whole on demand");
    }

    /** Compared as components: the text of a new label is not needed to prove the shared rule. */
    @Test
    void aRowNamesAHorseByItsCoatAndItsMarking() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.HORSE, "chestnut.white_dots", 0.2);

        Component coat = label("horse.minecraft.chestnut", EntityTypes.HORSE.getDescription());

        assertEquals(
                label("horse.marking.minecraft.white_dots", coat),
                list(drive).rows().getFirst().name());
    }

    private static Component label(String key, Component animal) {
        // A coat or variant with no line shows the words of its id; a marking shows its coat alone.
        String words = ProjectNublar.checkReplace(key.substring(key.lastIndexOf('.') + 1));
        String fallback = key.contains(".marking.") ? "%s" : words + " %s";
        return Component.translatableWithFallback(
                "tooltip.projectnublar.syringe." + key, fallback, animal);
    }

    @Test
    void onlyARowAtOneHundredPercentIsDone() {
        DriveData drive = add(DriveData.EMPTY, EntityTypes.COW, null, 1.0);
        drive = add(drive, EntityTypes.PIG, null, 0.999);

        List<SpeciesRow> rows = list(drive).rows();

        assertTrue(rows.get(0).isDone());
        assertEquals("100%", rows.get(0).percent().getString());
        assertFalse(rows.get(1).isDone());
        assertEquals("99%", rows.get(1).percent().getString(), "99.9 % never reads as 100 %");
    }

    @Test
    void theFirstRowIsSelectedUntilThePlayerPicksAnother() {
        SpeciesList list = list(DriveData.EMPTY);
        assertNull(list.selected());

        DriveData drive = add(DriveData.EMPTY, EntityTypes.PIG, null, 0.3);
        drive = add(drive, EntityTypes.COW, null, 0.5);
        list.show(drive, String::length);
        assertSelected("Cow", list);

        list.select(list.rows().get(1));
        assertSelected("Pig", list);
        list.show(add(drive, EntityTypes.CHICKEN, null, 0.1), String::length);
        assertSelected("Pig", list);
        list.show(DriveData.EMPTY, String::length);
        assertNull(list.selected());
    }

    private static void assertSelected(String name, SpeciesList list) {
        SpeciesRow selected = list.selected();
        assertNotNull(selected);
        assertEquals(name, selected.name().getString());
    }

    @Test
    void aRowKeepsItsMotionWhenItsPercentGrows() {
        DriveData before = add(DriveData.EMPTY, EntityTypes.COW, null, 0.62);
        SpeciesList list = list(before);
        SpeciesRow row = list.rows().getFirst();

        list.show(add(before, EntityTypes.COW, null, 0.04), String::length);

        assertSame(row, list.rows().getFirst());
        assertEquals("62%", row.percent().getString(), "the value starts at the old percent");
        row.step(1, false, false, false);
        assertEquals("66%", row.percent().getString());
    }

    @Test
    void aRisingPercentIsRoundedAndNeverPassesTheEntry() {
        DriveData before = add(DriveData.EMPTY, EntityTypes.COW, null, 0.96);
        SpeciesList list = list(before);
        SpeciesRow row = list.rows().getFirst();
        row.step(1, false, false, false);

        list.show(add(before, EntityTypes.COW, null, 0.04), String::length);
        // The value is a little below 100 here: the spring comes from below.
        row.step(0.25, false, false, false);
        assertEquals("100%", row.percent().getString());

        before = add(DriveData.EMPTY, EntityTypes.PIG, null, 0.959);
        list = list(before);
        row = list.rows().getFirst();
        row.step(1, false, false, false);
        list.show(add(before, EntityTypes.PIG, null, 0.04), String::length);
        for (int frame = 0; frame < 120; frame++) {
            row.step(1 / 60.0, false, false, false);
            assertNotEquals("100%", row.percent().getString(), "99.9 % never reads as 100 %");
        }
        assertEquals("99%", row.percent().getString());
    }

    @Test
    void aFallingPercentGoesDownToTheNewOne() {
        SpeciesList list = list(add(DriveData.EMPTY, EntityTypes.COW, null, 0.9));
        SpeciesRow row = list.rows().getFirst();
        row.step(1, false, false, false);

        list.show(add(DriveData.EMPTY, EntityTypes.COW, null, 0.505), String::length);
        assertSame(row, list.rows().getFirst());
        row.step(1 / 60.0, false, false, false);
        assertNotEquals("50%", row.percent().getString(), "it moves there");
        row.step(1, false, false, false);
        assertEquals("50%", row.percent().getString());
    }

    @Test
    void aRunningRowWavesAndGoesFlatWhenTheRunEnds() {
        SpeciesRow row = list(add(DriveData.EMPTY, EntityTypes.COW, null, 0.6)).rows().getFirst();
        assertEquals(0, row.waveHeight());

        row.step(1, false, false, true);
        assertEquals(1, row.waveHeight());
        row.step(0.1, false, false, false);
        assertEquals(0.5F, row.waveHeight(), "it passes through half its height");
        row.step(1, false, false, false);
        assertEquals(0, row.waveHeight());

        MotionSettings.setSource(new MotionSettings.Fixed(true, ContrastLevel.STANDARD));
        row.step(1, false, false, true);
        assertEquals(0, row.waveHeight(), "no wave with reduced motion");
    }
}
