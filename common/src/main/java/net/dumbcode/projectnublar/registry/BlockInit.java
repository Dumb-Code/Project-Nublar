package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.ElectricFenceBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.HighSecurityElectricFencePostBlock;
import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.block.LowSecurityElectricFencePostBlock;
import net.dumbcode.projectnublar.block.DinosaurFeederBlock;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.api.fence.EnumConnectionType;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFence;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.block.entity.ConduitBlockEntity;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlock;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.LargeGeneratorPartBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.item.LargeGeneratorItem;
import net.dumbcode.projectnublar.machine.LabBlockProperties;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registers every mod block and block-entity type, including the fossil ores.
 *
 * <p>Block and item IDs can change before Beta without conversion of old worlds.
 * The F1.1 layout replaced the pre-M1 fossil ore and amber ore block and item IDs (D482).
 *
 * <p>On 26.2 a block's properties must carry its registry key before the block is built, and so
 * must its item's. {@link #registerBlock} is the only place here that builds block properties.
 */
public class BlockInit {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Constants.MODID, Registries.BLOCK);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Constants.MODID, Registries.BLOCK_ENTITY_TYPE);

    static {
        FossilBlocks.init();
    }

    /** The Fossil Processor master, parts and assembled items. */
    public static final MachineRegistration<ProcessorBlockEntity> PROCESSOR_MACHINE =
            MachineRegistration.register(BLOCKS, ItemInit.ITEMS, BLOCK_ENTITIES,
                    ProcessorMachine.DEFINITION, ProcessorBlockEntity::new);
    /**
     * The Sequencer, a machine of the F1.10 framework (F1.4): its master and part blocks, block
     * entity types, the four part items and the creative pair.
     */
    public static final MachineRegistration<SequencerBlockEntity> SEQUENCER =
            MachineRegistration.register(BLOCKS, ItemInit.ITEMS, BLOCK_ENTITIES,
                    SequencerMachine.DEFINITION, SequencerBlockEntity::new);

    /** The Egg Printer master, part cell, four parts and creative pair. */
    public static final MachineRegistration<EggPrinterBlockEntity> EGG_PRINTER =
            MachineRegistration.register(BLOCKS, ItemInit.ITEMS, BLOCK_ENTITIES,
                    EggPrinterMachine.DEFINITION, EggPrinterBlockEntity::new);

    /** The Incubator master, whose block gives light, part cells, five parts and creative pair. */
    public static final MachineRegistration<IncubatorBlockEntity> INCUBATOR =
            MachineRegistration.register(BLOCKS, ItemInit.ITEMS, BLOCK_ENTITIES,
                    IncubatorMachine.DEFINITION, IncubatorBlockEntity::new, IncubatorBlock::new);

    /**
     * The machines that give a pipe with no face the rules of a pipe at a face. The item wrappers
     * of both loaders ask a machine less for a lookup with no face, so each loader answers it for
     * these machines itself ({@code MachineItemLookup}). The Sequencer is not one of them: its pipe
     * GameTest takes the drive and the sample out with no face.
     */
    public static final List<MachineRegistration<?>> FACE_RULES_FOR_EVERY_PIPE =
            List.of(PROCESSOR_MACHINE, EGG_PRINTER, INCUBATOR);

    public static DeferredSupplier<Block> ELECTRIC_FENCE = registerBlock("electric_fence",
            properties -> new ElectricFenceBlock(properties.noLootTable().noOcclusion()));
    public static DeferredSupplier<Block> LOW_SECURITY_ELECTRIC_FENCE_POST =
            registerBlock("low_security_electric_fence_post",
                    properties -> new LowSecurityElectricFencePostBlock(
                            properties.noOcclusion(), EnumConnectionType.LOW_SECURITY));
    public static DeferredSupplier<Block> HIGH_SECURITY_ELECTRIC_FENCE_POST =
            registerBlock("high_security_electric_fence_post",
                    properties -> new HighSecurityElectricFencePostBlock(
                            properties.noOcclusion(), EnumConnectionType.HIGH_SECURITY));

    // Generators (F1.11). The Basic Generator's output and buffer are config values.
    public static DeferredSupplier<Block> BASIC_GENERATOR = registerBlock("basic_generator",
            properties -> new GeneratorBlock(
                    LabBlockProperties.machine(properties), GeneratorBlock.Kind.BASIC));
    public static DeferredSupplier<Block> CREATIVE_GENERATOR = registerBlock("creative_generator",
            properties -> new GeneratorBlock(
                    LabBlockProperties.machine(properties), GeneratorBlock.Kind.CREATIVE));
    /** One block and one item for the entire Large Generator. */
    public static final DeferredSupplier<Block> LARGE_GENERATOR = registerBlock("large_generator",
            properties -> new LargeGeneratorBlock(
                    LabBlockProperties.machine(properties).noOcclusion()),
            block -> () -> new LargeGeneratorItem(block.get(),
                    ItemInit.getItemProperties("large_generator").useBlockDescriptionPrefix()));

    public static DeferredSupplier<BlockEntityType<BlockEntityElectricFence>> ELECTRIC_FENCE_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("electric_fence",
                    () -> new BlockEntityType<>(BlockEntityElectricFence::new, Set.of(BlockInit.ELECTRIC_FENCE.get())));
    public static DeferredSupplier<BlockEntityType<BlockEntityElectricFencePole>> ELECTRIC_FENCE_POST_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("electric_fence_pole",
                    () -> new BlockEntityType<>(BlockEntityElectricFencePole::new, Set.of(
                            BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                            BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get())));
    public static DeferredSupplier<BlockEntityType<GeneratorBlockEntity>> GENERATOR =
            BLOCK_ENTITIES.register("basic_generator",
                    () -> new BlockEntityType<>(GeneratorBlockEntity::new,
                            Set.of(BASIC_GENERATOR.get(), CREATIVE_GENERATOR.get())));
    /** Fuel inventory and power source at cell zero. */
    public static final DeferredSupplier<BlockEntityType<LargeGeneratorBlockEntity>>
            LARGE_GENERATOR_BLOCK_ENTITY = BLOCK_ENTITIES.register("large_generator",
                    () -> new BlockEntityType<>(LargeGeneratorBlockEntity::new,
                            Set.of(LARGE_GENERATOR.get())));
    /** The fifteen other conducting cells of the same block. */
    public static final DeferredSupplier<BlockEntityType<LargeGeneratorPartBlockEntity>>
            LARGE_GENERATOR_PART_BLOCK_ENTITY = BLOCK_ENTITIES.register("large_generator_part",
                    () -> new BlockEntityType<>(LargeGeneratorPartBlockEntity::new,
                            Set.of(LARGE_GENERATOR.get())));

    // Feeders.
    public static DeferredSupplier<Block> CARNIVORE_FEEDER_ONE = registerBlock("carnivore_feeder_one",
            properties -> new DinosaurFeederBlock(properties.noOcclusion(), "feeder/meat/feeder_one"));
    // public static DeferredSupplier<Block> CARNIVORE_FEEDER_TWO = registerBlock("carnivore_feeder_two", properties -> new DinosaurFeederBlock(properties.noOcclusion(), "feeder/meat/feeder_two"));
    // The id "carrnivore_feeder_one" (sic) is a frozen registry id.
    public static DeferredSupplier<BlockEntityType<DinosaurFeederBlockEntity>> FEEDER_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("carrnivore_feeder_one",
                    () -> new BlockEntityType<>(DinosaurFeederBlockEntity::new, Set.of(CARNIVORE_FEEDER_ONE.get())));

    /**
     * The Power Cable (F1.11): the mod's thin cable; it drops itself. It was the Power Conduit up
     * to 0.0.33; {@link IdAliases} maps the old ids of both tiers.
     */
    public static final DeferredSupplier<Block> POWER_CONDUIT = registerBlock("power_cable",
            properties -> new ConduitBlock(
                    LabBlockProperties.cable(properties).noOcclusion(), ConduitBlock.Tier.COPPER));
    /** The Gold Power Cable, also used to upgrade a placed copper cable. */
    public static final DeferredSupplier<Block> GOLD_POWER_CONDUIT =
            registerBlock("gold_power_cable",
                    props -> new ConduitBlock(
                            LabBlockProperties.cable(props).noOcclusion(), ConduitBlock.Tier.GOLD));
    // The id "power_conduit" is a frozen registry id: chunks save it and no player sees it.
    /** The block entity type shared by both cables, with no ticker or save data. */
    public static final DeferredSupplier<BlockEntityType<ConduitBlockEntity>>
            POWER_CONDUIT_BLOCK_ENTITY = BLOCK_ENTITIES.register("power_conduit",
                    () -> new BlockEntityType<>(ConduitBlockEntity::new,
                            Set.of(POWER_CONDUIT.get(), GOLD_POWER_CONDUIT.get())));

    public static void loadClass() {
        BLOCKS.register();
        BLOCK_ENTITIES.register();
    }

    /** The registry key of the mod block {@code name}; block properties must carry it on 26.2. */
    public static ResourceKey<Block> blockKey(String name) {
        return ResourceKey.create(Registries.BLOCK, Constants.modLoc(name));
    }

    /** Registers a block with a plain {@link BlockItem} under the same id. */
    public static DeferredSupplier<Block> registerBlock(String name, Function<BlockBehaviour.Properties, Block> block) {
        return registerBlock(name, block,
                b -> () -> new BlockItem(b.get(), ItemInit.getItemProperties(name).useBlockDescriptionPrefix()));
    }

    /**
     * Registers a block together with its item under the same id.
     *
     * @param block builds the block from fresh properties that already carry the block key
     * @param item builds the item; it must use {@code ItemInit.getItemProperties(name)} with
     *     {@code useBlockDescriptionPrefix()}, so the item has the block's name as in 1.20.1
     */
    public static DeferredSupplier<Block> registerBlock(
            String name,
            Function<BlockBehaviour.Properties, Block> block,
            Function<RegistrySupplier<Block>, Supplier<Item>> item) {
        RegistrySupplier<Block> reg =
                BLOCKS.register(name, () -> block.apply(BlockBehaviour.Properties.of().setId(blockKey(name))));
        ItemInit.ITEMS.register(name, () -> item.apply(reg).get());
        return reg;
    }
}
