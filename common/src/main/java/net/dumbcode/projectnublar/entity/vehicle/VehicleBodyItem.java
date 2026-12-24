package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Objects;
import net.minecraft.world.item.Item;

/** The Jeep body or the truck chassis: the first part, which sets the kind of the vehicle. */
public final class VehicleBodyItem extends Item {
    private final VehicleKind kind;

    /**
     * Creates the body item of one kind of vehicle.
     *
     * @throws NullPointerException if the kind is null
     */
    public VehicleBodyItem(VehicleKind kind, Properties properties) {
        super(properties);
        this.kind = Objects.requireNonNull(kind, "kind");
    }

    /** Returns the vehicle that starts with this item. */
    public VehicleKind kind() {
        return kind;
    }
}
