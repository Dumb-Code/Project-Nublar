package net.dumbcode.projectnublar.machine.rule;

import java.util.Objects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** The game-thread rule for a dye or a wet sponge on one zone of a machine. */
public final class DyeUse {
    private DyeUse() {}

    /** Returns true for a dye that has a colour or for a wet sponge. */
    public static boolean isTool(ItemStack held) {
        Objects.requireNonNull(held, "held");
        return held.is(Items.WET_SPONGE) || dyeColour(held) != null;
    }

    /**
     * Returns the new colours and consumes one dye only for a change, unless the player has
     * infinite materials. A wet sponge clears one colour and stays wet. Other items do nothing. The
     * caller must check the server side, build permission and the lock first.
     */
    public static MachineDye apply(
            MachineDye before, MachineDye.Zone zone, ItemStack held, Player player) {
        Objects.requireNonNull(before, "before");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(held, "held");
        Objects.requireNonNull(player, "player");
        if (held.is(Items.WET_SPONGE)) {
            return before.with(zone, null);
        }
        DyeColor colour = dyeColour(held);
        if (colour == null) {
            return before;
        }
        MachineDye after = before.with(zone, colour);
        if (!before.equals(after)) {
            held.consume(1, player);
        }
        return after;
    }

    private static @Nullable DyeColor dyeColour(ItemStack held) {
        return held.getItem() instanceof DyeItem ? held.get(DataComponents.DYE) : null;
    }
}
