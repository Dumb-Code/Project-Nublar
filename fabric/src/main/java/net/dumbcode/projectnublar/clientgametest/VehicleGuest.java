package net.dumbcode.projectnublar.clientgametest;

import com.mojang.authlib.GameProfile;

import io.netty.channel.embedded.EmbeddedChannel;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.phys.Vec3;

/**
 * A second player in the world of a client GameTest. He logs in through the server's player list,
 * so the tested client learns who he is before it sees him, and draws him as any other player. He
 * has no client: nothing moves him, and the server runs the car that he drives, with the keys of
 * {@code VehicleEntity.testKeys}. Server thread only.
 */
final class VehicleGuest extends ServerPlayer {
    private final EmbeddedChannel channel;

    private VehicleGuest(ServerLevel level, String name, EmbeddedChannel channel) {
        super(
                level.getServer(),
                level,
                new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name),
                ClientInformation.createDefault());
        this.channel = channel;
    }

    /** Lets a new player join in the game mode of the world and stands him at a place. */
    static VehicleGuest join(ServerLevel level, String name, Vec3 at) {
        // The plain name is a class of the locator bar in every subclass of a living entity.
        var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
        // The channel's activation hands itself to the connection.
        VehicleGuest guest = new VehicleGuest(level, name, new EmbeddedChannel(connection));
        guest.setPos(at);
        level.getServer()
                .getPlayerList()
                .placeNewPlayer(
                        connection,
                        guest,
                        CommonListenerCookie.createInitial(guest.getGameProfile(), false));
        return guest;
    }

    /** Takes him out of the game. */
    void leave() {
        this.level().getServer().getPlayerList().remove(this);
        this.channel.finishAndReleaseAll();
    }

    /** False, so the server runs the car that he drives. */
    @Override
    public boolean isClientAuthoritative() {
        return false;
    }

    @Override
    public void tick() {
        // Nobody reads what the server sends to him.
        this.channel.releaseOutbound();
        super.tick();
    }
}
