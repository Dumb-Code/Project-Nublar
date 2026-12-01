package net.dumbcode.projectnublar.item;

import net.dumbcode.projectnublar.block.FossilBlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;

/** A fossil ore item that displays the piece and quality copied by Silk Touch. */
public final class FossilOreBlockItem extends BlockItem {
    /** Creates the item for one host stone and species. */
    public FossilOreBlockItem(FossilBlock block, Properties properties) {
        super(block, properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        var copied = stack.get(DataComponents.BLOCK_STATE);
        if (copied == null) {
            return super.getName(stack);
        }
        FossilBlock block = (FossilBlock) getBlock();
        var state = copied.apply(block.defaultBlockState());
        return Component.translatable("item.projectnublar.fossil_ore",
                Component.translatable("quality.projectnublar."
                        + state.getValue(FossilBlock.QUALITY).getSerializedName()),
                Component.translatable(block.species().toLanguageKey("entity")),
                Component.translatable("piece.projectnublar."
                        + state.getValue(block.piece()).getSerializedName()));
    }
}
