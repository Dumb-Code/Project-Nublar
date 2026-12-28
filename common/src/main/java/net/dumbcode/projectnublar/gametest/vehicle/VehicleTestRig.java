package net.dumbcode.projectnublar.gametest.vehicle;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.StateSender;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundChunkBatchFinishedPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The one fixture of every vehicle GameTest: finished vehicles, and two kinds of driver.
 *
 * <p>A <b>mock driver</b> has no client, so the server runs his car; {@link #hold} gives it keys. A
 * <b>connected</b> player has a real packet listener that keeps each packet in place of sending it,
 * so the server takes his moves as those of a client: {@link Connected#move} sends any move, and
 * {@link Connected#honestTicks} plays a client that does not cheat.
 *
 * <p>Every one of them plays in <b>survival</b>. The GameTest server starts a connected player in
 * creative, so the rig changes that. A test that needs creative sets it itself after the call.
 *
 * <p>A test on damage: a connected player can be hurt at once. Minecraft protects a player only
 * until his client has loaded, and the rig says that it has. Read his health in the tick of the
 * hit: with full food he heals within 10 ticks. After a hit he takes no second one that is not
 * harder for 10 ticks. A player with his head in a block loses health too, also in a vehicle.
 */
public final class VehicleTestRig {
    private VehicleTestRig() {
        throw new AssertionError("No instances");
    }

    /**
     * Puts a finished vehicle with all its sections into the test.
     *
     * @param helper the test
     * @param kind the kind of vehicle
     * @param at the block that the vehicle's place stands in, inside the test's template
     * @param yaw the yaw; 0 looks to the south
     * @return the vehicle, with nobody in it
     */
    public static VehicleEntity built(
            GameTestHelper helper, VehicleKind kind, BlockPos at, float yaw) {
        return builtAt(helper, kind, helper.absoluteVec(Vec3.atBottomCenterOf(at)), yaw);
    }

    /**
     * Puts a finished vehicle into the level at a place that can be outside the test's template.
     * {@link GameTestHelper#relativePos} is no way to such a place: with no rotation it gives the
     * place on the other side of the test.
     *
     * @param helper the test
     * @param kind the kind of vehicle
     * @param place the place in the level
     * @param yaw the yaw; 0 looks to the south
     * @return the vehicle, with nobody in it
     */
    public static VehicleEntity builtAt(
            GameTestHelper helper, VehicleKind kind, Vec3 place, float yaw) {
        ServerLevel level = helper.getLevel();
        VehicleEntity vehicle = kind.entityType().create(level, EntitySpawnReason.COMMAND);
        if (vehicle == null) {
            throw helper.assertionException(Component.literal("no vehicle was made: " + kind));
        }
        vehicle.snapTo(place.x, place.y, place.z, yaw, 0.0F);
        vehicle.completeParts();
        helper.assertTrue(level.addFreshEntity(vehicle), "the vehicle did not come into the level");
        vehicle.ensureSections();
        return vehicle;
    }

    /**
     * Seats a player with no client behind the wheel, so the server runs the car.
     *
     * @param helper the test
     * @param vehicle a finished vehicle
     * @return the driver, a survival player who is not in the level himself
     */
    public static Player mockDriver(GameTestHelper helper, VehicleEntity vehicle) {
        Player driver = helper.makeMockPlayer(GameType.SURVIVAL);
        driver.setPos(vehicle.position());
        vehicle.setRider(0, driver);
        helper.assertTrue(vehicle.driver() == driver, "the mock driver did not get in");
        return driver;
    }

    /**
     * Gives a car that the server runs its held keys, until the next call.
     *
     * @param vehicle the vehicle
     * @param heldBits the bits of {@link CarInput}; 0 lets every key go
     */
    public static void hold(VehicleEntity vehicle, int heldBits) {
        vehicle.testKeys = heldBits;
    }

    /**
     * Gives the disk and the world's own threads some time when a check fails: the GameTest server
     * makes no pause between two ticks, so a hundred of them can pass before a chunk is there.
     */
    static void patiently(Runnable check) {
        try {
            check.run();
        } catch (GameTestAssertException notYet) {
            LockSupport.parkNanos(5_000_000L);
            throw notYet;
        }
    }

    /**
     * Seats a survival player with a real packet listener behind the wheel, so his client runs the
     * car. The server takes his vehicle moves at once.
     *
     * @param helper the test
     * @param vehicle a finished vehicle
     */
    public static Connected connectedDriver(GameTestHelper helper, VehicleEntity vehicle) {
        Connected driver = connected(helper, vehicle.position());
        vehicle.setRider(0, driver.player());
        helper.assertTrue(vehicle.driver() == driver.player(), "the driver did not get in");
        // Vanilla takes the moves of a vehicle only after a tick in which he rode it.
        driver.tick();
        return driver;
    }

    /**
     * Puts a survival player with a real packet listener on foot into the test. He sees the
     * vehicles near him, so {@link Connected#sent} tells what another player's client would get.
     *
     * <p>He stays where he is put, also in the air: only a client lets its player fall. But after a
     * {@link Connected#walk} to a place with nothing under him the server kicks him for flying in
     * 80 ticks, so give him a floor.
     *
     * @param helper the test
     * @param at the block that he stands in, inside the test's template
     */
    public static Connected connectedPlayer(GameTestHelper helper, BlockPos at) {
        Connected player = connected(helper, helper.absoluteVec(Vec3.atBottomCenterOf(at)));
        player.tick();
        return player;
    }

    private static Connected connected(GameTestHelper helper, Vec3 place) {
        ServerLevel level = helper.getLevel();
        RigPlayer player = new RigPlayer(level);
        player.setPos(place);
        RecordingListener listener = new RecordingListener(player);
        player.setGameMode(GameType.SURVIVAL);
        helper.assertTrue(
                player.gameMode() == GameType.SURVIVAL
                        && !player.hasInfiniteMaterials()
                        && !player.getAbilities().invulnerable,
                "the connected player does not play in survival");
        level.addNewPlayer(player);
        listener.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());

        Connected connected = new Connected(player, listener);
        helper.onEachTick(connected::tick);
        return connected;
    }

    /** A player with a real packet listener. He leaves the level by himself when the test ends. */
    public static final class Connected {
        private static final double SAME_PLACE_BLOCKS = 1.0E-4;

        /**
         * After so many ticks of gas with no effect at all, a test proves nothing and must fail.
         */
        private static final int SILENT_GAS_TICKS = 10;

        private final RigPlayer player;
        private final RecordingListener listener;

        /** The car as his client has it, apart from the car state of the server. */
        private final CarState clientCar = new CarState();

        /** Says when his client tells the server how the car looks. */
        private final StateSender stateSender = new StateSender();

        private @Nullable VehicleEntity clientCarOf;

        /** Whether the server has moved this car for him, or answered him, at least once. */
        private boolean serverReacts;

        private int silentGasTicks;

        private Connected(RigPlayer player, RecordingListener listener) {
            this.player = player;
            this.listener = listener;
        }

        /** Returns the player. */
        public ServerPlayer player() {
            return player;
        }

        /**
         * Returns every packet that the server sent to him, the oldest first. The packets of a
         * bundle stand here one by one; chunk data is left out. The list is live, so a test may
         * clear it.
         */
        public List<Packet<?>> sent() {
            return listener.sent;
        }

        /**
         * Returns the mod's own payloads of one class that the server sent to him.
         *
         * @param type the payload record
         * @param <T> the payload record
         */
        public <T extends CustomPacketPayload> List<T> sentPayloads(Class<T> type) {
            List<T> payloads = new ArrayList<>();
            for (Packet<?> packet : listener.sent) {
                if (packet instanceof ClientboundCustomPayloadPacket custom
                        && type.isInstance(custom.payload())) {
                    payloads.add(type.cast(custom.payload()));
                }
            }
            return payloads;
        }

        /**
         * Returns what the server told him about whoever rides on top of one vehicle. The watcher
         * of a test also sees the animals and players of the test beside it, and hears of them.
         *
         * @param vehicle the vehicle of his own test
         * @param rider the player or the animal of his own test
         */
        public List<DeckRiderPayload> wordsAbout(VehicleEntity vehicle, Entity rider) {
            List<DeckRiderPayload> words = sentPayloads(DeckRiderPayload.class);
            words.removeIf(
                    word -> word.vehicleId() != vehicle.getId() && word.riderId() != rider.getId());
            return words;
        }

        /**
         * Sends a move of the vehicle that he drives, as his client would. Nothing is checked here:
         * a test can send any place.
         *
         * @param x the place in the world
         * @param y the place in the world
         * @param z the place in the world
         * @param yaw the yaw of the vehicle
         * @param pitch the pitch of the vehicle
         * @param onGround whether the client says that the vehicle stands
         */
        public void move(double x, double y, double z, float yaw, float pitch, boolean onGround) {
            listener.handleMoveVehicle(
                    new ServerboundMoveVehiclePacket(new Vec3(x, y, z), yaw, pitch, onGround));
        }

        /**
         * Sends a move on foot.
         *
         * @param x the place in the world
         * @param y the place in the world
         * @param z the place in the world
         */
        public void walk(double x, double y, double z) {
            listener.handleMovePlayer(new ServerboundMovePlayerPacket.Pos(x, y, z, true, false));
        }

        /**
         * Gives the car that he drives a speed at once, as his client has it, so that a short track
         * is long enough for a run at full speed. The car rolls straight along its nose. Call it
         * before he steers or drifts: only the speed changes, so a car in a curve or a slide stays
         * in it. The vehicle moves with the next {@link #honestTicks}.
         *
         * <p>The server's guard sees no speed, only the way of each move, and gives him one tick's
         * worth of way per server tick. So that it does not refuse the first step at full speed:
         *
         * <ul>
         *   <li>Wait two ticks after the vehicle was built, so that it stands on its floor.
         *   <li>If he has sent moves before, wait {@code vehicles.server_check.budget_ticks} ticks
         *       with no move, so that his allowance is full again. A new driver starts with a full
         *       one.
         *   <li>Then send one client tick per server tick. Late ticks that come together need as
         *       many quiet server ticks before them, and no more than that budget.
         *   <li>Take no speed above the boosted top speed of the vehicle: the guard sets that back,
         *       as it should.
         * </ul>
         *
         * @param blocksPerSecond the speed; below 0 in reverse
         * @throws IllegalStateException if he drives no vehicle
         */
        public void rollAt(double blocksPerSecond) {
            vehicleOfClientCar();
            clientCar.speed = blocksPerSecond;
            clientCar.oldSpeed = blocksPerSecond;
        }

        /** Returns the vehicle that he rides. His client starts anew, at rest, with another one. */
        private VehicleEntity vehicleOfClientCar() {
            if (!(player.getVehicle() instanceof VehicleEntity vehicle)) {
                throw new IllegalStateException("The player drives no vehicle");
            }
            if (clientCarOf != vehicle) {
                clientCarOf = vehicle;
                serverReacts = false;
                silentGasTicks = 0;
                stateSender.forget();
                stopClientCar(vehicle);
            }
            return vehicle;
        }

        /**
         * Drives as a client that does not cheat: each tick runs {@link VehicleDrive#moveCar}, the
         * same step that a real client runs, on his own copy of the car state. Then he tells the
         * state of the car, when a real client tells it, and sends where the car came out. All of
         * it happens in the present server tick, so more than one tick here is a client whose
         * packets come late and together. When the server refuses a move, he stops and goes on from
         * the server's place, as a real client does.
         *
         * <p>A test that he is never set back must also check the way: a car that the server never
         * moves is never set back either.
         *
         * @param heldBits the keys that he holds, as bits of {@link CarInput}
         * @param ticks the number of client ticks
         * @return the way that the server let the vehicle go in this call, from its place before to
         *     its place now
         * @throws IllegalStateException if he drives no vehicle, or if he has held the gas for ten
         *     ticks, with no brake and no handbrake, and since he got in the server has neither
         *     moved the vehicle nor answered him
         */
        public Vec3 honestTicks(int heldBits, int ticks) {
            VehicleEntity vehicle = vehicleOfClientCar();
            Vec3 start = vehicle.position();

            CarInput input = CarInput.ofBits(heldBits);
            VehicleDrive.Pose server = new VehicleDrive.Pose();
            VehicleDrive.Pose client = new VehicleDrive.Pose();
            for (int tick = 0; tick < ticks; tick++) {
                // The server's own vehicle stands in for the one on the client: it makes the step,
                // tells the place and goes back before the packet comes in.
                server.copyFrom(vehicle);
                VehicleDrive.moveCar(vehicle, clientCar, input);
                client.copyFrom(vehicle);
                vehicle.absSnapTo(server.x, server.y, server.z, server.yaw, server.pitch);
                vehicle.setOnGround(server.stands);
                vehicle.removeLatestMovementRecording();
                vehicle.placeSections();
                tellState(vehicle, input);

                Vec3 before = vehicle.position();
                int packetsBefore = listener.sent.size();
                move(client.x, client.y, client.z, client.yaw, client.pitch, client.stands);
                Vec3 wanted = new Vec3(client.x, client.y, client.z);
                if (!vehicle.position().closerThan(wanted, SAME_PLACE_BLOCKS)) {
                    stopClientCar(vehicle);
                }
                serverReacts |=
                        !vehicle.position().equals(before) || listener.sent.size() > packetsBefore;
                failIfNothingHappens(heldBits);
            }
            return vehicle.position().subtract(start);
        }

        /**
         * Tells the server how the car looks after a client tick, before its move, as {@link
         * VehicleDrive#tick} does on a client. The server needs some of it: the gas pushes and
         * pulls, and a car in the air keeps its hook.
         */
        private void tellState(VehicleEntity vehicle, CarInput input) {
            int bits = CarModel.bits(clientCar, input);
            float roll = (float) clientCar.airRoll;
            byte landing = VehicleDrive.landing(vehicle);
            boolean landed = landing != VehicleStatePayload.NO_LANDING;
            if (stateSender.isDue(vehicle.riderId(0), bits, roll, landed)) {
                new VehicleStatePayload(vehicle.getId(), bits, roll, landing).handle(player);
            }
        }

        /** Fails for a car that does not drive at all, and for packets that the server drops. */
        private void failIfNothingHappens(int heldBits) {
            int drivingKeys = heldBits & (CarInput.GAS | CarInput.BRAKE | CarInput.HANDBRAKE);
            if (serverReacts || drivingKeys != CarInput.GAS) {
                return;
            }
            silentGasTicks++;
            if (silentGasTicks >= SILENT_GAS_TICKS) {
                throw new IllegalStateException(
                        "He held the gas for "
                                + silentGasTicks
                                + " ticks, and the server neither moved the vehicle nor answered");
            }
        }

        private void stopClientCar(VehicleEntity vehicle) {
            boolean hangs = VehicleDrive.isOnItsCable(vehicle);
            clientCar.clear();
            clientCar.faceYaw(vehicle.getYRot());
            if (hangs) {
                VehicleDrive.hangOn(vehicle, clientCar);
            }
        }

        /** Does what the server does each tick for a player on its list. */
        private void tick() {
            if (player.isRemoved()) {
                return;
            }
            player.ticksWithoutRig = 0;
            listener.chunkSender.sendNextChunks(player);
            listener.tick();
            player.level().getChunkSource().move(player);
        }
    }

    /** A player who leaves the level when no test ticks his connection any more. */
    private static final class RigPlayer extends ServerPlayer {
        private static final int LEAVE_AFTER_TICKS = 3;

        private int ticksWithoutRig;

        RigPlayer(ServerLevel level) {
            super(
                    level.getServer(),
                    level,
                    new GameProfile(UUID.randomUUID(), "vehicle-test"),
                    ClientInformation.createDefault());
        }

        @Override
        public void tick() {
            ticksWithoutRig++;
            if (ticksWithoutRig > LEAVE_AFTER_TICKS) {
                level().removePlayerImmediately(this, Entity.RemovalReason.DISCARDED);
                return;
            }
            super.tick();
        }
    }

    /**
     * Keeps each packet to the player and gives the three answers that every client gives by
     * itself: to a teleport, to a batch of chunks and to the question whether it is still there.
     */
    private static final class RecordingListener extends ServerGamePacketListenerImpl {
        private static final float CHUNKS_PER_TICK = 64.0F;

        private final List<Packet<?>> sent = new ArrayList<>();

        /** Makes the listener; the super constructor sets it as the player's connection. */
        RecordingListener(ServerPlayer player) {
            super(
                    player.level().getServer(),
                    embeddedConnection(),
                    player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
        }

        private static Connection embeddedConnection() {
            Connection connection = new Connection(PacketFlow.SERVERBOUND);
            // The channel's activation hands itself to the connection.
            new EmbeddedChannel(connection);
            return connection;
        }

        /** {@code send(Packet)} ends here too. */
        @Override
        public void send(Packet<?> packet, @Nullable ChannelFutureListener whenSent) {
            switch (packet) {
                case BundlePacket<?> bundle ->
                        bundle.subPackets().forEach(part -> send(part, whenSent));
                case ClientboundLevelChunkWithLightPacket _ -> {
                    // Large, and no test reads it.
                }
                case ClientboundChunkBatchFinishedPacket _ ->
                        chunkSender.onChunkBatchReceivedByClient(CHUNKS_PER_TICK);
                case ClientboundKeepAlivePacket question ->
                        handleKeepAlive(new ServerboundKeepAlivePacket(question.getId()));
                case ClientboundPlayerPositionPacket teleport -> {
                    sent.add(teleport);
                    handleAcceptTeleportPacket(
                            new ServerboundAcceptTeleportationPacket(teleport.id()));
                }
                default -> sent.add(packet);
            }
        }
    }
}
