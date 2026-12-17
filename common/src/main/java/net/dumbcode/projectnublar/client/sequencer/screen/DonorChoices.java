package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.AnimalVariants;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The donor rows of the {@link AnimalPicker}: one row per sequenced animal, and the sampled coats
 * of one animal (D904). It also has what a pick of such a row changes.
 *
 * <p>A coat is a colour, so the markings of a horse are one coat ({@link AnimalVariants#coatKey}).
 * An object groups the drive once, for the rows and their number. Immutable.
 */
final class DonorChoices {
    private final AnimalPicker.Pool pool;

    /** The drive entries that a donor pick can take, by animal and then by coat. */
    private final Map<EntityType<?>, Map<String, DriveData.Entry>> sampled;

    /**
     * Groups the drive of a pool.
     *
     * @param pool the drive and the rules that pick the animals
     */
    DonorChoices(AnimalPicker.Pool pool) {
        this.pool = pool;
        this.sampled = sampledCoats(pool);
    }

    /** Returns the drive and the rules that pick the animals. */
    AnimalPicker.Pool pool() {
        return this.pool;
    }

    /** Returns the number of animals that the picker lists for a donor row. */
    int count() {
        return this.sampled.size();
    }

    /**
     * Returns the sequenced animals with gene data, one row per animal, in the order of the drive.
     *
     * @param target what a pick fills
     * @param candidate the page's candidate genome
     */
    List<AnimalPicker.Choice> animals(AnimalPicker.Target target, DinoData candidate) {
        List<AnimalPicker.Choice> choices = new ArrayList<>(this.sampled.size());
        this.sampled.forEach((type, coats) ->
                choices.add(
                        coats.size() == 1
                                ? oneCoat(target, candidate, coats.values())
                                : manyCoats(target, candidate, type)));
        return choices;
    }

    /**
     * Returns the sampled coats of an animal, one row per coat colour, sorted by name. The coat of
     * the target's donor is the chosen row and keeps the donor as it is in the mix, also when that
     * is another marking of a horse.
     *
     * @param target what a pick fills
     * @param type the animal
     */
    List<AnimalPicker.Choice> coats(AnimalPicker.Target target, EntityType<?> type) {
        DinoData.EntityInfo replaced = replacedBy(target, type);
        List<AnimalPicker.Choice> choices = new ArrayList<>();
        for (DriveData.Entry entry : this.sampled.getOrDefault(type, Map.of()).values()) {
            DinoData.EntityInfo coat = animalOf(entry);
            boolean chosen = replaced != null && isSameCoat(coat, replaced);
            DinoData.EntityInfo picked = chosen ? replaced : coat;
            choices.add(
                    new AnimalPicker.Choice(
                            picked,
                            sampleOf(picked).getCoatLabel(),
                            AnimalPicker.percentText(entry.percentHundredths()),
                            this.pool.colours().apply(picked),
                            chosen ? AnimalPicker.State.CHOSEN : AnimalPicker.State.PICKABLE,
                            false,
                            0));
        }
        return AnimalPicker.sorted(choices);
    }

    /**
     * Returns the candidate of a pick ({@link AnimalPicker#pick}) without the colours that the pick
     * locks: a donor that leaves the mix takes the swatch colours that it alone gave with it, as a
     * donor at 0 % does ({@link EditModel#withoutEmptyDonors}). So an applied swatch of one coat
     * never refuses the next coat.
     *
     * @param target what the pick fills
     * @param model the page's model
     * @param choice the picked animal
     * @param modelOf builds the model of a candidate
     * @return the new candidate, equal to the candidate of {@code model} when the pick changes
     *     nothing
     */
    static DinoData pickWithItsColours(
            AnimalPicker.Target target,
            EditModel model,
            AnimalPicker.Choice choice,
            Function<DinoData, EditModel> modelOf) {
        DinoData candidate = model.candidate();
        DinoData next = AnimalPicker.pick(target, candidate, choice, model.sources().gates());
        return next.equals(candidate) ? candidate : modelOf.apply(next).withoutLockedColours();
    }

    /**
     * Returns the name of the donor that a pick adds, "Rusty Wolf", for the event message; null for
     * a base pick and for another coat of the donor that the pick fills.
     *
     * @param target what the pick fills
     * @param choice the picked animal
     */
    static @Nullable Component addedName(AnimalPicker.Target target, AnimalPicker.Choice choice) {
        if (target instanceof AnimalPicker.ForBase
                || replacedBy(target, choice.animal().type()) != null) {
            return null;
        }
        return sampleOf(choice.animal()).getDonorLabel();
    }

    /**
     * Returns what a pick of the open picker fills after the candidate changed: the donor that the
     * row has now, else the earlier one that an older genome of the server brought back. With none
     * of them in the mix it is the new donor again that the player opened the picker for, or null
     * for a filled row, whose donor is gone: a swap never becomes an addition. Null also when two
     * earlier ones are in the mix, because one of them is then in another row.
     *
     * @param opened what the player opened the picker for
     * @param current what a pick filled before the change, or null
     * @param rowDonors the animals that the row had since the picker opened
     * @param candidate the new candidate
     */
    static AnimalPicker.@Nullable Target settled(
            AnimalPicker.Target opened,
            AnimalPicker.@Nullable Target current,
            List<EntityType<?>> rowDonors,
            DinoData candidate) {
        if (current instanceof AnimalPicker.ForSwap swap) {
            DinoData.EntityInfo inMix = EditModel.donorKey(candidate, swap.replaced().type());
            if (inMix != null) {
                return new AnimalPicker.ForSwap(inMix);
            }
        }
        List<DinoData.EntityInfo> earlier =
                rowDonors.stream()
                        .distinct()
                        .map(animal -> EditModel.donorKey(candidate, animal))
                        .filter(Objects::nonNull)
                        .toList();
        if (!earlier.isEmpty()) {
            return earlier.size() == 1 ? new AnimalPicker.ForSwap(earlier.getFirst()) : null;
        }
        return opened instanceof AnimalPicker.ForSwap ? null : opened;
    }

    /** The row of an animal with one sampled coat, with its variant: a click picks it. */
    private AnimalPicker.Choice oneCoat(
            AnimalPicker.Target target, DinoData candidate, Collection<DriveData.Entry> onlyCoat) {
        DriveData.Entry entry = onlyCoat.iterator().next();
        DinoData.EntityInfo animal = animalOf(entry);
        DinoData.EntityInfo replaced = replacedBy(target, animal.type());
        AnimalPicker.State state = AnimalPicker.State.PICKABLE;
        if (replaced != null && isSameCoat(animal, replaced)) {
            animal = replaced;
            state = AnimalPicker.State.CHOSEN;
        } else if (isInAnotherRow(target, candidate, animal.type())) {
            state = AnimalPicker.State.IN_MIX;
        }
        return new AnimalPicker.Choice(
                animal,
                sampleOf(animal).getDonorLabel(),
                state == AnimalPicker.State.IN_MIX
                        ? Component.translatable(AnimalPicker.IN_MIX_KEY)
                        : AnimalPicker.percentText(entry.percentHundredths()),
                this.pool.colours().apply(animal),
                state,
                false,
                0);
    }

    /**
     * The row of an animal with more sampled coats: a click lists them. Its swatch is the coat in
     * the mix, else the first coat of the list.
     */
    private AnimalPicker.Choice manyCoats(
            AnimalPicker.Target target, DinoData candidate, EntityType<?> type) {
        List<AnimalPicker.Choice> coats = coats(target, type);
        DinoData.EntityInfo inMix = EditModel.donorKey(candidate, type);
        DinoData.EntityInfo shown = inMix != null ? inMix : coats.getFirst().animal();
        AnimalPicker.State state = AnimalPicker.State.PICKABLE;
        if (replacedBy(target, type) != null) {
            state = AnimalPicker.State.CHOSEN;
        } else if (isInAnotherRow(target, candidate, type)) {
            state = AnimalPicker.State.IN_MIX;
        }
        return new AnimalPicker.Choice(
                shown,
                type.getDescription(),
                state == AnimalPicker.State.IN_MIX
                        ? Component.translatable(AnimalPicker.IN_MIX_KEY)
                        : Component.translatable(AnimalPicker.COATS_KEY, coats.size()),
                this.pool.colours().apply(shown),
                state,
                false,
                coats.size());
    }

    /**
     * The drive entries that a donor pick can take, by animal and then by coat colour: of the
     * entries of one coat, such as a horse's markings, the one with the most DNA.
     */
    private static Map<EntityType<?>, Map<String, DriveData.Entry>> sampledCoats(
            AnimalPicker.Pool pool) {
        Map<EntityType<?>, Map<String, DriveData.Entry>> animals = new LinkedHashMap<>();
        for (String id : pool.drive().ids()) {
            DriveData.Entry entry = pool.drive().entry(id);
            if (entry == null
                    || entry.percentHundredths() <= 0
                    || pool.isDinosaur().test(entry.entityType())
                    || pool.table().of(entry.entityType()) == null) {
                continue;
            }
            animals.computeIfAbsent(entry.entityType(), _ -> new LinkedHashMap<>())
                    .merge(coatOf(entry.variant()), entry, DonorChoices::withMostDna);
        }
        return animals;
    }

    private static DriveData.Entry withMostDna(DriveData.Entry first, DriveData.Entry next) {
        return next.percentHundredths() > first.percentHundredths() ? next : first;
    }

    /** Returns the coat of a variant id; a sample with no variant is a coat of its own. */
    private static String coatOf(@Nullable String variant) {
        return variant == null ? "" : AnimalVariants.coatKey(variant);
    }

    private static boolean isSameCoat(DinoData.EntityInfo one, DinoData.EntityInfo other) {
        return one.type() == other.type() && coatOf(one.variant()).equals(coatOf(other.variant()));
    }

    /** Returns the donor that a pick takes out when it is of the type, else null. */
    private static DinoData.@Nullable EntityInfo replacedBy(
            AnimalPicker.Target target, EntityType<?> type) {
        return target instanceof AnimalPicker.ForSwap swap && swap.replaced().type() == type
                ? swap.replaced()
                : null;
    }

    /** True for an animal in the mix that is not the target's own donor: one animal joins once. */
    private static boolean isInAnotherRow(
            AnimalPicker.Target target, DinoData candidate, EntityType<?> type) {
        return replacedBy(target, type) == null && EditModel.donorKey(candidate, type) != null;
    }

    private static DinoData.EntityInfo animalOf(DriveData.Entry entry) {
        return new DinoData.EntityInfo(entry.entityType(), entry.variant());
    }

    /** Returns a sample of the animal, which has its names. */
    private static DNAData sampleOf(DinoData.EntityInfo animal) {
        DNAData sample = new DNAData();
        sample.setEntityType(animal.type());
        sample.setVariant(animal.variant());
        return sample;
    }
}
