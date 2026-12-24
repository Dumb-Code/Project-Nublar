package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Objects;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodyPlace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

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

    /** Where the new vehicle stands, and its yaw. */
    private record Place(Vec3 at, float yaw) {}

    /** Returns the vehicle that starts with this item. */
    public VehicleKind kind() {
        return kind;
    }

    /**
     * Puts the body ahead of the player: it begins at the clicked place and reaches away from him.
     * When the finished vehicle has no room there, he keeps the item and gets a text.
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }

        Vec3 click = hit.getLocation();
        Place place = placeAhead(player, click);
        Vec3 at = place.at();
        if (!VehicleBuild.fitsBody(level, kind, at.x, at.y, at.z, place.yaw())) {
            if (!level.isClientSide()) {
                VehicleBuild.tellNoRoom(player);
            }
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel serverLevel
                && !placeBody(serverLevel, player, player.getItemInHand(hand), click, place)) {
            return InteractionResult.FAIL;
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }

    /** Returns the place that a click of the player gives the vehicle, at the clicked height. */
    private Place placeAhead(Player player, Vec3 click) {
        // The Jeep stands as a new boat does. The long truck shows him its cab.
        boolean looksAway =
                switch (kind) {
                    case JEEP -> true;
                    case TRUCK -> false;
                };
        VehicleSpec spec = kind.spec();
        double[] xzYaw = new double[3];
        BodyPlace.of(
                click.x,
                click.z,
                player.getX(),
                player.getZ(),
                player.getYRot(),
                looksAway ? -spec.tail() : spec.nose(),
                looksAway,
                xzYaw);
        return new Place(new Vec3(xzYaw[0], click.y, xzYaw[1]), (float) xzYaw[2]);
    }

    /**
     * Adds the vehicle and takes the item; the item stays when the level takes no vehicle. The
     * sound comes from the clicked place, near the player.
     */
    private boolean placeBody(
            ServerLevel level, Player player, ItemStack held, Vec3 click, Place place) {
        VehicleEntity vehicle = kind.entityType().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (vehicle == null) {
            return false;
        }
        vehicle.snapTo(place.at(), place.yaw(), 0.0F);
        EntityType.<VehicleEntity>createDefaultStackConfig(level, held, player).apply(vehicle);
        if (!level.addFreshEntity(vehicle)) {
            return false;
        }

        vehicle.ensureSections();
        VehicleBuild.playBuildSound(
                level, click.x, click.y, click.z, VehicleInit.BUILDING_THE_CAR_BODY.get());
        level.gameEvent(player, GameEvent.ENTITY_PLACE, click);
        held.consume(1, player);
        return true;
    }
}
