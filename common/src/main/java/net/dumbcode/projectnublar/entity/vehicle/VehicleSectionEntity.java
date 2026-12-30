package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.api.ParkVehicle;
import net.dumbcode.projectnublar.entity.api.VehiclePart;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One invisible, solid piece of a vehicle's body. An entity box never turns, so a long vehicle is
 * covered by a row of these, which turn with it as a whole. Players and animals walk against and on
 * them; clicks and hits go to the vehicle.
 *
 * <p>The vehicle makes its sections, moves them on both sides ({@link VehicleEntity#placeSections})
 * and takes them along when it goes. A section is never saved, has no tick work of its own and
 * takes no place from a packet. It knows its vehicle by a synced id, and on a client it can wait
 * some ticks until that vehicle is there. Game thread only.
 */
public class VehicleSectionEntity extends Entity implements VehiclePart {
    /** A section whose vehicle is gone for this long removes itself. */
    private static final int ORPHAN_TICKS = 20;

    private static final EntityDataAccessor<Integer> PARENT =
            SynchedEntityData.defineId(VehicleSectionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> INDEX =
            SynchedEntityData.defineId(VehicleSectionEntity.class, EntityDataSerializers.BYTE);

    private final InterpolationHandler noInterpolation = new IgnoredPackets(this);
    private @Nullable VehicleEntity vehicle;

    /** The size that the vehicle gave this section; null until then. */
    private @Nullable EntityDimensions size;

    private int orphanTicks;

    /**
     * Makes a section that belongs to no vehicle yet.
     *
     * @param type {@code VehicleInit.SECTION}
     * @param level the level
     */
    public VehicleSectionEntity(EntityType<? extends VehicleSectionEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        // Only the vehicle moves it: no collision and no block acts on it.
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder entityData) {
        entityData.define(PARENT, 0);
        entityData.define(INDEX, (byte) 0);
    }

    /** Makes this a section of a vehicle, on the server and before it goes into the level. */
    void join(VehicleEntity parent, int index) {
        vehicle = parent;
        entityData.set(PARENT, parent.getId());
        entityData.set(INDEX, (byte) index);
    }

    /** Returns the vehicle, or null while this side does not know it or when it is gone. */
    public @Nullable VehicleEntity parent() {
        return vehicle == null || vehicle.isRemoved() ? null : vehicle;
    }

    @Override
    public @Nullable ParkVehicle vehicle() {
        return parent();
    }

    /** Returns the vehicle's name, so that a look at any place of it names the vehicle. */
    @Override
    public Component getName() {
        VehicleEntity parent = parent();
        return parent == null ? super.getName() : parent.getName();
    }

    /** Returns the index of this section in {@link VehicleSpec#sections}. */
    public int index() {
        return entityData.get(INDEX);
    }

    /** Puts the section at a place with a size. A section that has both already does nothing. */
    void place(double x, double y, double z, float width, float height) {
        if (size == null || size.width() != width || size.height() != height) {
            size = EntityDimensions.fixed(width, height);
            refreshDimensions();
        }
        if (getX() != x || getY() != y || getZ() != z) {
            setPos(x, y, z);
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return size == null ? super.getDimensions(pose) : size;
    }

    /** Only looks for the vehicle. It leaves vanilla's own entity tick out: that is its cost. */
    @Override
    public void tick() {
        if (parent() == null) {
            vehicle = findVehicle();
        }
        if (level().isClientSide()) {
            return;
        }

        VehicleEntity parent = parent();
        boolean held = parent != null && parent.section(index()) == this;
        orphanTicks = held ? 0 : orphanTicks + 1;
        if (orphanTicks >= ORPHAN_TICKS) {
            discard();
        }
    }

    /**
     * True on a client: a section waits there for its vehicle, and it must find it also when the
     * chunk that it stands in is not loaded, or not any more. Else the vehicle would have no body
     * for that player. The server ticks a section like any entity.
     */
    @Override
    public boolean isAlwaysTicking() {
        return level().isClientSide();
    }

    /**
     * Tells a player who comes to the vehicle where the section is now. Vanilla would tell the
     * place where the section was made: its tracker takes a new one only when it sends a move, and
     * a section never sends one.
     */
    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket(ServerEntity serverEntity) {
        return new ClientboundAddEntityPacket(
                getId(),
                getUUID(),
                getX(),
                getY(),
                getZ(),
                getXRot(),
                getYRot(),
                getType(),
                0,
                Vec3.ZERO,
                getYHeadRot());
    }

    private @Nullable VehicleEntity findVehicle() {
        return level().getEntity(entityData.get(PARENT)) instanceof VehicleEntity found
                        && found.adopt(this)
                ? found
                : null;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        VehicleEntity parent = parent();
        return parent == null
                ? InteractionResult.PASS
                : VehicleInteract.interact(parent, this, player, hand, location);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        VehicleEntity parent = parent();
        return parent != null && parent.hurtServer(level, source, damage);
    }

    @Override
    public @Nullable ItemStack getPickResult() {
        VehicleEntity parent = parent();
        return parent == null ? null : parent.getPickResult();
    }

    /** True, but not for a rider of this vehicle: he looks and clicks through it. */
    @Override
    public boolean isPickable() {
        VehicleEntity parent = parent();
        return !level().isClientSide()
                || parent == null
                || !VehicleClientHooks.localRides.test(parent);
    }

    /** False, as for the vehicle: the box can stand out over the model where a player's eye is. */
    @Override
    public boolean canBePickedFromInside() {
        return false;
    }

    /** False: an arrow flies through the open vehicle and can hit a rider. */
    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    /**
     * Solid to everyone but this vehicle and its riders. The server also lets a player pass who
     * rides along on top: his own client stops him, and here the vehicle is ahead of him.
     *
     * @param other who moves against it, or null when nobody in particular asks for room
     */
    @Override
    public boolean canBeCollidedWith(@Nullable Entity other) {
        VehicleEntity parent = parent();
        return parent != null
                && (other == null
                        || (VehicleContacts.solidFor(this, other)
                                && !VehicleDeck.ridesOnTopOfEither(parent, other)));
    }

    /** Nothing pushes a section: not a crowd, not an explosion. */
    @Override
    public void push(double xa, double ya, double za) {}

    /** Takes every place that a packet brings and does nothing with it. */
    @Override
    public InterpolationHandler getInterpolation() {
        return noInterpolation;
    }

    /** Never called: the type is not saved. */
    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    /** Never called: the type is not saved. */
    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}

    /** Drops the places that packets bring; the vehicle places its sections on both sides. */
    private static final class IgnoredPackets extends InterpolationHandler {
        IgnoredPackets(Entity section) {
            super(section);
        }

        @Override
        public void interpolateTo(Vec3 position, float yRot, float xRot) {}
    }
}
