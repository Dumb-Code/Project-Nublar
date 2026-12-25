package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.EggPrinterMenu;
import net.dumbcode.projectnublar.block.entity.IncubatorMenu;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.menutypes.FossilPouchMenu;
import net.dumbcode.projectnublar.menutypes.GeneratorMenu;
import net.dumbcode.projectnublar.menutypes.AdvancedGeneratorMenu;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;

/**
 * Registers the machine menu types. The menu types of the framework machines ({@code processor},
 * {@code sequencer}, {@code egg_printer} and {@code incubator}) send the master cell to the client.
 * The platform helper makes them, because their factories differ per loader. The id strings are
 * frozen.
 */
public class MenuTypeInit {
    public static DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Constants.MODID, Registries.MENU);
    public static final DeferredSupplier<MenuType<FossilPouchMenu>> FOSSIL_POUCH =
            MENU_TYPES.register("fossil_pouch",
                    () -> new MenuType<>(FossilPouchMenu::new, FeatureFlags.VANILLA_SET));
    public static DeferredSupplier<MenuType<ProcessorMenu>> PROCESSOR =
            MENU_TYPES.register("processor",
                    () -> Services.PLATFORM.createPositionedMenuType(ProcessorMenu::new));
    public static DeferredSupplier<MenuType<SequencerMenu>> SEQUENCER = MENU_TYPES.register("sequencer",
            () -> Services.PLATFORM.createPositionedMenuType(SequencerMenu::new));
    public static DeferredSupplier<MenuType<EggPrinterMenu>> EGG_PRINTER =
            MENU_TYPES.register("egg_printer",
                    () -> Services.PLATFORM.createPositionedMenuType(EggPrinterMenu::new));
    /** The Incubator's bed, plant matter and upgrades. */
    public static final DeferredSupplier<MenuType<IncubatorMenu>> INCUBATOR =
            MENU_TYPES.register("incubator",
                    () -> Services.PLATFORM.createPositionedMenuType(IncubatorMenu::new));
    public static DeferredSupplier<MenuType<GeneratorMenu>> GENERATOR_MENU = MENU_TYPES.register("generator", ()-> new MenuType<>(GeneratorMenu::new, FeatureFlags.VANILLA_SET));
    /** The four-slot Advanced Generator menu. */
    public static final DeferredSupplier<MenuType<AdvancedGeneratorMenu>> ADVANCED_GENERATOR_MENU =
            MENU_TYPES.register("advanced_generator",
                    () -> new MenuType<>(AdvancedGeneratorMenu::new, FeatureFlags.VANILLA_SET));

    public static void loadClass() {
        MENU_TYPES.register();
    }
}
