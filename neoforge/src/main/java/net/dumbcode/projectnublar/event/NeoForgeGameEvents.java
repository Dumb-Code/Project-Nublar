package net.dumbcode.projectnublar.event;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.block.api.fence.WireSpoolRepair;
import net.dumbcode.projectnublar.data.AnimalCardReloadListener;
import net.dumbcode.projectnublar.data.GeneDataReloadListener;
import net.dumbcode.projectnublar.data.ReloadHooks;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.data.WeightClassReloadListener;
import net.dumbcode.projectnublar.entity.vehicle.VehicleHooks;
import net.dumbcode.projectnublar.gametest.GameTestInit;
import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.item.pouch.FossilPouchPickup;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.network.s2c.AnimalCardSyncPayload;
import net.dumbcode.projectnublar.network.s2c.GeneDataSyncPayload;
import net.dumbcode.projectnublar.network.s2c.GrowthClockPayload;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.dumbcode.projectnublar.platform.NeoForgePlatformHelper;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.RecipeInit;
import net.dumbcode.projectnublar.util.DebugFlags;
import net.dumbcode.projectnublar.TestCode;
import net.dumbcode.projectnublar.world.ChunkLoads;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * NeoForge events of the <b>game bus</b> ({@code NeoForge.EVENT_BUS}), on both sides: the server
 * data reload listeners, the recipe, species, animal card and gene data sync to clients, wire-spool
 * fence repair, fossil pouch pickup, pouch use on the Processor, the registration of the machine
 * tester commands ({@link MachineCommand}), the machine turbo reset at each server start, the
 * power network tick of each server level, the growth clock's tick and join sync, the hook of each
 * server data load, the reset of the weight classes at each server stop, the join, leave and
 * damage hooks of the vehicles' riders, the work queue of each server level, the path budget of the
 * GameTest server and its chunk load hook.
 *
 * <p>The recipe sync has an accepted cost: NeoForge 26.2.0 sends whole recipe types only, so every
 * crafting recipe of the pack, not only Nublar's, travels to each client once per login and once
 * per {@code /reload}. That is about the size of the vanilla recipe book.
 *
 * <p>Only game-bus events go here; mod-bus events go in {@code NeoForgeModEvents}.
 */
@EventBusSubscriber(modid = Constants.MODID)
public final class NeoForgeGameEvents {

    /**
     * Adds the listeners that {@code NublarReloadListeners} registered, on every data pack load.
     *
     * @param event the reload-listener event of the data pack load
     */
    @SubscribeEvent
    public static void addReloadListeners(AddServerReloadListenersEvent event) {
        NeoForgePlatformHelper.serverReloadListeners().forEach(event::addListener);
        event.addDependency(Constants.modLoc("fossil_sets"), Constants.modLoc("species"));
        event.addDependency(Constants.modLoc("weight_classes"), Constants.modLoc("species"));
    }

    /**
     * Sends every recipe of the {@link RecipeInit#SYNCED_TYPES} types to the joining player, or to
     * all players after {@code /reload}. The client stores them in {@code ClientRecipeStore}.
     *
     * @param event the data pack sync event of the join or the reload
     */
    @SubscribeEvent
    public static void syncRecipes(OnDatapackSyncEvent event) {
        RecipeInit.SYNCED_TYPES.forEach(type -> event.sendRecipes(type.get()));
    }

    /**
     * Sends the breeding switch and the species projection, in one or more payloads
     * ({@link SpeciesRegistry#syncPayloads()}), to the joining player, or to all players after
     * {@code /reload}. NeoForge posts the event on the server thread, after the data pack load.
     *
     * @param event the data pack sync event of the join or the reload
     */
    @SubscribeEvent
    public static void syncSpecies(OnDatapackSyncEvent event) {
        List<SpeciesSyncPayload> payloads = SpeciesRegistry.syncPayloads();
        event.getRelevantPlayers()
                .forEach(player -> payloads.forEach(
                        payload -> Services.NETWORK.sendToPlayer(player, payload)));
    }

    /**
     * Sends the animal cards of the current load ({@link AnimalCardReloadListener#syncPayload()})
     * to the joining player, or to all players after {@code /reload}. NeoForge posts the event on
     * the server thread, after the data pack load.
     *
     * @param event the data pack sync event of the join or the reload
     */
    @SubscribeEvent
    public static void syncAnimalCards(OnDatapackSyncEvent event) {
        AnimalCardSyncPayload payload = AnimalCardReloadListener.syncPayload();
        event.getRelevantPlayers()
                .forEach(player -> Services.NETWORK.sendToPlayer(player, payload));
    }

    /**
     * Sends the gene data of the current load ({@link GeneDataReloadListener#syncPayload()}) to the
     * joining player, or to all players after {@code /reload}. NeoForge posts the event on the
     * server thread, after the data pack load.
     *
     * @param event the data pack sync event of the join or the reload
     */
    @SubscribeEvent
    public static void syncGeneData(OnDatapackSyncEvent event) {
        GeneDataSyncPayload payload = GeneDataReloadListener.syncPayload();
        event.getRelevantPlayers()
                .forEach(player -> Services.NETWORK.sendToPlayer(player, payload));
    }

    /**
     * Sends the growth clock's skipped ticks to the joining player. A {@code /reload} changes no
     * clock, so it sends nothing: every later change goes out with the clock's own tick.
     *
     * @param event the data pack sync event of the join or the reload
     */
    @SubscribeEvent
    public static void syncGrowthClock(OnDatapackSyncEvent event) {
        ServerPlayer joining = event.getPlayer();
        if (joining != null) {
            Services.NETWORK.sendToPlayer(joining, new GrowthClockPayload(
                    GrowthClock.get(joining.level().getServer()).skippedTicks()));
        }
    }

    /**
     * Runs {@link ReloadHooks#afterDataLoad} once after each server data load. NeoForge posts this
     * event after the first data load of a server too, and once more for each {@code /reload}.
     *
     * @param event the server-side tags event, posted when the tags of the load are bound
     */
    @SubscribeEvent
    public static void afterDataLoad(TagsUpdatedEvent.ServerDataLoad event) {
        ReloadHooks.afterDataLoad(event.getRegistries());
    }

    /**
     * Cancels the click when a wire spool repaired a fence wire (see {@link WireSpoolRepair}).
     *
     * @param event the player's right click on a block
     */
    @SubscribeEvent
    public static void repairWire(PlayerInteractEvent.RightClickBlock event) {
        if (WireSpoolRepair.tryRepair(event.getLevel(), event.getEntity(), event.getHand(), event.getPos(),
                event.getFace(), event.getItemStack())) {
            event.setCanceled(true);
        }
    }

    /** Handles a pouch used on a Processor part. */
    @SubscribeEvent
    public static void emptyFossilPouch(PlayerInteractEvent.RightClickBlock event) {
        if (FossilPouchItem.tryEmptyInto(event.getLevel(), event.getEntity(), event.getHand(),
                event.getPos())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /**
     * Gives a click on a block to the winch hook that the player carries or that is on the block,
     * before any other use of it (see {@link VehicleHooks#useBlock}).
     *
     * @param event the player's right click on a block
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void useWinchHook(PlayerInteractEvent.RightClickBlock event) {
        if (VehicleHooks.useBlock(event.getEntity(), event.getHitVec())) {
            event.setCancellationResult(InteractionResult.SUCCESS);
            event.setCanceled(true);
        }
    }

    /** Routes a permitted server-side pickup through pouches before normal inventory insertion. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void collectFossils(ItemEntityPickupEvent.Pre event) {
        var entity = event.getItemEntity();
        var picked = entity.getItem();
        if (!FossilPouchItem.accepts(picked) || event.canPickup().isFalse()
                || entity.pickupDelay != 0) {
            return;
        }
        var player = event.getPlayer();
        var target = entity.getTarget();
        if (target != null && !target.equals(player.getUUID())) {
            return;
        }
        var original = picked.copy();
        int moved = FossilPouchPickup.collect(player, picked);
        if (moved == 0) {
            return;
        }
        event.setCanPickup(TriState.FALSE);
        // Inventory.add can fill a partial stack and still report false when items remain.
        boolean inventoryAccepted = !picked.isEmpty() && player.getInventory().add(picked);
        int collected = original.getCount() - picked.getCount();
        EventHooks.fireItemPickupPost(entity, player, original);
        player.take(entity, collected);
        if (picked.isEmpty()) {
            entity.discard();
            picked.setCount(collected);
        }
        player.awardStat(Stats.ITEM_PICKED_UP.get(original.getItem()),
                inventoryAccepted ? collected : moved);
        player.onItemPickup(entity);
    }

    /**
     * Registers the machine framework's tester commands ({@link MachineCommand}).
     *
     * @param event the command registration event of a server start or a {@code /reload}
     */
    @SubscribeEvent
    public static void registerMachineCommands(RegisterCommandsEvent event) {
        MachineCommand.register(event.getDispatcher());
    }

    /**
     * Turns the machine turbo off at each server start, so turbo that a tester turned on in one
     * world does not carry into the next world of the same game ({@link MachineTurbo}).
     *
     * @param event the start of a server, before its first tick
     */
    @SubscribeEvent
    public static void resetMachineTurbo(ServerStartingEvent event) {
        MachineTurbo.set(false);
    }

    /**
     * Sets the path budget of the GameTest server ({@link GameTestInit#onServerStarted}); it does
     * nothing on any other server.
     *
     * @param event the end of a server's start, after its server config is loaded and before its
     *     first tick
     */
    @SubscribeEvent
    public static void setTheTestPathBudget(ServerStartedEvent event) {
        if (TestCode.PRESENT) {
            GameTestInit.onServerStarted(event.getServer());
        }
    }

    /**
     * Tells {@link ChunkLoads} each chunk that a server level loads. A GameTest can listen; in play
     * nobody does.
     *
     * @param event the load of one chunk, on the client or the server
     */
    @SubscribeEvent
    public static void tellChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) {
            ChunkLoads.loaded(level, event.getChunk().getPos());
        }
    }

    /**
     * Forgets the last good weight class sheet when the server has stopped
     * ({@link WeightClassReloadListener#forget}), so in single player it does not outlive its
     * world. Not at a server start: the next world's data load runs before that.
     *
     * @param event the end of a server, after its worlds are saved
     */
    @SubscribeEvent
    public static void forgetWeightClasses(ServerStoppedEvent event) {
        WeightClassReloadListener.forget();
    }

    /**
     * Puts the debug switches of a server back ({@link DebugFlags#forgetServer}).
     *
     * @param event the end of a server
     */
    @SubscribeEvent
    public static void forgetDebugSwitches(ServerStoppedEvent event) {
        DebugFlags.forgetServer();
    }

    /**
     * Lets the power network manager of a server level say, before the level's tick, which
     * generators and machines may tick ({@link PowerNetworkManager#beforeTick}).
     *
     * @param event the start of one level's tick, on the client or the server
     */
    @SubscribeEvent
    public static void preparePowerNetworks(LevelTickEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PowerNetworkManager.get(level).beforeTick(level);
        }
    }

    /**
     * Runs the power network manager of a server level at the end of the level's tick
     * ({@link PowerNetworkManager#tick}).
     *
     * @param event the end of one level's tick, on the client or the server
     */
    @SubscribeEvent
    public static void tickPowerNetworks(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            PowerNetworkManager.get(level).tick(level);
        }
    }

    /**
     * Runs the growth clock at the end of each server level's tick ({@link GrowthClock#tick}); it
     * looks at the overworld's day time only and skips the other levels.
     *
     * @param event the end of one level's tick, on the client or the server
     */
    @SubscribeEvent
    public static void tickGrowthClock(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            GrowthClock.get(level.getServer()).tick(level);
        }
    }

    /**
     * Runs the per-level steps and some units of the work queue at the end of each server level's
     * tick ({@link LevelWork#endLevelTick}).
     *
     * @param event the end of one level's tick, on the client or the server
     */
    @SubscribeEvent
    public static void tickLevelWork(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelWork.endLevelTick(level);
        }
    }

    /**
     * Runs the work queues to their end when the server stops ({@link LevelWork#finishAll}), so no
     * drop is lost. NeoForge does not post this event when a server crashes.
     *
     * @param event the stop of a server, before its last save
     */
    @SubscribeEvent
    public static void finishLevelWork(ServerStoppingEvent event) {
        LevelWork.finishAll(event.getServer());
    }

    /**
     * Tells the vehicles that a player joined the game ({@link VehicleHooks#onJoin}).
     *
     * @param event the join, with the player in his level
     */
    @SubscribeEvent
    public static void joinVehicles(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VehicleHooks.onJoin(player);
        }
    }

    /**
     * Tells the vehicles that a player leaves the game ({@link VehicleHooks#onLeave}). NeoForge
     * posts the event before the player is saved, so the vehicle that he rides stays in the park.
     *
     * @param event the leave, with the player still in his level
     */
    @SubscribeEvent
    public static void leaveVehicles(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VehicleHooks.onLeave(player);
        }
    }

    /**
     * Stops the damage that a closed roof keeps from a rider ({@link VehicleHooks#allowDamage}).
     *
     * @param event the damage, before armour and effects lower it
     */
    @SubscribeEvent
    public static void stopDamageAtTheRoof(LivingIncomingDamageEvent event) {
        if (!VehicleHooks.allowDamage(event.getEntity(), event.getSource())) {
            event.setCanceled(true);
        }
    }

    private NeoForgeGameEvents() {
    }
}
