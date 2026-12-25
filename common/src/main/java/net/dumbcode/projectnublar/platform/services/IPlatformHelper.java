package net.dumbcode.projectnublar.platform.services;

import com.google.gson.JsonElement;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataSerializer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;

/** The loader-specific services that common code calls through {@code Services.PLATFORM}. */
public interface IPlatformHelper {

    /**
     * Gets the name of the current platform
     *
     * @return The name of the current platform.
     */
    String getPlatformName();

    /**
     * Checks if a mod with the given id is loaded.
     *
     * @param modId The mod to check if it is loaded.
     * @return True if the mod is loaded, false otherwise.
     */
    boolean isModLoaded(String modId);

    /**
     * Check if the game is currently in a development environment.
     *
     * @return True if in a development environment, false otherwise.
     */
    boolean isDevelopmentEnvironment();

    /**
     * Gets the name of the environment type as a string.
     *
     * @return The name of the environment type.
     */
    default String getEnvironmentName() {

        return isDevelopmentEnvironment() ? "development" : "production";
    }

    /**
     * Opens a menu for the player and sends {@code pos} to the client, where the client factory
     * of the menu type reads it: every menu type made by {@link #createPositionedMenuType}.
     */
    void openMenu(ServerPlayer player, MenuProvider provider, BlockPos pos);

    /**
     * Creates a menu type whose client menu is made from the block position that
     * {@link #openMenu} sends with the menu. NeoForge reads the position from the open-screen
     * data; Fabric uses an extended menu type with the {@link BlockPos} stream codec. A menu of
     * such a type opens only through {@link #openMenu}.
     *
     * @param factory makes the client menu from the position
     * @param <M>     the menu class
     * @return the menu type, to register under the menu registry
     */
    <M extends AbstractContainerMenu> MenuType<M> createPositionedMenuType(
            PositionedMenuFactory<M> factory);

    /**
     * Offers energy to a block of another mod through the loader's energy lookup. The generator
     * calls this only for a neighbour that is on no power network; the power network fills the
     * Nublar blocks directly in common code.
     *
     * <p>NeoForge reads {@code Capabilities.Energy.BLOCK}. Fabric reads Team Reborn Energy's
     * {@code EnergyStorage.SIDED} and returns 0 when {@code power.team_reborn_energy_bridge} is
     * false or Team Reborn Energy is absent.
     *
     * @param level    the level of the receiving block
     * @param pos      the position of the receiving block
     * @param side     the face of the receiving block that the energy enters
     * @param amount   the most energy to offer
     * @param simulate true to only compute the result, false to move the energy
     * @return the energy that the block accepted, 0 when it has no energy storage on that side
     */
    int insertEnergy(Level level, BlockPos pos, Direction side, int amount, boolean simulate);

    /**
     * Takes energy out of a block through the loader's energy lookup, as a cable of another mod
     * does: the mirror of {@link #insertEnergy}. The GameTest cable calls it.
     *
     * <p>NeoForge reads {@code Capabilities.Energy.BLOCK}. Fabric reads Team Reborn Energy's
     * {@code EnergyStorage.SIDED} and returns 0 when {@code power.team_reborn_energy_bridge} is
     * false or Team Reborn Energy is absent.
     *
     * @param level    the level of the giving block
     * @param pos      the position of the giving block
     * @param side     the face of the giving block that the energy leaves
     * @param amount   the most energy to take, at least 0
     * @param simulate true to only compute the result, false to move the energy
     * @return the energy that the block gave, 0 when it has no energy storage on that side
     */
    int extractEnergy(Level level, BlockPos pos, Direction side, int amount, boolean simulate);

    /**
     * Tells the loader that what a block offers to other mods (energy, items, fluids) may have
     * changed at {@code pos}, so their cached lookups ask again. A machine multiblock calls it for
     * each of its blocks when that block is placed or removed, and its core calls it for every
     * block of the machine when the core's chunk loads or unloads: every block of a machine
     * answers a lookup for the core, but only the core has a block entity, and a loader refreshes
     * on its own only where a block entity comes or goes.
     *
     * <p>NeoForge calls {@code level.invalidateCapabilities(pos)}, which its
     * {@code BlockCapabilityCache} needs. Fabric does nothing: Fabric API's block lookup cache
     * reads the block at each lookup.
     *
     * @param level the server level of the block
     * @param pos   the position of the block that was placed or removed
     */
    void invalidateCapabilities(ServerLevel level, BlockPos pos);

    /**
     * Adds a server data reload listener. It runs on every data pack load and reload, after the
     * vanilla listeners. The order among the mod's own listeners is not fixed: NeoForge keeps the
     * order of the calls, Fabric API sorts them by id. So a listener must not depend on another
     * one. Call it once per listener while the mod initialises.
     *
     * @param id       the listener's id, unique among all reload listeners
     * @param listener the listener; one instance serves every reload, so it keeps no state of its own
     */
    void registerServerReloadListener(Identifier id, PreparableReloadListener listener);

    /**
     * Returns whether this loader can decode the load-condition block of a data file. A file
     * without the block that this loader reads returns true.
     *
     * <p>NeoForge decodes {@code neoforge:conditions} with its condition codec; when that fails
     * (an unknown condition type, a missing field), NeoForge logs an error and leaves the file
     * out. Fabric returns true: Fabric API logs an error for a {@code fabric:load_conditions}
     * block that does not decode and loads the file anyway.
     *
     * @param file the parsed JSON of a data file
     * @return false only when the block is there and does not decode
     */
    boolean canDecodeLoadConditions(JsonElement file);

    /**
     * Registers an entity data serializer so that client and server agree on its network id.
     * Both loaders refuse mod serializers in vanilla's {@code EntityDataSerializers} list and key
     * them by id instead: NeoForge in its synced {@code entity_data_serializers} registry, Fabric
     * API in {@code FabricEntityDataRegistry}. Call it once per serializer while the mod
     * initialises.
     *
     * @param id         the serializer's id
     * @param serializer the serializer
     */
    void registerEntityDataSerializer(Identifier id, EntityDataSerializer<?> serializer);

    /**
     * Returns how the loader's block renderer shades a sloped face of a block model that has no
     * ambient occlusion. Call it on the client only.
     *
     * <p>NeoForge's enhanced lighting blends the shades of the faces that the slope leans to, by
     * the squares of its normal's parts; a player can turn it off with {@code enhancedLighting} in
     * {@code neoforge-client.toml}. Vanilla, and Fabric API's default renderer for a vanilla block
     * model, take the shade of the nearest face.
     *
     * @return true for the blend, false for the nearest face
     */
    boolean blendsSlopedFaceShade();

    /**
     * Client: returns the corners of a block that an entity's renderer submitted in the loader's own
     * form, in the space of the submit. Fabric's renderer hands over a carried block, such as a
     * mooshroom's mushroom, as a mesh and not as vanilla's block submit.
     *
     * @param submit the submitted node; an {@code Object}, because a server has no client classes
     * @return the corners, empty for any other node
     */
    default List<Vector3fc> loaderBlockCorners(Object submit) {
        return List.of();
    }

    /**
     * Asks the other mods whether a player may break a block that he does not break by hand, such
     * as leaves in the way of his car: a mod that protects a claimed piece of land refuses it. The
     * caller breaks the block itself, and only when this answers true. It does not ask vanilla's
     * own spawn protection.
     *
     * <p>NeoForge posts {@code BreakBlockEvent} through {@code CommonHooks.fireBlockBreak}, which
     * also refuses when the player's game mode or the item in his main hand cannot break the block.
     * Fabric calls {@code PlayerBlockBreakEvents.BEFORE}, and {@code CANCELED} after a refusal.
     *
     * @param level  the level of the block
     * @param player the player who causes the break
     * @param pos    the position of the block
     * @param state  the block, which still stands there
     * @return true when the break may go on
     */
    boolean firePlayerBlockBreak(
            ServerLevel level, ServerPlayer player, BlockPos pos, BlockState state);

    /**
     * Makes the client menu of a {@link #createPositionedMenuType} menu type.
     *
     * @param <M> the menu class
     */
    @FunctionalInterface
    interface PositionedMenuFactory<M extends AbstractContainerMenu> {
        /**
         * Makes the client menu.
         *
         * @param containerId the menu id that the server sent
         * @param inventory   the client player's inventory
         * @param pos         the block position that the server sent with the menu
         * @return the menu
         */
        M create(int containerId, Inventory inventory, BlockPos pos);
    }
}