package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.worldgen.placement.ConfigSwitchPlacement;
import net.dumbcode.projectnublar.worldgen.placement.FossilColumnPlacement;
import net.dumbcode.projectnublar.worldgen.placement.FossilCountPlacement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;

/**
 * Registers the Nublar placement modifiers. The id strings are frozen contracts (worldgen data
 * names them).
 */
public class PlacementModifierInit {
    public static final DeferredRegister<PlacementModifierType<?>> PLACEMENT_MODIFIERS = DeferredRegister.create(Constants.MODID, Registries.PLACEMENT_MODIFIER_TYPE);
    public static final DeferredSupplier<PlacementModifierType<FossilCountPlacement>> FOSSIL_COUNT = PLACEMENT_MODIFIERS.register("fossil_count", () -> () -> FossilCountPlacement.CODEC);
    public static final DeferredSupplier<PlacementModifierType<FossilColumnPlacement>> FOSSIL_COLUMN = PLACEMENT_MODIFIERS.register("fossil_column", () -> () -> FossilColumnPlacement.CODEC);
    /** {@code projectnublar:config_switch}: no position while a worldgen switch is off. */
    public static final DeferredSupplier<PlacementModifierType<ConfigSwitchPlacement>>
            CONFIG_SWITCH = PLACEMENT_MODIFIERS.register("config_switch",
                    () -> () -> ConfigSwitchPlacement.CODEC);

    public static void loadClass() {
        PLACEMENT_MODIFIERS.register();
    }
}
