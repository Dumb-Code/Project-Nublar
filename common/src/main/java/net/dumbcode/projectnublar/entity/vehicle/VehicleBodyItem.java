package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Objects;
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

    /** Returns the vehicle that starts with this item. */
    public VehicleKind kind() {
        return kind;
    }

    /**
     * Puts the body on the clicked block, along the way that the player looks. When the finished
     * vehicle has no room there, he keeps the item and gets a text.
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }

        Vec3 place = hit.getLocation();
        if (!VehicleBuild.fitsBody(level, kind, place.x, place.y, place.z, player.getYRot())) {
            if (!level.isClientSide()) {
                VehicleBuild.tellNoRoom(player);
            }
            return InteractionResult.FAIL;
        }
        if (level instanceof ServerLevel serverLevel
                && !placeBody(serverLevel, player, player.getItemInHand(hand), place)) {
            return InteractionResult.FAIL;
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResult.SUCCESS;
    }

    /** Adds the vehicle and takes the item; the item stays when the level takes no vehicle. */
    private boolean placeBody(ServerLevel level, Player player, ItemStack held, Vec3 place) {
        VehicleEntity vehicle = kind.entityType().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (vehicle == null) {
            return false;
        }
        vehicle.snapTo(place.x, place.y, place.z, player.getYRot(), 0.0F);
        EntityType.<VehicleEntity>createDefaultStackConfig(level, held, player).apply(vehicle);
        if (!level.addFreshEntity(vehicle)) {
            return false;
        }

        vehicle.ensureSections();
        VehicleBuild.playBuildSound(
                level, place.x, place.y, place.z, VehicleInit.BUILDING_THE_CAR_BODY.get());
        level.gameEvent(player, GameEvent.ENTITY_PLACE, place);
        held.consume(1, player);
        return true;
    }
}
