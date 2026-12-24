package net.dumbcode.projectnublar.registry;

import com.mojang.serialization.MapCodec;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.particle.DustPuffOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** Particle types shared by both loaders and both sides of the game. */
public final class ParticleInit {
    private static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Constants.MODID, Registries.PARTICLE_TYPE);

    /** The supplier used to register the sprite provider for {@code projectnublar:dust_puff}. */
    public static final RegistrySupplier<ParticleType<DustPuffOptions>> DUST_PUFF =
            PARTICLE_TYPES.register("dust_puff", () -> DustPuffOptions.TYPE);

    /** Shell bits carry the shell item model and its species tint. */
    public static final RegistrySupplier<ParticleType<ItemParticleOption>> EGG_SHELL_BIT =
            PARTICLE_TYPES.register("egg_shell_bit", ParticleInit::eggShellBit);

    private ParticleInit() {
        throw new AssertionError("No instances");
    }

    private static ParticleType<ItemParticleOption> eggShellBit() {
        return new ParticleType<>(false) {
            @Override
            public MapCodec<ItemParticleOption> codec() {
                return ItemParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ItemParticleOption> streamCodec() {
                return ItemParticleOption.streamCodec(this);
            }
        };
    }

    /** Registers the particle types once during common initialisation. */
    public static void loadClass() {
        PARTICLE_TYPES.register();
    }
}
