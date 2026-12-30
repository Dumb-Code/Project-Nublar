package net.dumbcode.projectnublar.entity.vehicle;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TooltipFamily;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Registers the vehicles, their items, sounds, particles and creative tab with registers of its
 * own, and names their tags and their damage type. The NeoForge and Fabric entry points call {@link
 * #loadClass}, not {@code ProjectNublar.init}, so no class of the mod's other packages names this
 * package. The id strings are registry contracts.
 */
public final class VehicleInit {
    /** The two vehicles and their body section. */
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Constants.MODID, Registries.ENTITY_TYPE);

    /** The finished vehicles, the vehicle parts and the Wrench. */
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Constants.MODID, Registries.ITEM);

    /** The 33 sounds of the vehicles. */
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Constants.MODID, Registries.SOUND_EVENT);

    /** The four particles of the vehicles. */
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Constants.MODID, Registries.PARTICLE_TYPE);

    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Constants.MODID, Registries.CREATIVE_MODE_TAB);

    /** Chunks from which a client sees a vehicle and its sections, as it sees a vanilla boat. */
    private static final int TRACKING_RANGE_CHUNKS = 10;

    /** The Jeep. */
    public static final RegistrySupplier<EntityType<VehicleEntity>> JEEP =
            vehicle("jeep", VehicleKind.JEEP, VehicleEntity::new);

    /** The FMTV truck. */
    public static final RegistrySupplier<EntityType<TruckEntity>> TRUCK =
            vehicle("truck", VehicleKind.TRUCK, TruckEntity::new);

    /**
     * One solid, invisible piece of a vehicle's body. It takes its size from the spec of its
     * vehicle, so the size here counts only until it has found that vehicle. No packet moves it:
     * the vehicle does, on both sides.
     */
    public static final RegistrySupplier<EntityType<VehicleSectionEntity>> SECTION =
            entity(
                    "vehicle_section",
                    () ->
                            EntityType.Builder.<VehicleSectionEntity>of(
                                            VehicleSectionEntity::new, MobCategory.MISC)
                                    .sized(0.5F, 0.5F)
                                    .updateInterval(Integer.MAX_VALUE)
                                    .noSave()
                                    .noSummon());

    /** The finished Jeep with the roll bar. Creative mode only, as the three after it. */
    public static final RegistrySupplier<Item> JEEP_ROLL_BAR =
            finished("jeep_roll_bar", VehicleKind.JEEP, 1);

    /** The finished Jeep with the soft top. */
    public static final RegistrySupplier<Item> JEEP_SOFT_TOP =
            finished("jeep_soft_top", VehicleKind.JEEP, 2);

    /** The finished open Jeep. */
    public static final RegistrySupplier<Item> JEEP_OPEN =
            finished("jeep_open", VehicleKind.JEEP, 3);

    /** The finished FMTV truck. */
    public static final RegistrySupplier<Item> FMTV_TRUCK =
            finished("fmtv_truck", VehicleKind.TRUCK, 1);

    /** One wheel. */
    public static final RegistrySupplier<Item> WHEEL =
            part("vehicle_wheel", VehiclePartItem.Part.WHEEL);

    /** The seats of one vehicle. */
    public static final RegistrySupplier<Item> SEATS =
            part("vehicle_seats", VehiclePartItem.Part.SEATS);

    /** The Jeep body: placing it starts a Jeep. */
    public static final RegistrySupplier<Item> JEEP_BODY =
            item("jeep_body", properties -> new VehicleBodyItem(VehicleKind.JEEP, properties));

    /** One door of the Jeep, for either side. */
    public static final RegistrySupplier<Item> JEEP_DOOR =
            part("jeep_door", VehiclePartItem.Part.JEEP_DOOR);

    /** The truck chassis: placing it starts a truck. */
    public static final RegistrySupplier<Item> TRUCK_CHASSIS =
            item("truck_chassis", properties -> new VehicleBodyItem(VehicleKind.TRUCK, properties));

    /** The truck's cab. */
    public static final RegistrySupplier<Item> TRUCK_CAB =
            part("truck_cab", VehiclePartItem.Part.CAB);

    /** One door of the truck's cab, for either side. */
    public static final RegistrySupplier<Item> TRUCK_DOOR =
            part("truck_door", VehiclePartItem.Part.TRUCK_DOOR);

    /** The truck's cargo deck, which holds its goods. */
    public static final RegistrySupplier<Item> TRUCK_DECK =
            part("truck_deck", VehiclePartItem.Part.DECK);

    /** The Wrench. */
    public static final RegistrySupplier<Item> WRENCH =
            item("wrench", properties -> new WrenchItem(properties.stacksTo(1)));

    /** Loop: the Jeep's engine at rest. */
    public static final RegistrySupplier<SoundEvent> JEEP_ENGINE_IDLE = sound("jeep_engine.idle");

    /** Loop: the Jeep's engine on the gas. */
    public static final RegistrySupplier<SoundEvent> JEEP_ENGINE_DRIVING =
            sound("jeep_engine.driving");

    /** Loop: the truck's engine at rest. */
    public static final RegistrySupplier<SoundEvent> TRUCK_ENGINE_IDLE = sound("truck_engine.idle");

    /** Loop: the truck's engine on the gas. */
    public static final RegistrySupplier<SoundEvent> TRUCK_ENGINE_DRIVING =
            sound("truck_engine.driving");

    /** The Jeep's engine starts. */
    public static final RegistrySupplier<SoundEvent> JEEP_STARTS_AND_STOPS_START =
            sound("jeep_starts_and_stops.start");

    /** The Jeep's engine stops. */
    public static final RegistrySupplier<SoundEvent> JEEP_STARTS_AND_STOPS_STOP =
            sound("jeep_starts_and_stops.stop");

    /** The truck's engine starts. */
    public static final RegistrySupplier<SoundEvent> TRUCK_STARTS_AND_STOPS_START =
            sound("truck_starts_and_stops.start");

    /** The truck's engine stops. */
    public static final RegistrySupplier<SoundEvent> TRUCK_STARTS_AND_STOPS_STOP =
            sound("truck_starts_and_stops.stop");

    /** The Jeep's horn. */
    public static final RegistrySupplier<SoundEvent> JEEP_HORN_PLAY = sound("jeep_horn.play");

    /** The truck's horn. */
    public static final RegistrySupplier<SoundEvent> TRUCK_HORN_PLAY = sound("truck_horn.play");

    /** Loop: the Jeep's horn after the first one, while its key is held. */
    public static final RegistrySupplier<SoundEvent> JEEP_HORN_LOOP = sound("jeep_horn.loop");

    /** Loop: the truck's horn after the first one, while its key is held. */
    public static final RegistrySupplier<SoundEvent> TRUCK_HORN_LOOP = sound("truck_horn.loop");

    /** A door of the Jeep opens. */
    public static final RegistrySupplier<SoundEvent> JEEP_DOOR_OPEN = sound("jeep_door.open");

    /** A door of the Jeep closes. */
    public static final RegistrySupplier<SoundEvent> JEEP_DOOR_CLOSE = sound("jeep_door.close");

    /** A door of the truck opens. */
    public static final RegistrySupplier<SoundEvent> TRUCK_DOOR_OPEN = sound("truck_door.open");

    /** A door of the truck closes. */
    public static final RegistrySupplier<SoundEvent> TRUCK_DOOR_CLOSE = sound("truck_door.close");

    /** A vehicle bumps into something slowly. */
    public static final RegistrySupplier<SoundEvent> CRASH_SLOW_BUMP = sound("crash.slow_bump");

    /** A vehicle hits something hard. */
    public static final RegistrySupplier<SoundEvent> CRASH_HARD_CRASH = sound("crash.hard_crash");

    /** Tyres slide on a road. */
    public static final RegistrySupplier<SoundEvent> DRIFT_ON_ROAD_DRIFT =
            sound("drift_on_road.drift");

    /** Loop: tyres on dirt. */
    public static final RegistrySupplier<SoundEvent> DRIFT_AND_DRIVE_ON_DIRT_DIRT =
            sound("drift_and_drive_on_dirt.dirt");

    /** Loop: tyres on grass. */
    public static final RegistrySupplier<SoundEvent> DRIFT_AND_DRIVE_ON_GRASS_GRASS =
            sound("drift_and_drive_on_grass.grass");

    /** Loop: tyres on sand. */
    public static final RegistrySupplier<SoundEvent> DRIFT_AND_DRIVE_ON_SAND_SAND =
            sound("drift_and_drive_on_sand.sand");

    /** Loop: tyres on mud. */
    public static final RegistrySupplier<SoundEvent> DRIFT_AND_DRIVE_ON_MUD_MUD =
            sound("drift_and_drive_on_mud.mud");

    /** A boost starts. */
    public static final RegistrySupplier<SoundEvent> BOOST_PLAY = sound("boost.play");

    /** Loop: the wind behind another vehicle. */
    public static final RegistrySupplier<SoundEvent> SLIPSTREAM_WIND = sound("slipstream.wind");

    /** A vehicle lands after a jump. */
    public static final RegistrySupplier<SoundEvent> LANDING_PLAY = sound("landing.play");

    /** A vehicle lands after a deep fall. */
    public static final RegistrySupplier<SoundEvent> LANDING_HEAVY = sound("landing.heavy");

    /** A body, a cab, a deck or a door goes on. */
    public static final RegistrySupplier<SoundEvent> BUILDING_THE_CAR_BODY =
            sound("building_the_car.body");

    /** A wheel goes on. */
    public static final RegistrySupplier<SoundEvent> BUILDING_THE_CAR_WHEEL =
            sound("building_the_car.wheel");

    /** The seats go in. */
    public static final RegistrySupplier<SoundEvent> BUILDING_THE_CAR_SEAT =
            sound("building_the_car.seat");

    /** Loop: the winch pulls. */
    public static final RegistrySupplier<SoundEvent> WINCH_WINCH = sound("winch.winch");

    /** The hook of the winch comes loose. */
    public static final RegistrySupplier<SoundEvent> WINCH_HOOK_LOOSE = sound("winch.hook_loose");

    /** The drift has charged the small boost. */
    public static final RegistrySupplier<SoundEvent> DRIFT_CHARGE_SMALL =
            sound("drift_charge.small");

    /** The drift has charged the full boost. */
    public static final RegistrySupplier<SoundEvent> DRIFT_CHARGE_FULL = sound("drift_charge.full");

    /** Smoke and dust of the tyres and of the exhaust. */
    public static final RegistrySupplier<ParticleType<VehicleParticleOptions>> SMOKE =
            PARTICLES.register("vehicle_smoke", VehicleParticleOptions::newType);

    /** A spark of a charged drift or of a bad landing. */
    public static final RegistrySupplier<ParticleType<VehicleParticleOptions>> SPARK =
            PARTICLES.register("vehicle_spark", VehicleParticleOptions::newType);

    /** A short white line of wind in a slipstream. */
    public static final RegistrySupplier<ParticleType<VehicleParticleOptions>> WIND_LINE =
            PARTICLES.register("vehicle_wind_line", VehicleParticleOptions::newType);

    /** One square piece of a tyre mark. */
    public static final RegistrySupplier<ParticleType<VehicleParticleOptions.TyreMark>> TYRE_MARK =
            PARTICLES.register("vehicle_tyre_mark", () -> VehicleParticleOptions.TyreMark.TYPE);

    /** The creative tab of the finished vehicles, the vehicle parts and the Wrench. */
    public static final RegistrySupplier<CreativeModeTab> TAB =
            TABS.register(Constants.MODID + "_vehicles", VehicleInit::createTab);

    /** The damage of a moving vehicle that hits a creature. */
    public static final ResourceKey<DamageType> VEHICLE_HIT =
            ResourceKey.create(Registries.DAMAGE_TYPE, Constants.modLoc("vehicle_hit"));

    /**
     * Building blocks and paths: stone of every kind, planks, concrete, bricks, terracotta, copper,
     * netherrack, quartz, purpur, slabs and stairs. Full speed and full grip.
     */
    public static final TagKey<Block> GROUND_ROAD = blockTag("ground_road");

    /** Grass and moss. A block that is in no ground tag counts as grass too. */
    public static final TagKey<Block> GROUND_GRASS = blockTag("ground_grass");

    /** Dirt, farmland and gravel. */
    public static final TagKey<Block> GROUND_DIRT = blockTag("ground_dirt");

    /** Sand, soul sand and snow. */
    public static final TagKey<Block> GROUND_SAND = blockTag("ground_sand");

    /** Mud and clay. */
    public static final TagKey<Block> GROUND_MUD = blockTag("ground_mud");

    /** Every kind of ice: full speed, little grip. */
    public static final TagKey<Block> GROUND_ICE = blockTag("ground_ice");

    /** The plants that a driven vehicle breaks in addition to leaves. */
    public static final TagKey<Block> VEHICLE_BREAKABLE = blockTag("vehicle_breakable");

    /** The animals that push a parked truck away. */
    public static final TagKey<EntityType<?>> MOVES_PARKED_TRUCK =
            TagKey.create(Registries.ENTITY_TYPE, Constants.modLoc("moves_parked_truck"));

    /** The kinds of damage that a closed roof keeps from the riders. */
    public static final TagKey<DamageType> STOPPED_BY_ROOF =
            TagKey.create(Registries.DAMAGE_TYPE, Constants.modLoc("stopped_by_roof"));

    private VehicleInit() {
        throw new AssertionError("No instances");
    }

    /**
     * Registers everything above once during common initialisation. From then on a load or reload
     * of the config also reaches the vehicles that are already in the world.
     */
    public static void loadClass() {
        ENTITIES.register();
        ITEMS.register();
        SOUNDS.register();
        PARTICLES.register();
        TABS.register();
        // Vanilla keeps this value on the server. The driver's own client needs it: it stops the
        // car at an animal that is too heavy to push (VehicleContacts.stopsAt).
        Attributes.KNOCKBACK_RESISTANCE.value().setSyncable(true);
        VehicleConfig.onHandlingChange(VehicleInit::dropHandlingCaches);
    }

    private static void dropHandlingCaches() {
        VehicleKind.JEEP.dropHandlingCache();
        VehicleKind.TRUCK.dropHandlingCache();
    }

    /** Returns what the creative tab holds, in its order: the finished vehicles come first. */
    static List<RegistrySupplier<Item>> tabItems() {
        return List.of(
                JEEP_ROLL_BAR,
                JEEP_SOFT_TOP,
                JEEP_OPEN,
                FMTV_TRUCK,
                WHEEL,
                SEATS,
                JEEP_BODY,
                JEEP_DOOR,
                TRUCK_CHASSIS,
                TRUCK_CAB,
                TRUCK_DOOR,
                TRUCK_DECK,
                WRENCH);
    }

    private static CreativeModeTab createTab() {
        return CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                .title(Component.translatable("itemGroup.projectnublar.vehicles"))
                .icon(() -> new ItemStack(JEEP_BODY.get()))
                .displayItems((parameters, output) -> {
                    for (RegistrySupplier<Item> item : tabItems()) {
                        output.accept(item.get());
                    }
                })
                .build();
    }

    private static <T extends VehicleEntity> RegistrySupplier<EntityType<T>> vehicle(
            String name, VehicleKind kind, EntityType.EntityFactory<T> factory) {
        return entity(
                name,
                () ->
                        EntityType.Builder.of(factory, MobCategory.MISC)
                                .sized(kind.spec().mainWidth(), kind.spec().mainHeight())
                                .updateInterval(1));
    }

    /** Registers a type that fire does not harm, that drops no loot and that clients track. */
    private static <T extends Entity> RegistrySupplier<EntityType<T>> entity(
            String name, Supplier<EntityType.Builder<T>> builder) {
        ResourceKey<EntityType<?>> key =
                ResourceKey.create(Registries.ENTITY_TYPE, Constants.modLoc(name));
        return ENTITIES.register(
                name,
                () ->
                        builder.get()
                                .clientTrackingRange(TRACKING_RANGE_CHUNKS)
                                .fireImmune()
                                .noLootTable()
                                .build(key));
    }

    private static RegistrySupplier<Item> finished(String name, VehicleKind kind, int variation) {
        return item(name, properties -> new VehicleBodyItem(kind, variation, properties));
    }

    private static RegistrySupplier<Item> part(String name, VehiclePartItem.Part part) {
        return item(name, properties -> new VehiclePartItem(part, properties));
    }

    /** Registers an item with the tooltip look of the Machines family (D592). */
    private static RegistrySupplier<Item> item(
            String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Constants.modLoc(name));
        return ITEMS.register(
                name,
                () ->
                        factory.apply(
                                new Item.Properties()
                                        .setId(key)
                                        .component(
                                                DataComponents.TOOLTIP_STYLE,
                                                TooltipFamily.MACHINES.styleId())));
    }

    /** Registers the event {@code projectnublar:vehicle.<name>}. */
    private static RegistrySupplier<SoundEvent> sound(String name) {
        Identifier id = Constants.modLoc("vehicle." + name);
        return SOUNDS.register(id.getPath(), () -> SoundEvent.createVariableRangeEvent(id));
    }

    private static TagKey<Block> blockTag(String name) {
        return TagKey.create(Registries.BLOCK, Constants.modLoc(name));
    }
}
