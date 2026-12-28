package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * The solid pieces of one vehicle: exactly one {@link VehicleSectionEntity} for each index of
 * {@link VehicleSpec#sections}. The server makes them and takes them away; both sides move them
 * with the vehicle. Game thread only.
 */
final class VehicleSections {
    private static final int CHECK_TICKS = 20;

    private final VehicleEntity vehicle;

    /** The sections by their index; null while one is missing. */
    private final VehicleSectionEntity[] sections;

    private int ticksToCheck;

    /**
     * Makes the empty list of a vehicle that is not in the level yet.
     *
     * @param vehicle the vehicle, which knows its kind already
     */
    VehicleSections(VehicleEntity vehicle) {
        this.vehicle = vehicle;
        sections = new VehicleSectionEntity[vehicle.spec().sections().size()];
    }

    /** Returns a section, or null while it is missing. */
    @Nullable
    VehicleSectionEntity get(int index) {
        VehicleSectionEntity section = sections[index];
        return section == null || section.isRemoved() ? null : section;
    }

    /** Looks once per second whether a section is missing. Server side. */
    void tick() {
        ticksToCheck--;
        if (ticksToCheck <= 0) {
            ticksToCheck = CHECK_TICKS;
            if (ensure()) {
                VehicleDeck.raiseAnimals(vehicle);
            }
        }
    }

    /**
     * Makes every section that is missing. Nothing happens on a client.
     *
     * @return whether one was missing
     */
    boolean ensure() {
        if (!(vehicle.level() instanceof ServerLevel level) || vehicle.isRemoved()) {
            return false;
        }
        boolean wasMissing = false;
        for (int index = 0; index < sections.length; index++) {
            if (get(index) != null) {
                continue;
            }
            wasMissing = true;
            VehicleSectionEntity section =
                    new VehicleSectionEntity(VehicleInit.SECTION.get(), level);
            section.join(vehicle, index);
            sections[index] = section;
            place();
            if (!level.addFreshEntity(section)) {
                sections[index] = null;
            }
        }
        return wasMissing;
    }

    /**
     * Takes a section that names the vehicle as its own. On the client the last one that comes
     * holds the place. The server makes its sections itself and refuses a second one.
     *
     * @return whether the section belongs to the vehicle now
     */
    boolean adopt(VehicleSectionEntity section) {
        int index = section.index();
        if (index < 0 || index >= sections.length) {
            return false;
        }
        if (!vehicle.level().isClientSide()) {
            return sections[index] == section;
        }
        sections[index] = section;
        place();
        return true;
    }

    /**
     * Moves every section to its place on the vehicle, with the size that the parts and the roof
     * give it now. A section that has both already does nothing.
     */
    void place() {
        VehicleSpec spec = vehicle.spec();
        List<VehicleSpec.Section> shapes = spec.sections();
        boolean closedRoof = vehicle.coversRiders();
        boolean allWheelsOn = spec.hasAllWheels(vehicle.parts());
        double yaw = Math.toRadians(vehicle.getYRot());
        double sin = Math.sin(yaw);
        double cos = Math.cos(yaw);
        for (int index = 0; index < sections.length; index++) {
            VehicleSectionEntity section = get(index);
            if (section == null) {
                continue;
            }
            VehicleSpec.Section shape = shapes.get(index);
            double bottom = shape.bottom(allWheelsOn);
            section.place(
                    vehicle.getX() + shape.left() * cos - shape.forward() * sin,
                    vehicle.getY() + bottom,
                    vehicle.getZ() + shape.left() * sin + shape.forward() * cos,
                    (float) shape.size(),
                    (float) (shape.top(closedRoof) - bottom));
        }
    }

    /** Takes every section out of the level. Server side. */
    void discard() {
        for (int index = 0; index < sections.length; index++) {
            VehicleSectionEntity section = get(index);
            sections[index] = null;
            if (section != null) {
                section.discard();
            }
        }
    }
}
