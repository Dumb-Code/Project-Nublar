package net.dumbcode.projectnublar.machine;

import dev.architectury.registry.registries.DeferredRegister;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TooltipFamily;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/**
 * The registry objects of one framework machine: its master block, its part block, their two
 * block entity types, one item per part and the two creative machine items. Make one with
 * {@link #register}.
 *
 * @param definition      the machine's definition
 * @param block           the master block, id {@code <name>}
 * @param partBlock       the block of every other cell, id {@code <name>_part}
 * @param masterType      the master's block entity type, id {@code <name>}
 * @param partType        the part cells' block entity type, id {@code <name>_part}
 * @param partItems       one item per part, in part order, id {@code <name>_<part name>}
 * @param assembledItem   the creative item that places the finished machine, id
 *                        {@code <name>_assembled}
 * @param maxUpgradedItem the creative item that places the finished machine with its best
 *                        upgrades, id {@code <name>_max_upgraded}
 * @param <E>             the machine's block entity class
 */
public record MachineRegistration<E extends MachineBlockEntity>(MachineDefinition definition,
        Supplier<MachineBlock> block, Supplier<MachinePartBlock> partBlock,
        Supplier<BlockEntityType<E>> masterType,
        Supplier<BlockEntityType<MachinePartBlockEntity>> partType,
        List<Supplier<MachinePartItem>> partItems,
        Supplier<AssembledMachineItem> assembledItem,
        Supplier<AssembledMachineItem> maxUpgradedItem) {
    /** Copies the part item list and checks that no value is null. */
    public MachineRegistration {
        Objects.requireNonNull(definition, "definition");
        Objects.requireNonNull(block, "block");
        Objects.requireNonNull(partBlock, "partBlock");
        Objects.requireNonNull(masterType, "masterType");
        Objects.requireNonNull(partType, "partType");
        partItems = List.copyOf(partItems);
        Objects.requireNonNull(assembledItem, "assembledItem");
        Objects.requireNonNull(maxUpgradedItem, "maxUpgradedItem");
    }

    /**
     * Registers one machine with a plain {@link MachineBlock} as its master block; everything
     * else is as in {@link #register(DeferredRegister, DeferredRegister, DeferredRegister,
     * MachineDefinition, BlockEntityType.BlockEntitySupplier, MachineBlockFactory)}.
     *
     * @param blocks     the block register, of this mod's namespace
     * @param items      the item register, of this mod's namespace
     * @param types      the block entity type register, of this mod's namespace
     * @param definition the machine's definition; its name is the base of every id
     * @param factory    makes the machine's master block entity
     * @param <E>        the machine's block entity class
     * @return the registration; its suppliers give their objects once the registers have run
     * @throws IllegalStateException when a machine of the same name is already registered
     */
    public static <E extends MachineBlockEntity> MachineRegistration<E> register(
            DeferredRegister<Block> blocks, DeferredRegister<Item> items,
            DeferredRegister<BlockEntityType<?>> types, MachineDefinition definition,
            BlockEntityType.BlockEntitySupplier<E> factory) {
        return register(blocks, items, types, definition, factory, MachineBlock::new);
    }

    /**
     * Registers one machine's blocks, block entity types, part items and creative machine items
     * in this mod's namespace, and adds the registration to {@link MachineDefinitions}. Both
     * blocks have no loot table, do not occlude and refuse a piston; the part block's shape is
     * dynamic (it reads the master). None of the items goes in a creative tab: each machine
     * package adds its creative pair to the machines tab.
     *
     * @param blocks       the block register, of this mod's namespace
     * @param items        the item register, of this mod's namespace
     * @param types        the block entity type register, of this mod's namespace
     * @param definition   the machine's definition; its name is the base of every id
     * @param factory      makes the machine's master block entity
     * @param blockFactory makes the machine's master block
     * @param <E>          the machine's block entity class
     * @return the registration; its suppliers give their objects once the registers have run
     * @throws NullPointerException if {@code blockFactory} is null; nothing is registered then
     * @throws IllegalStateException when a machine of the same name is already registered
     */
    public static <E extends MachineBlockEntity> MachineRegistration<E> register(
            DeferredRegister<Block> blocks, DeferredRegister<Item> items,
            DeferredRegister<BlockEntityType<?>> types, MachineDefinition definition,
            BlockEntityType.BlockEntitySupplier<E> factory, MachineBlockFactory blockFactory) {
        Objects.requireNonNull(blockFactory, "blockFactory");
        String name = definition.name();
        String partName = name + "_part";
        // One shape cache for both blocks: it holds every facing and cell of the machine.
        MachineShapes shapes = new MachineShapes(definition);
        // The blocks, items and block entities are built after this method returns, when the
        // registers run; they reach the finished registration through this link.
        AtomicReference<MachineRegistration<E>> link = new AtomicReference<>();
        Supplier<MachineBlock> block = blocks.register(name,
                () -> blockFactory.create(blockProperties(name), definition, shapes, link::get));
        Supplier<MachinePartBlock> partBlock = blocks.register(partName,
                () -> new MachinePartBlock(blockProperties(partName).dynamicShape(), definition,
                        shapes, link::get));
        Supplier<BlockEntityType<E>> masterType = types.register(name,
                () -> new BlockEntityType<>(factory, Set.of(block.get())));
        Supplier<BlockEntityType<MachinePartBlockEntity>> partType = types.register(partName,
                () -> new BlockEntityType<>((pos, state) -> new MachinePartBlockEntity(
                        link.get().partType().get(), pos, state), Set.of(partBlock.get())));
        List<Supplier<MachinePartItem>> partItems = new ArrayList<>();
        for (int part = 0; part < definition.parts().size(); part++) {
            String itemName = name + "_" + definition.parts().get(part).name();
            int index = part;
            partItems.add(items.register(itemName,
                    () -> new MachinePartItem(itemProperties(itemName), block, index)));
        }
        Supplier<AssembledMachineItem> assembledItem =
                registerCreativeItem(items, name + "_assembled", block,
                        AssembledMachineItem.Variant.ASSEMBLED);
        Supplier<AssembledMachineItem> maxUpgradedItem =
                registerCreativeItem(items, name + "_max_upgraded", block,
                        AssembledMachineItem.Variant.MAX_UPGRADED);
        MachineRegistration<E> registration = new MachineRegistration<>(definition, block,
                partBlock, masterType, partType, partItems, assembledItem, maxUpgradedItem);
        link.set(registration);
        MachineDefinitions.add(registration);
        return registration;
    }

    private static Supplier<AssembledMachineItem> registerCreativeItem(
            DeferredRegister<Item> items, String itemName, Supplier<MachineBlock> block,
            AssembledMachineItem.Variant variant) {
        return items.register(itemName,
                () -> new AssembledMachineItem(itemProperties(itemName), block, variant));
    }

    private static BlockBehaviour.Properties blockProperties(String name) {
        BlockBehaviour.Properties properties = BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK, Constants.modLoc(name)));
        return LabBlockProperties.machine(properties)
                .noOcclusion()
                .noLootTable()
                .pushReaction(PushReaction.BLOCK);
    }

    /** Returns properties with the item's registry key and the Machines family's tooltip style. */
    private static Item.Properties itemProperties(String name) {
        return new Item.Properties()
                .setId(ResourceKey.create(Registries.ITEM, Constants.modLoc(name)))
                .component(DataComponents.TOOLTIP_STYLE, TooltipFamily.MACHINES.styleId());
    }
}
