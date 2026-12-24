package net.dumbcode.projectnublar.network.c2s;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server: the player dragged an unincubated egg to another spot on the bed of the open
 * Incubator. The packet names no block: the open menu is the Incubator.
 *
 * @param containerId the id of the menu that the player has open
 * @param place the egg place, 0 to 8
 * @param eggNumber the number of the dragged egg ({@code IncubatorBlockEntity.eggNumber})
 * @param px the pane x of the egg marker's new centre
 * @param py the pane y of the egg marker's new centre
 */
public record MoveIncubatorEggPacket(int containerId, int place, int eggNumber, int px, int py)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "move_incubator_egg";

    /** The payload id, {@code projectnublar:move_incubator_egg}. */
    public static final Type<MoveIncubatorEggPacket> TYPE = new Type<>(Constants.modLoc(ID));

    /** The menu id, the egg place, the egg's number, then the place of the marker. */
    public static final StreamCodec<RegistryFriendlyByteBuf, MoveIncubatorEggPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    MoveIncubatorEggPacket::containerId,
                    ByteBufCodecs.VAR_INT,
                    MoveIncubatorEggPacket::place,
                    ByteBufCodecs.VAR_INT,
                    MoveIncubatorEggPacket::eggNumber,
                    ByteBufCodecs.VAR_INT,
                    MoveIncubatorEggPacket::px,
                    ByteBufCodecs.VAR_INT,
                    MoveIncubatorEggPacket::py,
                    MoveIncubatorEggPacket::new);

    @Override
    public Type<MoveIncubatorEggPacket> type() {
        return TYPE;
    }

    /** Returns whether the bed has this egg place and a marker can have its centre there. */
    public static boolean isValid(int place, int px, int py) {
        return place >= 0 && place < IncubatorRules.EGG_PLACES && IncubatorRules.inPane(px, py);
    }

    /**
     * Moves the egg on the server thread (the loader adapter enqueues it), when the place still
     * holds the dragged egg, unincubated, and it fits there. A refused packet changes nothing and
     * sends the player's menu again.
     *
     * @param sender the player who sent the payload
     */
    public void handle(ServerPlayer sender) {
        IncubatorMenu menu = OpenMenus.usable(sender, IncubatorMenu.class);
        if (menu == null
                || menu.containerId != containerId
                || !isValid(place, px, py)
                || menu.incubator().eggNumber(place) != eggNumber
                || !menu.incubator().moveEgg(sender, place, px, py)) {
            PlaceIncubatorEggPacket.refuse(sender, ID);
        }
    }
}
