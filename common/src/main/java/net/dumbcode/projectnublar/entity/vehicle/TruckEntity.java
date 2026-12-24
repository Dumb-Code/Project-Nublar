package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HasCustomInventoryScreen;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * The FMTV truck: a vehicle that carries goods in 27 slots, as vanilla's chest boat does. The goods
 * belong to the deck: without that part nothing goes in, and no screen shows them.
 *
 * <p>Only the truck has the inventory key ({@link HasCustomInventoryScreen}): in the Jeep that key
 * opens the player's own inventory.
 */
public class TruckEntity extends VehicleEntity
        implements ContainerEntity, HasCustomInventoryScreen {
    /** As vanilla's chest boat: so far beyond his reach a player can go with the goods open. */
    private static final double GOODS_REACH_BUFFER = 4.0;

    private NonNullList<ItemStack> goods = emptyGoods();
    private @Nullable ResourceKey<LootTable> lootTable;
    private long lootTableSeed;

    /**
     * Makes a truck with its chassis only.
     *
     * @param type {@code VehicleInit.TRUCK}
     * @param level the level
     */
    public TruckEntity(EntityType<? extends TruckEntity> type, Level level) {
        super(type, level);
    }

    private static NonNullList<ItemStack> emptyGoods() {
        return NonNullList.withSize(VehicleSpec.TRUCK.goodsSlots(), ItemStack.EMPTY);
    }

    /** Returns whether the deck is on, which holds the goods. */
    public boolean hasDeck() {
        return hasPart(spec().deckBit());
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        addChestVehicleSaveData(output);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        readChestVehicleSaveData(input);
    }

    /** Drops the goods when the truck is destroyed, also by a command; not when it unloads. */
    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide() && reason.shouldDestroy()) {
            Containers.dropContents(level(), this, this);
        }
        super.remove(reason);
    }

    /** Opens the goods, for the inventory key of a rider and for a click with sneak. */
    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!hasDeck()) {
            return;
        }
        player.openMenu(this);
        if (player.level() instanceof ServerLevel level) {
            gameEvent(GameEvent.CONTAINER_OPEN, player);
            PiglinAi.angerNearbyPiglins(level, player, true);
        }
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(
            int containerId, Inventory inventory, Player player) {
        if (!hasDeck() || (lootTable != null && player.isSpectator())) {
            return null;
        }
        unpackChestVehicleLootTable(player);
        return ChestMenu.threeRows(containerId, inventory, this);
    }

    /**
     * Keeps the goods open while the player is near to any part of the body, with vanilla's reach.
     * The truck's own box is at the seats, ten blocks away from the rear of the deck.
     */
    @Override
    public boolean stillValid(Player player) {
        if (isRemoved() || !hasDeck()) {
            return false;
        }
        for (int index = 0; index < spec().sections().size(); index++) {
            VehicleSectionEntity section = section(index);
            if (section != null
                    && player.isWithinEntityInteractionRange(
                            section.getBoundingBox(), GOODS_REACH_BUFFER)) {
                return true;
            }
        }
        return isChestVehicleStillValid(player);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack itemStack) {
        return hasDeck();
    }

    @Override
    public void stopOpen(ContainerUser containerUser) {
        level().gameEvent(
                        GameEvent.CONTAINER_CLOSE,
                        position(),
                        GameEvent.Context.of(containerUser.getLivingEntity()));
    }

    @Override
    public void clearContent() {
        clearChestVehicleContent();
    }

    @Override
    public int getContainerSize() {
        return goods.size();
    }

    @Override
    public ItemStack getItem(int slot) {
        return getChestVehicleItem(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return removeChestVehicleItem(slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeChestVehicleItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, ItemStack itemStack) {
        setChestVehicleItem(slot, itemStack);
    }

    @Override
    public @Nullable SlotAccess getSlot(int slot) {
        return getChestVehicleSlot(slot);
    }

    /** Does nothing: an entity is saved with its chunk anyway. */
    @Override
    public void setChanged() {}

    @Override
    public NonNullList<ItemStack> getItemStacks() {
        return goods;
    }

    @Override
    public void clearItemStacks() {
        goods = emptyGoods();
    }

    @Override
    public @Nullable ResourceKey<LootTable> getContainerLootTable() {
        return lootTable;
    }

    @Override
    public void setContainerLootTable(@Nullable ResourceKey<LootTable> lootTable) {
        this.lootTable = lootTable;
    }

    @Override
    public long getContainerLootTableSeed() {
        return lootTableSeed;
    }

    @Override
    public void setContainerLootTableSeed(long lootTableSeed) {
        this.lootTableSeed = lootTableSeed;
    }
}
