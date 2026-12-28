package net.dumbcode.projectnublar.registry;

import com.mojang.serialization.Codec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.DeferredSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.SpawnEggChoice;
import net.dumbcode.projectnublar.api.fossil.AmberOrigin;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;

/**
 * The item data components of the mod. They replace the 1.20.1 item NBT: each one is saved with
 * the item and sent to clients. The ids are save contracts.
 *
 * <p>{@code ProjectNublar.init} registers them before the items.
 */
public class DataComponentInit {
    /** The Architectury register that holds the mod's data component types. */
    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Constants.MODID, Registries.DATA_COMPONENT_TYPE);

    /** The genome of an egg or a dinosaur-embryo syringe ({@code projectnublar:dino_data}). */
    public static final DeferredSupplier<DataComponentType<DinoData>> DINO_DATA = COMPONENTS.register("dino_data",
            () -> DataComponentType.<DinoData>builder()
                    .persistent(DinoData.CODEC).networkSynchronized(DinoData.STREAM_CODEC).build());

    /** One DNA sample: fossil, amber, test tube or syringe ({@code projectnublar:dna_data}). */
    public static final DeferredSupplier<DataComponentType<DNAData>> DNA_DATA = COMPONENTS.register("dna_data",
            () -> DataComponentType.<DNAData>builder()
                    .persistent(DNAData.CODEC).networkSynchronized(DNAData.STREAM_CODEC).build());

    /** The DNA data on a storage drive ({@code projectnublar:disk_storage}; the id is a save contract). */
    public static final DeferredSupplier<DataComponentType<DriveData>> DISK_STORAGE = COMPONENTS.register("disk_storage",
            () -> DataComponentType.<DriveData>builder()
                    .persistent(DriveData.CODEC).networkSynchronized(DriveData.STREAM_CODEC).build());

    /** The embryo flag of a syringe, the 1.20.1 root {@code Embryo} boolean ({@code projectnublar:embryo}). */
    public static final DeferredSupplier<DataComponentType<Boolean>> EMBRYO = COMPONENTS.register("embryo",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /**
     * The hidden colours that ride beside {@link #DINO_DATA} on a syringe or an egg ({@code
     * projectnublar:hidden_colours}, D927); a stack of a genome that hides none has no such
     * component.
     */
    public static final DeferredSupplier<DataComponentType<HiddenColours>> HIDDEN_COLOURS =
            COMPONENTS.register("hidden_colours", () -> DataComponentType.<HiddenColours>builder()
                    .persistent(HiddenColours.CODEC)
                    .networkSynchronized(ByteBufCodecs.fromCodec(HiddenColours.CODEC)).build());

    /**
     * True on an egg that luck never kills ({@code projectnublar:sure_hatch}): a creative egg, and
     * a placed egg that won its hatch roll and was picked up. An egg with no such component rolls.
     */
    public static final DeferredSupplier<DataComponentType<Boolean>> SURE_HATCH = COMPONENTS.register("sure_hatch",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /**
     * True on an egg whose shell has no QR code ({@code projectnublar:plain_shell}): a creative egg.
     * An egg with no such component came from the Egg Printer, which prints the code.
     */
    public static final DeferredSupplier<DataComponentType<Boolean>> PLAIN_SHELL = COMPONENTS.register("plain_shell",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /**
     * The look and the sex of the animal that a spawn egg makes ({@code projectnublar:spawn_egg}).
     * Each spawn egg has it by default, and then for a female.
     */
    public static final DeferredSupplier<DataComponentType<SpawnEggChoice>> SPAWN_EGG =
            COMPONENTS.register("spawn_egg", () -> DataComponentType.<SpawnEggChoice>builder()
                    .persistent(SpawnEggChoice.CODEC)
                    .networkSynchronized(SpawnEggChoice.STREAM_CODEC).build());

    /** The fence post a wire spool is linked to ({@code projectnublar:fence_position}). */
    public static final DeferredSupplier<DataComponentType<BlockPos>> FENCE_POSITION = COMPONENTS.register("fence_position",
            () -> DataComponentType.<BlockPos>builder()
                    .persistent(BlockPos.CODEC).networkSynchronized(BlockPos.STREAM_CODEC).build());

    /** The depth band and biome group of a mined amber item. */
    public static final DeferredSupplier<DataComponentType<AmberOrigin>> AMBER_ORIGIN =
            COMPONENTS.register("amber_origin", () -> DataComponentType.<AmberOrigin>builder()
                    .persistent(AmberOrigin.CODEC).networkSynchronized(AmberOrigin.STREAM_CODEC)
                    .build());

    /** The species that supplied an embryo, absent on syringes from older saves. */
    public static final DeferredSupplier<DataComponentType<EntityType<?>>> EMBRYO_DONOR =
            COMPONENTS.register("embryo_donor", () -> DataComponentType.<EntityType<?>>builder()
                    .persistent(BuiltInRegistries.ENTITY_TYPE.byNameCodec())
                    .networkSynchronized(ByteBufCodecs.registry(Registries.ENTITY_TYPE)).build());

    /**
     * The body colour on a painted machine part, a generator, a vehicle body or the seats of a
     * vehicle, absent on plain items.
     */
    public static final DeferredSupplier<DataComponentType<DyeColor>> BODY_DYE =
            COMPONENTS.register("body_dye", () -> MachinePartItem.BODY_DYE);

    /**
     * The glass colour on the part with the window, absent for clear glass; on a vehicle body the
     * colour of the stripes.
     */
    public static final DeferredSupplier<DataComponentType<DyeColor>> GLASS_DYE =
            COMPONENTS.register("glass_dye", () -> MachinePartItem.GLASS_DYE);

    /**
     * The colours of a vehicle part beside {@link #BODY_DYE} and {@link #GLASS_DYE}, such as that
     * of the number on a vehicle body ({@code projectnublar:vehicle_paint}): one number, packed as
     * the vehicle packs it. Absent when those zones have no colour.
     */
    public static final DeferredSupplier<DataComponentType<Integer>> VEHICLE_PAINT =
            COMPONENTS.register("vehicle_paint", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    /** Registers the components; {@code ProjectNublar.init} calls it once, before {@code ItemInit.loadClass()}. */
    public static void loadClass() {
        COMPONENTS.register();
    }

    /** Not instantiated: the class only holds the static registrations. */
    private DataComponentInit() {
    }
}
