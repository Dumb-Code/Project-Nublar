package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import java.util.List;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.api.dinosaur.SkinSets;
import net.dumbcode.projectnublar.api.dinosaur.SpawnEggChoice;
import net.dumbcode.projectnublar.block.AdvancedGeneratorParts;
import net.dumbcode.projectnublar.item.AmberItem;
import net.dumbcode.projectnublar.item.ComputerChipItem;
import net.dumbcode.projectnublar.item.DebugStick;
import net.dumbcode.projectnublar.item.DinosaurSpawnEggItem;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.item.FilterItem;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.item.GeneratorPartItem;
import net.dumbcode.projectnublar.item.IncubatedEggItem;
import net.dumbcode.projectnublar.item.RemainsItem;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.item.TankItem;
import net.dumbcode.projectnublar.item.TestTubeItem;
import net.dumbcode.projectnublar.item.UnincubatedEggItem;
import net.dumbcode.projectnublar.item.pouch.FossilPouchItem;
import net.dumbcode.projectnublar.machine.TieredUpgradeItem;
import net.dumbcode.projectnublar.machine.UpgradeKind;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.Item;

/**
 * Registers every mod item.
 *
 * <p>The registered id strings are registry contracts and must never change.
 */
public class ItemInit {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Constants.MODID, Registries.ITEM);

    public static final DeferredSupplier<Item> FOSSIL_ITEM =
            ITEMS.register("fossil", () -> new FossilItem(getItemProperties("fossil")));
    public static final DeferredSupplier<Item> FRESH_BONE =
            ITEMS.register("fresh_bone",
                    () -> new RemainsItem(getItemProperties("fresh_bone").component(
                            DataComponents.TOOLTIP_STYLE, TooltipFamily.FOSSILS.styleId())));
    public static final DeferredSupplier<Item> FOSSIL_POUCH =
            ITEMS.register("fossil_pouch",
                    () -> new FossilPouchItem(getItemProperties("fossil_pouch")));
    public static final DeferredSupplier<Item> AMBER_ITEM =
            ITEMS.register("amber", () -> new AmberItem(getItemProperties("amber")));

    public static final DeferredSupplier<Item> ADVANCED_GENERATOR_CHASSIS =
            generatorPart("advanced_generator_chassis", AdvancedGeneratorParts.CHASSIS);
    public static final DeferredSupplier<Item> ADVANCED_GENERATOR_HOUSING =
            generatorPart("advanced_generator_housing", AdvancedGeneratorParts.HOUSING);
    public static final DeferredSupplier<Item> ADVANCED_GENERATOR_POWER_RACK =
            generatorPart("advanced_generator_power_rack", AdvancedGeneratorParts.POWER_RACK);
    public static final DeferredSupplier<Item> ADVANCED_GENERATOR_BREAKER_UNIT =
            generatorPart("advanced_generator_breaker_unit", AdvancedGeneratorParts.BREAKER_UNIT);
    public static final DeferredSupplier<Item> ADVANCED_GENERATOR_CONTROL_CONSOLE =
            generatorPart("advanced_generator_control_console",
                    AdvancedGeneratorParts.CONTROL_CONSOLE);

    /** The five items in the bit order of the generator block state. */
    public static final List<DeferredSupplier<Item>> ADVANCED_GENERATOR_PARTS = List.of(
            ADVANCED_GENERATOR_CHASSIS, ADVANCED_GENERATOR_HOUSING, ADVANCED_GENERATOR_POWER_RACK,
            ADVANCED_GENERATOR_BREAKER_UNIT, ADVANCED_GENERATOR_CONTROL_CONSOLE);

    public static final DeferredSupplier<Item> DEV_STICK =
            ITEMS.register("dev_stick", () -> new DebugStick(getItemProperties("dev_stick")));

    public static final DeferredSupplier<Item> TEST_TUBE_ITEM =
            ITEMS.register("test_tube", () -> new TestTubeItem(getItemProperties("test_tube")));

    // Each filter tier selects its configured boost and durability.
    public static final DeferredSupplier<Item> IRON_FILTER =
            ITEMS.register("iron_filter",
                    () -> new FilterItem(getItemProperties("iron_filter").durability(150), 1));
    public static final DeferredSupplier<Item> GOLD_FILTER =
            ITEMS.register("gold_filter",
                    () -> new FilterItem(getItemProperties("gold_filter").durability(250), 2));
    public static final DeferredSupplier<Item> DIAMOND_FILTER =
            ITEMS.register("diamond_filter",
                    () -> new FilterItem(getItemProperties("diamond_filter").durability(500), 3));
    public static final DeferredSupplier<Item> DEV_FILTER =
            ITEMS.register("dev_filter", () -> new FilterItem(getItemProperties("dev_filter"), 3));

    // Tank upgrades: (tier, incPlant; -1 = unlimited).
    public static final DeferredSupplier<Item> IRON_TANK_UPGRADE =
            ITEMS.register("iron_tank_upgrade",
                    () -> new TankItem(getItemProperties("iron_tank_upgrade"), 1, 128));
    public static final DeferredSupplier<Item> GOLD_TANK_UPGRADE =
            ITEMS.register("gold_tank_upgrade",
                    () -> new TankItem(getItemProperties("gold_tank_upgrade"), 2, 192));
    public static final DeferredSupplier<Item> DIAMOND_TANK_UPGRADE =
            ITEMS.register("diamond_tank_upgrade",
                    () -> new TankItem(getItemProperties("diamond_tank_upgrade"), 3, -1));

    // Computer chips: maxSynthTime and maxPrintTime in ticks. Synthesis takes
    // 7, 4 and 2 minutes with the iron, gold and diamond chip (D139).
    public static final DeferredSupplier<Item> IRON_COMPUTER_CHIP =
            ITEMS.register("iron_computer_chip", () -> new ComputerChipItem(
                    getItemProperties("iron_computer_chip"), 1, 7 * 20 * 60, 8 * 20 * 60));
    public static final DeferredSupplier<Item> GOLD_COMPUTER_CHIP =
            ITEMS.register("gold_computer_chip", () -> new ComputerChipItem(
                    getItemProperties("gold_computer_chip"), 2, 4 * 60 * 20, 6 * 20 * 60));
    public static final DeferredSupplier<Item> DIAMOND_COMPUTER_CHIP =
            ITEMS.register("diamond_computer_chip", () -> new ComputerChipItem(
                    getItemProperties("diamond_computer_chip"), 3, 2 * 20 * 60, 4 * 20 * 60));
    public static final DeferredSupplier<Item> DEV_COMPUTER_CHIP =
            ITEMS.register("dev_computer_chip",
                    () -> new ComputerChipItem(getItemProperties("dev_computer_chip"), 3, 10, 10));

    // Disk storage: processing time in ticks.
    public static final DeferredSupplier<Item> HARD_DRIVE =
            ITEMS.register("hard_drive", () -> new DiskStorageItem(getItemProperties("hard_drive"), 10 * 20));
    public static final DeferredSupplier<Item> SSD =
            ITEMS.register("ssd", () -> new DiskStorageItem(getItemProperties("ssd"), 5 * 20));
    public static final DeferredSupplier<Item> DEV_SSD =
            ITEMS.register("dev_ssd", () -> new DiskStorageItem(getItemProperties("dev_ssd"), 10));

    public static final DeferredSupplier<Item> SYRINGE =
            ITEMS.register("syringe", () -> new SyringeItem(getItemProperties("syringe")));

    public static final DeferredSupplier<Item> CRACKED_ARTIFICIAL_EGG =
            ITEMS.register("cracked_artificial_egg",
                    () -> new Item(getItemProperties("cracked_artificial_egg")));
    public static final DeferredSupplier<Item> UNINCUBATED_EGG =
            ITEMS.register("unincubated_egg", () -> new UnincubatedEggItem(getItemProperties("unincubated_egg")));

    // Incubator containers: each tier's plant matter limit is a server config value.
    public static final DeferredSupplier<Item> SMALL_CONTAINER_UPGRADE =
            ITEMS.register("small_container_upgrade", () -> new TieredUpgradeItem(
                    getItemProperties("small_container_upgrade"), UpgradeKind.CONTAINER, 1));
    public static final DeferredSupplier<Item> LARGE_CONTAINER_UPGRADE =
            ITEMS.register("large_container_upgrade", () -> new TieredUpgradeItem(
                    getItemProperties("large_container_upgrade"), UpgradeKind.CONTAINER, 2));

    // Incubator bulbs: each tier's time, light and power are config values. The dev bulb has the
    // hot bulb's tier and its own short time (IncubateTask).
    public static final DeferredSupplier<Item> WARM_BULB =
            ITEMS.register("warm_bulb", () -> new TieredUpgradeItem(
                    getItemProperties("warm_bulb"), UpgradeKind.BULB, 1));
    public static final DeferredSupplier<Item> WARMER_BULB =
            ITEMS.register("warmer_bulb", () -> new TieredUpgradeItem(
                    getItemProperties("warmer_bulb"), UpgradeKind.BULB, 2));
    public static final DeferredSupplier<Item> HOT_BULB =
            ITEMS.register("hot_bulb", () -> new TieredUpgradeItem(
                    getItemProperties("hot_bulb"), UpgradeKind.BULB, 3));
    public static final DeferredSupplier<Item> DEV_BULB =
            ITEMS.register("dev_bulb", () -> new TieredUpgradeItem(
                    getItemProperties("dev_bulb"), UpgradeKind.BULB, 3));

    public static final DeferredSupplier<Item> INCUBATED_EGG =
            ITEMS.register("incubated_egg", () -> new IncubatedEggItem(getItemProperties("incubated_egg")));
    public static final DeferredSupplier<Item> LEVELING_SENSOR =
            ITEMS.register("leveling_sensor", () -> new TieredUpgradeItem(
                    getItemProperties("leveling_sensor"), UpgradeKind.LEVELING_SENSOR, 1));
    public static final DeferredSupplier<Item> WIRE_SPOOL =
            ITEMS.register("wire_spool", () -> new Item(getItemProperties("wire_spool")));

    /**
     * Tier 4 tank upgrade (T5). By default the Processor holds 12,000 mB of water with it (D816),
     * and the Sequencer 3,000 mB of water and 48 of each matter (F1.6).
     */
    public static final DeferredSupplier<Item> NETHERITE_TANK_UPGRADE =
            ITEMS.register("netherite_tank_upgrade", () -> new TankItem(
                    getItemProperties("netherite_tank_upgrade"), 4, -1));

    /** The raw and cooked meat of each dinosaur, in the order of {@link EntityInit#DINOSAURS}. */
    public static final List<Meat> MEATS = EntityInit.DINOSAURS.stream()
            .map(species -> registerMeat(species.getId()))
            .toList();

    /**
     * The two meat items of one dinosaur species.
     *
     * @param species the entity type id of the dinosaur
     * @param raw the raw meat, which feeds as raw beef does
     * @param cooked the cooked meat, which feeds as steak does
     */
    public record Meat(
            Identifier species, DeferredSupplier<Item> raw, DeferredSupplier<Item> cooked) {}

    private static Meat registerMeat(Identifier species) {
        return new Meat(species,
                registerFood(species.getPath() + "_raw_meat", Foods.BEEF),
                registerFood(species.getPath() + "_cooked_meat", Foods.COOKED_BEEF));
    }

    /** Registers a meat with the tooltip style of the other dinosaur remains. */
    private static DeferredSupplier<Item> registerFood(String name, FoodProperties food) {
        return ITEMS.register(name, () -> new Item(getItemProperties(name).food(food).component(
                DataComponents.TOOLTIP_STYLE, TooltipFamily.FOSSILS.styleId())));
    }

    /**
     * The spawn eggs, one for each species and look, in the order of the Eggs tab. The looks
     * after the first are the entries of {@code look.variants} in the file of the species.
     */
    public static final List<SpawnEgg> SPAWN_EGGS = List.of(
            registerSpawnEgg(EntityInit.TYRANNOSAURUS_REX, SkinSets.BASE),
            registerSpawnEgg(EntityInit.VELOCIRAPTOR, SkinSets.BASE),
            registerSpawnEgg(EntityInit.VELOCIRAPTOR, "sorna"),
            registerSpawnEgg(EntityInit.DILOPHOSAURUS, SkinSets.BASE),
            registerSpawnEgg(EntityInit.DILOPHOSAURUS, "jptg"),
            registerSpawnEgg(EntityInit.TRICERATOPS, SkinSets.BASE),
            registerSpawnEgg(EntityInit.TRICERATOPS, "sorna"),
            registerSpawnEgg(EntityInit.BRACHIOSAURUS, SkinSets.BASE),
            registerSpawnEgg(EntityInit.BRACHIOSAURUS, "sorna"),
            registerSpawnEgg(EntityInit.GALLIMIMUS, SkinSets.BASE),
            registerSpawnEgg(EntityInit.GALLIMIMUS, "jw"),
            registerSpawnEgg(EntityInit.PARASAUROLOPHUS, SkinSets.BASE),
            registerSpawnEgg(EntityInit.PARASAUROLOPHUS, "tlw"),
            registerSpawnEgg(EntityInit.PARASAUROLOPHUS, "jp3"),
            registerSpawnEgg(EntityInit.PARASAUROLOPHUS, "jw"));

    /**
     * The spawn egg of one look of a species.
     *
     * @param species the entity type id of the dinosaur
     * @param lookSet the id of the skin set, {@link SkinSets#BASE} for the first look
     * @param item the spawn egg
     */
    public record SpawnEgg(Identifier species, String lookSet, DeferredSupplier<Item> item) {}

    private static SpawnEgg registerSpawnEgg(
            DeferredSupplier<? extends EntityType<?>> species, String lookSet) {
        String look = lookSet.equals(SkinSets.BASE) ? "" : "_" + lookSet;
        String name = species.getId().getPath() + look + "_spawn_egg";
        return new SpawnEgg(species.getId(), lookSet, ITEMS.register(name,
                () -> new DinosaurSpawnEggItem(getItemProperties(name).spawnEgg(species.get())
                        .component(DataComponentInit.SPAWN_EGG.get(),
                                new SpawnEggChoice(lookSet, false))
                        .component(DataComponents.TOOLTIP_STYLE, TooltipFamily.EGGS.styleId()))));
    }

    /**
     * Returns the spawn egg of an animal. A look with no egg of its own, such as one that a data
     * pack adds, gives the egg of the first look.
     *
     * @param species the species of the animal
     * @param lookSet the id of the skin set that it wears
     * @return the item; empty for a species with no spawn egg
     */
    public static Optional<Item> spawnEggOf(EntityType<?> species, String lookSet) {
        Identifier id = EntityType.getKey(species);
        return findSpawnEgg(id, lookSet).or(() -> findSpawnEgg(id, SkinSets.BASE));
    }

    private static Optional<Item> findSpawnEgg(Identifier species, String lookSet) {
        return SPAWN_EGGS.stream()
                .filter(egg -> egg.species().equals(species) && egg.lookSet().equals(lookSet))
                .findFirst()
                .map(egg -> egg.item().get());
    }

    /** Registers a plain item that stacks to one. */
    public static DeferredSupplier<Item> registerSingleItem(String name) {
        return ITEMS.register(name, () -> new Item(getItemProperties(name).stacksTo(1)));
    }

    /** The registry key of the mod item {@code name}; item properties must carry it on 26.2. */
    public static ResourceKey<Item> itemKey(String name) {
        return ResourceKey.create(Registries.ITEM, Constants.modLoc(name));
    }

    /**
     * Returns fresh properties with the item's registry key and, if {@code name} maps to a
     * family, that family's default tooltip style. An Incubator bulb or container also gets the
     * tooltip line that says what it does. Pass the name the item is registered under
     * because the key sets the item's name and model on 26.2.
     */
    public static Item.Properties getItemProperties(String name) {
        Item.Properties properties = new Item.Properties().setId(itemKey(name));
        TooltipFamily.ofItemId(name).ifPresent(family ->
                properties.component(DataComponents.TOOLTIP_STYLE, family.styleId()));
        TooltipFamily.effectLineOfItemId(name).ifPresent(line ->
                properties.component(DataComponents.LORE, line));
        return properties;
    }

    private static DeferredSupplier<Item> generatorPart(String name, int part) {
        return ITEMS.register(name, () -> new GeneratorPartItem(getItemProperties(name), part));
    }

    /** Returns whether this item is one of the five Advanced Generator parts. */
    public static boolean isGeneratorPart(Item item) {
        return item instanceof GeneratorPartItem;
    }

    /** Returns whether this part should allow the generator's empty-hand use. */
    public static boolean isSpareGeneratorPart(Item item, int placed) {
        return item instanceof GeneratorPartItem part && part.isSpare(placed);
    }

    public static void loadClass() {
        ITEMS.register();
    }
}
