package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link HiddenColours}: what an edit hides (D799), and how the hidden colours are saved beside the
 * genome (D927).
 */
class HiddenColoursTest {
    private static final int RED = 0xB03030;
    private static final int BLUE = 0x3030B0;
    private static final int GREEN = 0x30B030;
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BELLY = VariantLayer.ownSet("belly");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void anEditStoresTheOldShownColourOnlyWhenNoneIsHidden() {
        HiddenColours first = HiddenColours.NONE.afterEdit(genome(Map.of()), base(RED));
        assertEquals(HiddenColours.NONE, first, "the layer showed no colour before");

        HiddenColours second = first.afterEdit(base(RED), base(BLUE));
        assertEquals(hidden(BASE, RED), second);

        HiddenColours third = second.afterEdit(base(BLUE), base(GREEN));
        assertEquals(hidden(BASE, RED), third, "a hidden colour stays");

        DinoData twoLayers =
                genome(Map.of(BASE, LayerColour.of(RED), BELLY, LayerColour.of(GREEN)));
        DinoData otherBelly =
                genome(Map.of(BASE, LayerColour.of(RED), BELLY, LayerColour.of(BLUE)));
        assertEquals(
                hidden(BELLY, GREEN),
                HiddenColours.NONE.afterEdit(twoLayers, otherBelly),
                "the base did not change");
        assertEquals(
                hidden(BASE, RED),
                HiddenColours.NONE.afterEdit(base(RED), genome(Map.of())),
                "a cleared layer hides its colour too");
    }

    @Test
    void editedBackTheHiddenColourBecomesNone() {
        HiddenColours red = HiddenColours.NONE.afterEdit(base(RED), base(BLUE));
        assertEquals(hidden(BASE, RED), red);

        assertEquals(HiddenColours.NONE, red.afterEdit(base(BLUE), base(RED)));
    }

    /** A new tint strength of the same colour hides nothing: the hidden one would be equal. */
    @Test
    void aPercentEditOfOneColourHidesNothing() {
        DinoData weaker = genome(Map.of(BASE, new LayerColour(RED, 100, 100, 40)));

        assertEquals(HiddenColours.NONE, HiddenColours.NONE.afterEdit(base(RED), weaker));
    }

    @Test
    void anotherBaseSpeciesHasNoHiddenColour() {
        DinoData other = base(BLUE);
        other.setBaseDino(EntityTypes.COW);

        assertEquals(HiddenColours.NONE, hidden(BASE, GREEN).afterEdit(base(RED), other));
    }

    /** One edit clears the belly's hidden colour and makes one for the base. */
    @Test
    void aFullListTakesTheRoomOfAColourThatBecomesNone() {
        Map<VariantLayer, Integer> full = new HashMap<>(Map.of(BELLY, BLUE));
        for (int i = 1; i < DinoData.MAX_LAYER_COLOURS; i++) {
            full.put(VariantLayer.ownSet("old_" + i), GREEN);
        }
        DinoData before = genome(Map.of(BASE, LayerColour.of(RED), BELLY, LayerColour.of(GREEN)));
        DinoData after = genome(Map.of(BASE, LayerColour.of(GREEN), BELLY, LayerColour.of(BLUE)));

        HiddenColours hidden = new HiddenColours(full).afterEdit(before, after);

        full.remove(BELLY);
        full.put(BASE, RED);
        assertEquals(new HiddenColours(full), hidden);
    }

    @Test
    void aRolledLayerHasNoHiddenColour() {
        HiddenColours both = new HiddenColours(Map.of(BASE, RED, BELLY, GREEN));

        assertEquals(hidden(BASE, RED), both.without(Set.of(BELLY, VariantLayer.ownSet("back"))));
        assertEquals(both, both.without(Set.of()));
    }

    @Test
    void theCodecKeepsAnUnknownLayerName() {
        HiddenColours colours =
                new HiddenColours(
                        Map.of(
                                VariantLayer.ownSet("no-such-layer"),
                                RED,
                                new VariantLayer("sorna", "base"),
                                BLUE));

        ListTag saved = saved(colours);
        assertEquals(2, saved.size());
        CompoundTag unknown = saved.getCompoundOrEmpty(0);
        assertEquals("no-such-layer", unknown.getStringOr("layer", ""));
        assertEquals(RED, unknown.getIntOr("rgb", 0));
        assertFalse(unknown.contains("variant"), "the own set has no key");
        assertEquals("sorna", saved.getCompoundOrEmpty(1).getStringOr("variant", ""));

        assertEquals(colours, HiddenColours.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void aNameTwiceIsDropped() {
        ListTag saved = saved(hidden(BASE, RED));
        saved.addAll(saved(hidden(BASE, BLUE)));
        saved.addAll(saved(hidden(BELLY, GREEN)));

        assertEquals(
                new HiddenColours(Map.of(BASE, RED, BELLY, GREEN)),
                HiddenColours.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
    }

    @Test
    void anAbsentKeyIsNone() {
        assertEquals(HiddenColours.NONE, load(new CompoundTag()).colours());

        CompoundTag other = new CompoundTag();
        other.put("projectnublar", new CompoundTag());
        assertEquals(HiddenColours.NONE, load(other).colours());

        assertEquals(new CompoundTag(), save(HiddenColours.SavedCompound.EMPTY));
    }

    /** Begin gives the run its own hidden colours, beside those of the Edit data. */
    @Test
    void aRunKeepsItsOwnHiddenColoursInTheSave() {
        HiddenColours ofRun = hidden(BELLY, BLUE);
        CompoundTag saved =
                save(HiddenColours.SavedCompound.EMPTY.with(hidden(BASE, RED)).withRun(ofRun));

        HiddenColours.SavedCompound read = load(saved);
        assertEquals(hidden(BASE, RED), read.colours());
        assertEquals(ofRun, read.runColours());
        assertEquals(ofRun, read.with(HiddenColours.NONE).runColours(), "after an edit");

        CompoundTag ended = save(read.withRun(HiddenColours.NONE));
        assertEquals(Set.of("hidden_colours"), keysAdded(ended));
        assertEquals(HiddenColours.NONE, load(ended).runColours(), "of a save without the key");
    }

    /** The owner of the compound {@code projectnublar} keeps what a newer build wrote in it. */
    @Test
    void aKeyOfANewerBuildStaysInTheCompound() {
        CompoundTag added = new CompoundTag();
        added.putString("from_the_future", "kept");
        CompoundTag root = new CompoundTag();
        root.put("projectnublar", added);

        CompoundTag saved = save(load(root).with(hidden(BASE, RED)));

        CompoundTag compound = saved.getCompoundOrEmpty("projectnublar");
        assertEquals("kept", compound.getStringOr("from_the_future", ""));
        assertEquals(1, compound.getListOrEmpty("hidden_colours").size());
        assertEquals(hidden(BASE, RED), load(saved).colours());
        assertEquals(root, save(load(saved).with(HiddenColours.NONE)));
    }

    @Test
    void hiddenOpaqueWhiteIsAColour() {
        HiddenColours white = HiddenColours.NONE.afterEdit(base(LayerColour.MAX_RGB), base(RED));

        assertEquals(hidden(BASE, LayerColour.MAX_RGB), white);
        assertEquals(white, HiddenColours.CODEC.parse(NbtOps.INSTANCE, saved(white)).getOrThrow());
    }

    @Test
    void withoutHiddenReturnsTheSameStackWhenItHasNone() {
        // The mod's own component type is bound by a loader only.
        DataComponentType<HiddenColours> type =
                DataComponentType.<HiddenColours>builder().persistent(HiddenColours.CODEC).build();
        ItemStack stack = new ItemStack(Holder.direct(Items.EGG), 1);
        assertSame(stack, HiddenColours.withoutHidden(stack, type));

        stack.set(type, hidden(BASE, RED));
        ItemStack shown = HiddenColours.withoutHidden(stack, type);
        assertFalse(shown.has(type));
        assertTrue(shown.is(Items.EGG));
        assertEquals(hidden(BASE, RED), stack.get(type), "the stack itself keeps them");
    }

    private static HiddenColours hidden(VariantLayer layer, int rgb) {
        return new HiddenColours(Map.of(layer, rgb));
    }

    private static DinoData base(int rgb) {
        return genome(Map.of(BASE, LayerColour.of(rgb)));
    }

    /** A genome with these colours. A pig stands in for a dinosaur. */
    private static DinoData genome(Map<VariantLayer, LayerColour> colours) {
        EntityType<?> pig = EntityTypes.PIG;
        DinoData genome = new DinoData();
        genome.setBaseDino(pig);
        genome.setBasePercentage(100);
        return genome.withLayerColours(colours);
    }

    private static ListTag saved(HiddenColours colours) {
        return (ListTag) HiddenColours.CODEC.encodeStart(NbtOps.INSTANCE, colours).getOrThrow();
    }

    private static Set<String> keysAdded(CompoundTag root) {
        return root.getCompoundOrEmpty("projectnublar").keySet();
    }

    private static HiddenColours.SavedCompound load(CompoundTag root) {
        return HiddenColours.SavedCompound.load(
                TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, root));
    }

    private static CompoundTag save(HiddenColours.SavedCompound compound) {
        TagValueOutput output =
                TagValueOutput.createWithContext(ProblemReporter.DISCARDING, RegistryAccess.EMPTY);
        compound.save(output);
        return output.buildResult();
    }
}
