package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.DinosaurPart;
import net.dumbcode.projectnublar.entity.dinosaur.EggShellEntity;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.DilophosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.BrachiosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.ParasaurolophusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.dumbcode.projectnublar.entity.dinosaur.omnivore.GallimimusEntity;
import net.dumbcode.projectnublar.item.RemainsRoll;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;

/**
 * Registers every mod entity type and collects the attribute suppliers that the loader-specific
 * code (e.g. Forge's attribute-creation event) applies later.
 *
 * <p>The registered id strings are registry contracts and must never change. On 26.2 an entity
 * type is built with its registry key, so {@code registerEntity} is the only place that builds one.
 */
public class EntityInit {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Constants.MODID, Registries.ENTITY_TYPE);

    /** Attribute builders queued during registration, consumed by the active mod loader. */
    public static final List<AttributesRegister<?>> attributeSuppliers = new ArrayList<>();

    // Every dinosaur is a CREATURE, also a carnivore, so vanilla does not treat it as a monster. No
    // biome lists one, so none spawns by itself. The tracking range of 10 chunks counts only for a
    // species with no loaded record (SpeciesTracking).
    // The size of each type is the movement box of the adult, as MOVEMENT_BOX_WIDTH and
    // MOVEMENT_BOX_HEIGHT of the species class. The box of an animal comes from that class.

    // Carnivores.
    public static final DeferredSupplier<EntityType<TyrannosaurusRexEntity>> TYRANNOSAURUS_REX =
            registerEntity("tyrannosaurus_rex",
                    () -> EntityType.Builder.of(TyrannosaurusRexEntity::new, MobCategory.CREATURE).sized(1.56F, 3.81F).clientTrackingRange(10),
                    Dinosaur::createAttributes);
    public static final DeferredSupplier<EntityType<VelociraptorEntity>> VELOCIRAPTOR =
            registerEntity("velociraptor",
                    () -> EntityType.Builder.of(VelociraptorEntity::new, MobCategory.CREATURE).sized(0.67F, 1.53F).clientTrackingRange(10),
                    Dinosaur::createAttributes);
    public static final DeferredSupplier<EntityType<DilophosaurusEntity>> DILOPHOSAURUS =
            registerEntity("dilophosaurus",
                    () -> EntityType.Builder.of(DilophosaurusEntity::new, MobCategory.CREATURE).sized(0.94F, 2.43F).clientTrackingRange(10),
                    Dinosaur::createAttributes);

    // Herbivores.
    public static final DeferredSupplier<EntityType<TriceratopsEntity>> TRICERATOPS =
            registerEntity("triceratops",
                    () -> EntityType.Builder.of(TriceratopsEntity::new, MobCategory.CREATURE).sized(1.45F, 2.81F).clientTrackingRange(10),
                    Dinosaur::createAttributes);
    public static final DeferredSupplier<EntityType<BrachiosaurusEntity>> BRACHIOSAURUS =
            registerEntity("brachiosaurus",
                    () -> EntityType.Builder.of(BrachiosaurusEntity::new, MobCategory.CREATURE).sized(2.37F, 5.96F).clientTrackingRange(10),
                    Dinosaur::createAttributes);
    public static final DeferredSupplier<EntityType<ParasaurolophusEntity>> PARASAUROLOPHUS =
            registerEntity("parasaurolophus",
                    () -> EntityType.Builder.of(ParasaurolophusEntity::new, MobCategory.CREATURE).sized(1.63F, 3.77F).clientTrackingRange(10),
                    Dinosaur::createAttributes);

    // Omnivores.
    public static final DeferredSupplier<EntityType<GallimimusEntity>> GALLIMIMUS =
            registerEntity("gallimimus",
                    () -> EntityType.Builder.of(GallimimusEntity::new, MobCategory.CREATURE).sized(0.80F, 2.39F).clientTrackingRange(10),
                    Dinosaur::createAttributes);

    /**
     * An invisible part of a dinosaur's body box, which passes hits and clicks to its animal. It is
     * never saved: the animal makes its parts again after a load. The server sends no positions of
     * it, because a client puts it at its animal in each tick.
     */
    public static final DeferredSupplier<EntityType<DinosaurPart>> DINOSAUR_PART =
            registerEntity("dinosaur_part_entity",
                    () -> EntityType.Builder.<DinosaurPart>of(DinosaurPart::new, MobCategory.MISC)
                            .sized(0.5f, 0.5f).updateInterval(Integer.MAX_VALUE).noSave());

    /** An incubated egg or its broken shell. */
    public static final DeferredSupplier<EntityType<PlacedEggEntity>> PLACED_EGG =
            registerEntity("placed_egg",
                    () -> EntityType.Builder.<PlacedEggEntity>of(
                                    (type, level) ->
                                            new PlacedEggEntity(type, level, Constants.LOG),
                                    MobCategory.MISC)
                            .sized(0.5F, 0.8F).clientTrackingRange(8));

    /** Temporary shell pieces left by a successful hatch. */
    public static final DeferredSupplier<EntityType<EggShellEntity>> EGG_SHELL =
            registerEntity("egg_shell",
                    () -> EntityType.Builder.<EggShellEntity>of(
                                    EggShellEntity::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F).clientTrackingRange(10).noSave().noSummon());

    /** The body of a dead dinosaur. Its box is the one of the dead animal, not this size. */
    public static final DeferredSupplier<EntityType<CarcassEntity>> CARCASS =
            registerEntity("carcass",
                    () -> EntityType.Builder.<CarcassEntity>of(
                                    (type, level) -> new CarcassEntity(type, level, RemainsRoll::roll),
                                    MobCategory.MISC)
                            .sized(1.0F, 1.0F).clientTrackingRange(10));

    /** Dinosaur registrations in base order. Their ids are available before the registry binds. */
    public static final List<DeferredSupplier<? extends EntityType<?>>> DINOSAURS =
            List.of(TYRANNOSAURUS_REX, VELOCIRAPTOR, DILOPHOSAURUS, TRICERATOPS,
                    BRACHIOSAURUS, GALLIMIMUS, PARASAUROLOPHUS);

    /** Returns the seven dinosaur bases after entity registration, excluding helper entities. */
    public static List<EntityType<?>> dinosaurTypes() {
        return RegisteredDinosaurs.TYPES;
    }

    // Resolve only after registration. Repeated egg name and base checks share this list.
    private static final class RegisteredDinosaurs {
        private static final List<EntityType<?>> TYPES =
                DINOSAURS.stream().<EntityType<?>>map(DeferredSupplier::get).toList();
    }

    private static <T extends Entity> DeferredSupplier<EntityType<T>> registerEntity(
            String name, Supplier<EntityType.Builder<T>> supplier) {
        return ENTITIES.register(name, () -> supplier.get()
                .build(ResourceKey.create(Registries.ENTITY_TYPE, Constants.modLoc(name))));
    }

    private static <T extends LivingEntity> DeferredSupplier<EntityType<T>> registerEntity(
            String name,
            Supplier<EntityType.Builder<T>> supplier,
            Supplier<AttributeSupplier.Builder> attributeSupplier) {
        DeferredSupplier<EntityType<T>> entityTypeSupplier = registerEntity(name, supplier);
        attributeSuppliers.add(new AttributesRegister<>(entityTypeSupplier, attributeSupplier));
        return entityTypeSupplier;
    }

    public static void loadClass() {
        ENTITIES.register();
    }

    /**
     * Returns whether this is a development run. A dinosaur asks it here: its own package may not use the platform,
     * because that would close a new package cycle ({@code ArchitectureTest}).
     */
    public static boolean isDevelopmentRun() {
        return Services.PLATFORM.isDevelopmentEnvironment();
    }

    /** Pairs an entity type with the attribute builder the loader must register for it. */
    public record AttributesRegister<E extends LivingEntity>(
            Supplier<EntityType<E>> entityTypeSupplier, Supplier<AttributeSupplier.Builder> factory) {}
}
