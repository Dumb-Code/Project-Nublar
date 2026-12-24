package net.dumbcode.projectnublar.entity.vehicle;

import com.geckolib.animatable.GeoEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.api.ParkVehicle;
import net.dumbcode.projectnublar.entity.dinosaur.CullingMemory;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.BlockUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * A park vehicle: the Jeep, and the base of the truck. It is one entity from the placed body on;
 * parts, riders and goods come and go. The class holds what a vehicle is: its synced and saved
 * values, its sections and the order of its tick. What a vehicle does is in the {@code Vehicle…}
 * classes beside it, one class per job, each with its own data per vehicle in one {@code State}
 * field here.
 *
 * <p>The entity stands at the point that {@link VehicleSpec} names, and its yaw is the heading of
 * the body. Its own box is small, stands at the seats and is solid to nobody: others meet the
 * {@link VehicleSectionEntity sections}. The {@link CarState} owns the speed. Nothing here reads
 * {@code getDeltaMovement()} back or uses vanilla's gravity, so no fence, explosion or motion
 * packet can change how a vehicle drives.
 *
 * <p>The client of the player behind the wheel runs the vehicle; with no such player the server
 * does ({@link #isLocalInstanceAuthoritative}). Game thread only.
 */
public class VehicleEntity extends Entity implements GeoEntity, ParkVehicle {
    /** The synced bits that the driver's side writes; {@code CarModel} names each of them. */
    public static final int DRIVER_BITS = VehicleStatePayload.DRIVER_BITS;

    /** The synced bit of the lights. The server writes it. */
    public static final int LIGHTS = 32_768;

    /** The synced bit of a winch that pulls. The server writes it. */
    public static final int WINCH_PULL = 65_536;

    /** The synced bit of a car radio that plays. The server writes it. */
    public static final int RADIO_ON = 131_072;

    /** The entity event of a rider who gets in or out on the left. */
    public static final byte EVENT_DOOR_LEFT = 64;

    /** The entity event of a rider who gets in or out on the right. */
    public static final byte EVENT_DOOR_RIGHT = 65;

    /** The entity event of a good landing. */
    public static final byte EVENT_LANDING = 66;

    /** The entity event of a landing on the nose or on a side. */
    public static final byte EVENT_BAD_LANDING = 67;

    /** The variation of a new vehicle. */
    static final int FIRST_VARIATION = 1;

    /** The value of a seat with nobody on it; no entity has this id. */
    static final int NO_RIDER = 0;

    /** As vanilla: a client draws a new place over three ticks. */
    private static final int INTERPOLATION_STEPS = 3;

    private static final Codec<List<Byte>> PART_ORDER_CODEC = Codec.BYTE.listOf();

    private static final EntityDataAccessor<Integer> PARTS =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> VARIATION =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> DYE =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAGS =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> ROLL =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> SEAT_0 =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEAT_1 =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEAT_2 =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SEAT_3 =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Optional<BlockPos>> WINCH_BLOCK =
            SynchedEntityData.defineId(
                    VehicleEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Integer> WINCH_ENTITY =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3fc> WINCH_OFFSET =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<ItemStack> DISC =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Byte> RADIO_START =
            SynchedEntityData.defineId(VehicleEntity.class, EntityDataSerializers.BYTE);

    private static final List<EntityDataAccessor<Integer>> SEATS =
            List.of(SEAT_0, SEAT_1, SEAT_2, SEAT_3);

    /** No vehicle has more seats than this. */
    static final int MOST_SEATS = SEATS.size();

    /** The held keys that a GameTest gives a car that the server runs, as {@code CarInput} bits. */
    public int testKeys;

    /**
     * What the client draws and plays for this vehicle. Only {@code VehicleClientState} uses it.
     */
    public @Nullable Object clientState;

    final VehicleBuild.State build = new VehicleBuild.State();
    final VehicleMoveCheck.State moveCheck = new VehicleMoveCheck.State();
    final VehicleDrive.State drive = new VehicleDrive.State();
    final VehicleDriverLink.State link = new VehicleDriverLink.State();
    private final VehicleExactPose exactPose = new VehicleExactPose();
    final VehicleContacts.State contacts = new VehicleContacts.State();
    final VehicleRiders.State riders = new VehicleRiders.State();
    final VehicleDeck.State deck = new VehicleDeck.State();
    final VehicleTerrain.State terrain = new VehicleTerrain.State();
    final RiderSeats.OnServer riderSeats = new RiderSeats.OnServer();
    final VehiclePortal.State portal = new VehiclePortal.State();
    final VehicleNoise.State noise = new VehicleNoise.State();
    final VehicleLights.State lights = new VehicleLights.State();
    final VehicleExtras.State extras = new VehicleExtras.State();

    /** Who belongs on which seat. The server fills it. */
    final SavedSeats savedSeats = new SavedSeats();

    /**
     * True while the vehicle goes to another level. Vanilla puts the riders out for the trip and
     * seats them again in the new vehicle, so a rider who leaves changes nothing then.
     */
    boolean travelling;

    /** The variation that the soft top key opens the roof to again; 0 = none is saved. */
    int openVariation;

    /** Whether a rider has switched the lights by hand. */
    boolean manualLights;

    /** The player whose locator bar shows this vehicle, or null. */
    @Nullable UUID dotOwner;

    private final VehicleKind kind;
    private final CarState car = new CarState();
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final InterpolationHandler interpolation =
            new InterpolationHandler(this, INTERPOLATION_STEPS);

    private final VehicleSections sections;

    /** The part bits in the order in which the parts went on, the body first. */
    private final List<Byte> partOrder = new ArrayList<>();

    private MachineDye dye = MachineDye.NONE;
    private int decodedDye;
    private boolean carFacesYaw;

    /** True while a new rider gets in before the old one on his seat gets out. */
    private boolean seatChangesHands;

    /** The place up to which plates and wires have felt this vehicle; null = start anew. */
    private @Nullable Vec3 pressedUpTo;

    /**
     * Makes a vehicle with its body only.
     *
     * @param type {@code VehicleInit.JEEP}, or the type of a subclass
     * @param level the level
     */
    public VehicleEntity(EntityType<? extends VehicleEntity> type, Level level) {
        super(type, level);
        kind = VehicleKind.of(type);
        sections = new VehicleSections(this);
        partOrder.add((byte) VehicleSpec.BODY);
        blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(PARTS, 1 << VehicleSpec.BODY);
        entityData.define(VARIATION, (byte) FIRST_VARIATION);
        entityData.define(DYE, 0);
        entityData.define(FLAGS, 0);
        entityData.define(ROLL, 0.0F);
        for (EntityDataAccessor<Integer> seat : SEATS) {
            entityData.define(seat, NO_RIDER);
        }
        entityData.define(WINCH_BLOCK, Optional.empty());
        entityData.define(WINCH_ENTITY, 0);
        entityData.define(WINCH_OFFSET, new Vector3f());
        entityData.define(DISC, ItemStack.EMPTY);
        entityData.define(RADIO_START, (byte) 0);
    }

    // ---- What the vehicle is ----

    /** Returns the kind of this vehicle. */
    public VehicleKind kind() {
        return kind;
    }

    /** Returns the measures of this vehicle's kind. */
    public VehicleSpec spec() {
        return kind.spec();
    }

    /** Returns the state of the car. Only the side that runs the vehicle keeps it up to date. */
    public CarState car() {
        return car;
    }

    /** Returns the parts that are on, one bit per part ({@link VehicleSpec}). */
    public int parts() {
        return entityData.get(PARTS);
    }

    /** Returns whether every part is on, so that the vehicle can be driven. */
    public boolean isComplete() {
        return spec().isComplete(parts());
    }

    /**
     * Returns whether a part is on.
     *
     * @param bit the part bit
     */
    public boolean hasPart(int bit) {
        return bit != VehicleSpec.NO_PART && (parts() & (1 << bit)) != 0;
    }

    /**
     * Puts a part on; nothing happens when it is on already.
     *
     * @param bit the part bit
     */
    public void addPart(int bit) {
        Objects.checkIndex(bit, spec().partCount());
        if (!hasPart(bit)) {
            partOrder.add((byte) bit);
            entityData.set(PARTS, parts() | (1 << bit));
        }
    }

    /**
     * Returns the bit of the part that went on last; {@link VehicleSpec#BODY} with only the body.
     * Ask on the server only: a client knows which parts are on, but not their order.
     */
    public int lastPart() {
        return partOrder.getLast();
    }

    /** Takes the part off that went on last. The body stays: without it there is no vehicle. */
    public void removeLastPart() {
        if (partOrder.size() > 1) {
            entityData.set(PARTS, parts() & ~(1 << partOrder.removeLast()));
        }
    }

    /** Puts every missing part on, in the order of the part bits. */
    public void completeParts() {
        for (int bit = 0; bit < spec().partCount(); bit++) {
            addPart(bit);
        }
    }

    /** Returns the variation, from 1. */
    public int variation() {
        return entityData.get(VARIATION);
    }

    /**
     * Changes the variation.
     *
     * @param variation from 1 to the number of variations of this kind
     */
    public void setVariation(int variation) {
        Objects.checkIndex(variation - 1, spec().variationCount());
        if (variation() != variation) {
            entityData.set(VARIATION, (byte) variation);
        }
    }

    /** Returns the dyes: zone {@code BODY} for the body, zone {@code GLASS} for the stripes. */
    public MachineDye dye() {
        int packed = entityData.get(DYE);
        if (packed != decodedDye) {
            dye =
                    new MachineDye(
                            VehiclePaint.colour(packed, VehiclePaint.Zone.BODY),
                            VehiclePaint.colour(packed, VehiclePaint.Zone.STRIPES));
            decodedDye = packed;
        }
        return dye;
    }

    /**
     * Changes the dyes of the body and the stripes. The number and the seats keep theirs.
     *
     * @param newDye zone {@code BODY} for the body, zone {@code GLASS} for the stripes
     */
    public void setDye(MachineDye newDye) {
        int withBody = VehiclePaint.with(paint(), VehiclePaint.Zone.BODY, newDye.body());
        setPaint(VehiclePaint.with(withBody, VehiclePaint.Zone.STRIPES, newDye.glass()));
    }

    /** Returns the colours of all four zones in one number ({@link VehiclePaint}). */
    public int paint() {
        return entityData.get(DYE);
    }

    /**
     * Changes the colours of all four zones.
     *
     * @param paint the colours in one number ({@link VehiclePaint})
     */
    void setPaint(int paint) {
        entityData.set(DYE, paint);
    }

    // ---- What the car does now, for everyone who sees it ----

    /** Returns every state bit: the driver bits of {@code CarModel} and the server's own three. */
    public int flags() {
        return entityData.get(FLAGS);
    }

    /**
     * Returns whether a state bit is on.
     *
     * @param bit one of the driver bits, {@link #LIGHTS}, {@link #WINCH_PULL} or {@link #RADIO_ON}
     */
    public boolean flag(int bit) {
        return (flags() & bit) != 0;
    }

    /** Switches one of the server's own bits. */
    void setFlag(int bit, boolean on) {
        writeFlags(on ? flags() | bit : flags() & ~bit);
    }

    /** Writes all driver bits; the server's own bits stay. */
    void setDriverBits(int bits) {
        writeFlags((flags() & ~DRIVER_BITS) | (bits & DRIVER_BITS));
    }

    private void writeFlags(int flags) {
        // The test comes first: a value that did not change makes no new object and no packet.
        if (flags() != flags) {
            entityData.set(FLAGS, flags);
        }
    }

    /** Returns the roll in the air in degrees; above 0 the vehicle leans to the left. */
    public float roll() {
        return entityData.get(ROLL);
    }

    /** Writes the roll in the air. */
    void setRoll(float degrees) {
        if (roll() != degrees) {
            entityData.set(ROLL, degrees);
        }
    }

    /** Returns the block that holds the winch hook, or null. */
    public @Nullable BlockPos winchBlock() {
        return entityData.get(WINCH_BLOCK).orElse(null);
    }

    /** Returns the id of the vehicle that holds the winch hook; 0 = none. */
    public int winchEntityId() {
        return entityData.get(WINCH_ENTITY);
    }

    /** Returns the hook's place on that vehicle, in that vehicle's frame: forward, left, up. */
    public Vector3fc winchOffset() {
        return entityData.get(WINCH_OFFSET);
    }

    /** Hooks the winch onto a block. */
    void hookWinch(BlockPos block) {
        entityData.set(WINCH_ENTITY, 0);
        entityData.set(WINCH_BLOCK, Optional.of(block.immutable()));
    }

    /** Hooks the winch onto another vehicle, at a place in that vehicle's frame. */
    void hookWinch(VehicleEntity anchor, Vector3fc offset) {
        entityData.set(WINCH_BLOCK, Optional.empty());
        entityData.set(WINCH_OFFSET, new Vector3f(offset));
        entityData.set(WINCH_ENTITY, anchor.getId());
    }

    /** Lets the winch go. */
    void unhookWinch() {
        entityData.set(WINCH_BLOCK, Optional.empty());
        entityData.set(WINCH_ENTITY, 0);
    }

    /** Returns the music disc in the car radio; nobody may change this stack. */
    public ItemStack disc() {
        return entityData.get(DISC);
    }

    /** Puts a disc into the car radio, or takes it out with an empty stack. */
    void setDisc(ItemStack disc) {
        entityData.set(DISC, disc.copy());
    }

    /** Returns the count of radio starts; a client starts the song when it changes. */
    public byte radioStart() {
        return entityData.get(RADIO_START);
    }

    /** Switches the radio on and tells every client to start the song from its beginning. */
    void startRadio() {
        entityData.set(RADIO_START, (byte) (radioStart() + 1));
        setFlag(RADIO_ON, true);
    }

    // ---- ParkVehicle ----

    @Override
    public boolean isEngineOn() {
        return driver() != null;
    }

    @Override
    public boolean coversRiders() {
        return spec().closedRoof(variation(), parts());
    }

    @Override
    public @Nullable Player driver() {
        return rider(0) instanceof Player player ? player : null;
    }

    @Override
    public double topSpeedBlocksPerSecond() {
        return kind.handling().engine().topSpeed();
    }

    @Override
    public void jolt(Vec3 push) {
        VehicleContacts.jolt(this, push);
    }

    // ---- Seats ----

    /**
     * Returns the entity id of the rider on a seat; 0 = the seat is free. A client can know this id
     * a moment before or after the rider sits down.
     *
     * @param seat the seat, from 0; the driver has seat 0
     */
    public int riderId(int seat) {
        return entityData.get(SEATS.get(seat));
    }

    /**
     * Returns the rider on a seat, or null.
     *
     * @param seat the seat, from 0; the driver has seat 0
     */
    public @Nullable Entity rider(int seat) {
        int id = riderId(seat);
        if (id == NO_RIDER) {
            return null;
        }
        List<Entity> passengers = getPassengers();
        for (int i = 0; i < passengers.size(); i++) {
            Entity passenger = passengers.get(i);
            if (passenger.getId() == id) {
                return passenger;
            }
        }
        return null;
    }

    /** Returns the seat of a rider, or -1 when he has none here. */
    public int seatOf(Entity rider) {
        for (int seat = 0; seat < seatCount(); seat++) {
            if (riderId(seat) == rider.getId()) {
                return seat;
            }
        }
        return SavedSeats.NONE;
    }

    /** Returns the number of seats. */
    public int seatCount() {
        return spec().seats().size();
    }

    /** Returns the first seat with nobody on it, the driver's seat first, or -1. */
    int firstFreeSeat() {
        for (int seat = 0; seat < seatCount(); seat++) {
            if (riderId(seat) == NO_RIDER) {
                return seat;
            }
        }
        return SavedSeats.NONE;
    }

    /**
     * Puts a rider on a seat, or empties it. An entity that does not ride yet gets in, if the
     * vehicle takes it; a rider only changes his seat. Whoever sat there gets out, but only once
     * the new rider is in. On the client it does nothing: the seats come from the server.
     *
     * @param seat the seat, from 0; the driver has seat 0
     * @param rider the new rider, or null to empty the seat
     * @throws IndexOutOfBoundsException if this vehicle has no such seat
     */
    public void setRider(int seat, @Nullable Entity rider) {
        Objects.checkIndex(seat, seatCount());
        if (level().isClientSide()) {
            return;
        }

        Entity before = rider(seat);
        if (before != null && before == rider) {
            return;
        }
        if (rider == null) {
            if (before != null) {
                before.stopRiding();
            }
            writeSeat(seat, NO_RIDER);
            return;
        }

        int oldSeat = seatOf(rider);
        int idBefore = riderId(seat);
        writeSeat(seat, rider.getId());
        if (rider.getVehicle() != this && !getsIn(rider, before != null)) {
            writeSeat(seat, idBefore);
            return;
        }
        if (oldSeat != SavedSeats.NONE && oldSeat != seat) {
            writeSeat(oldSeat, NO_RIDER);
        }
        if (before != null) {
            savedSeats.forget(before.getUUID());
            // The seat has the new rider's name already, so nobody can look the old one up.
            riders.lastSeat = seat;
            before.stopRiding();
        }
        savedSeats.put(rider.getUUID(), seat);
    }

    private boolean getsIn(Entity rider, boolean forAnother) {
        seatChangesHands = forAnother;
        try {
            return rider.startRiding(this);
        } finally {
            seatChangesHands = false;
        }
    }

    /** Writes who sits on a seat. When the driver leaves the wheel, the server runs the car on. */
    private void writeSeat(int seat, int riderId) {
        int before = riderId(seat);
        if (before == riderId) {
            return;
        }
        entityData.set(SEATS.get(seat), riderId);
        if (seat == 0 && riderId == NO_RIDER && !isRemoved()) {
            VehicleDrive.takeOver(this);
        }
    }

    /**
     * Seats a player who came in by another way than {@link #setRider}: after a trip to another
     * dimension, or by a command. He gets his saved seat, else the first free one.
     */
    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (level().isClientSide()) {
            return;
        }
        VehicleRiders.gotIn(this, passenger);
        if (!(passenger instanceof Player) || seatOf(passenger) != SavedSeats.NONE) {
            return;
        }

        int seat = savedSeats.seatOf(passenger.getUUID());
        if (seat == SavedSeats.NONE || riderId(seat) != NO_RIDER) {
            seat = firstFreeSeat();
        }
        if (seat != SavedSeats.NONE) {
            writeSeat(seat, passenger.getId());
            savedSeats.put(passenger.getUUID(), seat);
        }
    }

    /**
     * Frees the seat of a rider who gets out, in whatever way. The client changes nothing: it puts
     * every rider out and in again with each packet about the riders.
     */
    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (level().isClientSide() || travelling) {
            return;
        }

        int seat = seatOf(passenger);
        VehicleRiders.gotOut(this, passenger, seat);
        if (seat != SavedSeats.NONE) {
            savedSeats.forget(passenger.getUUID());
            writeSeat(seat, NO_RIDER);
            if (!isRemoved()) {
                VehicleSeats.slamDoor(this, seat);
            }
        }
    }

    /** Takes players only, never an animal, and only into a finished vehicle with a free seat. */
    @Override
    protected boolean canAddPassenger(Entity passenger) {
        int places = seatChangesHands ? seatCount() + 1 : seatCount();
        return passenger instanceof Player && isComplete() && getPassengers().size() < places;
    }

    /**
     * The rider behind the wheel, so his client runs the vehicle. A dead one stays on his seat for
     * a second, but the server takes no move of him any more: it runs the car itself from his last
     * living tick on. {@link #driver} still names him, because the guard keeps his speed for that.
     */
    @Override
    public @Nullable LivingEntity getControllingPassenger() {
        return rider(0) instanceof LivingEntity living && living.isAlive() ? living : null;
    }

    /**
     * False, so the vehicle never goes into the save file of a player who leaves the game in it.
     */
    @Override
    public boolean hasExactlyOnePlayerPassenger() {
        return false;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return VehicleRiders.exitPlace(this, passenger);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(
            Entity passenger, EntityDimensions dimensions, float scale) {
        return VehicleSeats.seatPoint(this, passenger);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunction) {
        super.positionRider(passenger, moveFunction);
        VehicleSeats.turnAlong(this, passenger);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        VehicleSeats.sitStraight(this, passenger);
    }

    // ---- Sections ----

    /**
     * Returns a section, or null while it is missing.
     *
     * @param index the index of the section in {@link VehicleSpec#sections}
     */
    public @Nullable VehicleSectionEntity section(int index) {
        return sections.get(index);
    }

    /**
     * Makes every section that is missing. The sections are never saved, so this also makes them
     * after a load. Server side; the tick calls it once per second.
     */
    public void ensureSections() {
        sections.ensure();
    }

    /** Takes a section that names this vehicle as its own, and returns whether it is that now. */
    boolean adopt(VehicleSectionEntity section) {
        return sections.adopt(section);
    }

    /**
     * Moves every section to its place on the vehicle. Both sides call it at the end of the tick,
     * and at once after a move between two ticks. A section that is there already does not move.
     */
    public void placeSections() {
        sections.place();
    }

    /**
     * Gives the sections their new size at once when a part goes on or comes off, on both sides:
     * they reach down to the ground while a wheel is missing, and the cab makes a truck higher.
     */
    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (PARTS.equals(accessor)) {
            placeSections();
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        exactPose.watched();
    }

    /** Drops the disc when the vehicle is destroyed, also by a command; not when it unloads. */
    @Override
    public void remove(RemovalReason reason) {
        if (level() instanceof ServerLevel level && reason.shouldDestroy()) {
            VehicleBuild.dropDisc(this, level, this);
        }
        super.remove(reason);
    }

    /** Takes the sections along, also when the chunk of the vehicle unloads. */
    @Override
    public void onRemoval(RemovalReason reason) {
        super.onRemoval(reason);
        if (!level().isClientSide()) {
            riders.dot.hide(this);
            sections.discard();
        }
    }

    // ---- Tick ----

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            // A portal has put another vehicle in its place, or it fell out of the world.
            return;
        }

        boolean client = level().isClientSide();
        if (!carFacesYaw) {
            carFacesYaw = true;
            car.faceYaw(getYRot());
        }
        if (!client) {
            tickServerRules();
        }
        tickMovement(client);
        if (!client) {
            tickWorldAround();
            if (isRemoved()) {
                return;
            }
        }
        placeSections();
        if (client) {
            VehicleClientHooks.tick.accept(this);
        } else {
            exactPose.tick(this);
        }
    }

    private void tickServerRules() {
        sections.tick();
        VehicleMoveCheck.serverTick(this);
        VehicleRiders.tick(this);
        VehicleLights.tick(this);
        VehicleExtras.tick(this);
    }

    private void tickMovement(boolean client) {
        if (isLocalInstanceAuthoritative()) {
            VehicleDrive.tick(this);
            applyEffectsFromBlocks();
        } else {
            VehicleDrive.follow(this);
            if (!client) {
                pressBlocksOnTheWay();
            }
        }
        if (!client) {
            pressedUpTo = position();
        }
    }

    /**
     * Presses plates, trips wires and enters portals for a car that a player's client drives, as
     * vanilla does for a boat. The guard sets such a car from place to place, so the way since the
     * last tick is not in vanilla's own record.
     */
    private void pressBlocksOnTheWay() {
        Vec3 now = position();
        applyEffectsFromBlocks(pressedUpTo == null ? now : pressedUpTo, now);
        // What a piston has written there would press the old plates again when the driver leaves.
        clearMovementThisTick();
    }

    private void tickWorldAround() {
        VehicleContacts.tick(this);
        VehicleFoliage.tick(this);
        Vec3 before = position();
        VehiclePortal.tick(this);
        if (isRemoved()) {
            return;
        }
        if (!position().equals(before)) {
            // An End gateway has put the same vehicle to another place in its level.
            VehicleExtras.wentThroughPortal(this);
        }
        VehicleNoise.tick(this);
        if (getControllingPassenger() != null) {
            // What a fence or an explosion has set here would go to every client.
            setDeltaMovement(Vec3.ZERO);
        }
    }

    /**
     * Forgets the way since the last tick, points the car along its new yaw and takes the sections
     * along at once: where no chunk ticks, no later tick would do it.
     */
    private void relocated() {
        pressedUpTo = null;
        car.faceYaw(getYRot());
        placeSections();
    }

    @Override
    public void snapTo(double x, double y, double z, float yRot, float xRot) {
        super.snapTo(x, y, z, yRot, xRot);
        relocated();
    }

    @Override
    public void teleportSetPosition(
            PositionMoveRotation currentValues,
            PositionMoveRotation destination,
            Set<Relative> relatives) {
        super.teleportSetPosition(currentValues, destination, relatives);
        relocated();
    }

    @Override
    public void forceSetRotation(float yRot, boolean relativeY, float xRot, boolean relativeX) {
        super.forceSetRotation(yRot, relativeY, xRot, relativeX);
        relocated();
    }

    // ---- Portals. Vanilla finds the way, VehiclePortal the place at its end. ----

    @Override
    protected void handlePortal() {
        portal.atPortal = true;
        try {
            super.handlePortal();
        } finally {
            portal.atPortal = false;
        }
    }

    @Override
    public @Nullable Entity teleport(TeleportTransition transition) {
        if (VehiclePortal.waits(this, transition)) {
            return null;
        }
        Entity arrived = null;
        try {
            arrived = super.teleport(transition);
        } finally {
            VehiclePortal.arrive(this, arrived);
        }
        return arrived;
    }

    /** As a boat: how far the vehicle was from the middle of the portal does not count. */
    @Override
    public Vec3 getRelativePortalPosition(
            Direction.Axis axis, BlockUtil.FoundRectangle portalArea) {
        return LivingEntity.resetForwardDirectionOfRelativePortalPosition(
                super.getRelativePortalPosition(axis, portalArea));
    }

    @Override
    public int getDimensionChangingDelay() {
        return VehiclePortal.COOLDOWN_TICKS;
    }

    // ---- Clicks, hits and events ----

    /**
     * Passes a click on. The clicked place is turned into the vehicle's frame.
     *
     * @param location the clicked place, seen from the vehicle's place
     */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        float yaw = getYRot();
        return VehicleInteract.interact(
                this,
                player,
                hand,
                VehicleSpec.forwardOf(location.x, location.z, yaw),
                VehicleSpec.leftOf(location.x, location.z, yaw));
    }

    /** No fire, mob, arrow or explosion harms a vehicle; only {@link VehicleBuild} decides. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return !isInvulnerableToBase(source) && VehicleBuild.hit(this, level, source, damage);
    }

    @Override
    public void handleEntityEvent(byte id) {
        switch (id) {
            case EVENT_DOOR_LEFT, EVENT_DOOR_RIGHT, EVENT_LANDING, EVENT_BAD_LANDING ->
                    VehicleClientHooks.entityEvent.accept(this, id);
            default -> super.handleEntityEvent(id);
        }
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(kind.bodyItem());
    }

    // ---- Fixed answers. Vanilla's own fit for isPushable, canBeCollidedWith and maxUpStep:
    // no crowd shoves a vehicle, its small box is solid to nobody, and only the mover climbs. ----

    @Override
    public boolean isPickable() {
        return true;
    }

    /** False, so a player whose eye is inside the box can still click past the vehicle. */
    @Override
    public boolean canBePickedFromInside() {
        return false;
    }

    /** False: an arrow flies through the open vehicle and can hit a rider. */
    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean canCollideWith(Entity entity) {
        return VehicleContacts.stopsAt(this, entity);
    }

    @Override
    public boolean isSuppressingBounce() {
        return true;
    }

    /** No cobweb and no berry bush holds a vehicle. */
    @Override
    public void makeStuckInBlock(BlockState blockState, Vec3 speedMultiplier) {}

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    /**
     * A vehicle that rolls with nobody at the wheel makes vibrations, and no step sounds. One that
     * a player drives makes none: the server puts it from place to place and never calls {@link
     * #move}, which sends them. Its horn is the only one that a sculk sensor hears.
     */
    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.EVENTS;
    }

    /** The car state owns the speed, so a motion packet changes nothing. */
    @Override
    public void lerpMotion(Vec3 movement) {}

    /** {@link VehicleRiders#fell} counts falls. */
    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {}

    @Override
    public InterpolationHandler getInterpolation() {
        return interpolation;
    }

    /**
     * Draws a vehicle as far away as its length asks for, and twice as far with a rider in it.
     * Vanilla would take the small box at the seats, and a truck would vanish at 100 blocks.
     */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double limit = CullingMemory.drawDistance(spec().length(), getViewScale());
        if (isVehicle()) {
            limit *= 2.0;
        }
        return distance < limit * limit;
    }

    // ---- GeckoLib ----

    /** Adds nothing: no vehicle has a clip, code turns every part. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    // ---- Save file ----

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putInt("Parts", parts());
        output.store("PartOrder", PART_ORDER_CODEC, List.copyOf(partOrder));
        output.putByte("Variation", (byte) variation());
        output.putByte("OpenVariation", (byte) openVariation);
        MachineDye colours = dye();
        output.storeNullable(MachineDye.BODY_KEY, DyeColor.CODEC, colours.body());
        output.storeNullable(MachineDye.GLASS_KEY, DyeColor.CODEC, colours.glass());
        VehiclePaint.save(output, paint());
        if (!savedSeats.isEmpty()) {
            output.store("Seats", SavedSeats.codec(), savedSeats.copy());
        }
        output.storeNullable("DotOwner", UUIDUtil.CODEC, dotOwner);
        if (!disc().isEmpty()) {
            output.store("Disc", ItemStack.CODEC, disc());
        }
        output.putBoolean("ManualLights", manualLights);
        output.putBoolean("Lights", flag(LIGHTS));
    }

    /**
     * Reads the vehicle back. A value that is missing or wrong takes its start value and never
     * stops the load. A vehicle with no parts in its data is a summoned one: it has every part.
     */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        readParts(
                input.getIntOr("Parts", spec().allParts()),
                input.read("PartOrder", PART_ORDER_CODEC).orElse(List.of()));
        entityData.set(VARIATION, (byte) readVariation(input, "Variation", FIRST_VARIATION));
        openVariation = readVariation(input, "OpenVariation", 0);
        setDye(
                new MachineDye(
                        input.read(MachineDye.BODY_KEY, DyeColor.CODEC).orElse(null),
                        input.read(MachineDye.GLASS_KEY, DyeColor.CODEC).orElse(null)));
        setPaint(VehiclePaint.load(input, paint()));
        savedSeats.replaceWith(
                input.read("Seats", SavedSeats.codec()).orElse(Map.of()), seatCount());
        dotOwner = input.read("DotOwner", UUIDUtil.CODEC).orElse(null);
        setDisc(input.read("Disc", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        manualLights = input.getBooleanOr("ManualLights", false);
        setFlag(LIGHTS, input.getBooleanOr("Lights", false));
        relocated();
    }

    /**
     * Takes the parts of a save file. The body is always on, a bit of no part is dropped, and a
     * part that the saved order does not name counts as put on last.
     */
    private void readParts(int savedParts, List<Byte> savedOrder) {
        int parts = (savedParts & spec().allParts()) | (1 << VehicleSpec.BODY);
        partOrder.clear();
        partOrder.add((byte) VehicleSpec.BODY);
        int listed = 1 << VehicleSpec.BODY;
        for (byte bit : savedOrder) {
            int mask = bit >= 0 && bit < spec().partCount() ? 1 << bit : 0;
            if ((parts & ~listed & mask) != 0) {
                partOrder.add(bit);
                listed |= mask;
            }
        }
        for (int bit = 0; bit < spec().partCount(); bit++) {
            if ((parts & ~listed & (1 << bit)) != 0) {
                partOrder.add((byte) bit);
            }
        }
        entityData.set(PARTS, parts);
    }

    private int readVariation(ValueInput input, String key, int fallback) {
        int saved = input.getByteOr(key, (byte) fallback);
        return saved >= FIRST_VARIATION && saved <= spec().variationCount() ? saved : fallback;
    }
}
