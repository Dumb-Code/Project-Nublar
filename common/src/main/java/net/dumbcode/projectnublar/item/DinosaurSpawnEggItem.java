package net.dumbcode.projectnublar.item;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.SpawnEggChoice;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A spawn egg for one look of one species. A use gives a full-grown female, a use while sneaking a
 * full-grown male, and a dispenser a female. The {@link SpawnEggChoice} of the stack holds the look
 * and the sex, and the animal takes them from there.
 *
 * <p>A use on an adult of the species gives a hatchling. That click goes to the animal and never
 * comes here: {@code Dinosaur.interact} has the same rule for the sex.
 */
public final class DinosaurSpawnEggItem extends SpawnEggItem {
    /** The tooltip line that says which use gives which sex. */
    public static final String SEXES_KEY = "tooltip.projectnublar.spawn_egg.sexes";

    /** Creates the item; its properties hold the species and the default choice. */
    public DinosaurSpawnEggItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return SpawnEggChoice.useWithSexOf(
                context.getPlayer(), context.getItemInHand(), () -> super.useOn(context));
    }

    /** A use on water. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return SpawnEggChoice.useWithSexOf(
                player, player.getItemInHand(hand), () -> super.use(level, player, hand));
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay display,
            Consumer<Component> tooltips,
            TooltipFlag flag) {
        tooltips.accept(Component.translatable(SEXES_KEY));
    }
}
