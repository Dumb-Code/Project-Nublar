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
     * machine of that menu's {@code linkedMachines()}; its chunk is in the level now and it holds
     * an assembled {@link MachineBlockEntity} ({@link MachineMenu#loadedMachineAt}, which never
     * waits for a loading chunk); the sender is in tab reach of it
     * ({@link MachineMenu#isInTabReach}); and the machine is not locked to the sender
     * ({@code canOpen}). All checks run before the old menu closes, so a refused switch leaves it
     * open. The old menu is closed on the server only, so the client gets no close packet and its
     * screen changes straight to the new one; the carried stack goes back to the inventory, as on
     * any close.
     *
     * @param sender the player who sent the payload
     */
    public void handle(ServerPlayer sender) {
        if (!(sender.containerMenu instanceof MachineMenu menu)
                || menu.containerId != this.containerId) {
            Constants.LOG.debug("Ignored switch_machine_tab from {}: menu {} is not open",
                    sender.getName().getString(), this.containerId);
            return;
        }
        MachineBlockEntity current = menu.machine();
        if (this.master.equals(current.getBlockPos())
                || !current.linkedMachines().contains(this.master)) {
            Constants.LOG.debug("Ignored switch_machine_tab from {}: {} is not linked to {}",
                    sender.getName().getString(), this.master, current.getBlockPos());
            return;
        }
        Level level = current.getLevel();
        MachineBlockEntity target =
                level == null ? null : MachineMenu.loadedMachineAt(level, this.master);
        if (target == null || !target.isAssembled()) {
            Constants.LOG.debug("Ignored switch_machine_tab from {}: no finished machine at {}",
                    sender.getName().getString(), this.master);
            return;
        }
        if (!MachineMenu.isInTabReach(target, sender) || !target.canOpen(sender)) {
            Constants.LOG.debug("Ignored switch_machine_tab from {}: {} is too far or locked",
                    sender.getName().getString(), this.master);
            return;
        }
        sender.doCloseContainer();
        Services.PLATFORM.openMenu(sender, target, target.getBlockPos());
    }
}
