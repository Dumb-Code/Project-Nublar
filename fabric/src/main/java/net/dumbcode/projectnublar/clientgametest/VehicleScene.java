package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.mixin.client.gametest.screenshot.DeltaTrackerDefaultValueAccessor;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.jetbrains.annotations.Nullable;

/**
 * The shared set-up of the vehicle playtests: a flat creative world, or a {@link RegularWorld}, by
 * day with no animals and no weather, finished vehicles, their riders, the driving keys, a camera
 * and the pictures. GameTest thread only, but for the static look-ups: each method schedules its
 * own work on the client or the server. Close it inside the world's own try-with-resources
 * statement.
 */
final class VehicleScene implements AutoCloseable {
    /** The height of what stands on the ground of the flat world, and on {@link #floor}. */
    static final int GROUND_Y = RegularWorld.IS_ON ? RegularWorld.GROUND_Y : -60;

    /**
     * So far away the client forgets a vehicle with a driver. The server shows it as far as the
     * driver, a player: 512 blocks at most, and the view distance if that is less.
     */
    static final double FORGET_BLOCKS = RegularWorld.IS_ON ? 600 : 180;

    /** The size of every picture in pixels. */
    static final int PICTURE_WIDTH = 1280;

    static final int PICTURE_HEIGHT = 720;

    /** The client gets a new entity or a new rider within a few ticks. */
    private static final int SYNC_LIMIT_TICKS = 60;

    /** Another dimension takes longer. */
    private static final int TRAVEL_LIMIT_TICKS = 400;

    /** The graphics card gives a picture back some frames later. */
    private static final int PICTURE_LIMIT_TICKS = 200;

    /** With software drawing one tick can take half a second. */
    private static final long WAIT_LIMIT_SECONDS = 300;

    private static final int VIEW_SETTLE_TICKS = 3;

    /** A click on the nose of a vehicle is so far above the ground, in blocks. */
    private static final double NOSE_CLICK_HEIGHT = 1.0;

    /** The eyes of a standing or sitting player above his feet, so the view does not sink. */
    private static final float EYE_HEIGHT = 1.62F;

    /**
     * The middle of the game's block light, which flickers a little at random in each tick. In the
     * pictures it stands still, so that a change of the light in them comes from the mod.
     */
    private static final float STEADY_BLOCK_LIGHT = 1.4F;

    /** No drops and no updates of the neighbours: the blocks stay as the test puts them. */
    private static final int BLOCK_FLAGS =
            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;

    final ClientGameTestContext context;
    final TestSingleplayerContext world;
    final PlayerInput input;

    private final List<KeyMapping> held = new ArrayList<>();
    private final List<VehicleGuest> guests = new ArrayList<>();
    private final List<String> faults = new ArrayList<>();
    private final Restore hud;
    private final Restore graphics;

    /**
     * Makes the scene: noon, creative mode, no HUD.
     *
     * @param context the context of the test
     * @param world a world of {@link #createWorld}
     */
    VehicleScene(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        this.input = new PlayerInput(context, world);
        this.graphics = RegularWorld.IS_ON ? RegularWorld.graphics(context) : () -> {};
        for (String rule : new String[] {"advance_time", "advance_weather", "spawn_mobs"}) {
            this.input.command("gamerule minecraft:" + rule + " false");
        }
        this.input.command("time set noon");
        this.input.command("weather clear");
        gameMode(GameType.CREATIVE);
        if (RegularWorld.IS_ON) {
            // The part of the land that the scenes use without a floor of their own.
            change(level -> {
                clearAnimals(level);
                RegularWorld.level(level, -64, -64, 240, 100);
            });
        }
        this.hud = noHud();
    }

    /** Makes a flat creative world, or the regular one when that is on. */
    static TestSingleplayerContext createWorld(ClientGameTestContext context) {
        return RegularWorld.IS_ON ? RegularWorld.create(context) : Fixture.createWorld(context);
    }

    /** Lets every key go, sends the guests home and gives the player his own view back. */
    @Override
    public void close() {
        releaseAll();
        ownView(CameraType.FIRST_PERSON);
        change(level -> this.guests.forEach(VehicleGuest::leave));
        this.guests.clear();
        this.hud.close();
        this.graphics.close();
    }

    /** The world made them with its land; they would walk onto the roads. */
    private static void clearAnimals(ServerLevel level) {
        List<Entity> animals = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Mob) {
                animals.add(entity);
            }
        }
        animals.forEach(Entity::discard);
    }

    // ---- The checks ----

    /** Notes a fault and goes on, so that one run shows every fault. */
    void check(boolean passed, String fault) {
        if (!passed) {
            Constants.LOG.error("Playtest fault: {}", fault);
            this.faults.add(fault);
        }
    }

    /**
     * Runs a part of the scene that the next parts do not need. When it throws, that is a fault:
     * the keys go up, the player gets his own view back, and the scene goes on with the next part.
     *
     * @param name what the part is about, for the fault
     */
    void part(String name, Runnable steps) {
        Constants.LOG.info("Playtest part: {}", name);
        try {
            steps.run();
        } catch (RuntimeException | AssertionError failure) {
            Constants.LOG.error("Playtest part broke off: {}", name, failure);
            this.faults.add(name + " broke off: " + failure.getMessage());
            releaseAll();
            ownView(CameraType.FIRST_PERSON);
        }
    }

    /**
     * Ends the scene.
     *
     * @throws IllegalStateException with every fault that {@link #check} and {@link #part} noted
     */
    void report() {
        require(
                this.faults.isEmpty(),
                this.faults.size() + " faults:\n" + String.join("\n", this.faults));
    }

    // ---- Waiting ----

    /**
     * Waits until a condition holds on the client.
     *
     * @param what the condition in words, for the failure
     * @param limitTicks the largest number of ticks
     * @param condition the condition, on the client thread
     * @return the ticks that it took
     * @throws IllegalStateException when it does not hold in time
     */
    int until(String what, int limitTicks, Predicate<Minecraft> condition) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(WAIT_LIMIT_SECONDS);
        for (int tick = 0; tick <= limitTicks; tick++) {
            if (this.context.computeOnClient(condition::test)) {
                return tick;
            }
            require(System.nanoTime() < end, "Not within " + WAIT_LIMIT_SECONDS + " s: " + what);
            this.context.waitTick();
        }
        throw new IllegalStateException("Not within " + limitTicks + " ticks: " + what);
    }

    // ---- The ground ----

    /** Changes the overworld on the server. */
    void change(Consumer<ServerLevel> step) {
        this.world.getServer().runOnServer(server -> step.accept(server.overworld()));
    }

    /**
     * Lays a floor of one block whose top is at {@link #GROUND_Y}, clears the air above it and
     * keeps its chunks loaded.
     */
    void floor(Block block, int x0, int z0, int x1, int z1) {
        change(level -> {
            for (int x = x0 >> 4; x <= x1 >> 4; x++) {
                for (int z = z0 >> 4; z <= z1 >> 4; z++) {
                    level.setChunkForced(x, z, true);
                    level.getChunk(x, z);
                }
            }
            if (RegularWorld.IS_ON) {
                RegularWorld.level(level, x0, z0, x1, z1);
            }
        });
        box(block.defaultBlockState(), x0, GROUND_Y - 1, z0, x1, GROUND_Y - 1, z1);
        box(Blocks.AIR.defaultBlockState(), x0, GROUND_Y, z0, x1, GROUND_Y + 5, z1);
    }

    /** Fills a box, both corners included, with one block. The chunks must be loaded. */
    void box(BlockState state, int x0, int y0, int z0, int x1, int y1, int z1) {
        change(level -> {
            for (BlockPos pos : BlockPos.betweenClosed(x0, y0, z0, x1, y1, z1)) {
                if (!level.getBlockState(pos).equals(state)) {
                    level.setBlock(pos, state, BLOCK_FLAGS);
                }
            }
        });
    }

    /** Waits until the client has every chunk near it and has drawn it. */
    void settle() {
        this.context.waitTick();
        if (RegularWorld.IS_ON) {
            RegularWorld.settle(this.context, this.world);
        } else {
            this.world.getConnection().waitForClientboundPackets();
            this.world.getConnection().waitForChunksDownload();
            this.world.getConnection().waitForChunksRender();
        }
        this.context.waitTicks(VIEW_SETTLE_TICKS);
    }

    // ---- The vehicles ----

    /**
     * Puts a finished vehicle into the world and waits until the client has it, solid body and all.
     *
     * @param kind the kind of vehicle
     * @param at the entity's place on the ground
     * @param yaw the yaw; 0 looks to higher z, −90 to higher x
     * @param variation the variation, from 1
     * @return the id of the vehicle
     */
    UUID place(VehicleKind kind, Vec3 at, float yaw, int variation) {
        UUID id =
                this.world
                        .getServer()
                        .computeOnServer(server -> {
                            ServerLevel level = server.overworld();
                            VehicleEntity made =
                                    kind.entityType().create(level, EntitySpawnReason.COMMAND);
                            require(made != null, "Could not make a " + kind);
                            made.snapTo(at.x, at.y, at.z, yaw, 0);
                            made.completeParts();
                            made.setVariation(variation);
                            require(level.addFreshEntity(made), kind + " did not come to " + at);
                            made.ensureSections();
                            return made.getUUID();
                        });
        await(id);
        return id;
    }

    /** Waits until the client has a vehicle and every solid piece of its body. */
    void await(UUID id) {
        until(
                "the client has " + id,
                SYNC_LIMIT_TICKS,
                client -> {
                    if (!(client.level.getEntity(id) instanceof VehicleEntity vehicle)) {
                        return false;
                    }
                    int sections = 0;
                    for (Entity entity : client.level.entitiesForRendering()) {
                        if (entity instanceof VehicleSectionEntity section
                                && section.parent() == vehicle) {
                            sections++;
                        }
                    }
                    return sections == vehicle.spec().sections().size();
                });
    }

    /** Takes a vehicle out of the world and waits until the client has seen it go. */
    void discard(UUID id) {
        change(level -> vehicle(level, id).discard());
        until(
                "the client loses " + id,
                SYNC_LIMIT_TICKS,
                client -> client.level.getEntity(id) == null);
    }

    /** Returns a vehicle of a level, on the thread of that level. */
    static VehicleEntity vehicle(Level level, UUID id) {
        require(
                level.getEntity(id) instanceof VehicleEntity,
                "No vehicle " + id + " on the " + (level.isClientSide() ? "client" : "server"));
        return (VehicleEntity) level.getEntity(id);
    }

    /** Runs a step with the server's vehicle, on the server thread. */
    <T> T onServer(UUID id, Function<VehicleEntity, T> step) {
        return this.world
                .getServer()
                .computeOnServer(server -> step.apply(vehicle(server.overworld(), id)));
    }

    /** Runs a step with the client's vehicle, on the client thread. */
    <T> T onClient(UUID id, Function<VehicleEntity, T> step) {
        return this.context.computeOnClient(client -> step.apply(vehicle(client.level, id)));
    }

    /**
     * Returns a point of the client's vehicle in the world.
     *
     * @param forward blocks ahead of the vehicle's place
     * @param left blocks to the left of it
     * @param up blocks above it
     */
    Vec3 point(UUID id, double forward, double left, double up) {
        return onClient(
                id,
                car -> {
                    float yaw = car.getYRot();
                    return car.position()
                            .add(
                                    VehicleSpec.offsetX(forward, left, yaw),
                                    up,
                                    VehicleSpec.offsetZ(forward, left, yaw));
                });
    }

    /** Returns what the game draws of a vehicle at the end of the running tick. */
    DrawnVehicle drawn(UUID id) {
        return this.context.computeOnClient(
                client -> DrawnVehicle.of(client, vehicle(client.level, id), 1));
    }

    // ---- The player ----
    // Not by commands: with a guest in the world, "@p" can be the guest.

    /** Returns the name of the tested player, for a command that needs him. */
    String playerName() {
        return this.world
                .getServer()
                .computeOnServer(server -> this.input.player().getPlainTextName());
    }

    /** Stands the player's feet at a place in the overworld and turns his eyes to a point. */
    void stand(Vec3 feet, Vec3 target) {
        travel(Level.OVERWORLD, feet, target);
    }

    /** As {@link #stand}, in any dimension. */
    void travel(ResourceKey<Level> dimension, Vec3 feet, Vec3 target) {
        this.world
                .getServer()
                .runOnServer(server -> {
                    ServerPlayer player = this.input.player();
                    Look look = Look.to(feet.add(0, player.getEyeHeight(), 0), target);
                    player.teleportTo(
                            server.getLevel(dimension),
                            feet.x,
                            feet.y,
                            feet.z,
                            Set.of(),
                            look.yaw(),
                            look.pitch(),
                            true);
                });
        until(
                "the player is in " + dimension.identifier(),
                TRAVEL_LIMIT_TICKS,
                client -> client.level != null && client.level.dimension() == dimension);
        this.world.getConnection().waitForClientboundPackets();
        this.context.waitTick();
    }

    /** Switches the player's game mode and waits until his client has it. */
    void gameMode(GameType mode) {
        change(level -> this.input.player().setGameMode(mode));
        until(
                "the game mode is " + mode.getName(),
                SYNC_LIMIT_TICKS,
                client -> client.gameMode.getPlayerMode() == mode);
    }

    // ---- The riders ----

    /** Seats the player of the tested client and waits until his client knows it. */
    void seat(UUID vehicle, int seat) {
        change(level -> vehicle(level, vehicle).setRider(seat, this.input.player()));
        until(
                "the player sits on seat " + seat,
                SYNC_LIMIT_TICKS,
                client -> {
                    VehicleEntity car = vehicle(client.level, vehicle);
                    return client.player.getVehicle() == car && car.seatOf(client.player) == seat;
                });
    }

    /** Puts the player out of his vehicle and waits until his client knows it. */
    void getOut() {
        change(level -> this.input.player().stopRiding());
        until("the player is out", SYNC_LIMIT_TICKS, client -> !client.player.isPassenger());
    }

    /**
     * Lets a second player join and waits until the client sees him. He stands still at the place
     * until he is seated. The scene sends him home when it closes.
     */
    VehicleGuest guest(String name, Vec3 at) {
        VehicleGuest guest =
                this.world
                        .getServer()
                        .computeOnServer(server -> VehicleGuest.join(server.overworld(), name, at));
        this.guests.add(guest);
        UUID id = guest.getUUID();
        until(
                "the client sees " + name,
                SYNC_LIMIT_TICKS,
                client -> client.level.getEntity(id) != null);
        return guest;
    }

    /** Lets a guest come who puts the hook of a standing Jeep on a block and goes home again. */
    void hookByHand(UUID jeep, BlockPos block) {
        Vec3 beside = new Vec3(block.getX() + 0.5, GROUND_Y, block.getZ() - 2.5);
        VehicleGuest hand = guest("Hand", beside);
        change(level -> hookByHand(vehicle(level, jeep), hand, block));
        sendHome(hand);
    }

    /**
     * Lets a guest on foot put the hook of a standing Jeep on a block, with the two clicks of a
     * player: one on the bumper and one on the middle of the block. Server thread only.
     */
    static void hookByHand(VehicleEntity jeep, VehicleGuest guest, BlockPos block) {
        guest.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        clickOnTheFront(jeep, guest, VehicleWinch.outlet(jeep));

        guest.setPos(block.getX() + 0.5, block.getY(), block.getZ() - 1.5);
        BlockHitResult hit =
                new BlockHitResult(Vec3.atCenterOf(block), Direction.NORTH, block, false);
        guest.gameMode.useItemOn(
                guest, guest.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
        if (!block.equals(jeep.winchBlock())) {
            throw new IllegalStateException("The hook is not on the block at " + block);
        }
    }

    /** As {@link #hookByHand(VehicleEntity, VehicleGuest, BlockPos)}, on the nose of a vehicle. */
    static void hookByHand(VehicleEntity jeep, VehicleGuest guest, VehicleEntity other) {
        guest.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        clickOnTheFront(jeep, guest, VehicleWinch.outlet(jeep));

        double nose = other.spec().nose();
        float yaw = other.getYRot();
        clickOnTheFront(
                other,
                guest,
                other.position()
                        .add(
                                VehicleSpec.offsetX(nose, 0, yaw),
                                NOSE_CLICK_HEIGHT,
                                VehicleSpec.offsetZ(nose, 0, yaw)));
        if (jeep.winchEntityId() != other.getId()) {
            throw new IllegalStateException("The hook is not on the " + other.kind());
        }
    }

    private static void clickOnTheFront(VehicleEntity vehicle, VehicleGuest guest, Vec3 place) {
        Entity front = vehicle.section(0);
        guest.interactOn(front, InteractionHand.MAIN_HAND, place.subtract(front.position()));
    }

    /** Sends a guest home and waits until the client no longer sees him. */
    void sendHome(VehicleGuest guest) {
        UUID id = guest.getUUID();
        change(level -> guest.leave());
        this.guests.remove(guest);
        until(
                "the client loses the guest",
                SYNC_LIMIT_TICKS,
                client -> client.level.getEntity(id) == null);
    }

    /** Sends every guest home. */
    void sendAllHome() {
        List.copyOf(this.guests).forEach(this::sendHome);
    }

    /** Seats a guest and waits until the client knows it. The server runs a car that he drives. */
    void seat(UUID vehicle, int seat, VehicleGuest guest) {
        change(level -> vehicle(level, vehicle).setRider(seat, guest));
        UUID id = guest.getUUID();
        until(
                guest.getPlainTextName() + " sits on seat " + seat,
                SYNC_LIMIT_TICKS,
                client -> {
                    VehicleEntity car = vehicle(client.level, vehicle);
                    Entity rider = client.level.getEntity(id);
                    return rider != null && rider.getVehicle() == car && car.seatOf(rider) == seat;
                });
    }

    // ---- Driving ----

    /** Holds real keys until they are released. */
    void hold(KeyMapping... keys) {
        for (KeyMapping key : keys) {
            this.context.getInput().holdKey(key);
            this.held.add(key);
        }
    }

    /** Lets keys go. */
    void release(KeyMapping... keys) {
        for (KeyMapping key : keys) {
            this.context.getInput().releaseKey(key);
            this.held.remove(key);
        }
    }

    /** Lets every key go that {@link #hold} holds. */
    void releaseAll() {
        release(this.held.toArray(KeyMapping[]::new));
    }

    /**
     * Gives a car a speed at once on the side that runs it: the client for the player's car, else
     * the server. It rolls along its nose.
     */
    void rollAt(UUID id, double blocksPerSecond) {
        boolean isMine =
                onClient(
                        id,
                        car -> {
                            boolean runsHere = car.isLocalInstanceAuthoritative();
                            if (runsHere) {
                                setSpeed(car, blocksPerSecond);
                            }
                            return runsHere;
                        });
        if (!isMine) {
            change(level -> setSpeed(vehicle(level, id), blocksPerSecond));
        }
    }

    private static void setSpeed(VehicleEntity car, double blocksPerSecond) {
        car.car().speed = blocksPerSecond;
        car.car().oldSpeed = blocksPerSecond;
    }

    /** Holds keys for a car that a guest drives; the bits of {@code CarInput}, 0 for none. */
    void guestKeys(UUID id, int bits) {
        change(level -> vehicle(level, id).testKeys = bits);
    }

    // ---- The view ----

    /** Hides the HUD and the hands until the restore. */
    Restore noHud() {
        setHud(true);
        return () -> setHud(false);
    }

    /** Shows the HUD, the hands and the block outline until the restore. */
    Restore withHud() {
        setHud(false);
        return () -> setHud(true);
    }

    private void setHud(boolean isHidden) {
        this.context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != isHidden) {
                client.gui.hud.toggle();
            }
        });
        this.context.waitTick();
    }

    /**
     * Sets a client setting of the vehicles until the restore.
     *
     * @param key the key under {@code vehicles}, as {@code headlight_soft_light}
     * @param value the value
     */
    <T> Restore setting(String key, T value) {
        ModConfigSpec.ConfigValue<T> setting =
                NublarConfig.CLIENT_SPEC.getValues().get("vehicles." + key);
        require(setting != null, "No client setting vehicles." + key);
        T before = this.context.computeOnClient(client -> setting.get());
        this.context.runOnClient(client -> setting.set(value));
        return () -> this.context.runOnClient(client -> setting.set(before));
    }

    /**
     * Sets the option "Entity Distance" to 100 % until the restore. It counts only for a vehicle
     * with no rider; for one with a driver see {@link #FORGET_BLOCKS}. With more, the server of the
     * same game tells the client of a vehicle from as many times farther away, so none that the
     * scene leaves behind goes out of the client's world.
     */
    Restore normalEntityDistance() {
        double before =
                this.context.computeOnClient(
                        client -> client.options.entityDistanceScaling().get());
        this.context.runOnClient(client -> client.options.entityDistanceScaling().set(1.0));
        return () ->
                this.context.runOnClient(
                        client -> client.options.entityDistanceScaling().set(before));
    }

    /**
     * Sets the option "FOV" until the restore. A narrow view shows a vehicle with less stretch.
     *
     * @param degrees the height of the view, 30 to 110
     */
    Restore fieldOfView(int degrees) {
        int before = this.context.computeOnClient(client -> client.options.fov().get());
        this.context.runOnClient(client -> client.options.fov().set(degrees));
        return () -> this.context.runOnClient(client -> client.options.fov().set(before));
    }

    /**
     * Holds the player in the air at a place, as a creative player who flies, and turns him. He
     * keeps his hands: he can aim at things and use items.
     */
    void hover(Vec3 eye, Vec3 target) {
        Vec3 feet =
                eye.subtract(
                        0,
                        this.context.computeOnClient(
                                client -> (double) client.player.getEyeHeight()),
                        0);
        stand(feet, target);
        this.context.runOnClient(client -> {
            client.player.getAbilities().flying = true;
            client.player.onUpdateAbilities();
            client.player.setDeltaMovement(Vec3.ZERO);
        });
        // He fell for the ticks before he could fly.
        stand(feet, target);
    }

    /** Flies the player to a place as a spectator, turns him and waits for the chunks. */
    void fly(Vec3 eye, Vec3 target) {
        ownView(CameraType.FIRST_PERSON);
        gameMode(GameType.SPECTATOR);
        double eyeHeight =
                this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
        stand(eye.subtract(0, eyeHeight, 0), target);
        settle();
    }

    /**
     * Looks from a fixed place while the player goes on driving. The game draws the player of the
     * tested client in his own views only, so his seat is empty in this one: seat a guest where the
     * picture must show a driver.
     */
    void watch(Vec3 eye, Vec3 target) {
        this.context.runOnClient(client -> {
            client.options.setCameraType(CameraType.FIRST_PERSON);
            client.setCameraEntity(ViewPoint.of(client, eye, target));
        });
    }

    /** Gives the player his own view back, from inside or from outside. */
    void ownView(CameraType type) {
        this.context.runOnClient(client -> {
            client.setCameraEntity(client.player);
            client.options.setCameraType(type);
        });
    }

    /**
     * Turns the player's view. From outside, the camera goes round his vehicle.
     *
     * @param yaw degrees; 0 looks to higher z, −90 to higher x
     * @param pitch degrees; above 0 it looks down
     */
    void turnView(float yaw, float pitch) {
        this.context.runOnClient(client -> {
            client.player.snapTo(client.player.position(), yaw, pitch);
            client.player.setYHeadRot(yaw);
        });
    }

    // ---- The pictures ----

    /** Saves a picture of this moment. The file name starts with the number of the picture. */
    Path picture(String name) {
        return picture(name, 1);
    }

    /** Saves a picture of a part of the running tick, 0 to 1. */
    Path picture(String name, float partialTick) {
        clearChat();
        return this.context.takeScreenshot(
                TestScreenshotOptions.of(name)
                        .withDeltaTicks(partialTick)
                        .withSize(PICTURE_WIDTH, PICTURE_HEIGHT));
    }

    private void clearChat() {
        this.context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
    }

    /** Puts a picture of this moment on a sheet. No tick passes before it is drawn. */
    void picture(FrameSheet sheet) {
        clearChat();
        List<CompletableFuture<Void>> open = new ArrayList<>();
        this.context.runOnClient(client -> open.add(shoot(client, 1, sheet.next())));
        finish(open);
    }

    /**
     * Draws frames of a running game: some in each tick, evenly spread, with no tick left out.
     *
     * @param sheet takes a picture of each frame, or null for none
     * @param count the number of frames
     * @param perTick the frames in each tick; 3 is what a player with 60 frames a second sees
     * @param step runs on the client thread after each frame is drawn, before the next one
     */
    void frames(@Nullable FrameSheet sheet, int count, int perTick, FrameStep step) {
        clearChat();
        List<CompletableFuture<Void>> open = new ArrayList<>();
        for (int first = 0; first < count; first += perTick) {
            int start = first;
            int end = Math.min(count, first + perTick);
            this.context.runOnClient(client -> {
                for (int frame = start; frame < end; frame++) {
                    float partialTick = (float) (frame - start) / perTick;
                    if (sheet != null) {
                        open.add(shoot(client, partialTick, sheet.next()));
                    }
                    step.run(client, frame, partialTick);
                }
            });
            this.context.waitTick();
        }
        finish(open);
    }

    /**
     * Draws one frame at this moment into a picture and reads it. No tick passes before the
     * drawing, so two calls in one step of the client show the same moment.
     *
     * @param partialTick the part of the running tick, 0 to 1
     * @param reader reads the picture later, on the client thread; it is closed afterwards
     * @return done when the reader is through; hand it to {@link #finish}
     */
    static CompletableFuture<Void> shoot(
            Minecraft client, float partialTick, Consumer<NativeImage> reader) {
        var window = client.getWindow();
        int width = window.getWidth();
        int height = window.getHeight();
        resize(client, PICTURE_WIDTH, PICTURE_HEIGHT);
        CompletableFuture<Void> done = new CompletableFuture<>();
        try {
            var time = DeltaTrackerDefaultValueAccessor.create(partialTick);
            client.gameRenderer.update(time);
            client.gameRenderer.extract(time, true);
            LightmapRenderState light = client.gameRenderer.gameRenderState().lightmapRenderState;
            light.blockFactor = STEADY_BLOCK_LIGHT;
            light.needsUpdate = true;
            client.gameRenderer.render(time, true);
            RenderSystem.getDevice().createCommandEncoder().submit();
            Screenshot.takeScreenshot(
                    client.gameRenderer.mainRenderTarget(),
                    image -> {
                        try (image) {
                            reader.accept(image);
                            done.complete(null);
                        } catch (RuntimeException failure) {
                            done.completeExceptionally(failure);
                        }
                    });
        } finally {
            resize(client, width, height);
        }
        return done;
    }

    private static void resize(Minecraft client, int width, int height) {
        client.getWindow().setWidth(width);
        client.getWindow().setHeight(height);
        client.gameRenderer.mainRenderTarget().resize(width, height);
    }

    /** Waits until every picture is read. */
    void finish(List<CompletableFuture<Void>> open) {
        until(
                open.size() + " pictures are read",
                PICTURE_LIMIT_TICKS,
                client -> open.stream().allMatch(CompletableFuture::isDone));
        open.forEach(CompletableFuture::join);
    }

    /** Saves a picture beside those of {@link #picture(String)}. */
    static void save(NativeImage image, String file) {
        try {
            image.writeToFile(pictureFile(file));
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not save " + file, failure);
        }
    }

    /** Returns the place of a file beside the pictures. The folder exists afterwards. */
    static Path pictureFile(String file) {
        Path folder = FabricLoader.getInstance().getGameDir().resolve("screenshots");
        try {
            Files.createDirectories(folder);
        } catch (IOException failure) {
            throw new UncheckedIOException("Could not make " + folder, failure);
        }
        return folder.resolve(file);
    }

    /** Work on the client thread with one drawn frame. */
    @FunctionalInterface
    interface FrameStep {
        /** Runs with the number of the frame and its part of the running tick. */
        void run(Minecraft client, int frame, float partialTick);
    }

    /** Where eyes turn: 0 looks to higher z, −90 to higher x; a pitch above 0 looks down. */
    private record Look(float yaw, float pitch) {
        static Look to(Vec3 eye, Vec3 target) {
            Vec3 way = target.subtract(eye);
            return new Look(
                    (float) Math.toDegrees(Math.atan2(-way.x, way.z)),
                    (float) Math.toDegrees(-Math.atan2(way.y, way.horizontalDistance())));
        }
    }

    /** What the camera looks through in {@link #watch}. It is in no level, so nothing moves it. */
    private static final class ViewPoint extends Marker {
        private ViewPoint(Level level) {
            super(EntityTypes.MARKER, level);
        }

        static ViewPoint of(Minecraft client, Vec3 eye, Vec3 target) {
            ViewPoint point = new ViewPoint(client.level);
            point.refreshDimensions();
            Look look = Look.to(eye, target);
            point.snapTo(eye.x, eye.y - EYE_HEIGHT, eye.z, look.yaw(), look.pitch());
            return point;
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return EntityDimensions.fixed(0, 0).withEyeHeight(EYE_HEIGHT);
        }
    }
}
