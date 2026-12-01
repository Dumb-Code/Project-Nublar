package net.dumbcode.projectnublar.network.c2s;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;

/**
 * Client-to-server: a click on a linked-machine tab, which asks to open the menu of another
 * machine of the same network. Field order on the wire: the menu id as a var-int, then the other
 * machine's master cell.
 *
 * <p>The server acts only when every check of {@link #handle} passes; anything else is ignored
 * with one debug line, because a modified client can send any menu id and any position.
 *
 * @param containerId the id of the menu that the player has open
 * @param master      the master cell of the machine whose menu to open
 */
public record SwitchMachineTabPayload(int containerId, BlockPos master)
        implements CustomPacketPayload {

    /** The payload id, {@code projectnublar:switch_machine_tab}. */
    public static final Type<SwitchMachineTabPayload> TYPE =
            new Type<>(Constants.modLoc("switch_machine_tab"));

    /** The menu id, then the master cell. */
    public static final StreamCodec<RegistryFriendlyByteBuf, SwitchMachineTabPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT, SwitchMachineTabPayload::containerId,
                    BlockPos.STREAM_CODEC, SwitchMachineTabPayload::master,
                    SwitchMachineTabPayload::new);

    @Override
    public Type<SwitchMachineTabPayload> type() {
        return TYPE;
    }

    /**
     * Opens the other machine's menu, on the server thread (the loader adapter enqueues it), when:
     * the sender's open menu has this id and is a {@link MachineMenu}; {@code master} is another
     * machine of that menu's {@code linkedMachines()}; its chunk is loaded and it holds an
     * assembled {@link MachineBlockEntity}; and the sender is within the menu distance of it, the
     * check of {@code MachineMenu.stillValid}. The old menu is closed on the server only, so the
     * client gets no close packet and its screen changes straight to the new one; the carried
     * stack goes back to the inventory, as on any close.
     *
     * @param sender the player who sent the payload
     */
    public void handle(ServerPlayer sender) {
        if (!(sender.containerMenu instanceof MachineMenu menu)
                || menu.containerId != this.containerId) {
            ignore(sender, "menu " + this.containerId + " is not an open machine menu");
            return;
        }
        MachineBlockEntity current = menu.machine();
        if (this.master.equals(current.getBlockPos())
                || !current.linkedMachines().contains(this.master)) {
            ignore(sender, this.master + " is not another machine linked to "
                    + current.getBlockPos());
            return;
        }
        Level level = current.getLevel();
        if (level == null || !level.isLoaded(this.master)
                || !(level.getBlockEntity(this.master) instanceof MachineBlockEntity target)
                || !target.isAssembled()) {
            ignore(sender, "no finished machine at " + this.master);
            return;
        }
        if (!Container.stillValidBlockEntity(target, sender)) {
            ignore(sender, this.master + " is out of reach");
            return;
        }
        sender.doCloseContainer();
        Services.PLATFORM.openMenu(sender, target, target.getBlockPos());
    }

    private static void ignore(ServerPlayer sender, String reason) {
        Constants.LOG.debug("Ignored switch_machine_tab from {}: {}", sender.getName().getString(),
                reason);
    }
}
