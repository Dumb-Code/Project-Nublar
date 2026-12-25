package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Codec;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.util.SaveVersion;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link DinoData#CODEC} must save and load what 1.20.1's {@code toNBT}/{@code fromNBT} saved and
 * loaded (ruling P127). Gene names resolve through the gene registry, which a unit test does not
 * have, so the round trips leave genes out and {@link #genesEncodeByName} checks the written form
 * (ruling P129).
 */
class DinoDataCodecTest {
    private static final Genes.Gene AGGRESSION =
            new Genes.Gene("aggression", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);
    private static final Genes.Gene STRESS_TOLERANCE =
            new Genes.Gene("stress_tolerance", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);
    private static final Genes.Gene SPEED =
            new Genes.Gene("speed", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene SIZE =
            new Genes.Gene("size", GeneGroup.CORE, GeneKind.NUMBER);
    private static final Genes.Gene GENDER =
            new Genes.Gene("gender", GeneGroup.LOOK, GeneKind.GENDER);
    private static final UUID DRIVE = UUID.fromString("3f0c1d52-8a7e-4b6f-9c2d-5e1a7b3c9d04");
    private static final PigmentGenes ALBINO_CARRIER = PigmentGenes.NORMAL.with(
            PigmentGene.DARK, PigmentCondition.ALBINO, PigmentCondition.NORMAL);
    private static final PigmentPull TAIGA_PULL = new PigmentPull(0.6, 0, 0.25, 0, 0);
    private static final VariantLayer OWN_BASE = VariantLayer.ownSet("base");
    /**
     * A two-variant fixture (no species has two variants until F2.2): both have a layer
     * "stripes".
     */
    private static final VariantLayer NUBLAR_STRIPES = new VariantLayer("nublar", "stripes");
    private static final VariantLayer SORNA_STRIPES = new VariantLayer("sorna", "stripes");
    /** The keys that F1.5 adds; every one is optional. */
    private static final Set<String> NEW_KEYS = Set.of(
            "layerColours", "genderChoice", "genderSure", "look", "variation", "sourceDrive",
            "pigment", "pigmentPull");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Every field saved before F1.5 except genes set to a value other than its default. */
    private static DinoData full() {
        DinoData data = new DinoData();
        data.setBasePercentage(42.5);
        data.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 25);
        data.addEntity(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby"), 30);
        data.setBaseDino(EntityTypes.COW);
        data.setIncubationProgress(0.5);
        data.setIncubationTimeLeft(1200);
        return data;
    }

    private static CompoundTag encode(DinoData data) {
        return (CompoundTag) DinoData.CODEC.encodeStart(NbtOps.INSTANCE, data).getOrThrow();
    }

    private static DinoData parse(CompoundTag tag) {
        return DinoData.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }

    /** {@code data} with every key of {@link #NEW_KEYS} set to a value other than its default. */
    private static DinoData withEveryNewField(DinoData data) {
        return data.withLayerColours(Map.of(OWN_BASE, LayerColour.of(0x123456),
                        NUBLAR_STRIPES, new LayerColour(0xABCDEF, 40, 60, 80),
                        SORNA_STRIPES, LayerColour.of(0x654321)))
                .withGenderChoice(GenderChoice.MALE, true)
                .withLookChoices(new LookChoices(mixedLook(), Optional.of("long_brow"),
                        Optional.of("ivory"), List.of("glow", "fins")))
                .withVariation(rolled(Gender.FEMALE))
                .withSourceDrive(DRIVE)
                .withPigment(ALBINO_CARRIER)
                .withPigmentPull(TAIGA_PULL);
    }

    /**
     * A mixed look of the two-variant fixture: the Sorna model with a named variant, a Nublar base,
     * Sorna eyes, and the Nublar belly under both stripes layers.
     */
    private static Phenotype mixedLook() {
        LayerPicks picks = new LayerPicks(
                Map.of("base", "nublar", "eyes", "sorna"),
                List.of(new VariantLayer("nublar", "belly"), SORNA_STRIPES, NUBLAR_STRIPES));
        return new Phenotype(Optional.of("sorna"), Optional.of("sorna_alpha"), Optional.of(picks),
                Map.of(AGGRESSION, 30.0, STRESS_TOLERANCE, -12.5));
    }

    /** What a hatch could roll, with the given gender. */
    private static CloneVariation rolled(Gender gender) {
        return new CloneVariation(Map.of(SPEED, 1.05), 0.97, Optional.of(gender),
                RiskBehaviour.LONER, Map.of(AGGRESSION, -7.5),
                Map.of(VariantLayer.ownSet("belly"), LayerColour.of(0x8A6F4D)),
                Optional.of(new CloneVariation.RolledHorns("horn4", "black")), true, true,
                new PigmentLook(new PigmentLook.HalfLook(0.8, 77, Optional.empty(), 0),
                        Optional.empty(), Optional.empty()));
    }

    /**
     * The saved form of {@code count} colours of the own set's layers {@code layer0, layer1, ...}.
     */
    private static ListTag savedColours(int count) {
        ListTag colours = new ListTag();
        for (int i = 0; i < count; i++) {
            colours.add(savedColour(VariantLayer.ownSet("layer" + i)));
        }
        return colours;
    }

    /** The saved form of one colour entry under {@code key}. */
    private static CompoundTag savedColour(VariantLayer key) {
        CompoundTag entry =
                (CompoundTag) VariantLayer.CODEC.encodeStart(NbtOps.INSTANCE, key).getOrThrow();
        CompoundTag colour = (CompoundTag) LayerColour.CODEC
                .encodeStart(NbtOps.INSTANCE, LayerColour.of(0x123456))
                .getOrThrow();
        return entry.merge(colour);
    }

    /** The entries of {@code entityPercentages}, whatever their {@code entity_N} keys. */
    private static Set<Tag> entityEntries(CompoundTag tag) {
        CompoundTag entities = tag.getCompoundOrEmpty("entityPercentages");
        Set<Tag> entries = new HashSet<>();
        for (String key : entities.keySet()) {
            entries.add(entities.get(key));
        }
        return entries;
    }

    @Test
    void roundTripThroughNbtKeepsEveryField() {
        DinoData decoded = parse(encode(full()));
        assertEquals(full(), decoded);
        assertEquals(42.5, decoded.getBasePercentage());
        assertEquals(30, decoded.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby")));
        assertEquals(EntityTypes.COW, decoded.getBaseDino());
        assertEquals(0.5, decoded.getIncubationProgress());
    }

    @Test
    void encodedCompoundHasVersionAtRoot() {
        assertNotEquals(0, SaveVersion.CURRENT, "the key is written only while CURRENT is not the missing-key default 0");
        assertEquals(SaveVersion.CURRENT, encode(full()).getIntOr(SaveVersion.KEY, -1));
    }

    @Test
    void missingVersionDecodesAsZero() {
        CompoundTag tag = encode(full());
        tag.remove(SaveVersion.KEY);
        DinoData decoded = parse(tag);
        assertEquals(0, decoded.getVersion());
        assertEquals(full(), decoded, "equals ignores the version");
    }

    @Test
    void equalsIgnoresMapOrder() {
        DinoData first = new DinoData();
        first.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 10);
        first.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 20);
        first.setGeneValue(AGGRESSION, 5);
        first.setGeneValue(SPEED, -5);
        DinoData second = new DinoData();
        second.setGeneValue(SPEED, -5);
        second.setGeneValue(AGGRESSION, 5);
        second.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 20);
        second.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 10);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    /**
     * Each saved field takes part in equals, the layer colours too: F1.5 saves them under
     * {@code layerColours} (it replaces ruling P128), never under the old name {@code layerColors}.
     */
    @Test
    void equalsSeesEverySavedField() {
        DinoData base = full();
        DinoData changed = full();
        changed.setBasePercentage(1);
        assertNotEquals(base, changed);
        changed = full();
        changed.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 26);
        assertNotEquals(base, changed);
        changed = full();
        changed.setGeneValue(AGGRESSION, 1);
        assertNotEquals(base, changed);
        changed = full();
        changed.setBaseDino(EntityTypes.PIG);
        assertNotEquals(base, changed);
        changed = full();
        changed.setIncubationProgress(0.75);
        assertNotEquals(base, changed);
        changed = full();
        changed.setIncubationTimeLeft(1);
        assertNotEquals(base, changed);

        changed = full().withLayerColours(Map.of(OWN_BASE, LayerColour.of(0x123456)));
        assertNotEquals(base, changed);
        assertTrue(encode(changed).contains("layerColours"));
        assertFalse(encode(changed).contains("layerColors"));
    }

    @Test
    void streamCodecRoundTrip() {
        RegistryFriendlyByteBuf buf = RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
        DinoData.STREAM_CODEC.encode(buf, full());
        assertEquals(full(), DinoData.STREAM_CODEC.decode(buf));
        assertEquals(0, buf.readableBytes(), "the decoder must consume every byte the encoder wrote");
    }

    @Test
    void genesEncodeByName() {
        DinoData data = new DinoData();
        data.setGeneValue(AGGRESSION, 10);
        data.setGeneValue(SPEED, -20);
        data.setGeneValue(SIZE, 35.5);
        CompoundTag genes = encode(data).getCompoundOrEmpty("genes");
        assertEquals(3, genes.size());
        assertEquals(10, genes.getDoubleOr("aggression", 0));
        assertEquals(-20, genes.getDoubleOr("speed", 0));
        assertEquals(35.5, genes.getDoubleOr("size", 0));
    }

    /** As toNBT/fromNBT: a null base writes the entity registry's default key, a missing key reads as null (P131). */
    @Test
    void nullBaseDinoEncodesAsPigAndMissingKeyDecodesAsNull() {
        CompoundTag tag = encode(new DinoData());
        assertEquals("minecraft:pig", tag.getStringOr("baseDino", ""));
        tag.remove("baseDino");
        assertNull(parse(tag).getBaseDino());
    }

    /** A stack without the component reads like fromNBT of an empty compound. */
    @Test
    void emptyCompoundDecodesLikeANewDinoData() {
        DinoData decoded = parse(new CompoundTag());
        assertEquals(new DinoData(), decoded);
        assertNull(decoded.getBaseDino());
        assertEquals(-1, decoded.getIncubationProgress());
    }

    /** copy() keeps every saved field and the version, in maps of its own (P120, P130). */
    @Test
    void copyKeepsEverySavedFieldAndTheVersion() {
        CompoundTag tag = encode(full());
        tag.remove(SaveVersion.KEY);
        DinoData original = parse(tag);
        original.setGeneValue(AGGRESSION, 7);
        DinoData copy = original.copy();
        assertEquals(original, copy, "equals compares every saved field");
        assertEquals(0, copy.getVersion());
        assertEquals(EntityTypes.COW, copy.getBaseDino());
        assertEquals(30, copy.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby")));
        copy.setGeneValue(SPEED, 1);
        copy.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 5);
        assertFalse(original.getAdvancedGenes().containsKey(SPEED));
        assertEquals(0, original.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.COW, null)));
    }

    /**
     * The saved key names are the 1.20.1 toNBT names, with {@code entityPercentages} as a compound of
     * {@code entity_0 .. entity_{n-1}} entries (P146); nothing else ties them once the NBT methods are gone.
     */
    @Test
    void encodedKeyNamesAreThe1201Names() {
        DinoData data = full();
        data.setGeneValue(AGGRESSION, 7);
        CompoundTag tag = encode(data);
        assertEquals(Set.of("version", "basePercentage", "entityPercentages", "genes", "baseDino",
                "incubationProgress", "incubationTimeLeft"), tag.keySet());
        CompoundTag entities = tag.getCompoundOrEmpty("entityPercentages");
        assertEquals(Set.of("entity_0", "entity_1"), entities.keySet());
        CompoundTag cat = entities.keySet().stream()
                .map(key -> entities.getCompoundOrEmpty(key))
                .filter(entry -> entry.contains("variant"))
                .findFirst().orElseThrow();
        assertEquals(Set.of("type", "variant", "percentage"), cat.keySet());
        assertEquals("minecraft:cat", cat.getStringOr("type", ""));
        assertEquals("minecraft:tabby", cat.getStringOr("variant", ""));
        assertEquals(30, cat.getDoubleOr("percentage", 0));
    }

    /**
     * A 1.20.1 dinosaur or Sequencer saved {@code entityPercentages} as a compound of {@code entity_N}
     * entries; it loads with every entry, whatever the entry's key (P146).
     */
    @Test
    void decodesThe1201EntityPercentagesShape() {
        CompoundTag pig = new CompoundTag();
        pig.putString("type", "minecraft:pig");
        pig.putDouble("percentage", 25);
        CompoundTag cat = new CompoundTag();
        cat.putString("type", "minecraft:cat");
        cat.putString("variant", "minecraft:tabby");
        cat.putDouble("percentage", 30);
        CompoundTag entities = new CompoundTag();
        entities.put("entity_0", pig);
        entities.put("entity_7", cat);
        CompoundTag tag = new CompoundTag();
        tag.putDouble("basePercentage", 42.5);
        tag.put("entityPercentages", entities);
        tag.putString("baseDino", "minecraft:cow");

        DinoData decoded = parse(tag);
        assertEquals(25, decoded.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.PIG, null)));
        assertEquals(30, decoded.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby")));
        assertEquals(2, decoded.getEntityPercentages().size());
    }

    /**
     * With a test table, the entity type id codec decodes an old id in the table as the entity type
     * of its new id, and an id that is not in the table as the entity type of that id (L9).
     */
    @Test
    void aSavedIdGoesThroughTheRedirectTable() {
        // Unit tests have only the vanilla registries, so the test rename ends at a vanilla id.
        String oldId = "projectnublar:old_cow";
        Map<Identifier, Identifier> table =
                Map.of(Identifier.parse(oldId), Identifier.parse("minecraft:cow"));
        Codec<EntityType<?>> entityTypeId = DinoData.entityTypeId(table);
        assertEquals(EntityTypes.COW,
                entityTypeId.parse(NbtOps.INSTANCE, StringTag.valueOf(oldId)).getOrThrow());
        StringTag pig = StringTag.valueOf("minecraft:pig");
        assertEquals(EntityTypes.PIG, entityTypeId.parse(NbtOps.INSTANCE, pig).getOrThrow(),
                "an id that is not in the table");
    }

    /**
     * saveTo stores null entity types as pig, so the stored data equals what the 1.20.1 NBT save and
     * load gave (P133).
     */
    @Test
    void storedCopyStoresNullEntityTypesAsPig() {
        DinoData data = new DinoData();
        data.setBasePercentage(50);
        data.addEntity(new DinoData.EntityInfo(null, "minecraft:tabby"), 20);
        DinoData stored = data.storedCopy();
        assertEquals(EntityTypes.PIG, stored.getBaseDino());
        assertEquals(20, stored.getEntityPercentage(new DinoData.EntityInfo(EntityTypes.PIG, "minecraft:tabby")));
        assertEquals(parse(encode(data)), stored);
        assertNull(data.getBaseDino(), "the data saveTo is called on does not change");
    }

    @Test
    void theSaveRoundTripsWithColoursAndTheBaseSpecies() {
        Map<VariantLayer, LayerColour> colours = Map.of(
                OWN_BASE, LayerColour.of(0x123456),
                SORNA_STRIPES, new LayerColour(0xABCDEF, 40, 60, 80));
        DinoData data = full().withLayerColours(colours);
        DinoData decoded = parse(encode(data));
        assertEquals(data, decoded);
        assertEquals(colours, decoded.layerColours());
        assertEquals(EntityTypes.COW, decoded.getBaseDino());
    }

    /**
     * D811: two variants' layers with the same name keep their own colours, and today's renderer
     * reads the layer of the Phenotype's Variant pick, else of the own set.
     */
    @Test
    void twoVariantsKeepTheirOwnStripesColour() {
        LayerColour own = LayerColour.of(0x00FF00);
        LayerColour nublar = LayerColour.of(0xFF0000);
        LayerColour sorna = LayerColour.of(0x0000FF);
        DinoData data = full().withLayerColours(Map.of(
                VariantLayer.ownSet("stripes"), own, NUBLAR_STRIPES, nublar, SORNA_STRIPES, sorna));
        assertEquals(own, data.colourOf("stripes"), "no Phenotype pick: the own set");
        assertEquals(LayerColour.UNSET, data.colourOf("belly"));

        DinoData sornaLook = data.withLookChoices(
                new LookChoices(mixedLook(), Optional.empty(), Optional.empty(), List.of()));
        assertEquals(sorna, sornaLook.colourOf("stripes"), "the Variant pick is Sorna");
        assertEquals(nublar, sornaLook.layerColour(NUBLAR_STRIPES));
        DinoData decoded = parse(encode(sornaLook));
        assertEquals(sornaLook, decoded);
        assertEquals(sorna, decoded.colourOf("stripes"));
        assertEquals(nublar, decoded.layerColour(NUBLAR_STRIPES));
    }

    /**
     * The renderer's read ({@code colourOf}) comes from a map made when the colours or the look
     * change, so two reads give the same object and every change shows at once.
     */
    @Test
    void theRenderersColourReadFollowsEachChangeOfTheColoursAndTheLook() {
        LayerColour green = LayerColour.of(0x00FF00);
        LayerColour blue = LayerColour.of(0x0000FF);
        LayerColour red = LayerColour.of(0xFF0000);
        DinoData data = full().withLayerColours(
                Map.of(VariantLayer.ownSet("stripes"), green, SORNA_STRIPES, blue));
        assertSame(data.colourOf("stripes"), data.colourOf("stripes"));
        assertEquals(green, data.colourOf("stripes"));

        DinoData sorna = data.withLookChoices(
                new LookChoices(mixedLook(), Optional.empty(), Optional.empty(), List.of()));
        assertEquals(blue, sorna.colourOf("stripes"), "a new look");
        assertEquals(blue, parse(encode(sorna)).colourOf("stripes"), "after a load");
        assertEquals(LayerColour.UNSET, sorna.withLayerColours(Map.of()).colourOf("stripes"));

        data.setLayerColours(Map.of(VariantLayer.ownSet("stripes"), red));
        assertEquals(red, data.colourOf("stripes"), "an in-place change");
        assertEquals(red, data.copy().colourOf("stripes"), "a copy");
        assertEquals(green, data.withLayerColours(Map.of(VariantLayer.ownSet("stripes"), green))
                .colourOf("stripes"), "new colours");
    }

    /**
     * The hatch's rolled colours sit in the variation: the renderer's read lays the player's
     * colour over a rolled one, and the rolled colours use no edit slot.
     */
    @Test
    void thePlayersColourLiesOverTheRolledColour() {
        LayerColour rolledStripes = LayerColour.of(0xFF0000);
        LayerColour rolledBelly = LayerColour.of(0x00FF00);
        LayerColour picked = LayerColour.of(0x0000FF);
        VariantLayer stripes = VariantLayer.ownSet("stripes");
        CloneVariation rolled = new CloneVariation(Map.of(), 1, Optional.empty(),
                RiskBehaviour.NONE, Map.of(),
                Map.of(stripes, rolledStripes, VariantLayer.ownSet("belly"), rolledBelly));
        DinoData hatched = full().withVariation(rolled);
        assertEquals(rolledStripes, hatched.colourOf("stripes"), "a rolled colour");
        assertEquals(full().editCount(), hatched.editCount(), "the rolled colours use no slot");

        DinoData coloured = hatched.withLayerColours(Map.of(stripes, picked));
        assertEquals(picked, coloured.colourOf("stripes"), "the player's colour lies over it");
        assertEquals(rolledBelly, coloured.colourOf("belly"), "a layer the player did not colour");
        assertEquals(picked, parse(encode(coloured)).colourOf("stripes"), "after a load");
        assertEquals(rolledBelly, parse(encode(coloured)).colourOf("belly"), "after a load");
        assertEquals(full().editCount() + 1, coloured.editCount(), "the player's colours use one");
    }

    /**
     * A built look value is one that the codec saves: the constructors refuse each id that the
     * codec refuses, an empty one and one of 65 characters. An empty variant is the base set.
     */
    @Test
    void aLookIdThatTheCodecRefusesIsRefusedWhenBuilt() {
        String longId = "x".repeat(VariantLayer.MAX_ID_LENGTH + 1);
        for (String bad : List.of("", longId)) {
            assertThrows(IllegalArgumentException.class,
                    () -> new Phenotype(Optional.empty(), Optional.of(bad), Optional.empty()));
            assertThrows(IllegalArgumentException.class, () -> new LookChoices(
                    Phenotype.NONE, Optional.of(bad), Optional.empty(), List.of()));
            assertThrows(IllegalArgumentException.class, () -> new LookChoices(
                    Phenotype.NONE, Optional.empty(), Optional.of(bad), List.of()));
            assertThrows(IllegalArgumentException.class, () -> new LookChoices(
                    Phenotype.NONE, Optional.empty(), Optional.empty(), List.of(bad)));
            assertThrows(IllegalArgumentException.class,
                    () -> new LayerPicks(Map.of(bad, "sorna"), List.of()));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new Phenotype(Optional.of(longId), Optional.empty(), Optional.empty()));
        assertThrows(IllegalArgumentException.class,
                () -> new LayerPicks(Map.of("base", longId), List.of()));

        String longest = "x".repeat(VariantLayer.MAX_ID_LENGTH);
        LayerPicks picks = new LayerPicks(Map.of(longest, VariantLayer.OWN_SET), List.of());
        Phenotype phenotype = new Phenotype(Optional.of(longest), Optional.of(longest),
                Optional.of(picks), Map.of(AGGRESSION, 5.0));
        DinoData edge = full().withLookChoices(new LookChoices(
                phenotype, Optional.of(longest), Optional.of(longest), List.of(longest)));
        assertEquals(edge, parse(encode(edge)), "the longest ids and the own set save");
    }

    /** D811 and D800: a named variant and the layer picks of a mixed look are saved together. */
    @Test
    void thePhenotypeRoundTripsWithANamedVariantAndLayerPicks() {
        DinoData decoded = parse(encode(withEveryNewField(full())));
        assertEquals(mixedLook(), decoded.lookChoices().phenotype());
        Phenotype phenotype = decoded.lookChoices().phenotype();
        assertEquals(Optional.of("sorna_alpha"), phenotype.namedVariant());
        assertEquals(Map.of(AGGRESSION, 30.0, STRESS_TOLERANCE, -12.5),
                phenotype.namedVariantGenes());
        assertEquals("sorna", phenotype.modelVariant());
        LayerPicks picks = phenotype.layers().orElseThrow();
        assertEquals(Map.of("base", "nublar", "eyes", "sorna"), picks.fixedLayers());
        assertEquals(List.of(new VariantLayer("nublar", "belly"), SORNA_STRIPES, NUBLAR_STRIPES),
                picks.order(), "the order is kept");
        assertEquals(VariantLayer.OWN_SET, Phenotype.NONE.modelVariant());
    }

    @Test
    void theStreamRoundTripsEveryNewField() {
        DinoData data = withEveryNewField(full());
        RegistryFriendlyByteBuf buf = RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
        DinoData.STREAM_CODEC.encode(buf, data);
        DinoData decoded = DinoData.STREAM_CODEC.decode(buf);
        assertEquals(0, buf.readableBytes(),
                "the decoder must consume every byte the encoder wrote");
        assertEquals(data, decoded);
        assertEquals(data.layerColours(), decoded.layerColours());
        assertEquals(GenderChoice.MALE, decoded.genderChoice());
        assertTrue(decoded.genderSure());
        assertEquals(data.lookChoices(), decoded.lookChoices());
        assertEquals(rolled(Gender.FEMALE), decoded.variation());
        assertEquals(Optional.of(DRIVE), decoded.sourceDrive());
        assertEquals(ALBINO_CARRIER, decoded.pigment());
        assertEquals(TAIGA_PULL, decoded.pigmentPull());
    }

    /**
     * A genome saved before F1.5 (the 1.20.1 shape) loads with the new defaults and equals itself
     * after a save.
     */
    @Test
    void aSaveFromBeforeTheseKeysLoadsWithDefaults() {
        CompoundTag tag = encode(full());
        tag.remove(SaveVersion.KEY);
        NEW_KEYS.forEach(key -> assertFalse(tag.contains(key), "full() sets no new field: " + key));
        DinoData decoded = parse(tag);
        assertEquals(full(), decoded);
        assertEquals(Map.of(), decoded.layerColours());
        assertEquals(LayerColour.UNSET, decoded.colourOf("base"));
        assertEquals(GenderChoice.RANDOM, decoded.genderChoice());
        assertFalse(decoded.genderSure());
        assertEquals(LookChoices.NONE, decoded.lookChoices());
        assertEquals(CloneVariation.EMPTY, decoded.variation());
        assertEquals(Optional.empty(), decoded.sourceDrive());
        assertEquals(PigmentGenes.NORMAL, decoded.pigment());
        assertEquals(PigmentPull.NONE, decoded.pigmentPull());
        assertEquals(decoded, parse(encode(decoded)));
    }

    /** The new keys go beside the old ones: every old key keeps its name and its saved value. */
    @Test
    void theOldKeysKeepTheirNamesAndShape() {
        CompoundTag old = encode(full());
        CompoundTag withNew = encode(withEveryNewField(full()));
        Set<String> expected = new HashSet<>(old.keySet());
        expected.addAll(NEW_KEYS);
        assertEquals(expected, withNew.keySet());
        for (String key : old.keySet()) {
            if (!key.equals("entityPercentages")) {
                assertEquals(old.get(key), withNew.get(key), key);
            }
        }
        assertEquals(Set.of("entity_0", "entity_1"),
                withNew.getCompoundOrEmpty("entityPercentages").keySet());
        assertEquals(entityEntries(old), entityEntries(withNew));
    }

    @Test
    void copyCarriesEveryNewField() {
        DinoData original = withEveryNewField(full());
        DinoData copy = original.copy();
        assertEquals(original, copy);
        assertEquals(original.layerColours(), copy.layerColours());
        assertEquals(original.genderChoice(), copy.genderChoice());
        assertEquals(original.genderSure(), copy.genderSure());
        assertEquals(original.lookChoices(), copy.lookChoices());
        assertEquals(original.variation(), copy.variation());
        assertEquals(original.sourceDrive(), copy.sourceDrive());
        assertEquals(original.pigment(), copy.pigment());
        assertEquals(original.pigmentPull(), copy.pigmentPull());
        assertEquals(original, original.storedCopy(), "saveTo stores every new field");
    }

    @Test
    void equalsSeesEveryNewField() {
        DinoData base = withEveryNewField(full());
        assertEquals(base, withEveryNewField(full()));
        assertEquals(base.hashCode(), withEveryNewField(full()).hashCode());
        assertNotEquals(base, base.withLayerColours(Map.of(OWN_BASE, LayerColour.of(0x123456))));
        assertNotEquals(base, base.withGenderChoice(GenderChoice.FEMALE, true));
        assertNotEquals(base, base.withGenderChoice(GenderChoice.MALE, false));
        assertNotEquals(base, base.withLookChoices(LookChoices.NONE));
        Phenotype wholeSorna =
                new Phenotype(Optional.of("sorna"), Optional.empty(), Optional.empty());
        assertNotEquals(base, base.withLookChoices(new LookChoices(wholeSorna,
                Optional.of("long_brow"), Optional.of("ivory"), List.of("glow", "fins"))),
                "the Phenotype alone");
        assertNotEquals(base, base.withVariation(rolled(Gender.MALE)));
        assertNotEquals(base,
                base.withSourceDrive(UUID.fromString("00000000-0000-0000-0000-000000000001")));
        assertNotEquals(base, base.withPigment(PigmentGenes.NORMAL));
        assertNotEquals(base, base.withPigmentPull(PigmentPull.NONE));
    }

    /** A with method gives a new genome and leaves the one it was called on as it was. */
    @Test
    void aWithMethodLeavesTheOriginalAsItWas() {
        DinoData original = full();
        withEveryNewField(original);
        assertEquals(full(), original);
        assertEquals(Map.of(), original.layerColours());
    }

    /** A later change of each other field keeps the pigment genes and the pull of the biomes. */
    @Test
    void aLaterChangeKeepsThePigmentGenes() {
        DinoData data = full().withPigment(ALBINO_CARRIER).withPigmentPull(TAIGA_PULL)
                .withLayerColours(Map.of(OWN_BASE, LayerColour.of(0x123456)))
                .withGenderChoice(GenderChoice.MALE, true)
                .withLookChoices(LookChoices.NONE)
                .withVariation(rolled(Gender.MALE))
                .withSourceDrive(DRIVE);
        assertEquals(ALBINO_CARRIER, data.pigment());
        assertEquals(TAIGA_PULL, data.pigmentPull());
    }

    /**
     * The colours are the genome's own: a later change to the caller's map does not reach them, and
     * an unset colour is the same as no colour.
     */
    @Test
    void theLayerColoursAreTheGenomesOwn() {
        Map<VariantLayer, LayerColour> colours =
                new HashMap<>(Map.of(OWN_BASE, LayerColour.of(0x123456)));
        DinoData data = new DinoData();
        data.setLayerColours(colours);
        colours.put(SORNA_STRIPES, LayerColour.of(0x654321));
        assertEquals(Map.of(OWN_BASE, LayerColour.of(0x123456)), data.layerColours());
        assertThrows(UnsupportedOperationException.class,
                () -> data.layerColours().put(SORNA_STRIPES, LayerColour.UNSET));
        assertEquals(LayerColour.UNSET, data.layerColour(SORNA_STRIPES),
                "a layer with no colour is unset");
        assertEquals(new DinoData(),
                new DinoData().withLayerColours(Map.of(OWN_BASE, LayerColour.UNSET)));
    }

    /**
     * An egg's genome is what the Sequencer made: the hatch rolls the variation, so the egg has
     * none.
     */
    @Test
    void anEggGenomeHasNoVariation() {
        DinoData egg = new DinoData();
        assertEquals(CloneVariation.EMPTY, egg.variation());
        assertTrue(egg.variation().isEmpty());
        assertFalse(encode(egg).contains("variation"));
        assertEquals(CloneVariation.EMPTY, parse(new CompoundTag()).variation());
    }

    @Test
    void ninetySevenLayerColoursAreRefusedAtDecode() {
        assertEquals(96, DinoData.MAX_LAYER_COLOURS);
        CompoundTag tag = encode(full());
        tag.put("layerColours", savedColours(DinoData.MAX_LAYER_COLOURS));
        assertEquals(DinoData.MAX_LAYER_COLOURS, parse(tag).layerColours().size());
        tag.put("layerColours", savedColours(DinoData.MAX_LAYER_COLOURS + 1));
        assertTrue(DinoData.CODEC.parse(NbtOps.INSTANCE, tag).isError());
        Map<VariantLayer, LayerColour> tooMany = new HashMap<>();
        for (int i = 0; i <= DinoData.MAX_LAYER_COLOURS; i++) {
            tooMany.put(VariantLayer.ownSet("layer" + i), LayerColour.of(i));
        }
        assertThrows(IllegalArgumentException.class,
                () -> new DinoData().withLayerColours(tooMany));
    }

    /** Each variant and layer holds one colour: a save that names one twice is refused. */
    @Test
    void aLayerColourKeyTwiceIsRefusedAtDecode() {
        CompoundTag tag = encode(full());
        ListTag colours = new ListTag();
        colours.add(savedColour(SORNA_STRIPES));
        colours.add(savedColour(NUBLAR_STRIPES));
        tag.put("layerColours", colours);
        assertEquals(2, parse(tag).layerColours().size(), "two variants' stripes are two keys");
        colours.add(savedColour(SORNA_STRIPES));
        tag.put("layerColours", colours);
        assertTrue(DinoData.CODEC.parse(NbtOps.INSTANCE, tag).isError());
    }

    /**
     * The Phenotype's lists and ids have bounds, so a forged packet cannot make the server
     * allocate much.
     */
    @Test
    void phenotypeListsAndIdsOverTheirBoundsAreRefused() {
        List<VariantLayer> order = new ArrayList<>();
        for (int i = 0; i <= LayerPicks.MAX_ORDER; i++) {
            order.add(new VariantLayer("sorna", "pattern" + i));
        }
        assertThrows(IllegalArgumentException.class, () -> new LayerPicks(Map.of(), order));
        Map<String, String> fixed = new HashMap<>();
        for (int i = 0; i <= LayerPicks.MAX_FIXED_LAYERS; i++) {
            fixed.put("detail" + i, "sorna");
        }
        assertThrows(IllegalArgumentException.class, () -> new LayerPicks(fixed, List.of()));
        String longId = "x".repeat(VariantLayer.MAX_ID_LENGTH + 1);
        assertThrows(IllegalArgumentException.class, () -> new VariantLayer("sorna", longId));
        assertThrows(IllegalArgumentException.class, () -> new VariantLayer("sorna", ""));

        CompoundTag tag = encode(withEveryNewField(full()));
        CompoundTag look = tag.getCompoundOrEmpty("look");
        CompoundTag phenotype = look.getCompoundOrEmpty("phenotype");
        CompoundTag layers = phenotype.getCompoundOrEmpty("layers");
        ListTag savedOrder = new ListTag();
        for (VariantLayer entry : order) {
            savedOrder.add(VariantLayer.CODEC.encodeStart(NbtOps.INSTANCE, entry).getOrThrow());
        }
        layers.put("order", savedOrder);
        phenotype.put("layers", layers);
        look.put("phenotype", phenotype);
        tag.put("look", look);
        assertTrue(DinoData.CODEC.parse(NbtOps.INSTANCE, tag).isError(), "65 ordered layers");

        CompoundTag longVariant = encode(withEveryNewField(full()));
        CompoundTag longLook = longVariant.getCompoundOrEmpty("look");
        CompoundTag longPhenotype = longLook.getCompoundOrEmpty("phenotype");
        longPhenotype.putString("variant", longId);
        longLook.put("phenotype", longPhenotype);
        longVariant.put("look", longLook);
        assertTrue(DinoData.CODEC.parse(NbtOps.INSTANCE, longVariant).isError(),
                "a 65-character id");
    }

    @Test
    void fourSpecialGenesAreRefusedAtDecode() {
        DinoData three = full().withLookChoices(new LookChoices(Phenotype.NONE, Optional.empty(),
                Optional.empty(), List.of("a", "b", "c")));
        CompoundTag tag = encode(three);
        assertEquals(three, parse(tag));
        CompoundTag look = tag.getCompoundOrEmpty("look");
        ListTag specials = look.getListOrEmpty("specialGenes");
        specials.add(StringTag.valueOf("d"));
        look.put("specialGenes", specials);
        tag.put("look", look);
        assertTrue(DinoData.CODEC.parse(NbtOps.INSTANCE, tag).isError());
        assertThrows(IllegalArgumentException.class, () -> new LookChoices(Phenotype.NONE,
                Optional.empty(), Optional.empty(), List.of("a", "b", "c", "d")));
    }

    @Test
    void aLayerPercentOutsideZeroToOneHundredIsRefused() {
        for (String key : List.of("saturation", "opacity", "tintStrength")) {
            for (int percent : new int[] {-1, 101}) {
                CompoundTag tag = encode(full());
                ListTag colours = savedColours(1);
                colours.getCompoundOrEmpty(0).putInt(key, percent);
                tag.put("layerColours", colours);
                assertTrue(DinoData.CODEC.parse(NbtOps.INSTANCE, tag).isError(),
                        key + " " + percent);
            }
        }
    }

    /** An unknown enum name reads as its default, as an unknown gene name is dropped. */
    @Test
    void anUnknownEnumNameReadsAsTheDefault() {
        CompoundTag tag = encode(withEveryNewField(full()));
        tag.putString("genderChoice", "sideways");
        CompoundTag variation = tag.getCompoundOrEmpty("variation");
        variation.putString("riskBehaviour", "sings");
        tag.put("variation", variation);
        DinoData decoded = parse(tag);
        assertEquals(GenderChoice.RANDOM, decoded.genderChoice());
        assertEquals(RiskBehaviour.NONE, decoded.variation().riskBehaviour());
        assertEquals(Optional.of(Gender.FEMALE), decoded.variation().gender(),
                "the other values stay");
    }

    /** D576: what uses an edit slot. */
    @Test
    void theEditCountFollowsTheRule() {
        DinoData data = new DinoData();
        assertEquals(0, data.editCount());
        data.setGeneValue(SPEED, 12);
        data.setGeneValue(AGGRESSION, 0);
        data.setGeneValue(GENDER, 2);
        assertEquals(1, data.editCount(),
                "a number gene with an edit; an edit of 0 and the gender gene count none");

        assertEquals(1, data.withLayerColours(Map.of(OWN_BASE, LayerColour.UNSET)).editCount());
        data = data.withLayerColours(Map.of(
                OWN_BASE, LayerColour.of(0x123456), SORNA_STRIPES, LayerColour.of(0x654321)));
        assertEquals(2, data.editCount(), "the colour gene: one for all layers");

        assertEquals(3, data.withGenderChoice(GenderChoice.MALE, true).editCount());
        assertEquals(3, data.withGenderChoice(GenderChoice.FEMALE, true).editCount());
        assertEquals(2, data.withGenderChoice(GenderChoice.MALE, false).editCount(),
                "a choice below 80 %");
        assertEquals(2, data.withGenderChoice(GenderChoice.RANDOM, true).editCount(), "random");

        assertEquals(2, data.withLookChoices(new LookChoices(mixedLook(), Optional.empty(),
                Optional.empty(), List.of())).editCount(),
                "the Phenotype gene and a named variant count none");
        assertEquals(6, data.withLookChoices(new LookChoices(mixedLook(), Optional.of("long_brow"),
                Optional.of("ivory"), List.of("glow", "fins"))).editCount(),
                "the horn set, the horn colour and each special gene");
        assertEquals(0,
                new DinoData().withLayerColours(Map.of(OWN_BASE, LayerColour.UNSET)).editCount());
    }

    /** Decision 10: the rolled gender, else male for the old gene value 2.0, else female. */
    @Test
    void anOldMaleGeneValueStillReadsAsMale() {
        DinoData data = new DinoData();
        assertEquals(Gender.FEMALE, data.gender());
        assertFalse(data.isGenderRolled());
        data.setGeneValue(GENDER, 2.0);
        assertEquals(Gender.MALE, data.gender());
        assertEquals(Gender.FEMALE, data.withVariation(rolled(Gender.FEMALE)).gender(),
                "a rolled gender wins");
        assertTrue(data.withVariation(rolled(Gender.FEMALE)).isGenderRolled());
        assertTrue(data.withVariation(rolled(Gender.FEMALE)).copy().isGenderRolled(), "a copy");
        data.setGeneValue(GENDER, 1.0);
        assertEquals(Gender.FEMALE, data.gender());
        assertEquals(Gender.MALE, data.withVariation(rolled(Gender.MALE)).gender());
        assertEquals(Gender.MALE,
                parse(encode(new DinoData().withVariation(rolled(Gender.MALE)))).gender());
    }

    /**
     * Decision 8: a genome of the legacy page holds the base species in its donor map; it is not
     * a donor.
     */
    @Test
    void theDonorShareLeavesOutTheBaseSpecies() {
        DinoData data = new DinoData();
        data.setBaseDino(EntityTypes.COW);
        assertEquals(0, data.donorSharePercent());
        data.addEntity(new DinoData.EntityInfo(EntityTypes.PIG, null), 30);
        data.addEntity(new DinoData.EntityInfo(EntityTypes.CAT, "minecraft:tabby"), 20);
        data.addEntity(new DinoData.EntityInfo(EntityTypes.COW, null), 50);
        assertEquals(50, data.donorSharePercent());
    }
}
