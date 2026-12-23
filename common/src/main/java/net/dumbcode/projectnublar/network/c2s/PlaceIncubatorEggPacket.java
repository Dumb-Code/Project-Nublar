package net.dumbcode.projectnublar.network.c2s;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Client-to-server: a click on the bed of the open Incubator with an unincubated egg on the cursor.
 * The packet names no block: the open menu is the Incubator.
 *
 * @param containerId the id of the menu that the player has open
 * @param px the pane x of the egg marker's centre
 * @param py the pane y of the egg marker's centre
 */
public record PlaceIncubatorEggPacket(int containerId, int px, int py)
        implements CustomPacketPayload {
    /** The payload id's path, for the log. */
    private static final String ID = "place_incubator_egg";

    /** The payload id, {@code projectnublar:place_incubator_egg}. */
    public static final Type<PlaceIncubatorEggPacket> TYPE = new Type<>(Constants.modLoc(ID));

    /** The menu id, then the place of the marker. */
    public static final StreamCodec<RegistryFriendlyByteBuf, PlaceIncubatorEggPacket> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    PlaceIncubatorEggPacket::containerId,
                    ByteBufCodecs.VAR_INT,
                    PlaceIncubatorEggPacket::px,
                    ByteBufCodecs.VAR_INT,
                    PlaceIncubatorEggPacket::py,
                    PlaceIncubatorEggPacket::new);

    @Override
    public Type<PlaceIncubatorEggPacket> type() {
        return TYPE;
    }

    /** Returns whether an egg's marker can have its centre at this place of the pane. */
    public static boolean isValid(int px, int py) {
        return IncubatorRules.inPane(px, py);
    }

    /**
     * Puts one egg of the cursor on the bed, on the server thread (the loader adapter enqueues it).
     * A refused packet changes nothing and sends the player's menu again.
     *
     * @param sender the player who sent the payload
     */
    public void handle(ServerPlayer sender) {
        IncubatorMenu menu = usableMenu(sender, containerId);
        if (menu == null || !isValid(px, py) || !menu.incubator().placeEgg(sender, px, py)) {
            refuse(sender, ID);
        }
    }

    /**
     * Returns the sender's open Incubator menu when the sender may click in it, by the checks of
     * vanilla's container click; else null.
     */
    static @Nullable IncubatorMenu usableMenu(ServerPlayer sender, int containerId) {
        if (sender.containerMenu instanceof IncubatorMenu menu
                && menu.containerId == containerId
                && !sender.isSpectator()
                && !sender.isDeadOrDying()
                && menu.stillValid(sender)) {
            return menu;
        }
        return null;
    }

    /** Gives the client the server's cursor and slots back after a click that it showed. */
    static void refuse(ServerPlayer sender, String id) {
        Constants.LOG.debug("Refused {} from {}", id, sender.getPlainTextName());
        sender.containerMenu.sendAllDataToRemote();
    }
}
