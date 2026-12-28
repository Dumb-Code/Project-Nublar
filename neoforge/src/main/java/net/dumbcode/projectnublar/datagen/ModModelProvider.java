package net.dumbcode.projectnublar.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.dumbcode.projectnublar.api.fossil.FossilPiece;
import net.dumbcode.projectnublar.api.fossil.Quality;
import com.geckolib.renderer.internal.GeckolibItemSpecialRenderer;
import com.mojang.math.Quadrant;
import java.util.EnumMap;
import net.minecraft.client.data.models.MultiVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.util.random.WeightedList;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInit;
import net.dumbcode.projectnublar.machine.MachineRegistration;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.client.model.FossilTextureProperty;
import net.dumbcode.projectnublar.client.model.TestTubeOverlayProperty;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.power.PowerTestInit;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.FossilBlocks;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.DelegatedModel;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelInstance;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.renderer.item.SelectItemModel;
import net.minecraft.client.renderer.item.properties.select.ComponentContents;
import net.minecraft.client.renderer.item.properties.select.DisplayContext;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Generates the block states, block models, item models and item definitions.
 *
 * <p>It writes the same models as the two 1.20.1 providers it replaces (block states and item
 * models), in the 26.2 formats. Each item model of an item also gets the item definition
 * ({@code items/<id>.json}) that 26.2 needs to use it. Three 1.20.1 model keys have no reader on
 * 26.2 and are left out: {@code render_type} of the fossil and amber blocks (26.2 picks the layer
 * of each quad from the transparency of its texture), {@code loader} of the fossil and the test
 * tube, and {@code overrides} of the syringe. In their place, the fossil, test tube and syringe
 * definitions pick a model from the data of the stack.
 */
public class ModModelProvider extends ModelProvider {

    /** The host stone texture of a fossil or amber block. */
    private static final TextureSlot STONE = TextureSlot.create("0");
    /** The fossil or amber overlay texture, drawn over the stone. */
    private static final TextureSlot OVERLAY = TextureSlot.create("1");
    /** Combined geometry for fossil ore items and amber. */
    private static final ModelTemplate FOSSIL_BASE =
            new ModelTemplate(Optional.of(Constants.modLoc("block/fossil_base")), Optional.empty(), STONE, OVERLAY);
    private static final ModelTemplate FOSSIL_HOST = new ModelTemplate(
            Optional.of(Constants.modLoc("block/fossil_host")), Optional.empty(), STONE);
    private static final ModelTemplate FOSSIL_OVERLAY = new ModelTemplate(
            Optional.of(Constants.modLoc("block/fossil_overlay")), Optional.empty(), OVERLAY);
    /** A block that its block entity renderer draws: the model gives only the particle texture. */
    private static final ModelTemplate PARTICLE_ONLY =
            new ModelTemplate(Optional.empty(), Optional.empty(), TextureSlot.PARTICLE);
    private static final Identifier MACHINE_PARTICLE =
            Identifier.withDefaultNamespace("block/iron_block");
    /** The Power Cable's vanilla copper block placeholder (lead, 2026-12-02, D511). */
    private static final String COPPER_CONDUIT_TEXTURE = "minecraft:block/copper_block";
    /** The Gold Power Cable's vanilla gold block placeholder (D823). */
    private static final String GOLD_CONDUIT_TEXTURE = "minecraft:block/gold_block";
    /** The low edge of the conduit's cross-section, in pixels; the block's shape uses the same. */
    private static final float CONDUIT_LOW = 8.0F - ConduitBlock.THICKNESS_PIXELS / 2.0F;
    /** The high edge of the conduit's cross-section, in pixels. */
    private static final float CONDUIT_HIGH = 8.0F + ConduitBlock.THICKNESS_PIXELS / 2.0F;
    /**
     * How far an arm runs on into a Basic Generator's block, in pixels (D555). The generator's
     * model ends 3.5 px inside its block at its front and back and 1 px at its sides; there the
     * longer arm stays inside the generator's model. {@code ConduitFilesTest} checks both.
     */
    private static final float GENERATOR_REACH = 3.5F;
    /**
     * How far an upward arm runs on into the block of a Basic Generator above it, in pixels: to
     * the bottom of the generator's base, 0.5 px above its block's floor.
     */
    private static final float GENERATOR_REACH_UP = 0.5F;
    /**
     * How far a downward arm runs on into the block of a Basic Generator below it, in pixels: to
     * the top of the generator's base, 9.5 px above its block's floor. The generator's handle
     * crosses the arm on the way.
     */
    private static final float GENERATOR_REACH_DOWN = 6.5F;
    /** The size of a block in model pixels. */
    private static final float BLOCK_PIXELS = 16.0F;

    /**
     * @param output the pack output of the data generator
     */
    public ModModelProvider(PackOutput output) {
        super(output, Constants.MODID);
    }

    @Override
    protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        particleOnlyBlock(blockModels, BlockInit.CARNIVORE_FEEDER_ONE.get(), MACHINE_PARTICLE);
        processor(blockModels, itemModels);
        particleOnlyMachine(blockModels, BlockInit.INCUBATOR);
        incubatorItems(itemModels);
        creativeGenerator(blockModels);
        basicGenerator(blockModels, itemModels);
        particleOnlyBlock(blockModels, BlockInit.ADVANCED_GENERATOR.get(), MACHINE_PARTICLE);
        existingItemModel(itemModels, BlockInit.ADVANCED_GENERATOR.get().asItem());
        // Placeholder particles until the fences get their final look (F3.1, F3.5).
        particleOnlyBlock(blockModels, BlockInit.ELECTRIC_FENCE.get(), MACHINE_PARTICLE);
        particleOnlyBlock(blockModels, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                MACHINE_PARTICLE);
        particleOnlyBlock(blockModels, BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get(),
                MACHINE_PARTICLE);
        for (var part : ItemInit.ADVANCED_GENERATOR_PARTS) {
            dyedCuboidItem(itemModels, part.get(), DataComponentInit.BODY_DYE.get());
        }
        powerConduit(blockModels, itemModels, BlockInit.POWER_CONDUIT.get(),
                COPPER_CONDUIT_TEXTURE);
        powerConduit(blockModels, itemModels, BlockInit.GOLD_POWER_CONDUIT.get(),
                GOLD_CONDUIT_TEXTURE);

        Stream.of(
                        ItemInit.IRON_FILTER,
                        ItemInit.IRON_COMPUTER_CHIP,
                        ItemInit.IRON_TANK_UPGRADE,
                        ItemInit.GOLD_FILTER,
                        ItemInit.GOLD_COMPUTER_CHIP,
                        ItemInit.GOLD_TANK_UPGRADE,
                        ItemInit.DIAMOND_FILTER,
                        ItemInit.DIAMOND_COMPUTER_CHIP,
                        ItemInit.LEVELING_SENSOR,
                        ItemInit.DIAMOND_TANK_UPGRADE,
                        ItemInit.HARD_DRIVE,
                        ItemInit.SSD,
                        ItemInit.CRACKED_ARTIFICIAL_EGG,
                        ItemInit.SMALL_CONTAINER_UPGRADE,
                        ItemInit.LARGE_CONTAINER_UPGRADE,
                        ItemInit.WARM_BULB,
                        ItemInit.WARMER_BULB,
                        ItemInit.HOT_BULB,
                        ItemInit.UNINCUBATED_EGG,
                        ItemInit.INCUBATED_EGG,
                        ItemInit.WIRE_SPOOL
                )
                .map(Supplier::get)
                .forEach(item -> itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM));
        // The development chip has the diamond chip's tier and no texture of its own.
        itemModels.generateFlatItem(ItemInit.DEV_COMPUTER_CHIP.get(),
                ItemInit.DIAMOND_COMPUTER_CHIP.get(), ModelTemplates.FLAT_ITEM);
        sequencerItems(itemModels);
        eggPrinterItems(itemModels);
        Stream.of(
                        BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST,
                        BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST
                )
                .map(block -> block.get().asItem())
                .forEach(item -> itemModels.generateFlatItem(item, ModelTemplates.FLAT_ITEM));
        parentItem(itemModels, ItemInit.DEV_STICK.get(), Identifier.withDefaultNamespace("item/stick"));

        meatItems(itemModels);
        spawnEggItems(itemModels);
        vehicleItems(itemModels);

        // One item each, whose look comes from the data of the stack.
        fossilItem(itemModels);
        freshBoneItem(itemModels);
        testTubeItem(itemModels);
        syringeItem(itemModels);

        // The Carnivore Feeder's item uses its hand-written model models/item/carnivore_feeder_one.json.
        Item feeder = BlockInit.CARNIVORE_FEEDER_ONE.get().asItem();
        itemModels.itemModelOutput.accept(feeder, ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(feeder)));

        for (FossilBase base : FossilBase.values()) {
            Block ore = FossilBlocks.amber(base);
            amberBlock(blockModels, base.getBlock(), ore);
            parentItem(itemModels, ore.asItem(), ModelLocationUtils.getModelLocation(ore));
        }
        itemModels.generateFlatItem(ItemInit.AMBER_ITEM.get(), ModelTemplates.FLAT_ITEM);
        itemModels.generateFlatItem(ItemInit.FOSSIL_POUCH.get(), ModelTemplates.FLAT_ITEM);
        fossilOres(blockModels, itemModels);
        // The shared machine framework's netherite tank upgrade (T5).
        itemModels.generateFlatItem(ItemInit.NETHERITE_TANK_UPGRADE.get(),
                ModelTemplates.FLAT_ITEM);
    }

    /**
     * Every block of the mod must get a block state here, so the run fails for a new block without
     * one. These blocks get none from this run and are left out:
     * <ul>
     *   <li>{@code gametest_machine} and {@code gametest_machine_part}: hand-written block states
     *       in the main resources (the test machine, T7).</li>
     *   <li>{@code sequencer} and {@code sequencer_part}: hand-written block states in the main
     *       resources (the Sequencer on the machine framework, F1.4).</li>
     *   <li>The Egg Printer uses hand-written block states for both cells.</li>
     *   <li>{@code gametest_consumer}: a GameTest-only block with no look.</li>
     *   <li>{@code gametest_cable}: a GameTest-only block with no look.</li>
     * </ul>
     */
    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        Set<Block> withoutBlockState = Set.of(
                TestMachineInit.MACHINE.block().get(),
                TestMachineInit.MACHINE.partBlock().get(),
                BlockInit.SEQUENCER.block().get(),
                BlockInit.SEQUENCER.partBlock().get(),
                BlockInit.EGG_PRINTER.block().get(),
                BlockInit.EGG_PRINTER.partBlock().get(),
                PowerTestInit.CONSUMER.get(),
                PowerTestInit.CABLE.get());
        return super.getKnownBlocks().filter(block -> !withoutBlockState.contains(block.value()));
    }

    /**
     * Every item of the mod must get an item definition here, so the run fails for a new item
     * without one. Leaving an item out also stops the default definition ({@code block/<id>}) that
     * the run would write for a block item. The following items have no art or have a
     * hand-written definition.
     * <ul>
     *   <li>{@code dev_filter}: no item model or texture.</li>
     *   <li>{@code dev_ssd}: no item model or texture.</li>
     *   <li>{@code dev_bulb}: no item model or texture.</li>
     *   <li>{@code electric_fence}: no item model; the posts place the wire block.</li>
     *   <li>{@code gametest_machine_base} and {@code gametest_machine_top}: hand-written item
     *       definitions in the main resources that use vanilla models (the test machine, T7).</li>
     *   <li>{@code gametest_machine_assembled} and {@code gametest_machine_max_upgraded}: the
     *       test machine's creative pair, hand-written in the same way.</li>
     *   <li>{@code syringe} has a hand-written donor list in {@code items/syringe.json}.</li>
     * </ul>
     */
    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        Set<Item> withoutDefinition = Set.of(
                ItemInit.DEV_FILTER.get(),
                ItemInit.DEV_SSD.get(),
                ItemInit.DEV_BULB.get(),
                BlockInit.ELECTRIC_FENCE.get().asItem(),
                TestMachineInit.MACHINE.partItems().get(TestMachine.BASE).get(),
                TestMachineInit.MACHINE.partItems().get(TestMachine.TOP).get(),
                TestMachineInit.MACHINE.assembledItem().get(),
                TestMachineInit.MACHINE.maxUpgradedItem().get(),
                ItemInit.SYRINGE.get());
        return super.getKnownItems().filter(item -> !withoutDefinition.contains(item.value()));
    }

    /**
     * The Sequencer's items: the door, computer and monitor part items are flat items with their
     * own textures ({@code item/sequencer_<part>}); the base part item and the creative pair use
     * the Sequencer's item texture ({@code item/sequencer}), because no texture of their own
     * exists. The monitor is the one part without paint.
     */
    private static void sequencerItems(ItemModelGenerators itemModels) {
        MachineRegistration<?> sequencer = BlockInit.SEQUENCER;
        for (int part : new int[] {SequencerMachine.DOOR, SequencerMachine.COMPUTER}) {
            paintedFlatItem(itemModels, sequencer.partItems().get(part).get());
        }
        itemModels.generateFlatItem(sequencer.partItems().get(SequencerMachine.MONITOR).get(),
                ModelTemplates.FLAT_ITEM);
        String sprite = "item/" + SequencerMachine.NAME;
        Item base = sequencer.partItems().get(SequencerMachine.BASE).get();
        dyedFlatItem(itemModels, base, DataComponentInit.BODY_DYE.get(),
                ModelLocationUtils.getModelLocation(base), texture(sprite));
        for (Item item : List.of(sequencer.assembledItem().get(),
                sequencer.maxUpgradedItem().get())) {
            Identifier model = flatModel(itemModels,
                    ModelLocationUtils.getModelLocation(item), sprite);
            itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
        }
    }

    /** A stack without the component draws only the original model. */
    private static void dyedItem(ItemModelGenerators items, Item item,
            DataComponentType<DyeColor> component, ItemModel.Unbaked plain,
            Function<ItemTintSource, ItemModel.Unbaked> dyed) {
        items.itemModelOutput.accept(item, ItemModelUtils.select(
                new ComponentContents<>(component), plain, dyeCases(component, dyed)));
    }

    /** One case for each dye that a stack can carry in the component. */
    private static List<SelectItemModel.SwitchCase<DyeColor>> dyeCases(
            DataComponentType<DyeColor> component,
            Function<ItemTintSource, ItemModel.Unbaked> dyed) {
        List<SelectItemModel.SwitchCase<DyeColor>> cases = new ArrayList<>();
        for (DyeColor colour : DyeColor.VALUES) {
            // The window texture carries the glass opacity. Every item tint stays opaque.
            int tint = component == DataComponentInit.GLASS_DYE.get()
                    ? colour.getTextureDiffuseColor()
                    : MachineDyeTint.bodyTint(colour, false, 1.0F);
            cases.add(ItemModelUtils.when(colour, dyed.apply(ItemModelUtils.constantTint(tint))));
        }
        return cases;
    }

    /** A painted part with its own flat texture {@code item/<id>} and its dye mask. */
    private static void paintedFlatItem(ItemModelGenerators items, Item item) {
        Identifier model = ModelLocationUtils.getModelLocation(item);
        dyedFlatItem(items, item, DataComponentInit.BODY_DYE.get(), model, new Material(model));
    }

    private static void dyedFlatItem(ItemModelGenerators items, Item item,
            DataComponentType<DyeColor> component, Identifier plain, Material sprite) {
        ModelTemplates.FLAT_ITEM.create(plain, TextureMapping.layer0(sprite), items.modelOutput);
        String suffix = component == DataComponentInit.GLASS_DYE.get()
                ? "_glass_mask" : "_dye_mask";
        Material mask = new Material(ModelLocationUtils.getModelLocation(item, suffix));
        Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(
                ModelLocationUtils.getModelLocation(item, "_dyed"),
                TextureMapping.layered(sprite, mask), items.modelOutput);
        dyedItem(items, item, component, ItemModelUtils.plainModel(plain),
                tint -> ItemModelUtils.tintedModel(model, ItemModelUtils.constantTint(-1), tint));
    }

    private static void dyedCuboidItem(ItemModelGenerators items, Item item,
            DataComponentType<DyeColor> component) {
        Identifier model = ModelLocationUtils.getModelLocation(item);
        ItemModel.Unbaked plain = ItemModelUtils.plainModel(model);
        String suffix = component == DataComponentInit.GLASS_DYE.get() ? "_glass" : "_dye";
        Identifier mask = model.withSuffix(suffix);
        dyedItem(items, item, component, plain,
                tint -> ItemModelUtils.composite(plain, ItemModelUtils.tintedModel(mask, tint)));
    }

    /**
     * A part with paint and glass, such as the Incubator Lid: over the plain model
     * {@code item/<id>} lie the masks {@code _dye} and {@code _glass}, each only while the stack
     * carries that colour. The masks are translucent, so they draw after the solid faces.
     */
    private static void paintAndGlassItem(ItemModelGenerators items, Item item) {
        Identifier model = ModelLocationUtils.getModelLocation(item);
        items.itemModelOutput.accept(item, ItemModelUtils.composite(
                ItemModelUtils.plainModel(model),
                dyeLayer(DataComponentInit.BODY_DYE.get(), model.withSuffix("_dye")),
                dyeLayer(DataComponentInit.GLASS_DYE.get(), model.withSuffix("_glass"))));
    }

    private static ItemModel.Unbaked dyeLayer(
            DataComponentType<DyeColor> component, Identifier mask) {
        return ItemModelUtils.select(new ComponentContents<>(component), new EmptyModel.Unbaked(),
                dyeCases(component, tint -> ItemModelUtils.tintedModel(mask, tint)));
    }

    /**
     * The finished vehicles: GeckoLib draws the vehicle's own model, and the hand-written model
     * {@code item/finished_vehicle} turns and sizes it. The vehicle parts and the Wrench are flat
     * items with the textures {@code item/<id>}; the bodies, the seats, the wheel and the doors show
     * the dye that they carry.
     */
    private static void vehicleItems(ItemModelGenerators itemModels) {
        for (Supplier<Item> item : List.of(VehicleInit.TRUCK_CAB, VehicleInit.TRUCK_DECK,
                VehicleInit.WRENCH)) {
            itemModels.generateFlatItem(item.get(), ModelTemplates.FLAT_ITEM);
        }
        for (Supplier<Item> item : List.of(VehicleInit.JEEP_BODY, VehicleInit.TRUCK_CHASSIS,
                VehicleInit.SEATS, VehicleInit.WHEEL, VehicleInit.JEEP_DOOR,
                VehicleInit.TRUCK_DOOR)) {
            paintedFlatItem(itemModels, item.get());
        }
        for (Supplier<Item> item : List.of(VehicleInit.JEEP_ROLL_BAR, VehicleInit.JEEP_SOFT_TOP,
                VehicleInit.JEEP_OPEN, VehicleInit.FMTV_TRUCK)) {
            itemModels.itemModelOutput.accept(item.get(),
                    ItemModelUtils.specialModel(Constants.modLoc("item/finished_vehicle"),
                            new GeckolibItemSpecialRenderer.Unbaked<>()));
        }
    }

    /** The meat of each species: flat items with the textures {@code item/meat/<species>_<state>}. */
    private static void meatItems(ItemModelGenerators itemModels) {
        for (ItemInit.Meat meat : ItemInit.MEATS) {
            String texture = "item/meat/" + meat.species().getPath();
            flatItem(itemModels, meat.raw().get(), texture + "_raw");
            flatItem(itemModels, meat.cooked().get(), texture + "_cooked");
        }
    }

    /** The flat model {@code item/<item id>} with this texture, and the definition that uses it. */
    private static void flatItem(ItemModelGenerators itemModels, Item item, String texture) {
        Identifier model =
                flatModel(itemModels, ModelLocationUtils.getModelLocation(item), texture);
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }

    /** The spawn eggs: flat items with the textures {@code item/spawn_egg/<item id>}. */
    private static void spawnEggItems(ItemModelGenerators itemModels) {
        for (ItemInit.SpawnEgg egg : ItemInit.SPAWN_EGGS) {
            String texture = "item/spawn_egg/" + egg.item().getId().getPath();
            flatItem(itemModels, egg.item().get(), texture);
        }
    }

    /**
     * The fossil item: a {@code select} on {@link FossilTextureProperty} with one case per piece and
     * quality ({@code <piece>_<quality>}), so a new piece or quality gets its case here. Each case
     * is the flat model {@code item/fossil/<piece>_<quality>} with the piece's overlay texture for
     * that quality. The fallback is the case that the property gives a fossil without a piece or a
     * quality (Tyrannosaurus skull, common). The model {@code item/fossil} is written as 1.20.1 had
     * it; no case uses it.
     */
    private static void fossilItem(ItemModelGenerators itemModels) {
        Item fossil = ItemInit.FOSSIL_ITEM.get();
        flatModel(itemModels, ModelLocationUtils.getModelLocation(fossil), "block/fossil_overlay/common/spine");
        List<SelectItemModel.SwitchCase<String>> cases = new ArrayList<>();
        for (FossilPiece piece : FossilPiece.values()) {
            for (Quality quality : Quality.values()) {
                String value = piece.getSerializedName() + "_" + quality.getName();
                Identifier model = flatModel(itemModels, ModelLocationUtils.getModelLocation(fossil, "/" + value),
                        piece.texturePath(quality));
                cases.add(ItemModelUtils.when(value, ItemModelUtils.plainModel(model)));
            }
        }
        String fallbackValue = FossilPiece.TYRANNOSAURUS_SKULL.getSerializedName() + "_" + Quality.COMMON.getName();
        Identifier fallback = ModelLocationUtils.getModelLocation(fossil, "/" + fallbackValue);
        itemModels.itemModelOutput.accept(fossil,
                ItemModelUtils.select(new FossilTextureProperty(), ItemModelUtils.plainModel(fallback), cases));
    }

    /**
     * The fresh bone item: a {@code select} on {@link FossilTextureProperty} with one case per
     * piece. A fresh bone has no quality, so the property gives {@code <piece>_common}. Each case
     * is the pristine fossil model of {@link #fossilItem}, whose art folder is {@code fresh}. The
     * fallback is the Tyrannosaurus skull, as for a fossil without a piece.
     */
    private static void freshBoneItem(ItemModelGenerators itemModels) {
        List<SelectItemModel.SwitchCase<String>> cases = new ArrayList<>();
        for (FossilPiece piece : FossilPiece.values()) {
            cases.add(ItemModelUtils.when(
                    piece.getSerializedName() + "_" + Quality.COMMON.getName(),
                    ItemModelUtils.plainModel(pristineFossilModel(piece))));
        }
        itemModels.itemModelOutput.accept(ItemInit.FRESH_BONE.get(),
                ItemModelUtils.select(new FossilTextureProperty(),
                        ItemModelUtils.plainModel(
                                pristineFossilModel(FossilPiece.TYRANNOSAURUS_SKULL)),
                        cases));
    }

    private static Identifier pristineFossilModel(FossilPiece piece) {
        return ModelLocationUtils.getModelLocation(ItemInit.FOSSIL_ITEM.get(),
                "/" + piece.getSerializedName() + "_" + Quality.PRISTINE.getName());
    }

    /**
     * The test tube item: a {@code select} on {@link TestTubeOverlayProperty}. An empty tube
     * ({@link TestTubeOverlayProperty#NONE}) shows {@code item/test_tube}. Each species of
     * {@link #overlaySpecies} shows the full tube with its overlay
     * ({@code item/test_tube/<species>}). Any other sample gets the fallback: the full tube without an overlay
     * ({@code item/test_tube/full}).
     */
    private static void testTubeItem(ItemModelGenerators itemModels) {
        Item testTube = ItemInit.TEST_TUBE_ITEM.get();
        Identifier empty = flatModel(itemModels, ModelLocationUtils.getModelLocation(testTube), "item/test_tube");
        Identifier full = flatModel(itemModels, ModelLocationUtils.getModelLocation(testTube, "/full"), "item/test_tube_full");
        List<SelectItemModel.SwitchCase<String>> cases = new ArrayList<>();
        cases.add(ItemModelUtils.when(TestTubeOverlayProperty.NONE, ItemModelUtils.plainModel(empty)));
        for (EntityType<?> species : overlaySpecies()) {
            String value = EntityType.getKey(species).getPath();
            Identifier model = ModelTemplates.TWO_LAYERED_ITEM.create(
                    ModelLocationUtils.getModelLocation(testTube, "/" + value),
                    TextureMapping.layered(texture("item/test_tube_full"), texture("item/dino_overlay/" + value)),
                    itemModels.modelOutput);
            cases.add(ItemModelUtils.when(value, ItemModelUtils.plainModel(model)));
        }
        itemModels.itemModelOutput.accept(testTube,
                ItemModelUtils.select(new TestTubeOverlayProperty(), ItemModelUtils.plainModel(full), cases));
    }

    /**
     * Returns the species with an icon for the test tube ({@code item/dino_overlay/<species>}) and
     * for the dinosaur-embryo syringe ({@code item/syringe_dino_overlay/<species>}). Add a species
     * here when its two icons are added, with its case in {@code items/syringe.json}.
     */
    private static List<EntityType<?>> overlaySpecies() {
        return List.of(
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.TRICERATOPS.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.BRACHIOSAURUS.get());
    }

    /**
     * Writes the models selected by {@code items/syringe.json}: the flat looks, and the
     * dinosaur-embryo syringe with the icon of each species that has one. The definition and the
     * full-bright fill model are hand-written in the main resources.
     */
    private static void syringeItem(ItemModelGenerators itemModels) {
        Item syringe = ItemInit.SYRINGE.get();
        flatModel(itemModels, ModelLocationUtils.getModelLocation(syringe), "item/syringe");
        flatModel(itemModels, ModelLocationUtils.getModelLocation(syringe, "_dna"),
                "item/syringe_blood");
        flatModel(itemModels, ModelLocationUtils.getModelLocation(syringe, "_embryo"),
                "item/syringe_embryo");
        for (String fill : List.of("blue", "yellow", "glow")) {
            flatModel(itemModels, ModelLocationUtils.getModelLocation(syringe, "_dna_" + fill),
                    "item/syringe_blood_" + fill);
        }
        flatModel(itemModels, ModelLocationUtils.getModelLocation(syringe, "_dino_embryo"),
                "item/syringe_dino_embryo");
        for (EntityType<?> species : overlaySpecies()) {
            String path = EntityType.getKey(species).getPath();
            ModelTemplates.TWO_LAYERED_ITEM.create(
                    ModelLocationUtils.getModelLocation(syringe, "_dino_embryo/" + path),
                    TextureMapping.layered(texture("item/syringe_dino_embryo"),
                            texture("item/syringe_dino_overlay/" + path)),
                    itemModels.modelOutput);
        }
    }

    /** Shares unrotated hosts and independently rotated overlays across the fossil ores. */
    private static void fossilOres(BlockModelGenerators blocks, ItemModelGenerators items) {
        var hosts = new EnumMap<FossilBase, MultiVariant>(FossilBase.class);
        for (FossilBase base : FossilBase.values()) {
            var host = FOSSIL_HOST.create(Constants.modLoc("block/fossil_host/" + base.getName()),
                    new TextureMapping().put(STONE, TextureMapping.getBlockTexture(base.getBlock())),
                    blocks.modelOutput);
            hosts.put(base, BlockModelGenerators.plainVariant(host));
        }
        for (FossilPiece piece : FossilPiece.values()) {
            for (Quality quality : Quality.values()) {
                for (int level : ModFossilOverlayProvider.OPACITY_LEVELS) {
                    var overlay = overlayModel(piece, quality, level);
                    FOSSIL_OVERLAY.create(overlay, new TextureMapping()
                            .put(OVERLAY, new Material(overlay)), blocks.modelOutput);
                }
                for (FossilBase base : FossilBase.values()) {
                    var textures = new TextureMapping()
                            .put(STONE, TextureMapping.getBlockTexture(base.getBlock()))
                            .put(OVERLAY, new Material(overlayModel(piece, quality,
                                    ModFossilOverlayProvider.FULL_OPACITY)));
                    FOSSIL_BASE.create(fossilItemModel(base, piece, quality), textures,
                            blocks.modelOutput);
                }
            }
        }
        for (FossilBlock ore : FossilBlocks.fossilOres()) {
            var multipart = MultiPartGenerator.multiPart(ore).with(hosts.get(ore.base()));
            for (FossilPiece piece : ore.piece().getPossibleValues()) {
                for (Quality quality : Quality.values()) {
                    multipart.with(new ConditionBuilder().term(ore.piece(), piece)
                            .term(FossilBlock.QUALITY, quality), fossilVariants(piece, quality));
                }
            }
            blocks.blockStateOutput.accept(multipart);
            items.itemModelOutput.accept(ore.asItem(), fossilOreItem(ore));
        }
    }

    private static Identifier overlayModel(FossilPiece piece, Quality quality, int level) {
        return Constants.modLoc(ModFossilOverlayProvider.texturePath(piece, quality, level));
    }

    private static MultiVariant fossilVariants(FossilPiece piece, Quality quality) {
        var variants = WeightedList.<Variant>builder();
        for (int level : ModFossilOverlayProvider.OPACITY_LEVELS) {
            var model = new Variant(overlayModel(piece, quality, level));
            for (Quadrant x : List.of(Quadrant.R0, Quadrant.R90)) {
                for (Quadrant y : Quadrant.values()) {
                    variants.add(model.withXRot(x).withYRot(y), 1);
                }
            }
        }
        return new MultiVariant(variants.build());
    }

    private static ItemModel.Unbaked fossilOreItem(FossilBlock ore) {
        var state = ore.defaultBlockState();
        var fallback = ItemModelUtils.plainModel(fossilItemModel(ore.base(),
                state.getValue(ore.piece()), state.getValue(FossilBlock.QUALITY)));
        var pieces = new EnumMap<FossilPiece, ItemModel.Unbaked>(FossilPiece.class);
        for (FossilPiece piece : ore.piece().getPossibleValues()) {
            var qualities = new EnumMap<Quality, ItemModel.Unbaked>(Quality.class);
            for (Quality quality : Quality.values()) {
                qualities.put(quality, ItemModelUtils.plainModel(
                        fossilItemModel(ore.base(), piece, quality)));
            }
            pieces.put(piece, ItemModelUtils.selectBlockItemProperty(
                    FossilBlock.QUALITY, fallback, qualities));
        }
        return ItemModelUtils.selectBlockItemProperty(ore.piece(), fallback, pieces);
    }

    private static Identifier fossilItemModel(FossilBase base, FossilPiece piece, Quality quality) {
        return Constants.modLoc("block/" + base.getName() + "_" + piece.getSerializedName()
                + "_" + quality.artFolder());
    }

    private static void creativeGenerator(BlockModelGenerators blockModels) {
        Block block = BlockInit.CREATIVE_GENERATOR.get();
        Material bottom = texture("block/coal_generator_bottom");
        Material front = texture("block/coal_generator_front");
        TextureMapping textures = new TextureMapping()
                .put(TextureSlot.DOWN, bottom)
                .put(TextureSlot.UP, texture("block/coal_generator_top"))
                .put(TextureSlot.NORTH, front)
                .put(TextureSlot.EAST, texture("block/coal_generator_left"))
                .put(TextureSlot.SOUTH, bottom)
                .put(TextureSlot.WEST, texture("block/coal_generator_right"))
                .put(TextureSlot.PARTICLE, front);
        Identifier model = ModelTemplates.CUBE.create(block, textures, blockModels.modelOutput);
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block,
                BlockModelGenerators.plainVariant(model)));
    }

    /** Only a painted frame carries the mask, with or without a fire. */
    private static void basicGenerator(
            BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
        Block block = BlockInit.BASIC_GENERATOR.get();
        Identifier dyeable = ModelLocationUtils.getModelLocation(block, "_dyeable");
        MultiVariant plain =
                BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(block));
        MultiVariant painted = BlockModelGenerators.plainVariant(dyeable);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(block).with(
                PropertyDispatch.initial(GeneratorBlock.FACING, GeneratorBlock.LIT,
                        GeneratorBlock.DYED).generate((facing, lit, dyed) ->
                        (dyed ? painted : plain).with(switch (facing) {
                            case EAST -> BlockModelGenerators.Y_ROT_90;
                            case SOUTH -> BlockModelGenerators.Y_ROT_180;
                            case WEST -> BlockModelGenerators.Y_ROT_270;
                            default -> BlockModelGenerators.NOP;
                        }))));
        dyedItem(itemModels, block.asItem(), DataComponentInit.BODY_DYE.get(),
                ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(block)),
                tint -> ItemModelUtils.tintedModel(dyeable, tint));
    }

    /**
     * The Power Cable's placeholder look (F1.11 Task 17): a core cube and an arm cube from the
     * core to the north face, both {@value ConduitBlock#THICKNESS_PIXELS} px across like the
     * block's shape, on the tier's vanilla block texture. The block state shows the core always
     * and the arm, turned in quarter turns, for each connected side, as vanilla's chorus plant
     * does. The item is the core with a north and a south arm, so it reads as a cable.
     *
     * <p>Toward a Basic Generator an extension, turned like the arm, runs the arm on past the
     * block face until it meets the generator (D555): {@link #GENERATOR_REACH} on the four sides,
     * {@link #GENERATOR_REACH_UP} up and {@link #GENERATOR_REACH_DOWN} down.
     */
    private static void powerConduit(
            BlockModelGenerators blockModels, ItemModelGenerators itemModels,
            Block block, String texture) {
        JsonObject northArm = conduitCube(0.0F, CONDUIT_LOW, EnumSet.of(Direction.SOUTH));
        JsonObject southArm = conduitCube(CONDUIT_HIGH, BLOCK_PIXELS, EnumSet.of(Direction.NORTH));

        Identifier core = ModelLocationUtils.getModelLocation(block, "_core");
        Identifier arm = ModelLocationUtils.getModelLocation(block, "_arm");
        Identifier extension = ModelLocationUtils.getModelLocation(block, "_arm_extension");
        blockModels.modelOutput.accept(core, conduitModel(texture, null,
                List.of(conduitCube(CONDUIT_LOW, CONDUIT_HIGH, EnumSet.noneOf(Direction.class)))));
        blockModels.modelOutput.accept(arm, conduitModel(texture, null, List.of(northArm)));
        Identifier extensionUp = ModelLocationUtils.getModelLocation(block, "_arm_extension_up");
        Identifier extensionDown =
                ModelLocationUtils.getModelLocation(block, "_arm_extension_down");
        blockModels.modelOutput.accept(extension, conduitModel(texture, null,
                List.of(conduitCube(-GENERATOR_REACH, 0.0F, EnumSet.of(Direction.SOUTH)))));
        blockModels.modelOutput.accept(extensionUp, conduitModel(texture, null,
                List.of(conduitCube(-GENERATOR_REACH_UP, 0.0F, EnumSet.of(Direction.SOUTH)))));
        blockModels.modelOutput.accept(extensionDown, conduitModel(texture, null,
                List.of(conduitCube(-GENERATOR_REACH_DOWN, 0.0F, EnumSet.of(Direction.SOUTH)))));

        MultiVariant arms = BlockModelGenerators.plainVariant(arm);
        MultiVariant lockedArms = arms.with(BlockModelGenerators.UV_LOCK);
        MultiVariant extensions = BlockModelGenerators.plainVariant(extension);
        MultiVariant lockedExtensions = extensions.with(BlockModelGenerators.UV_LOCK);
        blockModels.blockStateOutput.accept(MultiPartGenerator.multiPart(block)
                .with(BlockModelGenerators.plainVariant(core))
                .with(new ConditionBuilder().term(PipeBlock.NORTH, true), arms)
                .with(new ConditionBuilder().term(PipeBlock.EAST, true),
                        lockedArms.with(BlockModelGenerators.Y_ROT_90))
                .with(new ConditionBuilder().term(PipeBlock.SOUTH, true),
                        lockedArms.with(BlockModelGenerators.Y_ROT_180))
                .with(new ConditionBuilder().term(PipeBlock.WEST, true),
                        lockedArms.with(BlockModelGenerators.Y_ROT_270))
                .with(new ConditionBuilder().term(PipeBlock.UP, true),
                        lockedArms.with(BlockModelGenerators.X_ROT_270))
                .with(new ConditionBuilder().term(PipeBlock.DOWN, true),
                        lockedArms.with(BlockModelGenerators.X_ROT_90))
                .with(new ConditionBuilder().term(ConduitBlock.GENERATOR_NORTH, true), extensions)
                .with(new ConditionBuilder().term(ConduitBlock.GENERATOR_EAST, true),
                        lockedExtensions.with(BlockModelGenerators.Y_ROT_90))
                .with(new ConditionBuilder().term(ConduitBlock.GENERATOR_SOUTH, true),
                        lockedExtensions.with(BlockModelGenerators.Y_ROT_180))
                .with(new ConditionBuilder().term(ConduitBlock.GENERATOR_WEST, true),
                        lockedExtensions.with(BlockModelGenerators.Y_ROT_270))
                .with(new ConditionBuilder().term(ConduitBlock.GENERATOR_UP, true),
                        BlockModelGenerators.plainVariant(extensionUp)
                                .with(BlockModelGenerators.UV_LOCK)
                                .with(BlockModelGenerators.X_ROT_270))
                .with(new ConditionBuilder().term(ConduitBlock.GENERATOR_DOWN, true),
                        BlockModelGenerators.plainVariant(extensionDown)
                                .with(BlockModelGenerators.UV_LOCK)
                                .with(BlockModelGenerators.X_ROT_90)));

        Item item = block.asItem();
        Identifier itemModel = ModelLocationUtils.getModelLocation(item);
        JsonObject itemCore = conduitCube(CONDUIT_LOW, CONDUIT_HIGH,
                EnumSet.of(Direction.NORTH, Direction.SOUTH));
        itemModels.modelOutput.accept(itemModel, conduitModel(texture, "minecraft:block/block",
                List.of(itemCore, northArm, southArm)));
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(itemModel));
    }

    /**
     * A conduit model on the tier's texture with these cubes.
     *
     * @param parent the parent model, or null for none
     */
    private static ModelInstance conduitModel(
            String texture, @Nullable String parent, List<JsonObject> cubes) {
        JsonObject model = new JsonObject();
        if (parent != null) {
            model.addProperty("parent", parent);
        }
        JsonObject textures = new JsonObject();
        // Keep the original face reference (#copper) so the copper models stay unchanged.
        textures.addProperty("copper", texture);
        textures.addProperty("particle", texture);
        model.add("textures", textures);
        JsonArray elements = new JsonArray();
        cubes.forEach(elements::add);
        model.add("elements", elements);
        return () -> model;
    }

    /**
     * One conduit cube: the 4 px cross-section from {@code minZ} to {@code maxZ}. Each face gets
     * the part of the texture that matches its size, so the texture is not squeezed; a face on the
     * block's edge is culled by a full neighbour. A cube north of the block ({@code maxZ} at most
     * 0) takes the part of the texture that the next block north would show, as the texture
     * repeats per block, so its UVs stay on the texture.
     *
     * @param hiddenFaces the faces that another cube of the conduit always covers; left out
     */
    private static JsonObject conduitCube(float minZ, float maxZ, Set<Direction> hiddenFaces) {
        float[] from = {CONDUIT_LOW, CONDUIT_LOW, minZ};
        float[] to = {CONDUIT_HIGH, CONDUIT_HIGH, maxZ};
        float uvShift = maxZ <= 0.0F ? BLOCK_PIXELS : 0.0F;
        float[] uvFrom = {from[0], from[1], minZ + uvShift};
        float[] uvTo = {to[0], to[1], maxZ + uvShift};
        JsonObject faces = new JsonObject();
        for (Direction side : Direction.values()) {
            if (hiddenFaces.contains(side)) {
                continue;
            }
            JsonObject face = new JsonObject();
            face.add("uv", numbers(faceUv(side, uvFrom, uvTo)));
            face.addProperty("texture", "#copper");
            boolean onEdge = (side == Direction.NORTH && minZ == 0.0F)
                    || (side == Direction.SOUTH && maxZ == BLOCK_PIXELS);
            if (onEdge) {
                face.addProperty("cullface", side.getSerializedName());
            }
            faces.add(side.getSerializedName(), face);
        }
        JsonObject cube = new JsonObject();
        cube.add("from", numbers(from));
        cube.add("to", numbers(to));
        cube.add("faces", faces);
        return cube;
    }

    /**
     * The vanilla default UV of a face of the cube from {@code from} to {@code to}: the part of the
     * texture that the face covers when seen from outside.
     */
    private static float[] faceUv(Direction side, float[] from, float[] to) {
        float top = BLOCK_PIXELS - to[1];
        float bottom = BLOCK_PIXELS - from[1];
        return switch (side) {
            case NORTH -> new float[] {BLOCK_PIXELS - to[0], top, BLOCK_PIXELS - from[0], bottom};
            case SOUTH -> new float[] {from[0], top, to[0], bottom};
            case EAST -> new float[] {BLOCK_PIXELS - to[2], top, BLOCK_PIXELS - from[2], bottom};
            case WEST -> new float[] {from[2], top, to[2], bottom};
            case UP -> new float[] {from[0], from[2], to[0], to[2]};
            case DOWN -> new float[] {from[0], BLOCK_PIXELS - to[2], to[0], BLOCK_PIXELS - from[2]};
        };
    }

    private static JsonArray numbers(float[] values) {
        JsonArray array = new JsonArray();
        for (float value : values) {
            array.add(value);
        }
        return array;
    }

    /** The host stone with the amber overlay on top. */
    private static void amberBlock(BlockModelGenerators blockModels, Block base, Block block) {
        TextureMapping textures = new TextureMapping()
                .put(STONE, TextureMapping.getBlockTexture(base))
                .copyForced(STONE, TextureSlot.PARTICLE)
                .put(OVERLAY, new Material(Constants.modLoc(
                        "block/fossil_overlay/amber/amber_ore_layer")));
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block,
                BlockModelGenerators.plainVariant(FOSSIL_BASE.create(block, textures, blockModels.modelOutput))));
    }

    private static void eggPrinterItems(ItemModelGenerators items) {
        var machine = BlockInit.EGG_PRINTER;
        Item base = machine.partItems().get(EggPrinterMachine.BASE).get();
        Item body = machine.partItems().get(EggPrinterMachine.BODY).get();
        dyedCuboidItem(items, base, DataComponentInit.BODY_DYE.get());
        paintAndGlassItem(items, body);
        for (var part : machine.partItems()) {
            if (part.get() != base && part.get() != body) {
                existingItemModel(items, part.get());
            }
        }
        Identifier model = flatModel(items, Constants.modLoc("item/egg_printer"), "item/egg_printer");
        for (Item item : List.of(machine.assembledItem().get(), machine.maxUpgradedItem().get())) {
            items.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
        }
    }

    /**
     * The Incubator's items: the nest, the lid, the arm base and the arm are flat items with their
     * own textures ({@code item/incubator_<part>}). The base and the creative pair share the
     * texture {@code item/incubator}, which shows the base. The nest and the arm have no paint.
     */
    private static void incubatorItems(ItemModelGenerators items) {
        MachineRegistration<?> incubator = BlockInit.INCUBATOR;
        Item base = incubator.partItems().get(IncubatorMachine.BASE).get();
        Item lid = incubator.partItems().get(IncubatorMachine.LID).get();
        for (int part : new int[] {IncubatorMachine.NEST, IncubatorMachine.ARM}) {
            items.generateFlatItem(incubator.partItems().get(part).get(),
                    ModelTemplates.FLAT_ITEM);
        }
        paintedFlatItem(items, incubator.partItems().get(IncubatorMachine.ARM_BASE).get());
        Identifier lidModel = flatModel(items, ModelLocationUtils.getModelLocation(lid),
                "item/incubator_lid");
        for (String layer : List.of("_dye", "_glass")) {
            Material mask = new Material(lidModel.withSuffix(layer + "_mask"), true);
            ModelTemplates.FLAT_ITEM.create(lidModel.withSuffix(layer),
                    TextureMapping.layer0(mask), items.modelOutput);
        }
        paintAndGlassItem(items, lid);
        Identifier model = Constants.modLoc("item/" + IncubatorMachine.NAME);
        dyedFlatItem(items, base, DataComponentInit.BODY_DYE.get(), model, new Material(model));
        for (Item item : List.of(incubator.assembledItem().get(),
                incubator.maxUpgradedItem().get())) {
            items.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
        }
    }

    /** Both blocks of a machine that only its renderer draws show nothing but break particles. */
    private static void particleOnlyMachine(
            BlockModelGenerators blocks, MachineRegistration<?> machine) {
        Block master = machine.block().get();
        particleOnlyBlock(blocks, master, MACHINE_PARTICLE);
        blocks.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(
                machine.partBlock().get(),
                BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(master))));
    }

    private static void processor(BlockModelGenerators blocks, ItemModelGenerators items) {
        var machine = BlockInit.PROCESSOR_MACHINE;
        particleOnlyMachine(blocks, machine);
        for (int part : new int[] {ProcessorMachine.BASE, ProcessorMachine.BODY,
            ProcessorMachine.LID}) {
            dyedCuboidItem(items, machine.partItems().get(part).get(),
                    DataComponentInit.BODY_DYE.get());
        }
        processorTanksItem(items, machine.partItems().get(ProcessorMachine.TANKS).get());
        existingItemModel(items, machine.assembledItem().get());
        existingItemModel(items, machine.maxUpgradedItem().get());
    }

    private static void existingItemModel(ItemModelGenerators items, Item item) {
        items.itemModelOutput.accept(item, ItemModelUtils.plainModel(
                ModelLocationUtils.getModelLocation(item)));
    }

    /**
     * The Processor Tanks item (D550): in a slot (display context {@code gui}) the flat sprite
     * {@code item/processor_tanks} through the model {@code item/processor_tanks_gui}; everywhere
     * else (in hand, on the ground, in an item frame) its 3D model {@code item/processor_tanks}.
     */
    private static void processorTanksItem(ItemModelGenerators items, Item tanks) {
        Identifier icon = flatModel(items, ModelLocationUtils.getModelLocation(tanks, "_gui"),
                "item/processor_tanks");
        items.itemModelOutput.accept(tanks, ItemModelUtils.select(new DisplayContext(),
                ItemModelUtils.plainModel(ModelLocationUtils.getModelLocation(tanks)),
                ItemModelUtils.when(ItemDisplayContext.GUI, ItemModelUtils.plainModel(icon))));
    }

    /** One block state for every state, pointing at a model with only a particle texture. */
    private static void particleOnlyBlock(BlockModelGenerators blockModels, Block block,
            Identifier particleTexture) {
        TextureMapping textures = TextureMapping.particle(new Material(particleTexture));
        blockModels.blockStateOutput.accept(BlockModelGenerators.createSimpleBlock(block,
                BlockModelGenerators.plainVariant(PARTICLE_ONLY.create(block, textures, blockModels.modelOutput))));
    }

    /** The item model {@code item/<item id>} with only a parent, and the definition that uses it. */
    private static void parentItem(ItemModelGenerators itemModels, Item item, Identifier parent) {
        Identifier model = ModelLocationUtils.getModelLocation(item);
        itemModels.modelOutput.accept(model, new DelegatedModel(parent));
        itemModels.itemModelOutput.accept(item, ItemModelUtils.plainModel(model));
    }

    /** A flat item model ({@code item/generated}) with one texture of this mod, without an item definition. */
    private static Identifier flatModel(ItemModelGenerators itemModels, Identifier model, String texture) {
        return ModelTemplates.FLAT_ITEM.create(model, TextureMapping.layer0(texture(texture)), itemModels.modelOutput);
    }

    /** The texture of this mod at this path, for example {@code item/test_tube}. */
    private static Material texture(String path) {
        return new Material(Constants.modLoc(path));
    }
}
