package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.HashCommon;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.ShadeNudge.Window;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourFamily;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourLink;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.Look;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link HatchColours}: the colours of a hatch. A family member can match its lead and a link
 * follower always does (D718, D796), no two layers come out in the same shade, the donors tint a
 * plain draw one time, and a bred young keeps what it inherited. Each roll has a seed of its own.
 */
class HatchColoursTest {
    private static final int ROLLS = 1000;
    private static final int MAX_DRAWS = ColourGates.DEFAULTS.maxDraws();
    private static final double MIN_DIFFERENCE = ColourGates.DEFAULTS.minDifference();
    private static final int HUE_SPAN = ColourGates.DEFAULTS.familyHueSpan();
    private static final int HALF = 50;
    private static final int WOLF_GREY = 0xB2B2B2;

    /** What the bytes of a saved colour take from a rolled lightness, in percent points. */
    private static final double LIGHTNESS_ROUNDING = 0.5;

    /** The same for the hue of these palettes, which are no near-greys, in degrees. */
    private static final double HUE_ROUNDING = 3;

    /** The same for the saturation of these palettes, in percent points. */
    private static final double SATURATION_ROUNDING = 1.5;

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer BACK = VariantLayer.ownSet("back");
    private static final VariantLayer STRIPES = VariantLayer.ownSet("stripes");
    private static final VariantLayer CREST = VariantLayer.ownSet("crest");
    private static final VariantLayer TIP = VariantLayer.ownSet("tip");
    private static final VariantLayer SORNA_BELLY = new VariantLayer("sorna", "belly");
    private static final VariantLayer SORNA_RED = new VariantLayer("sorna", "red");

    private static final Palette WARM = palette(20, 60, 40, 60, 35, 55, 10);

    /** Meets the window of every lead. */
    private static final Palette ANY = palette(0, 359, 30, 60, 0, 100, 10);

    /** A family of five: each member's palette meets the window of every base colour. */
    private static final Look WIDE_FAMILY =
            look(
                    layer(BASE, WARM),
                    layer(BELLY, ANY),
                    layer(BACK, ANY),
                    layer(STRIPES, ANY),
                    layer(CREST, ANY));

    /** The crest leads the tip, and both stand beside the base. */
    private static final Look LINKED =
            linkedLook(layer(BASE, WARM), layer(CREST, WARM), layer(TIP, ANY));

    /** The same, but no palette of the tip ever meets the window of a warm crest. */
    private static final Look LINKED_TO_A_FAR_TIP =
            linkedLook(
                    layer(BASE, WARM),
                    layer(CREST, WARM),
                    layer(TIP, palette(200, 220, 50, 60, 70, 80, 10)));

    /**
     * Layers so far from each other that no roll of them is ever too close, whichever palettes they
     * take. Only the second palette of the belly meets the window of the base.
     */
    private static final Look APART =
            look(
                    layer(BASE, palette(20, 30, 40, 50, 25, 30, 10)),
                    layer(
                            BELLY,
                            palette(200, 220, 40, 60, 70, 75, 10),
                            palette(45, 50, 95, 100, 25, 34, 10)),
                    layer(BACK, palette(100, 120, 40, 60, 45, 50, 10)),
                    layer(STRIPES, palette(300, 320, 40, 60, 45, 50, 10)));

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishAGreyWolf() {
        loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.WOLF,
                        new GeneData(Map.of(), Map.of("base", List.of(WOLF_GREY)))));
    }

    @AfterEach
    void putTheLoadedAnimalsBack() {
        GeneTable.publishLoaded(loadedBefore);
    }

    // Families

    @Test
    void withChanceOneEveryFinalFamilyMemberLiesInItsLeadsWindow() {
        ColourGates oneDraw = gates(1, MIN_DIFFERENCE, 1);
        int nudged = 0;
        for (int seed = 0; seed < ROLLS; seed++) {
            assertMembersInTheWindow(lab(WIDE_FAMILY, egg(), gates(1), seed), seed);
            assertMembersInTheWindow(lab(WIDE_FAMILY, halfWolf(), gates(1), seed), seed);
            HatchColours.Result afterOneDraw = lab(WIDE_FAMILY, egg(), oneDraw, seed);
            assertMembersInTheWindow(afterOneDraw, seed);
            if (!afterOneDraw.equals(lab(WIDE_FAMILY, egg(), gates(1, 0, 1), seed))) {
                nudged++;
            }
        }
        assertTrue(nudged > 0, "no roll of one draw was nudged");
    }

    private static void assertMembersInTheWindow(HatchColours.Result hatch, int seed) {
        Window window = windowOf(hatch.rolled().get(BASE));
        for (VariantLayer member : List.of(BELLY, BACK, STRIPES, CREST)) {
            LayerColour colour = hatch.rolled().get(member);
            assertTrue(
                    window.contains(colour.rgb()),
                    "seed " + seed + ": " + member + " " + colour + " is outside " + window);
        }
    }

    /**
     * The belly's palettes are all much lighter than the base, so no match is possible and the
     * belly keeps its plain roll: a colour of its palettes, as {@code colour_range} spreads them.
     */
    @Test
    void theMaleTyrannosaurusBellyStaysPaleAtChanceOne() throws IOException {
        Look rex = shippedLook("tyrannosaurus_rex");
        Palette.Layer belly =
                rex.palettes().stream()
                        .filter(layer -> layer.key().equals(BELLY) && layer.isFor(Gender.MALE))
                        .findFirst()
                        .orElseThrow();

        for (int seed = 0; seed < ROLLS; seed++) {
            Map<VariantLayer, LayerColour> rolled = lab(rex, egg(), gates(1), seed).rolled();
            Window window = windowOf(rolled.get(BASE));
            for (Palette palette : belly.palettes()) {
                assertTrue(
                        palette.lightness().minInclusive()
                                > window.lightness() + window.lightnessStep(),
                        "seed " + seed + ": " + palette + " meets " + window);
            }
            LayerColour colour = rolled.get(BELLY);
            assertTrue(
                    isOfItsPalettes(colour, belly, rex.colourRange()),
                    "seed " + seed + " gave the belly " + colour);
        }
        // The hue and the lightness of a belly, but far too strong a yellow.
        assertFalse(isOfItsPalettes(LayerColour.of(0xFFCF61), belly, rex.colourRange()));
    }

    /** Whether a colour lies in a palette of its layer, each range spread by a factor. */
    private static boolean isOfItsPalettes(
            LayerColour colour, Palette.Layer layer, double colourRange) {
        Palette.HslPoint centre = layer.centre();
        double turned = Mth.degreesDifference(centre.hue(), hueOf(colour));
        double stronger = saturationOf(colour) - centre.saturation();
        double lighter = lightnessOf(colour) - centre.lightness();
        for (Palette palette : layer.palettes()) {
            if (isInSpread(turned, palette.hue(), centre.hue(), colourRange, HUE_ROUNDING)
                    && isInSpread(
                            stronger,
                            palette.saturation(),
                            centre.saturation(),
                            colourRange,
                            SATURATION_ROUNDING)
                    && isInSpread(
                            lighter,
                            palette.lightness(),
                            centre.lightness(),
                            colourRange,
                            LIGHTNESS_ROUNDING)) {
                return true;
            }
        }
        return false;
    }

    /** Whether a distance from a centre is inside a range that is spread from it by a factor. */
    private static boolean isInSpread(
            double fromCentre,
            InclusiveRange<Integer> range,
            double centre,
            double colourRange,
            double rounding) {
        return fromCentre >= (range.minInclusive() - centre) * colourRange - rounding
                && fromCentre <= (range.maxInclusive() - centre) * colourRange + rounding;
    }

    /**
     * The belly has a grey of 40 % light, and a grey of 70 % that is picked 99 times in 100. Beside
     * a base of 36.1 % only the first one matches. Beside one of 35.9 % none does, so the belly
     * keeps its plain roll.
     */
    @Test
    void aMemberAt39PointsIsInAndAt41IsOut() {
        Palette near = palette(0, 359, 0, 0, 40, 40, 1);
        Palette far = palette(0, 359, 0, 0, 70, 70, 99);
        Look look = look(layer(BASE, WARM), layer(BELLY, near, far));
        LayerColour inside = LayerColour.of(0x803838);
        LayerColour outside = LayerColour.of(0x7F3838);

        int farBellies = 0;
        for (int seed = 0; seed < ROLLS; seed++) {
            LayerColour belly = bellyBeside(look, inside, seed);
            assertEquals(3.9, lightnessOf(belly) - lightnessOf(inside), 0.05, "seed " + seed);
            assertTrue(windowOf(inside).contains(belly.rgb()), "seed " + seed);
            assertFalse(windowOf(outside).contains(belly.rgb()), "seed " + seed);
            assertEquals(4.1, lightnessOf(belly) - lightnessOf(outside), 0.05, "seed " + seed);
            if (lightnessOf(bellyBeside(look, outside, seed)) > 69) {
                farBellies++;
            }
        }
        assertTrue(farBellies > 0.95 * ROLLS, "plain rolls of 70 %: " + farBellies);
    }

    private static LayerColour bellyBeside(Look look, LayerColour base, int seed) {
        DinoData genome = egg().withLayerColours(Map.of(BASE, base));
        return lab(look, genome, gates(1), seed).rolled().get(BELLY);
    }

    @Test
    void aPaletteAt180DegreesFromTheLeadIsNeverDrawn() {
        Palette opposite = palette(200, 220, 30, 60, 40, 50, 1000);
        Palette near = palette(40, 50, 30, 60, 40, 50, 1);
        Look look =
                look(
                        layer(BASE, palette(30, 30, 50, 50, 45, 45, 10)),
                        layer(BELLY, opposite, near));

        for (int seed = 0; seed < ROLLS; seed++) {
            Map<VariantLayer, LayerColour> rolled = lab(look, egg(), gates(1), seed).rolled();
            assertTrue(
                    windowOf(rolled.get(BASE)).contains(rolled.get(BELLY).rgb()),
                    "seed " + seed + " gave " + rolled);
        }
    }

    /** The chance and the hue span of a family go before those of the config. */
    @Test
    void aFamilyUsesItsOwnChanceAndHueSpan() {
        int ownSpan = 5;
        ColourFamily family =
                new ColourFamily("base", List.of("belly"), Optional.of(1.0), Optional.of(ownSpan));
        Look look =
                new Look(
                        Optional.empty(),
                        LayerColour.MAX_RGB,
                        List.of(),
                        List.of(layer(BASE, WARM), layer(BELLY, ANY)),
                        Look.DEFAULT_COLOUR_RANGE,
                        List.of(family),
                        List.of());

        for (int seed = 0; seed < ROLLS; seed++) {
            Map<VariantLayer, LayerColour> rolled = lab(look, egg(), gates(0), seed).rolled();
            assertTrue(
                    windowOf(rolled.get(BASE), ownSpan).contains(rolled.get(BELLY).rgb()),
                    "seed " + seed + " gave " + rolled);
        }
    }

    // Not the same shade

    @Test
    void everyProducedPairIsAtLeastTheMinimumApart() {
        assertEveryPairApart(egg());
    }

    @Test
    void withADonorEveryFinalPairIsStillApart() {
        assertEveryPairApart(halfWolf());
    }

    /** Every pair of each roll of five strong colours passes; some first draws did not. */
    private static void assertEveryPairApart(DinoData genome) {
        Palette strong = palette(0, 359, 60, 100, 30, 60, 10);
        Look look =
                look(
                        layer(BASE, strong),
                        layer(BELLY, strong),
                        layer(BACK, strong),
                        layer(STRIPES, strong),
                        layer(CREST, strong));
        for (double chance : new double[] {ColourGates.DEFAULTS.familyChance(), 1}) {
            int closeFirstDraws = 0;
            for (int seed = 0; seed < ROLLS; seed++) {
                double smallest =
                        smallestDistance(look, lab(look, genome, gates(chance), seed).rolled());
                assertTrue(smallest >= MIN_DIFFERENCE, "seed " + seed + " at " + smallest);
                ColourGates firstDraws = gates(chance, 0, MAX_DRAWS);
                if (smallestDistance(look, lab(look, genome, firstDraws, seed).rolled())
                        < MIN_DIFFERENCE) {
                    closeFirstDraws++;
                }
            }
            assertTrue(closeFirstDraws > 0, "no first draw was ever too close");
        }
    }

    /**
     * Half a wolf pulls a plain colour to its grey. The belly's palette is strong: a match keeps it
     * strong, and only a plain belly goes pale.
     */
    @Test
    void aMatchedLayerTakesNoTintOfItsOwn() {
        Look look = look(layer(BASE, WARM), layer(BELLY, palette(0, 359, 90, 90, 0, 100, 10)));

        for (int seed = 0; seed < ROLLS; seed++) {
            LayerColour matched = lab(look, halfWolf(), gates(1), seed).rolled().get(BELLY);
            LayerColour plain = lab(look, halfWolf(), gates(0), seed).rolled().get(BELLY);
            assertEquals(0.9, LayerTint.saturationOf(matched.rgb()), 0.05, "seed " + seed);
            assertTrue(LayerTint.saturationOf(plain.rgb()) < 0.8, "seed " + seed + ": " + plain);
        }
    }

    /**
     * Five greys beside a grey base, whose window has room for about three shades. Each member
     * stays in the window, and the log has one line for each one that stays too close.
     */
    @Test
    void aCrowdedWindowKeepsTheWindowAndLogsOneLine() {
        Palette grey = palette(0, 359, 0, 0, 0, 100, 10);
        Look look =
                look(
                        layer(BASE, palette(0, 0, 0, 0, 50, 50, 10)),
                        layer(BELLY, grey),
                        layer(BACK, grey),
                        layer(STRIPES, grey),
                        layer(CREST, grey),
                        layer(TIP, grey));

        for (int seed = 0; seed < 20; seed++) {
            long hatchSeed = seed;
            Map<VariantLayer, LayerColour> rolled = new HashMap<>();
            String log = logOf(() -> rolled.putAll(lab(look, egg(), gates(1), hatchSeed).rolled()));

            Window window = windowOf(rolled.get(BASE));
            long tooClose = 0;
            List<Integer> before = new ArrayList<>();
            for (ColourUnits.Unit unit : ColourUnits.of(look, VariantLayer.OWN_SET, Gender.MALE)) {
                assertTrue(window.contains(rolled.get(unit.lead().key()).rgb()), "seed " + seed);
                if (ColourUnits.smallestDistance(unit, rolled, before) < MIN_DIFFERENCE) {
                    tooClose++;
                }
                before.addAll(ColourUnits.drawn(unit, rolled));
            }
            assertTrue(tooClose > 0, "the window was not crowded");
            assertEquals(tooClose, log.lines().count(), log);
        }
    }

    /** Four layers of one palette two degrees wide, and one draw each. */
    @Test
    void withOneDrawAndNarrowPalettesTheNudgeRuns() {
        Palette narrow = palette(100, 102, 50, 50, 40, 40, 10);
        Look look =
                look(
                        layer(BASE, narrow),
                        layer(BELLY, narrow),
                        layer(BACK, narrow),
                        layer(STRIPES, narrow));

        for (int seed = 0; seed < ROLLS; seed++) {
            for (double chance : new double[] {0, 1}) {
                Map<VariantLayer, LayerColour> rolled =
                        lab(look, egg(), gates(chance, MIN_DIFFERENCE, 1), seed).rolled();
                assertEquals(Set.of(BASE, BELLY, BACK, STRIPES), rolled.keySet());
                double smallest = smallestDistance(look, rolled);
                assertTrue(smallest >= MIN_DIFFERENCE, "seed " + seed + " at " + smallest);
            }
        }
    }

    // Links and offset layers

    @Test
    void aFollowerStaysInItsLeadsFinalWindow() {
        ColourGates oneDraw = gates(0, MIN_DIFFERENCE, 1);
        for (Look look : List.of(LINKED, LINKED_TO_A_FAR_TIP)) {
            int nudged = 0;
            for (int seed = 0; seed < ROLLS; seed++) {
                assertTipInTheWindow(lab(look, egg(), gates(0), seed), seed);
                assertTipInTheWindow(lab(look, halfWolf(), gates(0), seed), seed);
                assertTipInTheWindow(nest(look, egg(), gates(0), seed), seed);
                HatchColours.Result afterOneDraw = lab(look, egg(), oneDraw, seed);
                assertTipInTheWindow(afterOneDraw, seed);
                if (!afterOneDraw.equals(lab(look, egg(), gates(0, 0, 1), seed))) {
                    nudged++;
                }
            }
            assertTrue(nudged > 0, "no roll of one draw was nudged");
        }
    }

    private static void assertTipInTheWindow(HatchColours.Result hatch, int seed) {
        Window window = windowOf(hatch.rolled().get(CREST));
        LayerColour tip = hatch.rolled().get(TIP);
        assertTrue(window.contains(tip.rgb()), "seed " + seed + ": " + tip + " outside " + window);
    }

    /** The player coloured the lead: the follower matches that colour, and only it can move. */
    @Test
    void aFollowerOfAColouredLeadMatchesThePlayersColour() {
        LayerColour picked = new LayerColour(0x3F7F6A, 90, 100, 100);
        DinoData genome = egg().withLayerColours(Map.of(CREST, picked));

        for (int seed = 0; seed < ROLLS; seed++) {
            HatchColours.Result hatch = lab(LINKED, genome, gates(0, MIN_DIFFERENCE, 1), seed);
            assertEquals(Map.of(), hatch.nudgedFixed());
            assertEquals(Set.of(BASE, TIP), hatch.rolled().keySet());
            assertTrue(windowOf(picked).contains(hatch.rolled().get(TIP).rgb()), "seed " + seed);
            Map<VariantLayer, LayerColour> shown = new HashMap<>(hatch.rolled());
            shown.put(CREST, picked);
            assertTrue(smallestDistance(LINKED, shown) >= MIN_DIFFERENCE, "seed " + seed);
        }
    }

    @Test
    void aFollowerKeepsItsOffsetWhenItsLeadIsNudged() {
        int moved = 0;
        for (int seed = 0; seed < ROLLS; seed++) {
            Map<VariantLayer, LayerColour> first =
                    lab(LINKED, egg(), gates(0, 0, 1), seed).rolled();
            Map<VariantLayer, LayerColour> nudged =
                    lab(LINKED, egg(), gates(0, MIN_DIFFERENCE, 1), seed).rolled();
            if (first.equals(nudged) || crestToTip(first) < MIN_DIFFERENCE) {
                continue;
            }
            moved++;
            assertNotEquals(first.get(CREST), nudged.get(CREST), "the lead did not move");
            assertEquals(
                    lightnessOf(first.get(TIP)) - lightnessOf(first.get(CREST)),
                    lightnessOf(nudged.get(TIP)) - lightnessOf(nudged.get(CREST)),
                    LIGHTNESS_ROUNDING,
                    "lightness, seed " + seed);
            float before = hueOf(first.get(TIP)) - hueOf(first.get(CREST));
            float after = hueOf(nudged.get(TIP)) - hueOf(nudged.get(CREST));
            assertEquals(
                    0, Mth.degreesDifference(before, after), HUE_ROUNDING, "hue, seed " + seed);
        }
        assertTrue(moved > 0, "no lead was nudged");
    }

    /**
     * One draw, and the tip comes too close to its own crest. A move of both keeps their offset, so
     * the tip moves alone first, in the crest's window. The crest stays, unless the base is near.
     */
    @Test
    void aFollowerTooCloseToItsLeadMovesAloneFirst() {
        int movedAlone = 0;
        for (int seed = 0; seed < ROLLS; seed++) {
            Map<VariantLayer, LayerColour> first =
                    lab(LINKED, egg(), gates(0, 0, 1), seed).rolled();
            if (crestToTip(first) >= MIN_DIFFERENCE) {
                continue;
            }
            HatchColours.Result hatch = lab(LINKED, egg(), gates(0, MIN_DIFFERENCE, 1), seed);
            assertTipInTheWindow(hatch, seed);
            double smallest = smallestDistance(LINKED, hatch.rolled());
            assertTrue(smallest >= MIN_DIFFERENCE, "seed " + seed + " at " + smallest);
            if (hatch.rolled().get(CREST).equals(first.get(CREST))) {
                movedAlone++;
            }
        }
        assertTrue(movedAlone > 0, "no follower moved alone");
    }

    private static double crestToTip(Map<VariantLayer, LayerColour> colours) {
        return smallestDistance(LINKED, Map.of(CREST, colours.get(CREST), TIP, colours.get(TIP)));
    }

    @Test
    void anOffsetLayerEqualsItsSourceAndTheOffset() {
        Palette.Offset offset = new Palette.Offset("belly", 20, -10, -12);
        Look look = look(layer(BASE, WARM), layer(BELLY, WARM), offsetLayer(BACK, offset));

        for (int seed = 0; seed < ROLLS; seed++) {
            for (ColourGates gates : List.of(gates(1), gates(0, MIN_DIFFERENCE, 1))) {
                for (DinoData genome : List.of(egg(), halfWolf())) {
                    Map<VariantLayer, LayerColour> rolled = lab(look, genome, gates, seed).rolled();
                    assertEquals(offset.apply(rolled.get(BELLY)), rolled.get(BACK), "seed " + seed);
                }
            }
        }
    }

    /**
     * The player coloured the stripes as the outline of a green belly. A blue belly stays; each
     * green one is drawn again, though the green itself is far from the stripes.
     */
    @Test
    void aUnitWhoseOffsetLayerComesTooCloseIsDrawnAgain() {
        Palette.Offset offset = new Palette.Offset("belly", 0, 0, -20);
        Palette green = palette(120, 120, 50, 50, 50, 50, 10);
        Palette blue = palette(240, 240, 50, 50, 50, 50, 10);
        Look look =
                look(layer(BELLY, green, blue), offsetLayer(BACK, offset), layer(STRIPES, WARM));
        LayerColour greenBelly = LayerColour.of(Palette.rgbOf(120, 50, 50));
        LayerColour blueBelly = LayerColour.of(Palette.rgbOf(240, 50, 50));
        DinoData genome = egg().withLayerColours(Map.of(STRIPES, offset.apply(greenBelly)));

        boolean didDrawGreen = false;
        for (int seed = 0; seed < 100; seed++) {
            assertEquals(
                    Map.of(BELLY, blueBelly, BACK, offset.apply(blueBelly)),
                    lab(look, genome, gates(0, MIN_DIFFERENCE, 64), seed).rolled());
            LayerColour firstDraw = lab(look, genome, gates(0, 0, 64), seed).rolled().get(BELLY);
            didDrawGreen |= firstDraw.equals(greenBelly);
        }
        assertTrue(didDrawGreen, "no first draw was green");
    }

    // The player's colours and the inherited ones

    /**
     * The player gave the back nearly the colour of the belly. The belly comes first and stays, the
     * clone's back moves, and the base and the stripes keep away from the moved back.
     */
    @Test
    void aFixedPairThatIsTooCloseIsNudgedInTheCloneOnlyBeforeTheRoll() {
        Look look =
                look(layer(BASE, ANY), layer(BELLY, ANY), layer(BACK, ANY), layer(STRIPES, ANY));
        LayerColour belly = new LayerColour(0x806040, 90, 100, 100);
        LayerColour back = new LayerColour(0x826140, 100, 90, 100);
        DinoData drive = egg().withLayerColours(Map.of(BELLY, belly, BACK, back));
        DinoData before = drive.copy();

        for (int seed = 0; seed < ROLLS; seed++) {
            HatchColours.Result hatch = lab(look, drive, gates(0), seed);

            assertEquals(before, drive, "the drive's genome changed");
            assertEquals(Set.of(BACK), hatch.nudgedFixed().keySet());
            LayerColour moved = hatch.nudgedFixed().get(BACK);
            assertEquals(back.opacityPercent(), moved.opacityPercent());
            assertEquals(Set.of(BASE, STRIPES), hatch.rolled().keySet());
            Map<VariantLayer, LayerColour> shown = new HashMap<>(hatch.rolled());
            shown.put(BELLY, belly);
            shown.put(BACK, moved);
            assertTrue(smallestDistance(look, shown) >= MIN_DIFFERENCE, "seed " + seed);
        }
    }

    /**
     * With a family chance of 1 a nest egg rolls its belly as before the families: one palette in
     * two is the one far from the base. A lab egg with the same seed always matches.
     */
    @Test
    void aNestRollNeverRunsTheFamilyDraw() {
        int matchedOnlyInTheLab = 0;
        for (int seed = 0; seed < 200; seed++) {
            Map<VariantLayer, LayerColour> young = nest(APART, egg(), gates(1), seed).rolled();
            assertEquals(plainRoll(APART, seed), young, "seed " + seed);
            Map<VariantLayer, LayerColour> clone = lab(APART, egg(), gates(1), seed).rolled();
            assertTrue(windowOf(clone.get(BASE)).contains(clone.get(BELLY).rgb()), "seed " + seed);
            if (!windowOf(young.get(BASE)).contains(young.get(BELLY).rgb())) {
                matchedOnlyInTheLab++;
            }
        }
        assertTrue(matchedOnlyInTheLab > 50, "far bellies of 200 young: " + matchedOnlyInTheLab);
    }

    @Test
    void aNestRollKeepsACloseInheritedPairBitForBit() {
        Look look = look(layer(BASE, ANY), layer(BELLY, ANY), layer(BACK, ANY));
        Map<VariantLayer, LayerColour> inherited =
                Map.of(BELLY, LayerColour.of(0x806040), BACK, LayerColour.of(0x886440));
        assertEquals(2.0, smallestDistance(look, inherited), 0.1);
        DinoData young = egg().withLayerColours(inherited);

        for (int seed = 0; seed < 200; seed++) {
            HatchColours.Result hatch = nest(look, young, ColourGates.DEFAULTS, seed);
            assertEquals(Map.of(), hatch.nudgedFixed());
            assertEquals(Set.of(BASE), hatch.rolled().keySet());
            assertEquals(inherited, young.layerColours());
            HatchColours.Result clone = lab(look, young, ColourGates.DEFAULTS, seed);
            assertEquals(Set.of(BACK), clone.nudgedFixed().keySet(), "a lab egg parts the pair");
        }
    }

    @Test
    void withNoFamilyAndNoLinkTheRollIsTodaysRoll() {
        Look look = look(layer(BASE, WARM, palette(200, 220, 10, 20, 60, 70, 3)));
        for (int seed = 0; seed < 100; seed++) {
            assertEquals(
                    plainRoll(look, seed),
                    lab(look, egg(), ColourGates.DEFAULTS, seed).rolled(),
                    "seed " + seed);
        }
    }

    /** An animal draws one variant, so only the layers of that variant get a colour. */
    @Test
    void onlyTheDrawnVariantGetsColours() {
        VariantLayer sornaBase = new VariantLayer("sorna", "base");
        Look look =
                look(layer(BASE, WARM), layer(BELLY, ANY), layer(sornaBase, WARM))
                        .withVariants(List.of(LookRowsTest.SORNA));
        Phenotype sorna = new Phenotype(Optional.of("sorna"), Optional.empty(), Optional.empty());
        DinoData genome =
                egg().withLookChoices(
                                new LookChoices(
                                        sorna, Optional.empty(), Optional.empty(), List.of()));

        assertEquals(Set.of(sornaBase), lab(look, genome, gates(1), 1).rolled().keySet());
        assertEquals(Set.of(BASE, BELLY), lab(look, egg(), gates(1), 1).rolled().keySet());
    }

    // Mixed looks

    /**
     * Young of a Nublar and a Sorna Brachiosaurus: each layer that a young draws has a colour of
     * its own, also the layers that are not of the set of its model.
     */
    @Test
    void aMixedLookHatchesWithAColourOnEveryDrawnLayer() {
        SpeciesData species = SpeciesData.FALLBACK.withLook(brachiosaurus(ANY, ANY));
        List<SkinSet> sets = SkinSets.of(species);
        DinoData mother = MixedLookTest.whole("", Gender.FEMALE);
        DinoData father = MixedLookTest.whole("sorna", Gender.MALE);
        int mixed = 0;
        for (int seed = 0; seed < 200; seed++) {
            RandomSource random = randomOf(seed);
            Phenotype young =
                    MixedLook.ofParents(
                            MixedLookTest.BRACHIOSAURUS, sets, mother, father, Gender.MALE, random);
            Set<VariantLayer> drawn = new HashSet<>();
            drawn.add(new VariantLayer(young.modelVariant(), "base"));
            drawn.addAll(
                    young.layers()
                            .map(LayerPicks::order)
                            .orElseGet(() ->
                                    LookRows.defaultOrder(
                                            MixedLookTest.BRACHIOSAURUS,
                                            sets,
                                            young.modelVariant(),
                                            Gender.MALE)));

            HatchColours.Result hatch = rollLook(species, MixedLookTest.BRACHIOSAURUS, young, seed);

            assertEquals(drawn, hatch.rolled().keySet(), "seed " + seed);
            assertTrue(smallestDistance(hatch.rolled().values()) >= MIN_DIFFERENCE, "seed " + seed);
            mixed += young.layers().isPresent() ? 1 : 0;
        }
        assertTrue(mixed > 100, "young of a mixed look: " + mixed);
    }

    /** The Nublar palettes are blue and the Sorna ones orange. */
    @Test
    void aLayerOfAnotherSetRollsFromThatSetsPalette() {
        Palette blue = palette(200, 220, 40, 60, 20, 80, 10);
        Palette orange = palette(20, 40, 40, 60, 20, 80, 10);
        SpeciesData species = SpeciesData.FALLBACK.withLook(brachiosaurus(blue, orange));
        Phenotype look = sornaBellyAndRed();

        for (int seed = 0; seed < 200; seed++) {
            Map<VariantLayer, LayerColour> rolled =
                    rollLook(species, MixedLookTest.BRACHIOSAURUS, look, seed).rolled();
            assertEquals(Set.of(BASE, SORNA_BELLY, SORNA_RED, BACK), rolled.keySet());
            rolled.forEach((layer, colour) ->
                    assertEquals(
                            layer.variant().isEmpty() ? 210 : 30,
                            hueOf(colour),
                            10 + HUE_ROUNDING,
                            layer.toString()));
        }
    }

    /** Every layer of both sets has one palette of one colour, so each roll needs the nudge. */
    @Test
    void twoEqualDrawnColoursOfLayersOfTwoSetsAreNudgedApartToThreePointFive() {
        Palette one = palette(100, 100, 50, 50, 40, 40, 10);
        SpeciesData species = SpeciesData.FALLBACK.withLook(brachiosaurus(one, one));

        for (int seed = 0; seed < 50; seed++) {
            Map<VariantLayer, LayerColour> rolled =
                    rollLook(species, MixedLookTest.BRACHIOSAURUS, sornaBellyAndRed(), seed)
                            .rolled();
            assertEquals(4, Set.copyOf(rolled.values()).size(), rolled.toString());
            assertTrue(smallestDistance(rolled.values()) >= 3.5, "seed " + seed);
        }
        // The player gave the base and the Sorna belly one colour: the clone has them apart.
        LayerColour green = LayerColour.of(0x4D9933);
        DinoData picked =
                withLook(egg(), sornaBellyAndRed())
                        .withLayerColours(Map.of(BASE, green, SORNA_BELLY, green));
        HatchColours.Result clone =
                roll(species, MixedLookTest.BRACHIOSAURUS, picked, EggOrigin.LAB, gates(0), 1);
        assertEquals(Set.of(SORNA_BELLY), clone.nudgedFixed().keySet());
        assertTrue(smallestDistance(List.of(green, clone.nudgedFixed().get(SORNA_BELLY))) >= 3.5);
    }

    /** With a chance of 1 the Sorna belly and red always match the base that the young draws. */
    @Test
    void aMemberOfAnotherSetMatchesTheBaseOfTheAnimal() {
        SpeciesData species = SpeciesData.FALLBACK.withLook(brachiosaurus(WARM, ANY));
        DinoData egg = withLook(egg(), sornaBellyAndRed());
        for (int seed = 0; seed < 200; seed++) {
            Map<VariantLayer, LayerColour> rolled =
                    roll(species, MixedLookTest.BRACHIOSAURUS, egg, EggOrigin.LAB, gates(1), seed)
                            .rolled();
            Window window = windowOf(rolled.get(BASE));
            assertTrue(window.contains(rolled.get(SORNA_BELLY).rgb()), "seed " + seed);
            assertTrue(window.contains(rolled.get(SORNA_RED).rgb()), "seed " + seed);
        }
    }

    /**
     * Every colour layer of the six files but the fitted crest is a row of its sex, so the table
     * changes no other colour of a hatch.
     */
    @Test
    void theLayerTableChangesNoColourOfAShippedSpecies() {
        for (String name : SpeciesDataCodecTest.SHIPPED) {
            SpeciesData species = SpeciesDataCodecTest.shippedWithNoCrest(name);
            var rows = new SpeciesLayers.OfSpecies(Constants.modLoc(name));
            for (int seed = 0; seed < 20; seed++) {
                HatchColours.Result hatch =
                        roll(species, rows, egg(), EggOrigin.LAB, gates(0.5), seed);
                assertFalse(hatch.rolled().isEmpty(), name);
                assertEquals(
                        roll(species, null, egg(), EggOrigin.LAB, gates(0.5), seed), hatch, name);
            }
        }
    }

    /** The file has a colour for the fitted crest, and a whole raptor shows none of it. */
    @Test
    void aWholeRaptorGetsNoColourForTheCrestOfAnotherModel() {
        VariantLayer sornaCrest = new VariantLayer("sorna", "crest");
        Look look =
                look(
                                layer(BASE, WARM),
                                layer(BELLY, ANY),
                                layer(STRIPES, ANY),
                                layer(CREST, ANY),
                                layer(sornaCrest, ANY))
                        .withVariants(List.of(LookRowsTest.SORNA));
        SpeciesData species = SpeciesData.FALLBACK.withLook(look);
        Phenotype whole = MixedLookTest.whole("", Gender.MALE).lookChoices().phenotype();
        Phenotype crested =
                whole.withLayers(new LayerPicks(Map.of(), List.of(BELLY, STRIPES, sornaCrest)));

        assertEquals(
                Set.of(BASE, BELLY, STRIPES),
                rollLook(species, LookRowsTest.RAPTOR_ROWS, whole, 1).rolled().keySet());
        assertEquals(
                Set.of(BASE, BELLY, STRIPES, sornaCrest),
                rollLook(species, LookRowsTest.RAPTOR_ROWS, crested, 1).rolled().keySet());
    }

    /**
     * An albino saves the colours that it would have with no condition, and these are apart. The
     * white of its look is only drawn, so its layers are not moved for it.
     */
    @Test
    void theShadeCheckReadsTheColourBeforeAPigmentCondition() {
        Palette one = palette(100, 100, 50, 50, 40, 40, 10);
        SpeciesData species = SpeciesData.FALLBACK.withLook(brachiosaurus(one, one));
        PigmentGenes albino =
                PigmentGenes.NORMAL.with(
                        PigmentGene.DARK, PigmentCondition.ALBINO, PigmentCondition.ALBINO);
        DinoData normal = withLook(egg(), sornaBellyAndRed());
        DinoData white = normal.withPigment(albino);
        assertEquals(List.of(PigmentCondition.ALBINO), white.pigment().shown());

        for (int seed = 0; seed < 50; seed++) {
            HatchColours.Result hatch =
                    roll(
                            species,
                            MixedLookTest.BRACHIOSAURUS,
                            white,
                            EggOrigin.LAB,
                            gates(0),
                            seed);
            assertEquals(
                    roll(
                            species,
                            MixedLookTest.BRACHIOSAURUS,
                            normal,
                            EggOrigin.LAB,
                            gates(0),
                            seed),
                    hatch);
            assertTrue(smallestDistance(hatch.rolled().values()) >= 3.5, "seed " + seed);
        }
    }

    /** The colour layers of both Brachiosaurus sets, each set with one palette for all. */
    private static Look brachiosaurus(Palette nublar, Palette sorna) {
        return look(
                        layer(BASE, nublar),
                        layer(BACK, nublar),
                        layer(BELLY, nublar),
                        layer(VariantLayer.ownSet("blue"), nublar),
                        layer(new VariantLayer("sorna", "base"), sorna),
                        layer(SORNA_RED, sorna),
                        layer(SORNA_BELLY, sorna),
                        layer(new VariantLayer("sorna", "stripes"), sorna))
                .withVariants(List.of(LookRowsTest.SORNA));
    }

    /** A Nublar body with its back, and the red and the belly of Sorna. */
    private static Phenotype sornaBellyAndRed() {
        return new Phenotype(
                Optional.of(""),
                Optional.empty(),
                Optional.of(
                        new LayerPicks(Map.of("base", ""), List.of(SORNA_RED, SORNA_BELLY, BACK))));
    }

    private static DinoData withLook(DinoData genome, Phenotype look) {
        return genome.withLookChoices(
                new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));
    }

    /** A lab clone of this look, with no family match. */
    private static HatchColours.Result rollLook(
            SpeciesData species, LookRows.Fitted rows, Phenotype look, long seed) {
        return roll(species, rows, withLook(egg(), look), EggOrigin.LAB, gates(0), seed);
    }

    /** The smallest distance of any two colours. The layers of these tests are painted alike. */
    private static double smallestDistance(Collection<LayerColour> colours) {
        List<Integer> drawn =
                colours.stream()
                        .map(colour -> LayerTint.drawn(colour, layer(BASE, ANY), null))
                        .toList();
        double smallest = Double.POSITIVE_INFINITY;
        for (int first = 0; first < drawn.size(); first++) {
            for (int second = first + 1; second < drawn.size(); second++) {
                smallest =
                        Math.min(
                                smallest,
                                ColourDistance.deltaE00(drawn.get(first), drawn.get(second)));
            }
        }
        return smallest;
    }

    // Helpers

    /** The roll before this rule: each layer in turn, a palette and then a colour in it. */
    private static Map<VariantLayer, LayerColour> plainRoll(Look look, long seed) {
        RandomSource random = randomOf(seed);
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (Palette.Layer layer : look.palettes()) {
            Palette palette = Palette.pick(layer.palettes(), random).orElseThrow();
            colours.put(layer.key(), palette.roll(random, layer.centre(), look.colourRange()));
        }
        return colours;
    }

    private static HatchColours.Result lab(
            Look look, DinoData genome, ColourGates gates, long seed) {
        return roll(look, genome, EggOrigin.LAB, gates, seed);
    }

    private static HatchColours.Result nest(
            Look look, DinoData genome, ColourGates gates, long seed) {
        return roll(look, genome, EggOrigin.NEST, gates, seed);
    }

    /** A roll with no layer table: these looks name their layers as they like. */
    private static HatchColours.Result roll(
            Look look, DinoData genome, EggOrigin origin, ColourGates gates, long seed) {
        return roll(SpeciesData.FALLBACK.withLook(look), null, genome, origin, gates, seed);
    }

    private static HatchColours.Result roll(
            SpeciesData species,
            LookRows.@Nullable Fitted rows,
            DinoData genome,
            EggOrigin origin,
            ColourGates gates,
            long seed) {
        return HatchColours.roll(
                species,
                rows,
                Gender.MALE,
                genome,
                origin,
                GeneTable.current(),
                EditGates.DEFAULTS,
                gates,
                randomOf(seed));
    }

    /** Small seeds next to each other give nearly the same first draw, so the seed is mixed. */
    private static RandomSource randomOf(long seed) {
        return RandomSource.create(HashCommon.mix(seed));
    }

    /** The smallest distance of any two layers as they draw. */
    private static double smallestDistance(Look look, Map<VariantLayer, LayerColour> colours) {
        double smallest = Double.POSITIVE_INFINITY;
        List<Integer> before = new ArrayList<>();
        for (ColourUnits.Unit unit : ColourUnits.of(look, VariantLayer.OWN_SET, Gender.MALE)) {
            smallest = Math.min(smallest, ColourUnits.smallestDistance(unit, colours, before));
            before.addAll(ColourUnits.drawn(unit, colours));
        }
        return smallest;
    }

    private static Window windowOf(LayerColour lead) {
        return windowOf(lead, HUE_SPAN);
    }

    private static Window windowOf(LayerColour lead, int hueSpan) {
        int step = ColourGates.DEFAULTS.lightnessStep();
        return new Window(hueOf(lead), hueSpan, lightnessOf(lead), step);
    }

    private static float hueOf(LayerColour colour) {
        return LayerTint.hueOf(colour.rgb()) * 360;
    }

    private static double saturationOf(LayerColour colour) {
        return LayerTint.saturationOf(colour.rgb()) * 100;
    }

    private static double lightnessOf(LayerColour colour) {
        return ColourDistance.hslLightness(colour.rgb());
    }

    private static ColourGates gates(double familyChance) {
        return gates(familyChance, MIN_DIFFERENCE, MAX_DRAWS);
    }

    /** With a least difference of 0 every first draw passes. */
    private static ColourGates gates(double familyChance, double minDifference, int maxDraws) {
        ColourGates defaults = ColourGates.DEFAULTS;
        return new ColourGates(
                familyChance,
                defaults.familyHueSpan(),
                defaults.lightnessStep(),
                minDifference,
                maxDraws,
                defaults.donorTintStrength());
    }

    /** A genome with no donor. A pig stands in for a dinosaur, which no unit test can register. */
    private static DinoData egg() {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.PIG);
        genome.setBasePercentage(100);
        return genome;
    }

    private static DinoData halfWolf() {
        DinoData genome = egg();
        genome.setBasePercentage(HALF);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.WOLF, null), HALF);
        return genome;
    }

    private static Look look(Palette.Layer... layers) {
        return new Look(Optional.empty(), List.of(), List.of(layers));
    }

    private static Look linkedLook(Palette.Layer... layers) {
        return new Look(
                Optional.empty(),
                LayerColour.MAX_RGB,
                List.of(),
                List.of(layers),
                Look.DEFAULT_COLOUR_RANGE,
                List.of(),
                List.of(new ColourLink("crest", "tip")));
    }

    /** A layer with a median, so that its drawn colour follows the lightness of its saved one. */
    private static Palette.Layer layer(VariantLayer key, Palette... palettes) {
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(palettes),
                Optional.empty(),
                Optional.of(new Palette.Median(40, 45)));
    }

    /** An offset layer, with the median of a texture that is painted by the same offset. */
    private static Palette.Layer offsetLayer(VariantLayer key, Palette.Offset offset) {
        return new Palette.Layer(
                key,
                Optional.empty(),
                List.of(),
                Optional.of(offset),
                Optional.of(new Palette.Median(40 + offset.saturation(), 45 + offset.lightness())));
    }

    private static Palette palette(
            int hueMin,
            int hueMax,
            int saturationMin,
            int saturationMax,
            int lightnessMin,
            int lightnessMax,
            int weight) {
        return new Palette(
                new InclusiveRange<>(hueMin, hueMax),
                new InclusiveRange<>(saturationMin, saturationMax),
                new InclusiveRange<>(lightnessMin, lightnessMax),
                weight);
    }

    private static Look shippedLook(String species) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        try (var stream = HatchColoursTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            var json =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
            return SpeciesData.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow().look();
        }
    }

    /** What the mod's logger writes while the task runs. */
    private static String logOf(Runnable task) {
        var output = new StringWriter();
        var appender = WriterAppender.newBuilder().setName("hatch-test").setTarget(output).build();
        var logger = (Logger) LogManager.getLogger(Constants.LOG.getName());
        appender.start();
        logger.addAppender(appender);
        try {
            task.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString();
    }
}
