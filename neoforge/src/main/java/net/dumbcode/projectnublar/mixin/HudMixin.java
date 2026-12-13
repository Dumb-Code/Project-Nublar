package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.TooltipFamily;
import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The tooltip name colour above the hotbar for both the default font and an item's own font. */
@Mixin(Hud.class)
abstract class HudMixin {
    @Accessor("lastToolHighlight")
    abstract ItemStack projectnublar$getLastToolHighlight();

    @ModifyArg(
            method = "extractSelectedItemName(Lnet/minecraft/client/gui/GuiGraphicsExtractor;I)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/GuiGraphicsExtractor;"
                                            + "textWithBackdrop(Lnet/minecraft/client/gui/Font;"
                                            + "Lnet/minecraft/network/chat/Component;IIII)V"),
            index = 1,
            require = 2)
    private Component projectnublar$colourHotbarName(Component name) {
        return TooltipFamily.colourName(projectnublar$getLastToolHighlight(), name);
    }
}
