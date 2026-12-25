package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData.ColourLink;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.ARGB;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@link ApplyColours}: what the server makes of the colours of an Apply and of a saved preset
 * (D796). A colour that comes too close to another layer is stored a little shifted, a link
 * follower moves with its lead and never alone, and while the colour gene is locked only the donor
 * swatch of a colour counts. The horse stands in for a dinosaur, with the facts of one.
 */
class ApplyColoursTest {
    private static final double MIN_DIFFERENCE = ColourGates.DEFAULTS.minDifference();
    private static final UUID DRIVE_ID = UUID.fromString("00000000-0000-0000-0000-00000000d021");
    private static final int MENU = 4;

    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");
    private static final VariantLayer BACK = VariantLayer.ownSet("back");
    private static final VariantLayer CREST = VariantLayer.ownSet("crest");
    private static final VariantLayer TIP = VariantLayer.ownSet("tip");
    private static final VariantLayer RIM = VariantLayer.ownSet("rim");
    private static final VariantLayer SORNA_BELLY = new VariantLayer("sorna", "belly");

    /** The colour of the base in most tests: a brown in the middle of the lightness range. */
    private static final LayerColour BROWN = hsl(20, 40, 40);

    private static final LayerColour GREEN = hsl(120, 40, 40);
    private static final int TURTLE_RGB = 0x2E5A1C;

    /** The second swatch of a coat with one colour. */
    private static final int DARK_TURTLE_RGB = ARGB.scaleRGB(TURTLE_RGB, 0.75F) & 0xFFFFFF;

    private static final int FOX_RGB = 0xC8641E;

    /** Three layers with no link. */
    private static final BaseSpecies PLAIN =
            species(List.of(layer(BASE), layer(BELLY), layer(BACK)));

    /** Two links: the belly follows the base, and the tip follows the crest. */
    private static final BaseSpecies LINKED =
            species(
                    List.of(layer(BASE), layer(BELLY), layer(CREST), layer(TIP), layer(BACK)),
                    new ColourLink("base", "belly"),
                    new ColourLink("crest", "tip"));

    private Map<EntityType<?>, GeneData> loadedBefore = Map.of();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void publishTheDonors() {
        this.loadedBefore = GeneTable.loaded().animals();
        GeneTable.publishLoaded(
                Map.of(
                        EntityTypes.TURTLE,
                        new GeneData(Map.of(), Map.of("base", List.of(TURTLE_RGB))),
                        EntityTypes.FOX,
                        new GeneData(Map.of(), Map.of("base", List.of(FOX_RGB)))));
    }

    @AfterEach
    void restoreTheTable() {
        GeneTable.publishLoaded(this.loadedBefore);
    }

    // The nudge

    @Test
    void aPickWithin34IsNudgedTo35OrMore() {
        LayerColour pick = shadeBesideBrown(3.2, 3.45);

        Map<VariantLayer, LayerColour> stored =
                resolved(Map.of(BASE, BROWN), Map.of(BASE, BROWN, BELLY, pick), PLAIN);

        assertEquals(BROWN, stored.get(BASE), "the other layer stays");
        assertNotEquals(pick, stored.get(BELLY));
        assertApart(stored.get(BASE), stored.get(BELLY));
        assertEquals(Optional.empty(), stored.get(BELLY).swatch(), "the drive allows free colours");
    }

    @Test
    void aPickAt36IsSavedBitForBit() {
        LayerColour pick = shadeBesideBrown(MIN_DIFFERENCE, 3.7);
        Map<VariantLayer, LayerColour> wish = Map.of(BASE, BROWN, BELLY, pick);

        assertEquals(wish, resolved(Map.of(BASE, BROWN), wish, PLAIN));
        Map<VariantLayer, LayerColour> closer =
                Map.of(BASE, BROWN, BELLY, shadeBesideBrown(3.2, MIN_DIFFERENCE));
        assertNotEquals(
                closer, resolved(Map.of(BASE, BROWN), closer, PLAIN), "a closer one is moved");
    }

    /**
     * The weaker tint mixes the belly with its painted colour, and the mix is the colour of the
     * base. The test of the two saved colours would see no conflict.
     */
    @Test
    void aTintStrengthEditThatBringsTwoLayersTo34NudgesTheEditedOne() {
        LayerColour strong = GREEN;
        LayerColour weak = new LayerColour(GREEN.rgb(), 100, 100, 40);
        LayerColour mix = LayerColour.of(drawn(weak));
        assertApart(mix, strong);
        assertTrue(distance(mix, weak) < MIN_DIFFERENCE, "the weak tint gives the base's colour");

        Map<VariantLayer, LayerColour> stored =
                resolved(Map.of(BASE, mix, BELLY, strong), Map.of(BASE, mix, BELLY, weak), PLAIN);

        assertEquals(mix, stored.get(BASE));
        assertApart(stored.get(BASE), stored.get(BELLY));
        assertNotEquals(weak.rgb(), stored.get(BELLY).rgb());
        assertEquals(40, stored.get(BELLY).tintStrengthPercent());
    }

    /** Each edit looks at the layers that it changes: an old pair that is too close stays. */
    @Test
    void twoUntouchedLayersAreNotChecked() {
        LayerColour close = shadeBesideBrown(0.5, 2);
        Map<VariantLayer, LayerColour> wish = Map.of(BASE, BROWN, BELLY, close, BACK, GREEN);

        assertEquals(wish, resolved(Map.of(BASE, BROWN, BELLY, close), wish, PLAIN));
        assertNotEquals(
                wish, resolved(Map.of(BASE, BROWN), wish, PLAIN), "the same pair as a new pick");
    }

    /** No animal has the layers of both sexes, so two of them may share a shade. */
    @Test
    void aMaleLayerAndAFemaleLayerMayLookAlike() {
        BaseSpecies species =
                species(List.of(layer(BELLY, Gender.MALE), layer(BACK, Gender.FEMALE)));
        Map<VariantLayer, LayerColour> wish = Map.of(BELLY, BROWN, BACK, BROWN);

        assertEquals(wish, resolved(Map.of(), wish, species));
        assertEquals(
                Optional.empty(),
                ApplyColours.firstClosePair(genome(wish), species, MIN_DIFFERENCE));
        assertNotEquals(wish, resolved(Map.of(), wish, PLAIN), "both on one animal");
    }

    /** The rim has no colour of its own, so it hatches as its source with the offset. */
    @Test
    void anEditedSourceIsNudgedWhenItsOffsetLayerComesTooClose() {
        Palette.Layer rim = rim(new Palette.Offset("crest", 0, 0, -20));
        BaseSpecies species = species(List.of(layer(BASE), layer(CREST), rim));
        LayerColour crest = hsl(20, 40, 60);
        assertApart(BROWN, crest);
        assertTrue(rimDistance(BROWN, rim, crest) < MIN_DIFFERENCE, "the rim is the base");

        Map<VariantLayer, LayerColour> stored =
                resolved(Map.of(BASE, BROWN), Map.of(BASE, BROWN, CREST, crest), species);

        assertNotEquals(crest, stored.get(CREST));
        assertFalse(stored.containsKey(RIM), "the rim still follows");
        assertTrue(rimDistance(BROWN, rim, stored.get(CREST)) >= MIN_DIFFERENCE);
        assertApart(BROWN, stored.get(CREST));
    }

    // Linked layers

    @Test
    void aMovedLeadMovesItsFollowerBySixtyDegrees() {
        LayerColour crest = hsl(20, 40, 40);
        LayerColour tip = hsl(35, 45, 43);
        LayerColour moved = hsl(80, 50, 35);

        Map<VariantLayer, LayerColour> stored =
                resolved(Map.of(CREST, crest, TIP, tip), Map.of(CREST, moved, TIP, tip), LINKED);

        assertEquals(moved, stored.get(CREST));
        LayerColour follower = stored.get(TIP);
        assertEquals(95, LayerTint.hueOf(follower.rgb()) * 360, 1.5);
        assertEquals(55, LayerTint.saturationOf(follower.rgb()) * 100, 1.5);
        assertEquals(38, ColourDistance.hslLightness(follower.rgb()), 1);
    }

    @Test
    void aFollowerEditedAloneIsRefusedWithItsLead() {
        DinoData stored = genome(Map.of(BASE, BROWN, BELLY, hsl(30, 40, 43)));
        DinoData wish = genome(Map.of(BASE, BROWN, BELLY, GREEN));
        EditContext context = context(freeDrive(), LINKED);

        assertEquals(EditVerdict.COLOUR_LINKED_FOLLOWER, EditRules.check(wish, context, stored));
        assertEquals(
                Optional.of(BASE), ApplyColours.leadOfFollowerEditedAlone(wish, stored, context));

        DinoData cleared = genome(Map.of(BASE, BROWN));
        assertEquals(EditVerdict.COLOUR_LINKED_FOLLOWER, EditRules.check(cleared, context, stored));

        DinoData withItsLead = genome(Map.of(BASE, hsl(200, 40, 40), BELLY, GREEN));
        assertEquals(EditVerdict.OK, EditRules.check(withItsLead, context, stored));
        assertEquals(EditVerdict.OK, EditRules.check(stored, context, stored));
        // The screen has no units, so it lets the wish through and the server decides.
        BaseSpecies onTheScreen =
                new BaseSpecies(true, false, false, LINKED.variants(), LINKED.colourLayers());
        assertEquals(
                EditVerdict.OK, EditRules.check(wish, context(freeDrive(), onTheScreen), stored));
    }

    @Test
    void ofTwoLinksTheSecondFollowerNamesTheSecondLead() {
        DinoData stored = genome(Map.of(CREST, BROWN, TIP, hsl(30, 40, 43)));
        DinoData wish = genome(Map.of(CREST, BROWN, TIP, GREEN));

        assertEquals(
                Optional.of(CREST),
                ApplyColours.leadOfFollowerEditedAlone(wish, stored, context(freeDrive(), LINKED)));
        assertEquals(Map.of(BELLY, BASE, TIP, CREST), ApplyColours.leadOfFollower(stored, LINKED));
    }

    @Test
    void aLeadThatLosesItsColourClearsItsFollower() {
        LayerColour tip = hsl(30, 40, 43);

        Map<VariantLayer, LayerColour> stored =
                resolved(
                        Map.of(CREST, BROWN, TIP, tip, BACK, GREEN),
                        Map.of(TIP, tip, BACK, GREEN),
                        LINKED);

        assertEquals(Map.of(BACK, GREEN), stored);
    }

    /** No step of the lead parts the two, so the follower moves alone, in its lead's window. */
    @Test
    void aFollowerTooCloseToItsLeadMovesInTheWindowOfTheLead() {
        LayerColour tip = shadeBesideBrown(0.5, 1.5);

        Map<VariantLayer, LayerColour> stored =
                resolved(Map.of(), Map.of(CREST, BROWN, TIP, tip), LINKED);

        assertEquals(BROWN, stored.get(CREST));
        assertApart(BROWN, stored.get(TIP));
        assertEquals(
                ColourDistance.hslLightness(BROWN.rgb()),
                ColourDistance.hslLightness(stored.get(TIP).rgb()),
                ColourGates.DEFAULTS.lightnessStep() + 1e-3);
    }

    /**
     * A drive with no Colour gene takes a follower's free colour away, while the lead's colour is a
     * donor swatch and stays. That is no edit of the follower, so the next edit still passes.
     */
    @Test
    void aColourThatTheLockDropsIsNoEditOfTheFollower() {
        DinoData stored =
                withTurtle(Map.of(BASE, LayerColour.of(TURTLE_RGB), BELLY, hsl(90, 40, 43)));
        DinoData wish = withTurtle(Map.of(BASE, LayerColour.of(TURTLE_RGB)));

        EditContext locked = context(lockedDrive(), LINKED);
        assertEquals(EditVerdict.OK, EditRules.check(wish, locked, stored));

        // An edit of the follower that the lock allows is still refused.
        DinoData other =
                withTurtle(
                        Map.of(
                                BASE,
                                LayerColour.of(TURTLE_RGB),
                                BELLY,
                                LayerColour.of(DARK_TURTLE_RGB)));
        assertEquals(EditVerdict.COLOUR_LINKED_FOLLOWER, EditRules.check(other, locked, wish));
    }

    /** Two new colours that are far apart: the follower takes the nearest colour of the window. */
    @Test
    void aNewFollowerColourEndsInTheWindowOfItsNewLead() {
        LayerColour red = hsl(0, 60, 40);
        Map<VariantLayer, LayerColour> wish = Map.of(CREST, red, TIP, GREEN);

        Map<VariantLayer, LayerColour> stored = resolved(Map.of(), wish, LINKED);

        assertEquals(red, stored.get(CREST));
        assertInWindow(red, stored.get(TIP));
        assertEquals(30, LayerTint.hueOf(stored.get(TIP).rgb()) * 360, 1.5);
        assertEquals(
                stored,
                ApplyColours.resolvedPreset(wish, genome(Map.of()), context(freeDrive(), LINKED)));
    }

    /** A preset can set both layers of a link: its follower colour counts, not the stored step. */
    @Test
    void aFollowerThatTheWishSetsWithItsLeadKeepsTheWishsColour() {
        Map<VariantLayer, LayerColour> wish =
                Map.of(CREST, hsl(200, 40, 40), TIP, hsl(215, 45, 43));

        assertEquals(wish, resolved(Map.of(CREST, BROWN, TIP, hsl(10, 40, 37)), wish, LINKED));
    }

    /**
     * No dark grey in the window of a dark grey lead looks different, so the lead gets lighter with
     * its follower until the two do.
     */
    @Test
    void aDarkLeadMovesUntilItsFollowerLooksDifferent() {
        LayerColour darkGrey = hsl(0, 0, 5);

        Map<VariantLayer, LayerColour> stored =
                resolved(Map.of(), Map.of(CREST, darkGrey, TIP, darkGrey), LINKED);

        assertNotEquals(darkGrey, stored.get(CREST));
        assertApart(stored.get(CREST), stored.get(TIP));
        assertInWindow(stored.get(CREST), stored.get(TIP));
    }

    // The lock

    /** A forged colour beside the swatch that the lead already has is no edit of the lead. */
    @Test
    void aForgedLeadDoesNotFreeItsFollower() {
        EditContext locked = context(lockedDrive(), LINKED);
        LayerColour swatch = LayerColour.of(TURTLE_RGB);
        LayerColour dark = LayerColour.of(DARK_TURTLE_RGB);
        LayerColour forged = LayerColour.of(0xFF00FF).withSwatch(TURTLE_RGB);
        DinoData stored =
                resolved(
                        withTurtle(Map.of(BASE, swatch, BELLY, dark)),
                        withTurtle(Map.of()),
                        locked);
        assertEquals(dark, stored.layerColour(BELLY).picked());

        DinoData wish = withTurtle(Map.of(BASE, forged, BELLY, swatch));
        assertEquals(EditVerdict.COLOUR_LINKED_FOLLOWER, EditRules.check(wish, locked, stored));
        assertEquals(
                Optional.of(BASE), ApplyColours.leadOfFollowerEditedAlone(wish, stored, locked));

        DinoData forgedAlone = withTurtle(Map.of(BASE, forged, BELLY, stored.layerColour(BELLY)));
        assertEquals(EditVerdict.OK, EditRules.check(forgedAlone, locked, stored));
        assertEquals(stored, resolved(forgedAlone, stored, locked));
    }

    /** One edit takes the fox out of the mix and sets both layers to the turtle's swatches. */
    @Test
    void aNewFollowerSwatchReplacesThatOfADonorThatLeft() {
        EditContext locked = context(lockedDrive(), LINKED);
        LayerColour fox = LayerColour.of(FOX_RGB);
        DinoData stored =
                resolved(
                        withDonor(EntityTypes.FOX, Map.of(BASE, fox, BELLY, fox)),
                        withDonor(EntityTypes.FOX, Map.of()),
                        locked);
        LayerColour dark = LayerColour.of(DARK_TURTLE_RGB);
        DinoData wish = withTurtle(Map.of(BASE, LayerColour.of(TURTLE_RGB), BELLY, dark));
        assertEquals(EditVerdict.OK, EditRules.check(wish, locked, stored));

        DinoData next = resolved(wish, stored, locked);

        assertEquals(dark, next.layerColour(BELLY).picked());
        assertInWindow(next.layerColour(BASE), next.layerColour(BELLY));
        assertEquals(EditVerdict.OK, EditRules.check(next, locked, next));
    }

    @Test
    void aNudgedSwatchKeepsItsSwatchAndPassesTheNextEdit() {
        EditContext locked = context(lockedDrive(), PLAIN);
        LayerColour swatch = LayerColour.of(TURTLE_RGB);
        DinoData first = withTurtle(Map.of(BASE, swatch));
        DinoData second = withTurtle(Map.of(BASE, swatch, BELLY, swatch));

        DinoData stored = resolved(second, first, locked);

        LayerColour belly = stored.layerColour(BELLY);
        assertEquals(swatch, stored.layerColour(BASE), "a swatch that did not move has no swatch");
        assertNotEquals(TURTLE_RGB, belly.rgb());
        assertEquals(Optional.of(TURTLE_RGB), belly.swatch());
        assertApart(swatch, belly);

        assertEquals(EditVerdict.OK, EditRules.check(stored, locked, stored));
        assertEquals(stored, resolved(stored, stored, locked), "the next edit keeps it");
        assertEquals(stored, EditRules.withoutLockedColours(stored, locked));
        // The same click again gives the same colour.
        assertEquals(stored, resolved(second, stored, locked));
    }

    @Test
    void aNudgedSwatchLeavesWithItsDonor() {
        EditContext locked = context(lockedDrive(), PLAIN);
        LayerColour swatch = LayerColour.of(TURTLE_RGB);
        DinoData stored =
                resolved(
                        withTurtle(Map.of(BASE, swatch, BELLY, swatch)),
                        withTurtle(Map.of()),
                        locked);
        assertTrue(stored.layerColours().values().stream().anyMatch(c -> c.swatch().isPresent()));

        DinoData withoutDonor = genome(stored.layerColours());

        assertEquals(Map.of(), EditRules.withoutLockedColours(withoutDonor, locked).layerColours());
        assertEquals(EditVerdict.COLOUR_LOCKED, EditRules.check(withoutDonor, locked, stored));
    }

    @Test
    void aForgedRgbBesideASwatchIsStoredAsTheServersNudge() {
        EditContext locked = context(lockedDrive(), PLAIN);
        LayerColour swatch = LayerColour.of(TURTLE_RGB);
        LayerColour forged = LayerColour.of(0xFF00FF).withSwatch(TURTLE_RGB);
        DinoData before = withTurtle(Map.of(BASE, swatch));
        DinoData wish = withTurtle(Map.of(BASE, swatch, BELLY, forged));
        assertEquals(EditVerdict.OK, EditRules.check(wish, locked, before));

        assertEquals(
                resolved(withTurtle(Map.of(BASE, swatch, BELLY, swatch)), before, locked),
                resolved(wish, before, locked));
        // With no other layer near, the swatch itself is stored.
        assertEquals(
                Map.of(BELLY, swatch),
                resolved(withTurtle(Map.of(BELLY, forged)), withTurtle(Map.of()), locked)
                        .layerColours());
        LayerColour forgedPercent =
                new LayerColour(0xFF00FF, 40, 100, 100, Optional.of(TURTLE_RGB));
        assertEquals(
                EditVerdict.COLOUR_LOCKED,
                EditRules.check(withTurtle(Map.of(BELLY, forgedPercent)), locked, before));
    }

    @Test
    void aFreeDriveStoresNoSwatch() {
        LayerColour nudged = BROWN.withSwatch(TURTLE_RGB);

        assertEquals(
                Map.of(BASE, BROWN, BACK, GREEN),
                resolved(
                        Map.of(BASE, nudged),
                        Map.of(BASE, nudged, BACK, GREEN.withSwatch(TURTLE_RGB)),
                        PLAIN));
    }

    // Looks of two skin sets

    /** The player gives the Sorna belly of a Nublar animal nearly the colour of its base. */
    @Test
    void anEditOfAMixedLookPartsTheLayersOfTwoSets() {
        BaseSpecies species = twoSets();
        DinoData stored = withSornaBelly(Map.of(BASE, BROWN));
        LayerColour close = shadeBesideBrown(0.5, 2);
        DinoData wish = withSornaBelly(Map.of(BASE, BROWN, SORNA_BELLY, close));
        EditContext context = context(freeDrive(), species);

        Map<VariantLayer, LayerColour> colours = resolved(wish, stored, context).layerColours();

        assertEquals(BROWN, colours.get(BASE));
        assertNotEquals(close, colours.get(SORNA_BELLY));
        assertApart(BROWN, colours.get(SORNA_BELLY));
        assertEquals(
                Optional.of(Map.entry(BASE, SORNA_BELLY)),
                ApplyColours.firstClosePair(wish, species, MIN_DIFFERENCE));
        // The belly of its own set is off, so its colour is not on the animal.
        DinoData own = withSornaBelly(Map.of(BASE, BROWN, BELLY, close));
        assertEquals(own.layerColours(), resolved(own, stored, context).layerColours());
        assertEquals(Optional.empty(), ApplyColours.firstClosePair(own, species, MIN_DIFFERENCE));
    }

    /** The belly follows the base, also when the two are of two sets. */
    @Test
    void aFollowerOfAnotherSetIsNotEditedAlone() {
        BaseSpecies species = twoSets(new ColourLink("base", "belly"));
        DinoData stored = withSornaBelly(Map.of(BASE, BROWN, SORNA_BELLY, hsl(30, 40, 43)));
        DinoData wish = withSornaBelly(Map.of(BASE, BROWN, SORNA_BELLY, GREEN));

        assertEquals(
                Optional.of(BASE),
                ApplyColours.leadOfFollowerEditedAlone(
                        wish, stored, context(freeDrive(), species)));
        assertEquals(Map.of(SORNA_BELLY, BASE), ApplyColours.leadOfFollower(stored, species));
    }

    /** The colour of a raptor's fitted crest is on no whole raptor, so it moves no other layer. */
    @Test
    void theCrestOfAnotherModelPlaysNoPartInAWholeAnimal() {
        BaseSpecies species = twoSets();
        DinoData wish = genome(Map.of(BASE, BROWN, CREST, BROWN));

        assertEquals(
                wish.layerColours(),
                resolved(wish, genome(Map.of()), context(freeDrive(), species)).layerColours());
        assertEquals(Optional.empty(), ApplyColours.firstClosePair(wish, species, MIN_DIFFERENCE));
    }

    /** The colours of a Nublar animal with the belly of Sorna in place of its own. */
    private static DinoData withSornaBelly(Map<VariantLayer, LayerColour> colours) {
        Phenotype look =
                new Phenotype(
                        Optional.of(""),
                        Optional.empty(),
                        Optional.of(new LayerPicks(Map.of("base", ""), List.of(SORNA_BELLY))));
        return genome(colours)
                .withLookChoices(
                        new LookChoices(look, Optional.empty(), Optional.empty(), List.of()));
    }

    /** The raptor of {@link LookRowsTest}: its base, belly and crest, and the belly of Sorna. */
    private static BaseSpecies twoSets(ColourLink... links) {
        BaseSpecies facts =
                species(
                        List.of(layer(BASE), layer(BELLY), layer(CREST), layer(SORNA_BELLY)),
                        links);
        return new BaseSpecies(
                true,
                false,
                false,
                List.of("", "sorna"),
                facts.colourLayers(),
                BaseSpecies.LookLists.NONE,
                List.of(),
                facts.colourUnits(),
                List.of(),
                LookRowsTest.setsOf(LookRowsTest.SORNA),
                LookRowsTest.RAPTOR_ROWS);
    }

    // The preset and the view

    @Test
    void aPresetIsResolvedAgainstItself() {
        LayerColour close = shadeBesideBrown(0.5, 2);
        // The genome's own colours play no part: the preset does not change them.
        DinoData genome = genome(Map.of(BACK, GREEN));

        Map<VariantLayer, LayerColour> preset =
                ApplyColours.resolvedPreset(
                        Map.of(BASE, BROWN, BELLY, close, BACK, LayerColour.UNSET),
                        genome,
                        context(freeDrive(), PLAIN));

        assertEquals(Set.of(BASE, BELLY), preset.keySet());
        assertApart(preset.get(BASE), preset.get(BELLY));
        Map<VariantLayer, LayerColour> apart = Map.of(BASE, BROWN, BELLY, GREEN);
        assertEquals(
                apart, ApplyColours.resolvedPreset(apart, genome, context(freeDrive(), PLAIN)));
    }

    /** The preset of a female can colour the layers of the male, who then shows them. */
    @Test
    void aPresetIsResolvedForTheOtherSexToo() {
        BaseSpecies species =
                species(
                        List.of(
                                layer(BASE),
                                layer(BELLY, Gender.MALE),
                                layer(BACK, Gender.MALE),
                                layer(CREST, Gender.FEMALE)));
        DinoData female = genome(Map.of()).withGenderChoice(GenderChoice.FEMALE, false);

        Map<VariantLayer, LayerColour> preset =
                ApplyColours.resolvedPreset(
                        Map.of(BASE, GREEN, BELLY, BROWN, BACK, BROWN, CREST, BROWN),
                        female,
                        context(freeDrive(), species));

        assertApart(preset.get(BELLY), preset.get(BACK));
        assertEquals(GREEN, preset.get(BASE));
        assertEquals(BROWN, preset.get(CREST), "no animal has it beside the layers of the male");
    }

    /** 15 layers that all look alike make 105 pairs: the view holds the first one only. */
    @Test
    void theFirstClosePairComesInUnitOrder() {
        List<Palette.Layer> layers = new ArrayList<>();
        Map<VariantLayer, LayerColour> colours = new HashMap<>();
        for (int i = 0; i < 14; i++) {
            layers.add(layer(VariantLayer.ownSet("spot_" + i)));
        }
        // The base leads the family, so it comes first, wherever the file has it.
        layers.add(7, layer(BASE));
        layers.forEach(layer -> colours.put(layer.key(), BROWN));
        DinoData genome = genome(colours);

        var pair = ApplyColours.firstClosePair(genome, species(layers), MIN_DIFFERENCE);

        assertEquals(Optional.of(Map.entry(BASE, VariantLayer.ownSet("spot_0"))), pair);
        EditViewPayload view =
                new EditViewPayload(
                        MENU,
                        2,
                        new HiddenColours(Map.of(BELLY, TURTLE_RGB)),
                        pair.map(p -> new EditViewPayload.ClosePair(p.getKey(), p.getValue())),
                        Map.of(TIP, CREST));
        RegistryFriendlyByteBuf buf = newBuffer();
        EditViewPayload.STREAM_CODEC.encode(buf, view);
        assertEquals(view, EditViewPayload.STREAM_CODEC.decode(buf));
        assertFalse(buf.isReadable());

        assertEquals(
                Optional.empty(),
                ApplyColours.firstClosePair(
                        genome(Map.of(BASE, BROWN, BELLY, GREEN)), PLAIN, MIN_DIFFERENCE));
    }

    /** The count of a map is checked before the map is made. */
    @Test
    void aViewOfTooManyLayersFailsTheDecode() {
        RegistryFriendlyByteBuf hidden = newBuffer();
        hidden.writeVarInt(MENU);
        hidden.writeVarInt(1);
        hidden.writeVarInt(DinoData.MAX_LAYER_COLOURS + 1);
        assertThrows(DecoderException.class, () -> EditViewPayload.STREAM_CODEC.decode(hidden));

        RegistryFriendlyByteBuf links = newBuffer();
        links.writeVarInt(MENU);
        links.writeVarInt(1);
        links.writeVarInt(0);
        links.writeBoolean(false);
        links.writeVarInt(DinoData.MAX_LAYER_COLOURS + 1);
        assertThrows(DecoderException.class, () -> EditViewPayload.STREAM_CODEC.decode(links));
    }

    // Fixtures

    /** What the server stores for a wish on a drive that allows every colour. */
    private static Map<VariantLayer, LayerColour> resolved(
            Map<VariantLayer, LayerColour> stored,
            Map<VariantLayer, LayerColour> wish,
            BaseSpecies species) {
        return resolved(genome(wish), genome(stored), context(freeDrive(), species)).layerColours();
    }

    private static DinoData resolved(DinoData wish, DinoData stored, EditContext context) {
        return ApplyColours.resolved(wish, stored, context, ColourGates.DEFAULTS);
    }

    private static EditContext context(DriveData drive, BaseSpecies species) {
        return new EditContext(drive, GeneTable.current(), EditGates.DEFAULTS, species);
    }

    private static DinoData genome(Map<VariantLayer, LayerColour> colours) {
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityTypes.HORSE);
        genome.setBasePercentage(100);
        return genome.withLayerColours(colours);
    }

    /** A genome with half a turtle, whose swatches a locked drive still offers. */
    private static DinoData withTurtle(Map<VariantLayer, LayerColour> colours) {
        return withDonor(EntityTypes.TURTLE, colours);
    }

    private static DinoData withDonor(EntityType<?> donor, Map<VariantLayer, LayerColour> colours) {
        DinoData genome = genome(colours);
        genome.setBasePercentage(50);
        genome.addEntity(new DinoData.EntityInfo(donor, null), 50);
        return genome;
    }

    /** All the DNA of the base and the donors, with no fish colour: the colour gene is locked. */
    private static DriveData lockedDrive() {
        return DriveData.EMPTY
                .withSample(fullSample(EntityTypes.HORSE))
                .withSample(fullSample(EntityTypes.TURTLE))
                .withSample(fullSample(EntityTypes.FOX))
                .withId(DRIVE_ID);
    }

    private static DriveData freeDrive() {
        DriveData drive = lockedDrive();
        for (DyeColor colour : DriveData.GENE_COLOURS) {
            drive = drive.withFishColour(colour);
        }
        return drive;
    }

    private static DNAData fullSample(EntityType<?> type) {
        DNAData sample = new DNAData();
        sample.setEntityType(type);
        sample.setDnaPercentage(1);
        return sample;
    }

    private static BaseSpecies species(List<Palette.Layer> layers, ColourLink... links) {
        var look =
                new SpeciesData.Look(
                        Optional.empty(),
                        LayerColour.MAX_RGB,
                        List.of(),
                        layers,
                        SpeciesData.Look.DEFAULT_COLOUR_RANGE,
                        List.of(),
                        List.of(links));
        return new BaseSpecies(
                true,
                false,
                false,
                List.of(VariantLayer.OWN_SET),
                BaseSpecies.colourLayersOf(look),
                BaseSpecies.LookLists.NONE,
                List.of(),
                BaseSpecies.colourUnitsOf(look));
    }

    private static Palette.Layer layer(VariantLayer key) {
        return layer(key, Optional.empty());
    }

    private static Palette.Layer layer(VariantLayer key, Gender sex) {
        return layer(key, Optional.of(sex));
    }

    /** A layer painted in a grey brown, with a median, so that it draws in its saved colour. */
    private static Palette.Layer layer(VariantLayer key, Optional<Gender> sex) {
        var palette =
                new Palette(
                        new InclusiveRange<>(20, 40),
                        new InclusiveRange<>(20, 60),
                        new InclusiveRange<>(30, 60),
                        10);
        return new Palette.Layer(
                key,
                sex,
                List.of(palette),
                Optional.empty(),
                Optional.of(new Palette.Median(40, 45)));
    }

    /** An offset layer with the median of a texture that is painted by the same offset. */
    private static Palette.Layer rim(Palette.Offset offset) {
        return new Palette.Layer(
                RIM,
                Optional.empty(),
                List.of(),
                Optional.of(offset),
                Optional.of(new Palette.Median(40 + offset.saturation(), 45 + offset.lightness())));
    }

    private static LayerColour hsl(int hue, int saturation, int lightness) {
        return LayerColour.of(Palette.rgbOf(hue, saturation, lightness));
    }

    private static int drawn(LayerColour colour) {
        return LayerTint.drawn(colour, layer(BASE), null);
    }

    private static double distance(LayerColour one, LayerColour other) {
        return ColourDistance.deltaE00(drawn(one), drawn(other));
    }

    /** How far the rim of a crest is from another layer, as the two draw. */
    private static double rimDistance(LayerColour other, Palette.Layer rim, LayerColour crest) {
        LayerColour follows = rim.offset().orElseThrow().apply(crest);
        return ColourDistance.deltaE00(drawn(other), LayerTint.drawn(follows, rim, layer(CREST)));
    }

    private static void assertApart(LayerColour one, LayerColour other) {
        double distance = distance(one, other);
        assertTrue(distance >= MIN_DIFFERENCE, one + " and " + other + " are at " + distance);
    }

    private static void assertInWindow(LayerColour lead, LayerColour follower) {
        assertTrue(
                HatchColours.linkWindow(lead, ColourGates.DEFAULTS).contains(follower.rgb()),
                follower + " is outside the window of " + lead);
    }

    /** A shade near {@link #BROWN} whose drawn distance from it is in the range. */
    private static LayerColour shadeBesideBrown(double from, double below) {
        for (int hue = 20; hue < 30; hue++) {
            for (int saturation = 40; saturation < 50; saturation++) {
                LayerColour shade = hsl(hue, saturation, 40);
                double distance = distance(BROWN, shade);
                if (distance >= from && distance < below) {
                    return shade;
                }
            }
        }
        throw new AssertionError("No shade at " + from + " to " + below + " from the brown");
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
