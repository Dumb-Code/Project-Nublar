package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
}
