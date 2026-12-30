package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggModels;
import net.dumbcode.projectnublar.api.dinosaur.EggVisual;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;

/** Tooltip styles on registered items after the server binds their default components. */
public final class TooltipGameTests {
    private TooltipGameTests() {
        throw new AssertionError();
    }

    /** Lists every mod item whose default stack lacks a recognised family style. */
    public static void everyModItemHasATooltipFamily(GameTestHelper helper) {
        var missing = new ArrayList<Identifier>();
        for (var entry : BuiltInRegistries.ITEM.entrySet()) {
            Identifier id = entry.getKey().identifier();
            if (Constants.MODID.equals(id.getNamespace())
                    && TooltipFamily.ofStack(entry.getValue().getDefaultInstance()) == null) {
                missing.add(id);
            }
        }
        helper.assertTrue(missing.isEmpty(), "Items without a tooltip family: " + missing);
        helper.succeed();
    }

    /** Checks the style of a syringe, an identified skull and a vanilla stick. */
    public static void aFamilyItemCarriesItsTooltipStyle(GameTestHelper helper) {
        var syringe = new ItemStack(ItemInit.SYRINGE.get());
        var skull =
                FossilItem.create(
                        EntityInit.TYRANNOSAURUS_REX.getId(),
                        FossilPiece.TYRANNOSAURUS_SKULL,
                        Quality.COMMON,
                        null);
        Identifier syringeStyle = syringe.get(DataComponents.TOOLTIP_STYLE);
        Identifier skullStyle = skull.get(DataComponents.TOOLTIP_STYLE);
        Identifier stickStyle = new ItemStack(Items.STICK).get(DataComponents.TOOLTIP_STYLE);
        helper.assertTrue(
                Constants.modLoc("syringes").equals(syringeStyle),
                "Unexpected syringe tooltip style: " + syringeStyle);
        helper.assertTrue(
                Constants.modLoc("fossils").equals(skullStyle),
                "Unexpected identified fossil tooltip style: " + skullStyle);
        helper.assertTrue(stickStyle == null, "Unexpected stick tooltip style: " + stickStyle);
        helper.succeed();
    }

    /** Checks the real items and the species carried by both creative helper stacks. */
    public static void theRealIncubatedAndUnincubatedItemsShowTheirLines(GameTestHelper helper) {
        var type = EntityInit.TYRANNOSAURUS_REX.get();
        var eggs = CreativeTabInit.createDinoEggs(type, 2.0, 100.0);
        var incubated = eggs.getFirst();
        var unincubated = eggs.getLast();
        var species = type.getDescription();
        var male = Component.translatable("gui.projectnublar.sequencer.edit.gender.male");
        helper.assertValueEqual(
                incubated.getHoverName(),
                Component.translatable("item.projectnublar.incubated_egg", species),
                "Incubated egg name");
        helper.assertValueEqual(
                details(helper, unincubated),
                List.of(
                        species,
                        male,
                        Component.translatable("tooltip.projectnublar.egg.incubation_failure", 0L)),
                "Unincubated egg details");

        // A dedicated test server normally has no client projection.
        var previous = List.copyOf(SpeciesRegistry.projections().values());
        var projection =
                new SpeciesProjection(
                        EntityType.getKey(type),
                        1.0F,
                        "cretaceous",
                        List.of(),
                        Optional.empty(),
                        0xFFFFFF,
                        0.63,
                        45,
                        10F,
                        10F,
                        400F);
        try {
            SpeciesRegistry.clearProjections();
            helper.assertValueEqual(
                    details(helper, incubated).getLast(),
                    Component.translatable("tooltip.projectnublar.egg.hatch_chance", "?"),
                    "Hatch chance before sync");
            SpeciesRegistry.acceptProjections(List.of(projection));
            helper.assertValueEqual(
                    details(helper, incubated),
                    List.of(
                            male,
                            Component.translatable("tooltip.projectnublar.egg.hatch_chance", 63L)),
                    "Incubated egg details");
        } finally {
            SpeciesRegistry.acceptProjections(previous);
        }
        helper.succeed();
    }

    /** Checks that the genome-free model stack has only its bare name. */
    public static void theLookStackHasANameAndNoTooltipLine(GameTestHelper helper) {
        var look = new EggVisual.EggLook(EggModels.NORMAL, 0xFFFFFF, true, 0, false);
        var stack = EggVisual.stack(look);
        var bare = Component.translatable("item.projectnublar.egg.bare");
        helper.assertValueEqual(stack.getHoverName(), bare, "Egg model name");
        helper.assertTrue(details(helper, stack).isEmpty(), "Egg model exposes genome lines");

        DefaultBase.cleanGenome(EntityInit.PLACED_EGG.get()).saveTo(stack);
        helper.assertValueEqual(stack.getHoverName(), bare, "Invalid egg name");
        helper.assertTrue(details(helper, stack).isEmpty(), "Non-dinosaur base has egg details");
        helper.succeed();
    }

    private static List<Component> details(GameTestHelper helper, ItemStack stack) {
        var lines =
                stack.getTooltipLines(
                        Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL);
        return List.copyOf(lines.subList(1, lines.size()));
    }

    /**
     * Checks every saved field of all genomes in the built tab: the two incubated eggs of each
     * species with their sure picks, and its unincubated egg, whose sex is left to chance. All of
     * them have the mark and the line of an egg that luck never kills.
     */
    public static void theEggTabHoldsOneMaleAndOneFemaleEggOfEachOfTheSixSpecies(
            GameTestHelper helper) {
        var missing = new HashMap<EntityType<?>, EnumSet<GenderChoice>>();
        for (var type : allSpecies()) {
            missing.put(type, EnumSet.of(GenderChoice.MALE, GenderChoice.FEMALE));
        }
        var toIncubate = new HashSet<>(allSpecies());
        for (var stack : tabItems(helper, CreativeTabInit.EGG_TAB.get())) {
            boolean incubated = stack.is(ItemInit.INCUBATED_EGG.get());
            if (!incubated && !stack.is(ItemInit.UNINCUBATED_EGG.get())) {
                continue;
            }
            assertSureToHatch(helper, stack);
            DinoData genome = EggHatch.validGenome(stack).orElse(null);
            helper.assertTrue(genome != null, "Creative egg lacks a genome");
            var type = genome.getBaseDino();
            if (!incubated) {
                helper.assertTrue(toIncubate.remove(type), "Second unincubated egg of " + type);
                DinoData clean = DefaultBase.cleanGenome(type);
                clean.setIncubationProgress(0);
                helper.assertValueEqual(genome, clean, "Unincubated genome for " + type);
                continue;
            }
            var choice = genome.genderChoice();
            var choices = missing.get(type);
            helper.assertTrue(
                    choices != null && choices.remove(choice),
                    "Unexpected or duplicate egg " + type + " " + choice);
            helper.assertValueEqual(
                    genome,
                    DefaultBase.cleanGenome(type).withGenderChoice(choice, true),
                    "Creative genome for " + type + " " + choice);
        }
        missing.values().removeIf(Set::isEmpty);
        helper.assertTrue(missing.isEmpty(), "Missing creative eggs " + missing);
        helper.assertTrue(toIncubate.isEmpty(), "Missing unincubated eggs " + toIncubate);
        helper.succeed();
    }

    /** Requires the mark, its line, and no line of a chance that the mark takes away. */
    private static void assertSureToHatch(GameTestHelper helper, ItemStack egg) {
        helper.assertTrue(EggHatch.isSure(egg), "A creative egg with no mark: " + egg);
        List<String> keys = new ArrayList<>();
        for (Component line : details(helper, egg)) {
            if (line.getContents() instanceof TranslatableContents text) {
                keys.add(text.getKey());
            }
        }
        helper.assertTrue(
                keys.contains("tooltip.projectnublar.egg.sure_hatch")
                        && !keys.contains("tooltip.projectnublar.egg.incubation_failure")
                        && !keys.contains("tooltip.projectnublar.egg.hatch_chance"),
                "Tooltip lines of a creative egg: " + keys);
    }

    /**
     * Checks that the DNA tab offers a sample of each dinosaur and no other entity of the mod. The
     * tubes with every variant of a vanilla animal have their own tests ({@link
     * AllVariantTubeGameTests}).
     */
    public static void theDnaTabHasNoPlacedEggTube(GameTestHelper helper) {
        var missing = new HashSet<>(allSpecies());
        for (var stack : tabItems(helper, CreativeTabInit.DNA_TAB.get())) {
            if (stack.getItem() != ItemInit.TEST_TUBE_ITEM.get()) {
                continue;
            }
            var sample = stack.get(DataComponentInit.DNA_DATA.get());
            if (sample == null) {
                continue;
            }
            if (sample.getAllVariants().isEmpty()) {
                helper.assertTrue(
                        missing.remove(sample.getEntityType()),
                        "Unexpected or duplicate DNA tube " + sample.getEntityType());
            } else {
                helper.assertValueEqual(
                        EntityType.getKey(sample.getEntityType()).getNamespace(),
                        Identifier.DEFAULT_NAMESPACE,
                        "mod of an animal with a tube of every variant");
            }
        }
        helper.assertTrue(missing.isEmpty(), "Missing DNA tubes " + missing);
        helper.succeed();
    }

    private static List<ItemStack> tabItems(GameTestHelper helper, CreativeModeTab tab) {
        var level = helper.getLevel();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        level.enabledFeatures(), false, level.registryAccess()));
        return List.copyOf(tab.getDisplayItems());
    }

    private static Set<EntityType<?>> allSpecies() {
        return Set.of(
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.VELOCIRAPTOR.get(),
                EntityInit.TRICERATOPS.get(),
                EntityInit.BRACHIOSAURUS.get(),
                EntityInit.GALLIMIMUS.get(),
                EntityInit.PARASAUROLOPHUS.get());
    }

    /**
     * Checks the one effect line of each real Incubator bulb and container, and none on a chip or a
     * tank.
     */
    public static void eachIncubatorUpgradeItemShowsItsEffectLine(GameTestHelper helper) {
        for (var item :
                List.of(
                        ItemInit.WARM_BULB,
                        ItemInit.WARMER_BULB,
                        ItemInit.HOT_BULB,
                        ItemInit.SMALL_CONTAINER_UPGRADE,
                        ItemInit.LARGE_CONTAINER_UPGRADE)) {
            var lines = details(helper, new ItemStack(item.get()));
            String key = "tooltip.projectnublar." + item.getId().getPath();
            helper.assertValueEqual(lines.size(), 1, "Lines of " + key);
            helper.assertValueEqual(
                    lines.getFirst().getContents(),
                    Component.translatable(key).getContents(),
                    "Line of " + key);
        }
        helper.assertTrue(
                details(helper, new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get())).isEmpty(),
                "The chip has a line");
        helper.assertTrue(
                details(helper, new ItemStack(ItemInit.IRON_TANK_UPGRADE.get())).isEmpty(),
                "The tank has a line");
        helper.succeed();
    }
}
