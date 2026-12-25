package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.SkinNumbers;
import net.dumbcode.projectnublar.api.dinosaur.SkinSet;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The texts of the info card in the shipped English: time period, diet and clone stats, and the
 * room of the name beside the sex button (F1.4d, D911).
 */
class InfoCardTextTest {
    /** The place of the name's tag from the model area's corner in the two frames. */
    private static final int WIDE_NAME_STEP = 2;

    private static final int NARROW_NAME_STEP = 3;

    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";
    private static final AnimalCard CARNIVORE = new AnimalCard(AnimalCard.Diet.CARNIVORE);
    private static final AnimalCard HERBIVORE = new AnimalCard(AnimalCard.Diet.HERBIVORE);

    private Language previousLanguage;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void useShippedEnglish() throws IOException {
        previousLanguage = Language.getInstance();
        Map<String, String> texts = new HashMap<>();
        try (InputStream stream = InfoCardTextTest.class.getResourceAsStream(EN_US)) {
            assertNotNull(stream, EN_US + " is missing from the test classpath");
            Language.loadFromJson(stream, texts::put);
        }
        Language.inject(new ShippedLanguage(Map.copyOf(texts)));
    }

    @AfterEach
    void restoreLanguage() {
        Language.inject(previousLanguage);
    }

    private static SpeciesProjection species(String period) {
        return new SpeciesProjection(Constants.modLoc("tyrannosaurus_rex"), 4F, period);
    }

    @Test
    void thePreviewTitleAlwaysEndsWithThePercent() {
        Font wide =
                new Font(null) {
                    @Override
                    public int width(FormattedText text) {
                        return text.getString().length() * 8;
                    }
                };
        for (boolean narrow : new boolean[] {false, true}) {
            EditLayout layout = EditLayout.forFrame(narrow);
            for (ScreenRectangle box :
                    List.of(
                            layout.preview,
                            layout.besidePanel,
                            layout.besideColour,
                            layout.inspect)) {
                int room = box.width() - (box == layout.inspect ? 73 : 22);
                for (String name :
                        List.of(
                                "Tyrannosaurus rex",
                                "Velociraptor",
                                "Triceratops",
                                "Dilophosaurus",
                                "Gallimimus",
                                "Brachiosaurus")) {
                    FittedText title =
                            EditPreview.fitTitle(
                                    Component.literal(name), EditPreview.percent(100), room, wide);
                    assertEquals(name + " · 100%", title.full().getString());
                    assertTrue(title.shown().getString().endsWith(" · 100%"));
                    assertTrue(title.width() <= room);
                    assertEquals(title.cut(), title.shown().getString().contains("…"));
                }
            }
        }
    }

    @Test
    void aDinosaurShowsItsPeriodAndItsDiet() {
        assertEquals(
                "Cretaceous · Carnivore",
                InfoCard.facts(species("cretaceous"), CARNIVORE).getString());
    }

    @Test
    void aVanillaAnimalIsModern() {
        assertEquals("Modern · Herbivore", InfoCard.facts(null, HERBIVORE).getString());
    }

    @Test
    void anAnimalWithNoCardShowsItsPeriodAlone() {
        assertEquals("Modern", InfoCard.facts(null, null).getString());
        assertEquals("Jurassic", InfoCard.facts(species("jurassic"), null).getString());
    }

    @Test
    void aPeriodWithNoTextShowsItsName() {
        assertEquals("Late Triassic", InfoCard.facts(species("late_triassic"), null).getString());
    }

    @Test
    void theStatsRowCountsTheEggsOfTheSpeciesOnThisDrive() {
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW)
                        .withHatch(EntityTypes.COW)
                        .withFailedEgg(EntityTypes.COW)
                        .withHatch(EntityTypes.PIG);

        List<InfoCard.Stat> cow = InfoCard.stats(drive, EntityTypes.COW, List.of());

        assertEquals(List.of("2 Hatched", "1 Failed", "0 Variants"), texts(cow));
        assertEquals(0xFFFFFFFF, cow.get(0).colour());
        assertEquals(0xFFE08080, cow.get(1).colour(), "a failure is red");
        assertEquals(0xFFFFFFFF, cow.get(2).colour());
        assertEquals(
                List.of("0 Hatched", "0 Failed", "0 Variants"),
                texts(InfoCard.stats(DriveData.EMPTY, EntityTypes.COW, List.of())));
    }

    /**
     * Two clones of one set count once, and a set that the species no longer has does not count.
     */
    @Test
    void theStatsRowCountsTheSkinSetsHatchedOnThisDrive() {
        List<SkinSet> sets = List.of(set(""), set("sorna"), set("jw"));
        DriveData drive =
                DriveData.EMPTY
                        .withHatch(EntityTypes.COW, "sorna")
                        .withHatch(EntityTypes.COW, "sorna")
                        .withHatch(EntityTypes.COW, "gone")
                        .withFailedEgg(EntityTypes.COW)
                        .withHatch(EntityTypes.PIG, "jw");
        assertEquals("1 Variants", variants(drive, sets));

        DriveData withTheBaseSet = drive.withHatch(EntityTypes.COW);
        assertEquals("2 Variants", variants(withTheBaseSet, sets));
        assertEquals("3 Variants", variants(withTheBaseSet.withHatch(EntityTypes.COW, "jw"), sets));
    }

    @Test
    void aDriveWithNoHatchOfTheSpeciesShowsZeroVariants() {
        DriveData drive = DriveData.EMPTY.withHatch(EntityTypes.PIG).withFailedEgg(EntityTypes.COW);

        assertEquals("0 Variants", variants(drive, List.of(set(""), set("sorna"))));
    }

    /** Line 115 of the mock-up: the middles at 225, 268 and 311 px, the texts from 204 px on. */
    @Test
    void theThreeStatsOfTheWideFrameStandWhereTheMockUpHasThem() {
        assertEquals(
                List.of(21, 64, 107),
                List.of(InfoCard.statMiddle(0), InfoCard.statMiddle(1), InfoCard.statMiddle(2)));
        assertEquals(List.of(42, 85), List.of(InfoCard.statDivider(1), InfoCard.statDivider(2)));
    }

    private static String variants(DriveData drive, List<SkinSet> sets) {
        return texts(InfoCard.stats(drive, EntityTypes.COW, sets)).get(2);
    }

    private static List<String> texts(List<InfoCard.Stat> stats) {
        return stats.stream()
                .map(stat -> stat.value().getString() + " " + stat.label().getString())
                .toList();
    }

    private static SkinSet set(String id) {
        return new SkinSet(id, id, List.of(), Optional.empty(), new SkinNumbers(1, 0, 0, 1, 1), 1);
    }

    /**
     * Every name with a sex button is in front of it: the longest one of the mod's dinosaurs whole,
     * and a longer one, as another language may have, with its start and its whole name on hover.
     */
    @Test
    void theNameEndsBeforeTheSexButton() {
        for (boolean narrow : new boolean[] {false, true}) {
            InfoCard card = placed(narrow);
            AbstractWidget sexButton = card.widgets().get(1);
            card.fitName(Component.literal("Tyrannosaurus"), true, new FixedWidths());
            assertTrue(card.nameRight() < sexButton.getX());
            assertNull(nameTooltip(card, narrow, 10), "not cut");

            card.fitName(Component.literal("Velociraptor Mongoliensis"), true, new FixedWidths());
            assertTrue(card.nameRight() < sexButton.getX());
            Component full = nameTooltip(card, narrow, 10);
            assertNotNull(full);
            assertEquals("Velociraptor Mongoliensis", full.getString());
            int textEnd = card.nameRight() - modelArea(narrow).left();
            assertNull(nameTooltip(card, narrow, textEnd), "the hover text ends with the tag");
        }
    }

    /** The room of the tag before the button came: 136 and 160 px less both margins. */
    @Test
    void aNameWithNoSexButtonKeepsItsRoom() {
        Font font = new FixedWidths();
        InfoCard wide = placed(false);
        InfoCard narrow = placed(true);
        // 20 letters are 120 of 124 px, 24 letters are 144 of 146 px.
        Component twenty = Component.literal("a".repeat(20));
        Component twentyFour = Component.literal("a".repeat(24));

        wide.fitName(twenty, false, font);
        narrow.fitName(twentyFour, false, font);
        assertNull(nameTooltip(wide, false, 10));
        assertNull(nameTooltip(narrow, true, 10));

        wide.fitName(twenty, true, font);
        narrow.fitName(twentyFour, true, font);
        assertNotNull(nameTooltip(wide, false, 10));
        assertNotNull(nameTooltip(narrow, true, 10));
    }

    @Test
    void theSexButtonIsInTheTopRightCornerAndTheInspectButtonInTheBottomRight() {
        for (boolean narrow : new boolean[] {false, true}) {
            ScreenRectangle area = modelArea(narrow);
            List<AbstractWidget> widgets = placed(narrow).widgets();
            ScreenRectangle sexButton = widgets.get(1).getRectangle();
            ScreenRectangle inspectButton = widgets.get(2).getRectangle();

            assertEquals(area.right(), sexButton.right());
            assertEquals(area.top() + nameStep(narrow), sexButton.top(), "the name's row");
            assertEquals(area.right(), inspectButton.right());
            assertTrue(area.encompasses(inspectButton));
            assertTrue(inspectButton.top() > area.top() + area.height() / 2);
            assertFalse(sexButton.overlaps(inspectButton));
        }
    }

    /** A zoomed and moved animal is at the same place after Inspect, by Back and by Esc. */
    @Test
    void closingTheInspectViewGivesTheCardItsPanBack() {
        InfoCard card = placed(false);
        PreviewView view = card.view();
        ScreenRectangle area = modelArea(false);
        int middleX = PreviewView.middle(area.left(), area.right());
        int middleY = PreviewView.middle(area.top(), area.bottom());
        view.zoomAt(4, middleX, middleY, area.left(), area.top(), area.right(), area.bottom());
        view.pan(20, -9, area.left(), area.top(), area.right(), area.bottom());
        PreviewInspectButton inspect = (PreviewInspectButton) card.widgets().get(2);
        BackLink back = (BackLink) card.widgets().get(0);

        for (boolean byEsc : new boolean[] {false, true}) {
            inspect.onPress(null);
            assertTrue(card.isInspecting());
            assertEquals(0, view.screenX(0, 0), "the view opens centred");
            assertEquals(0, view.screenY(0, 0));
            if (byEsc) {
                assertTrue(card.keyPressed(new KeyEvent(InputConstants.KEY_ESCAPE, 0, 0)));
            } else {
                back.onPress(null);
            }
            assertFalse(card.isInspecting());
            assertEquals(2, view.zoom());
            assertEquals(20, view.screenX(0, 0));
            assertEquals(-9, view.screenY(0, 0));
        }
    }

    /** Returns a card with no animal at its place in a frame at the screen's corner. */
    static InfoCard placed(boolean narrow) {
        InfoCard card = new InfoCard(new LegacyEntityPreview(), () -> {});
        SequenceLayout layout = new SequenceLayout(narrow);
        card.place(
                layout.cardPanel(),
                layout.inspect(),
                narrow,
                ContrastLevel.STANDARD,
                new FixedWidths());
        return card;
    }

    /** The model area of the mock-up in the card's panel. */
    private static ScreenRectangle modelArea(boolean narrow) {
        ScreenRectangle panel = new SequenceLayout(narrow).cardPanel();
        CardModel.Area area = narrow ? CardModel.Area.NARROW : CardModel.Area.WIDE;
        return new ScreenRectangle(
                panel.left() + (narrow ? 4 : 3),
                panel.top() + (narrow ? 17 : 2),
                area.width(),
                area.height());
    }

    private static int nameStep(boolean narrow) {
        return narrow ? NARROW_NAME_STEP : WIDE_NAME_STEP;
    }

    /** Returns the hover text of the name's row at a step from the model area's left edge. */
    private static Component nameTooltip(InfoCard card, boolean narrow, int stepX) {
        ScreenRectangle area = modelArea(narrow);
        return card.nameTooltip(area.left() + stepX, area.top() + nameStep(narrow) + 5);
    }

    /** Fixed advances for places without the game's glyphs. */
    private static final class FixedWidths extends Font {
        FixedWidths() {
            super(null);
        }

        @Override
        public int width(FormattedText text) {
            return width(text.getString());
        }

        @Override
        public int width(String text) {
            return text.length() * 6;
        }
    }

    /** A language that reads the shipped texts. */
    private static final class ShippedLanguage extends Language {
        private final Map<String, String> texts;

        private ShippedLanguage(Map<String, String> texts) {
            this.texts = texts;
        }

        @Override
        public String getOrDefault(String key, String defaultValue) {
            return texts.getOrDefault(key, defaultValue);
        }

        @Override
        public boolean has(String key) {
            return texts.containsKey(key);
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            return sink -> true;
        }
    }
}
