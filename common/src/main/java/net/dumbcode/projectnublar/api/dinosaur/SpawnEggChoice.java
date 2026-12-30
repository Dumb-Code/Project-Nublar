package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The look and the sex of the animal that a spawn egg makes ({@link DataComponentInit#SPAWN_EGG}).
 * Every egg in an inventory is one of a female, so equal eggs stack. Only while a sneaking player
 * uses it, an egg is one of a male ({@link #useWithSexOf}). Immutable.
 *
 * @param lookSet the id of the skin set, {@link SkinSets#BASE} for the first look of the species
 * @param male true for a male, false for a female
 */
public record SpawnEggChoice(String lookSet, boolean male) {
    /** The saved form: {@code look_set} and {@code male}. */
    public static final Codec<SpawnEggChoice> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    VariantLayer.VARIANT_ID
                                            .fieldOf("look_set")
                                            .forGetter(SpawnEggChoice::lookSet),
                                    Codec.BOOL.fieldOf("male").forGetter(SpawnEggChoice::male))
                            .apply(instance, SpawnEggChoice::new));

    /** The form that a client gets. */
    public static final StreamCodec<ByteBuf, SpawnEggChoice> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                    SpawnEggChoice::lookSet,
                    ByteBufCodecs.BOOL,
                    SpawnEggChoice::male,
                    SpawnEggChoice::new);

    /**
     * Checks the id of the skin set.
     *
     * @throws NullPointerException if {@code lookSet} is null
     * @throws IllegalArgumentException if {@code lookSet} is longer than {@link
     *     VariantLayer#MAX_ID_LENGTH}
     */
    public SpawnEggChoice {
        VariantLayer.checkVariantId("lookSet", lookSet);
    }

    /**
     * Runs one use of a stack. While the player sneaks, a spawn egg of the mod is one of a male for
     * this call alone. So vanilla's own code spawns the animal, uses up one egg and does the rest:
     * a spawner, water, an adult of the species and a use that fails. The stack is marked and not a
     * copy of it, because vanilla reads the hand again and takes the egg from there.
     *
     * @param player the player who uses the stack, or null for none, as with a dispenser
     * @param stack the stack in use; any item
     * @param use the use
     * @return the result of the use
     */
    public static InteractionResult useWithSexOf(
            @Nullable Player player, ItemStack stack, Supplier<InteractionResult> use) {
        SpawnEggChoice choice = stack.get(DataComponentInit.SPAWN_EGG.get());
        if (choice == null || player == null || !player.isSecondaryUseActive()) {
            return use.get();
        }
        stack.set(DataComponentInit.SPAWN_EGG.get(), new SpawnEggChoice(choice.lookSet, true));
        try {
            return use.get();
        } finally {
            // Also when the stack is empty now: a creative player gets an egg that a spawner took
            // back in the same stack.
            stack.set(DataComponentInit.SPAWN_EGG.get(), choice);
        }
    }

    /**
     * Returns the genome of an average animal of this look and sex, with nothing rolled and nothing
     * edited ({@link CloneRoll#averageOfSex}).
     *
     * @param type the species
     * @param species the species record of {@code type}
     * @param animal the UUID of the animal, which picks the crest of a Parasaurolophus
     * @return a new genome
     * @throws NullPointerException if an argument is null
     */
    public DinoData genome(EntityType<?> type, SpeciesData species, UUID animal) {
        DinoData clean = DefaultBase.cleanGenome(type);
        Phenotype look = new Phenotype(Optional.of(lookSet), Optional.empty(), Optional.empty());
        DinoData dressed = clean.withLookChoices(clean.lookChoices().withPhenotype(look));
        return CloneRoll.averageOfSex(
                species,
                CrestLook.withShownCrest(dressed, animal),
                male ? Gender.MALE : Gender.FEMALE);
    }
}
