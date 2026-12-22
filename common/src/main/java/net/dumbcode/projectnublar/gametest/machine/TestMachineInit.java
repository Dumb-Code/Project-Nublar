package net.dumbcode.projectnublar.gametest.machine;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Registers the test machine with registers of its own. It is registered on every server, as the
 * GameTest functions are, because the test instance files that use it ship in the mod's data. Its
 * items go in no creative tab.
 */
public final class TestMachineInit {
    /** The test machine's blocks. */
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Constants.MODID, Registries.BLOCK);
    /** The test machine's part items. */
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Constants.MODID, Registries.ITEM);
    /** The test machine's block entity types. */
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Constants.MODID, Registries.BLOCK_ENTITY_TYPE);

    /** The test machine's menu type. */
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Constants.MODID, Registries.MENU);
    /**
     * The GameTest environment types of the machine tests: {@code projectnublar:machine_turbo}
     * ({@link TurboTestEnvironment}), {@code projectnublar:machine_network_lookup}
     * ({@link NetworkLookupTestEnvironment}), {@code projectnublar:common_config}
     * ({@link CommonConfigTestEnvironment}), {@code projectnublar:common_config_switch}
     * ({@link CommonSwitchTestEnvironment}) and {@code projectnublar:server_config}
     * ({@link ServerConfigTestEnvironment}). {@code GameTestInit} adds the type
     * {@code projectnublar:growth_clock}, because this package may not name its class.
     */
    public static final DeferredRegister<MapCodec<? extends TestEnvironmentDefinition<?>>>
            ENVIRONMENT_TYPES = DeferredRegister.create(Constants.MODID,
                    Registries.TEST_ENVIRONMENT_DEFINITION_TYPE);

    /** The test machine's registry objects. */
    public static final MachineRegistration<TestMachineBlockEntity> MACHINE =
            MachineRegistration.register(BLOCKS, ITEMS, BLOCK_ENTITIES, TestMachine.DEFINITION,
                    TestMachineBlockEntity::new);
    /** The test machine's menu type, id {@code gametest_machine}. */
    public static final DeferredSupplier<MenuType<TestMachineMenu>> MENU =
            MENUS.register(TestMachine.NAME,
                    () -> Services.PLATFORM.createPositionedMenuType(TestMachineMenu::new));

    static {
        ENVIRONMENT_TYPES.register("machine_turbo", () -> TurboTestEnvironment.CODEC);
        ENVIRONMENT_TYPES.register("machine_network_lookup",
                () -> NetworkLookupTestEnvironment.CODEC);
        ENVIRONMENT_TYPES.register("common_config", () -> CommonConfigTestEnvironment.CODEC);
        ENVIRONMENT_TYPES.register("common_config_switch", () -> CommonSwitchTestEnvironment.CODEC);
        ENVIRONMENT_TYPES.register("server_config", () -> ServerConfigTestEnvironment.CODEC);
    }

    private TestMachineInit() {
        throw new AssertionError("No instances");
    }

    /**
     * Hands the test machine's registers and the machine tests' environment types
     * ({@link #ENVIRONMENT_TYPES}) to the loader; {@code ProjectNublar.init()} calls it.
     */
    public static void loadClass() {
        BLOCKS.register();
        ITEMS.register();
        BLOCK_ENTITIES.register();
        MENUS.register();
        ENVIRONMENT_TYPES.register();
    }
}
