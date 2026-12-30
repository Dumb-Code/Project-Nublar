package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.function.Supplier;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.minecraft.sounds.SoundEvent;

/**
 * The noises that a species makes.
 *
 * @param ambient the breath, now and then
 * @param hurt when something hurts it
 * @param death when it dies
 * @param journeyCall the call of a herd leader that starts a roaming journey
 * @param roar its roar
 * @param growl its growl before an attack
 * @param bite its attack
 */
public record DinosaurVoice(
        Supplier<SoundEvent> ambient,
        Supplier<SoundEvent> hurt,
        Supplier<SoundEvent> death,
        Supplier<SoundEvent> journeyCall,
        Supplier<SoundEvent> roar,
        Supplier<SoundEvent> growl,
        Supplier<SoundEvent> bite) {
    /** The noises of a Parasaurolophus. */
    public static final DinosaurVoice PARASAUROLOPHUS =
            new DinosaurVoice(
                    SoundInit.PARASAUROLOPHUS_AMBIENT,
                    SoundInit.PARASAUROLOPHUS_HURT,
                    SoundInit.PARASAUROLOPHUS_DEATH,
                    SoundInit.PARASAUROLOPHUS_BROADCAST,
                    SoundInit.PARASAUROLOPHUS_ROAR,
                    SoundInit.PARASAUROLOPHUS_GROWL,
                    SoundInit.PARASAUROLOPHUS_BITE);
}
