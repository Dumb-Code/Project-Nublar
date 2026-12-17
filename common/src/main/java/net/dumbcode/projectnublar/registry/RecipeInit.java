package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * The register of the mod's recipe serializers, which has no entry until a machine package adds
 * one, and the recipe types that the server sends to clients.
 */
public class RecipeInit {
    public static DeferredRegister<RecipeSerializer<?>> RECIPE_TYPE = DeferredRegister.create(Constants.MODID, Registries.RECIPE_SERIALIZER);

    /**
     * The recipe types that the server sends to clients for {@code ClientRecipeStore}. NeoForge
     * sends every recipe of these types; Fabric sends only the recipes of the serializers that
     * {@code ProjectNublarFabric} registers for sync. Each machine package adds its recipe type
     * here.
     */
    public static final List<Supplier<RecipeType<?>>> SYNCED_TYPES = List.of(() -> RecipeType.CRAFTING);

    public static void loadClass() {
        RECIPE_TYPE.register();
    }
}
