package net.dumbcode.projectnublar.item;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.item.EggTooltip.EggKind;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

/** A printed egg whose tooltip reports the risk of incubation failure. */
public class UnincubatedEggItem extends DNADataItem {
    public UnincubatedEggItem(Properties pProperties) {
        super(pProperties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltips, TooltipFlag flag) {
        EggTooltip.append(stack, tooltips, EggKind.UNINCUBATED);
    }
}
