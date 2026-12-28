package net.dumbcode.projectnublar.gametest.vehicle;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.vehicle.VehicleAim;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A survival player who leaves the game and comes back, with one id and one saved file. {@link
 * VehicleTestRig.Connected} gives each player a new id, so he can only leave.
 *
 * <p>Leaving is the server's own way out, with the save and the leave event of the loader. Coming
 * back does what the server does at a login: it reads the saved file, puts the player into the
 * level and calls the join hook. NeoForge gives a mock player no real login.
 *
 * <p>His connection keeps each packet, answers teleports, and counts how often somebody told the
 * server that he does not fly: the GameTest server allows flight, so it kicks nobody.
 */
final class VehicleTestGuest extends ServerPlayer {
    private static final int LEAVE_AFTER_TICKS = 3;

    /** No vehicle farther away than this is near a player. */
    private static final double FAR_BLOCKS = 32.0;

    private final Listener listener;
    private int ticksWithoutTest;

    private VehicleTestGuest(ServerLevel level, UUID id) {
        super(
                level.getServer(),
                level,
                new GameProfile(id, "vehicle-guest"),
                ClientInformation.createDefault());
        // The listener makes itself the connection of the player.
        listener = new Listener(this);
    }

    /** Puts a new player into the test. */
    static VehicleTestGuest join(GameTestHelper helper, Vec3 place) {
        VehicleTestGuest guest = new VehicleTestGuest(helper.getLevel(), UUID.randomUUID());
        guest.setPos(place);
        guest.enter(helper);
        return guest;
    }

    /** Brings a player back who has left with {@link #leave}, from his saved file. */
    static VehicleTestGuest comeBack(GameTestHelper helper, ServerPlayer gone) {
        return comeBack(helper, gone.getUUID(), saved(helper, gone));
    }

    /** Brings a player back from any save of him. */
    static VehicleTestGuest comeBack(GameTestHelper helper, UUID id, CompoundTag saved) {
        ServerLevel level = helper.getLevel();
        VehicleTestGuest guest = new VehicleTestGuest(level, id);
        guest.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved));
        guest.enter(helper);
        return guest;
    }

    /** Takes a player out of the game, as when his client closes the connection. */
    static void leave(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(player.isRemoved(), "the player is still in the level");
    }

    /**
     * Returns what is under the crosshair of a player on his client: what the game finds, corrected
     * for the vehicles near him ({@link VehicleAim}), as the client does it.
     *
     * @param player the player; his eye and his look count
     */
    static HitResult pick(Player player) {
        IntList near = new IntArrayList();
        AABB around = player.getBoundingBox().inflate(FAR_BLOCKS);
        for (VehicleEntity vehicle :
                player.level().getEntitiesOfClass(VehicleEntity.class, around)) {
            if (VehicleAim.isNear(player, vehicle)) {
                near.add(vehicle.getId());
            }
        }
        return new VehicleAim().correct(pickOfTheGame(player), player, 1.0F, near);
    }

    /**
     * Returns what the game alone finds under the crosshair of a player, as {@code
     * LocalPlayer.raycastHitResult} does: the first block in the longer one of his two reaches,
     * then the first entity before it, and nothing when that is beyond the reach for its kind.
     *
     * @param player the player; his eye and his look count
     */
    static HitResult pickOfTheGame(Player player) {
        double blockReach = player.blockInteractionRange();
        double entityReach = player.entityInteractionRange();
        double farthest = Math.max(blockReach, entityReach);
        Vec3 eye = player.getEyePosition(1.0F);
        HitResult block = player.pick(farthest, 1.0F, false);
        double free = block.getLocation().distanceTo(eye);

        Vec3 way = player.getViewVector(1.0F).scale(free);
        EntityHitResult entity =
                ProjectileUtil.getEntityHitResult(
                        player,
                        eye,
                        eye.add(way),
                        player.getBoundingBox().expandTowards(way).inflate(1.0),
                        EntitySelector.CAN_BE_PICKED,
                        free * free);
        return entity != null
                ? withinReach(entity, eye, entityReach)
                : withinReach(block, eye, blockReach);
    }

    private static HitResult withinReach(HitResult hit, Vec3 eye, double reach) {
        Vec3 place = hit.getLocation();
        return place.closerThan(eye, reach)
                ? hit
                : BlockHitResult.miss(place, Direction.UP, BlockPos.containing(place));
    }

    /** Returns the saved file of a player who has left. */
    static CompoundTag saved(GameTestHelper helper, ServerPlayer gone) {
        return helper.getLevel()
                .getServer()
                .getPlayerList()
                .loadPlayerData(gone.nameAndId())
                .orElseThrow(() -> helper.assertionException("vehicle: the player was not saved"));
    }

    private void enter(GameTestHelper helper) {
        setGameMode(GameType.SURVIVAL);
        level().addNewPlayer(this);
        listener.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
        VehicleHooks.onJoin(this);
        helper.onEachTick(() -> {
            if (!isRemoved()) {
                ticksWithoutTest = 0;
                listener.tick();
                level().getChunkSource().move(this);
            }
        });
    }

    /** Sends a move on foot, as his client does while he stands on something. */
    void walk(Vec3 place) {
        walk(place, true);
    }

    /**
     * Sends a move on foot.
     *
     * @param onGround whether his client says that he stands on something
     */
    void walk(Vec3 place, boolean onGround) {
        listener.handleMovePlayer(
                new ServerboundMovePlayerPacket.Pos(place.x, place.y, place.z, onGround, false));
    }

    /** Returns every packet that he got, the oldest first; a test may clear the list. */
    List<Packet<?>> sent() {
        return listener.sent;
    }

    /** Returns how often somebody told the server that he does not fly. */
    int flightResets() {
        return listener.flightResets;
    }

    /** Leaves the level by himself when no test ticks his connection any more. */
    @Override
    public void tick() {
        ticksWithoutTest++;
        if (ticksWithoutTest > LEAVE_AFTER_TICKS) {
            level().removePlayerImmediately(this, Entity.RemovalReason.DISCARDED);
            return;
        }
        super.tick();
    }

    private static final class Listener extends ServerGamePacketListenerImpl {
        private final List<Packet<?>> sent = new ArrayList<>();
        private int flightResets;

        Listener(ServerPlayer player) {
            super(
                    player.level().getServer(),
                    embeddedConnection(),
                    player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        /** The full name, because a player has another type of the same short name. */
        private static net.minecraft.network.Connection embeddedConnection() {
            var connection = new net.minecraft.network.Connection(PacketFlow.SERVERBOUND);
            // The channel's activation hands itself to the connection.
            new EmbeddedChannel(connection);
            return connection;
        }

        @Override
        public void resetFlyingTicks() {
            flightResets++;
            super.resetFlyingTicks();
        }

        @Override
        public void send(Packet<?> packet, @Nullable ChannelFutureListener whenSent) {
            sent.add(packet);
            if (packet instanceof ClientboundPlayerPositionPacket teleport) {
                handleAcceptTeleportPacket(new ServerboundAcceptTeleportationPacket(teleport.id()));
            }
        }
    }
}
