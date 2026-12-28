package net.dumbcode.projectnublar.api.dinosaur;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

/** Deterministic hatch decisions for one egg. Arguments must be non-null. */
public final class EggHatch {
    private static final String HATCH_SUFFIX = "hatch";

    private EggHatch() {
        throw new AssertionError("No EggHatch instances");
    }

    /** Returns the baby's stable name UUID across reloads and spawn retries. */
    public static UUID babyId(UUID eggId) {
        byte[] id = UUIDUtil.uuidToByteArray(eggId);
        byte[] suffix = HATCH_SUFFIX.getBytes(StandardCharsets.US_ASCII);
        return UUID.nameUUIDFromBytes(
                ByteBuffer.allocate(id.length + suffix.length).put(id).put(suffix).array());
    }

    /** Returns the species' hatch probability for the given origin. */
    public static double rate(SpeciesData species, EggOrigin origin) {
        return switch (origin) {
            case LAB -> species.breeding().labHatchSuccess();
            case NEST -> species.breeding().hatchSuccess();
        };
    }

    private static RandomSource random(UUID eggId) {
        long seed = eggId.getMostSignificantBits() ^ eggId.getLeastSignificantBits();
        return RandomSource.create(seed);
    }

    /** Returns the result of the first draw alone, for a probability in the range 0 to 1. */
    public static boolean hatches(UUID eggId, double rate) {
        return random(eggId).nextDouble() < rate;
    }

    /**
     * Rolls success first, then rolls a successful clone from the same random source. The roll
     * knows the id of the baby, which gives a Triceratops its horns.
     */
    public static Result roll(
            DinoData eggGenome, SpeciesData species, UUID eggId, EggOrigin origin) {
        return roll(eggGenome, species, eggId, origin, false);
    }

    /**
     * Rolls as the method above, but a sure egg always hatches. Its first draw is still taken, so
     * every later draw, and with it the clone, is the same.
     *
     * @param sure whether the egg hatches whatever its first draw says
     */
    public static Result roll(
            DinoData eggGenome, SpeciesData species, UUID eggId, EggOrigin origin, boolean sure) {
        Objects.requireNonNull(eggGenome, "eggGenome");
        RandomSource random = random(eggId);
        boolean won = random.nextDouble() < rate(species, origin);
        boolean hatched = sure || won;
        UUID babyId = babyId(eggId);
        DinoData rolled =
                hatched
                        ? CloneRoll.roll(eggGenome, species, HatchInput.of(babyId, origin), random)
                        : eggGenome;
        return new Result(hatched, rolled, babyId);
    }

    /** Returns the egg's read-only component if its base is a registered dinosaur. */
    public static Optional<DinoData> validGenome(ItemStack egg) {
        DinoData data = egg.get(DataComponentInit.DINO_DATA.get());
        if (data == null
                || data.getBaseDino() == null
                || !EntityInit.dinosaurTypes().contains(data.getBaseDino())) {
            return Optional.empty();
        }
        return Optional.of(data);
    }

    /** Returns whether luck never kills this egg, in the Incubator and on the ground. */
    public static boolean isSure(ItemStack egg) {
        return egg.getOrDefault(DataComponentInit.SURE_HATCH.get(), false);
    }

    /**
     * The outcome of one hatch attempt. Treat the genome as read-only.
     *
     * @param hatched whether the egg passed the success roll
     * @param rolled the clone's genome on success or the original egg genome on failure
     * @param babyId the UUID reserved for a successful spawn
     */
    public record Result(boolean hatched, DinoData rolled, UUID babyId) {
        /** Requires the genome and the stable baby id on both outcomes. */
        public Result {
            Objects.requireNonNull(rolled, "rolled");
            Objects.requireNonNull(babyId, "babyId");
        }
    }
}
