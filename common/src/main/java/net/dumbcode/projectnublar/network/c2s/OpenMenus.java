package net.dumbcode.projectnublar.network.c2s;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jetbrains.annotations.Nullable;

/** Checks the sender's open menu on the server thread before a machine handles a message. */
final class OpenMenus {
    private OpenMenus() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the open menu if the player can still use it, or null.
     *
     * @param <M> the menu type that handles this message
     */
    static <M extends AbstractContainerMenu> @Nullable M usable(
            ServerPlayer sender, Class<M> menuClass) {
        AbstractContainerMenu menu = sender.containerMenu;
        if (!menuClass.isInstance(menu)
                || sender.isSpectator()
                || sender.isDeadOrDying()
                || sender.isRemoved()
                || !menu.stillValid(sender)) {
            return null;
        }
        return menuClass.cast(menu);
    }
}
