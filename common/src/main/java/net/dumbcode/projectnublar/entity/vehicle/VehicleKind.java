package net.dumbcode.projectnublar.entity.vehicle;

import java.util.function.Supplier;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * The kinds of vehicle: each has one entity type, one {@link VehicleSpec} and its own handling
 * values in the server config.
 *
 * <p>Thread-safe: in single player the client and the server ask the same constant.
 */
public enum VehicleKind {
    /** The Jeep, with a driver and three passengers. */
    JEEP("jeep", VehicleSpec.JEEP, () -> VehicleInit.JEEP.get(), () -> VehicleInit.JEEP_BODY.get()),
    /** The FMTV truck, with a driver, a passenger and 27 slots for goods. */
    TRUCK(
            "truck",
            VehicleSpec.TRUCK,
            () -> VehicleInit.TRUCK.get(),
            () -> VehicleInit.TRUCK_CHASSIS.get());

    private static final VehicleKind[] KINDS = values();

    private final String configName;
    private final VehicleSpec spec;
    private final Supplier<EntityType<? extends VehicleEntity>> type;
    private final Supplier<Item> bodyItem;

    /** The handling values, or null until somebody asks for them after a change. */
    private volatile @Nullable VehicleHandling handling;

    /** Grows with each {@link #dropHandlingCache}; guarded by this. */
    private int drops;

    // The suppliers are lambdas, because the entity types need the specs of these constants first.
    VehicleKind(
            String configName,
            VehicleSpec spec,
            Supplier<EntityType<? extends VehicleEntity>> type,
            Supplier<Item> bodyItem) {
        this.configName = configName;
        this.spec = spec;
        this.type = type;
        this.bodyItem = bodyItem;
    }

    /**
     * Returns the kind of an entity type; a type that is no vehicle counts as a Jeep.
     *
     * @param type the type of a vehicle
     */
    static VehicleKind of(EntityType<?> type) {
        for (VehicleKind kind : KINDS) {
            if (kind.type.get() == type) {
                return kind;
            }
        }
        return JEEP;
    }

    /** Returns the measures of this kind. */
    public VehicleSpec spec() {
        return spec;
    }

    /** Returns the name of this kind in the config: {@code vehicles.<name>.*}. */
    public String configName() {
        return configName;
    }

    /** Returns the entity type of this kind. */
    public EntityType<? extends VehicleEntity> entityType() {
        return type.get();
    }

    /** Returns the item that starts a vehicle of this kind: its body or chassis. */
    public Item bodyItem() {
        return bodyItem.get();
    }

    /**
     * Returns the handling values of the config. They are read once and kept until {@link
     * #dropHandlingCache}, so a tick may ask for them.
     */
    public VehicleHandling handling() {
        VehicleHandling cached = handling;
        return cached == null ? readHandling() : cached;
    }

    /** Forgets the handling values, so the next question reads the config again. */
    public void dropHandlingCache() {
        synchronized (this) {
            drops++;
            handling = null;
        }
    }

    /** Reads the config. A change during the read wins: the values are not kept then. */
    private VehicleHandling readHandling() {
        int dropsBefore;
        synchronized (this) {
            dropsBefore = drops;
        }

        VehicleHandling read = NublarConfig.vehicles().handling(configName);
        synchronized (this) {
            if (drops == dropsBefore) {
                handling = read;
            }
        }
        return read;
    }
}
