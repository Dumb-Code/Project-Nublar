package net.dumbcode.projectnublar.item.api;

import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/** A fossil, test tube or syringe that displays its DNA sample or genome in its tooltip. */
public class DNADataItem extends Item {

    public DNADataItem(Properties properties) {
        super(properties);
    }

    /**
     * True when the stack holds any sample data: {@link DataComponentInit#DNA_DATA},
     * {@link DataComponentInit#DINO_DATA} or {@link DataComponentInit#EMBRYO}. The test tube and
     * syringe checks use it where 1.20.1 checked {@code hasTag()} (ruling P74).
     */
    public static boolean hasSampleData(ItemStack stack) {
        return stack.has(DataComponentInit.DNA_DATA.get())
                || stack.has(DataComponentInit.DINO_DATA.get())
                || stack.has(DataComponentInit.EMBRYO.get());
    }

    /**
     * Returns true for a bird Embryo Syringe, which the Sequencer turns into a dinosaur-embryo
     * syringe: the syringe item with {@link DataComponentInit#EMBRYO} and no genome. An older one
     * has no donor and still counts.
     */
    public static boolean isBirdEmbryo(ItemStack stack) {
        return stack.is(ItemInit.SYRINGE.get())
                && stack.has(DataComponentInit.EMBRYO.get())
                && !stack.has(DataComponentInit.DINO_DATA.get());
    }

    /**
     * Returns true for a dinosaur-embryo syringe: the syringe item with a genome that passes the
     * egg's check ({@link EggHatch#validGenome}). A syringe with a broken genome is none.
     */
    public static boolean isDinoEmbryo(ItemStack stack) {
        return stack.is(ItemInit.SYRINGE.get()) && EggHatch.validGenome(stack).isPresent();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltips, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltips, flag);
        if (stack.has(DataComponentInit.DNA_DATA.get())) {
            DNAData.createTooltip(stack, tooltips);
        } else if (stack.has(DataComponentInit.DINO_DATA.get())) {
            // A copy: the tooltip fills the gene cache of the data it reads (P120).
            DinoData.fromStack(stack).createToolTip(tooltips);
        }
    }
}
