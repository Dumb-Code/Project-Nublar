package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Objects;
import net.minecraft.world.item.Item;

/** A wheel, the seats, a door, the truck's cab or its deck: the parts that go onto a body. */
public final class VehiclePartItem extends Item {
    private final Part part;

    /**
     * Creates the item of one kind of part.
     *
     * @throws NullPointerException if the part is null
     */
    public VehiclePartItem(Part part, Properties properties) {
        super(properties);
        this.part = Objects.requireNonNull(part, "part");
    }

    /** Returns what this item adds to a vehicle. */
    public Part part() {
        return part;
    }

    /** The kinds of part that a player puts onto a body. */
    public enum Part {
        /** One wheel. It fits every vehicle. */
        WHEEL,
        /** All seats of one vehicle. They fit every vehicle. */
        SEATS,
        /** The cab, for the truck only. */
        CAB,
        /** The cargo deck, for the truck only. */
        DECK,
        /** One door, for the Jeep only. It fits both sides. */
        JEEP_DOOR,
        /** One door, for the truck only. It fits both sides of the cab. */
        TRUCK_DOOR
    }
}
