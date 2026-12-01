package net.dumbcode.projectnublar.item;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.fossil.DepthBand;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** Unidentified amber, optionally carrying the origin of its deposit. */
public final class AmberItem extends Item {
    /** Creates the registered amber item. */
    public AmberItem(Properties properties) {
        super(properties);
    }

    /** Creates one piece of amber with the supplied origin. */
    public static ItemStack create(DepthBand depthBand, BiomeGroup biomeGroup) {
        var stack = new ItemStack(ItemInit.AMBER_ITEM.get());
        stack.set(DataComponentInit.AMBER_ORIGIN.get(), new AmberOrigin(depthBand, biomeGroup));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltips, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltips, flag);
        tooltips.accept(Component.translatable("tooltip.projectnublar.unknown_species"));
        AmberOrigin origin = stack.get(DataComponentInit.AMBER_ORIGIN.get());
        if (origin != null) {
            tooltips.accept(Component.translatable(
                    "biome_group.projectnublar." + origin.biomeGroup().getSerializedName()));
        }
    }
}
