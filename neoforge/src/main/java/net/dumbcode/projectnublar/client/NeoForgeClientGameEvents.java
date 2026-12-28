package net.dumbcode.projectnublar.client;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.client.ghost.MachineGhost;
import net.dumbcode.projectnublar.client.ghost.MachineGhostLayer;
import net.dumbcode.projectnublar.client.machine.HoverBoxOverlay;
import net.dumbcode.projectnublar.client.machine.MachineKeys;
import net.dumbcode.projectnublar.client.machine.WorkLoops;
import net.dumbcode.projectnublar.client.model.SkinReload;
import net.dumbcode.projectnublar.client.recipe.ClientRecipeStore;
import net.dumbcode.projectnublar.client.vehicle.VehicleClientInit;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

/**
 * NeoForge client events of the <b>game bus</b> ({@code NeoForge.EVENT_BUS}): the recipes that the
 * server sends fill {@link ClientRecipeStore}, and the logout clears that store and forgets the
 * server's breeding switch, species projection, animal cards, gene data and growth clock, and
 * frees the dinosaur skins, as a change of the level does. FML loads this class on the physical
 * client only ({@code value = Dist.CLIENT}). The annotation has no bus element: FML picks the bus
 * from the event type, and every event here is a game-bus event.
 *
 * <p>Only client game-bus events go here; client mod-bus events go in {@code NeoForgeClientEvents}.
 */
@EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT)
public final class NeoForgeClientGameEvents {

    /**
     * Stores the recipes of each type that the server sent, then logs the number of types at debug
     * level. NeoForge fires this on the client thread.
     *
     * @param event the event with the recipe types and recipes that the server sent
     */
    @SubscribeEvent
    public static void storeRecipes(RecipesReceivedEvent event) {
        event.getRecipeTypes().forEach(type -> store(event.getRecipeMap(), type));
        Constants.LOG.debug("recipes received: {} types", event.getRecipeTypes().size());
    }

    /**
     * Clears the stored recipes when the client leaves the world or server.
     *
     * @param event the logging-out event of the client player
     */
    @SubscribeEvent
    public static void clearRecipes(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientRecipeStore.clear();
    }

    /**
     * Forgets the breeding switch, the species projection, the animal cards, the gene data and the
     * growth clock's skipped ticks that the server sent when the client leaves the world or server,
     * so the next world loads its data with its own values.
     * It also clears the machines' dye colours ({@link MachineDyeCache#clear}) and the dinosaur
     * skins ({@link SkinReload#serverLeft}).
     *
     * @param event the logging-out event of the client player
     */
    @SubscribeEvent
    public static void clearSpeciesSync(ClientPlayerNetworkEvent.LoggingOut event) {
        NublarFeatures.clearServerValue();
        SpeciesRegistry.clearProjections();
        AnimalCard.clearSynced();
        GeneTable.clearSynced();
        GrowthClock.clearSynced();
        MachineDyeCache.client().clear();
        SkinReload.serverLeft();
    }

    /**
     * Frees the dinosaur skins when the client leaves a level, also for another dimension. NeoForge
     * fires this for the levels of a single-player server too, on the server thread.
     *
     * @param event the unload event of a level
     */
    @SubscribeEvent
    public static void freeSkins(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            SkinReload.levelLeft();
        }
    }

    /**
     * Counts the hover box look and takes the lines of the box that shows
     * ({@link HoverBoxOverlay#clientTick}), at the end of each client tick.
     *
     * @param event the end of a client tick
     */
    @SubscribeEvent
    public static void tickHoverBox(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientClock.clientTick(minecraft.level, minecraft.isPaused());
        HoverBoxOverlay.clientTick(minecraft);
        MachineGhost.tick(minecraft);
        WorkLoops.clientTick(minecraft);
    }

    /**
     * Draws the ghost of the part that a click would place ({@link MachineGhostLayer#submit}).
     *
     * @param event the collection of a frame's draws
     */
    @SubscribeEvent
    public static void drawMachineGhost(SubmitCustomGeometryEvent event) {
        MachineGhostLayer.submit(
                event.getPoseStack(),
                event.getSubmitNodeCollector(),
                event.getLevelRenderState().cameraRenderState);
    }

    /**
     * Acts on the machine key presses since the last tick ({@link MachineKeys#clientTick}), at
     * the end of each client tick.
     *
     * @param event the end of a client tick
     */
    @SubscribeEvent
    public static void tickMachineKeys(ClientTickEvent.Post event) {
        MachineKeys.clientTick();
    }

    /**
     * Runs the vehicle keys, the deck ride and the headlights ({@link
     * VehicleClientInit#clientTick}), at the end of each client tick.
     *
     * @param event the end of a client tick
     */
    @SubscribeEvent
    public static void tickVehicles(ClientTickEvent.Post event) {
        VehicleClientInit.clientTick();
    }

    /**
     * Stores the recipes of one type. {@code RecipeMap.byType} needs the exact recipe type, so the
     * wildcard type is cast; the map files each recipe under its own type.
     */
    @SuppressWarnings("unchecked")
    private static <I extends RecipeInput, T extends Recipe<I>> void store(RecipeMap recipes, RecipeType<?> type) {
        RecipeType<T> typed = (RecipeType<T>) type;
        ClientRecipeStore.put(typed, List.copyOf(recipes.byType(typed)));
    }

    private NeoForgeClientGameEvents() {
    }
}
