package net.dumbcode.projectnublar.gametest.machine;

import dev.architectury.registry.registries.DeferredRegister;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.minecraft.core.registries.Registries;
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

    /** The test machine's registry objects. */
    public static final MachineRegistration<TestMachineBlockEntity> MACHINE =
            MachineRegistration.register(BLOCKS, ITEMS, BLOCK_ENTITIES, TestMachine.DEFINITION,
                    TestMachineBlockEntity::new);

    private TestMachineInit() {
        throw new AssertionError("No instances");
    }

    /** Hands the test machine's registers to the loader; {@code ProjectNublar.init()} calls it. */
    public static void loadClass() {
        BLOCKS.register();
        ITEMS.register();
        BLOCK_ENTITIES.register();
    }
}
