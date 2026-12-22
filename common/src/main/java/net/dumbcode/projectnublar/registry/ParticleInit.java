package net.dumbcode.projectnublar.registry;

import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.particle.DustPuffOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;

/** Particle types shared by both loaders and both sides of the game. */
public final class ParticleInit {
    private static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Constants.MODID, Registries.PARTICLE_TYPE);

    /** The supplier used to register the sprite provider for {@code projectnublar:dust_puff}. */
    public static final RegistrySupplier<ParticleType<DustPuffOptions>> DUST_PUFF =
            PARTICLE_TYPES.register("dust_puff", () -> DustPuffOptions.TYPE);

    private ParticleInit() {
        throw new AssertionError("No instances");
    }

    /** Registers the particle types once during common initialisation. */
    public static void loadClass() {
        PARTICLE_TYPES.register();
    }
}
