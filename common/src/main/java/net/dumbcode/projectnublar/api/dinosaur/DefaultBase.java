package net.dumbcode.projectnublar.api.dinosaur;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The base dinosaur of a genome that has none yet: one rule for the Edit tab and the server (the
 * lead's bug of 2026-12-13). The edits of another drive take it too when the drive in the slot
 * cannot make their dinosaur ({@link #forEdits}). A Sequencer that no edit has touched holds a
 * genome with no base, which its save and sync give the Pig ({@code DinoData.CODEC}, P131). The
 * Edit tab starts such a genome from a clean genome of the default base ({@link #cleanGenome},
 * D840) and sends it to the server when the tab shows; at Begin the server stores the same default
 * when no Edit tab sent one, so the synthesized embryo has the base that the Edit tab shows. When
 * the drive gives no default base at the clone threshold, Begin refuses the genome ({@link
 * #missing}), so synthesis never prints a genome with no dinosaur base.
 */
public final class DefaultBase {
    private static final double FULL_PERCENT = 100D;
    private static final double HUNDREDTHS_PER_PERCENT = 100D;

    private DefaultBase() {
        throw new AssertionError("No DefaultBase instances");
    }

    /**
     * Returns the base dinosaur that a genome with no dinosaur base takes: {@code selected} when it
     * is a dinosaur on the drive with DNA at the clone threshold ({@link EditRules#canClone}); else
     * the first such dinosaur of the drive by id; else the first dinosaur of the drive by id, which
     * the Edit tab shows with too little DNA to edit and the server refuses as a base. By id, not
     * by the shown name, so a server with no lang file of the mod picks the dinosaur that its
     * client picks.
     *
     * @param drive the drive in the slot
     * @param isDinosaur true for a dinosaur of the mod ({@link #isDinosaur})
     * @param gates the editing values
     * @param selected the dinosaur that the Sequence tab selects, or null; the server has none
     * @return the base, or null when the drive has no dinosaur DNA
     * @throws NullPointerException if {@code drive}, {@code isDinosaur} or {@code gates} is null
     */
    public static @Nullable EntityType<?> of(
            DriveData drive,
            Predicate<EntityType<?>> isDinosaur,
            EditGates gates,
            @Nullable EntityType<?> selected) {
        Objects.requireNonNull(drive, "drive");
        Objects.requireNonNull(isDinosaur, "isDinosaur");
        Objects.requireNonNull(gates, "gates");
        List<EntityType<?>> dinosaurs = dinosaursById(drive, isDinosaur);
        if (selected != null && dinosaurs.contains(selected) && clonable(drive, selected, gates)) {
            return selected;
        }
        for (EntityType<?> dinosaur : dinosaurs) {
            if (clonable(drive, dinosaur, gates)) {
                return dinosaur;
            }
        }
        return dinosaurs.isEmpty() ? null : dinosaurs.getFirst();
    }

    /**
     * Returns the base dinosaur that the Edit data have on the drive in the slot, the one rule of
     * the Edit tab, the risk line and Begin. It is the dinosaur of the Edit data. There are two
     * exceptions, and both take the drive's own dinosaur ({@link #of}): Edit data with no dinosaur
     * base, and edits of another drive ({@link EditRules#isOfAnotherDrive}) when the drive in the
     * slot has too little DNA of their base to make it. When that drive can make no dinosaur at
     * all, the base stays, so Begin says that DNA is missing. The base stays with an empty slot
     * too. The rule only reads: the stored edits keep their base for their own drive.
     *
     * @param stored the Sequencer's stored Edit data
     * @param drive the drive in the slot, {@link DriveData#EMPTY} for none
     * @param isDinosaur true for a dinosaur of the mod ({@link #isDinosaur})
     * @param gates the editing values
     * @param selected the dinosaur that the Sequence tab selects, or null; it counts only where the
     *     drive's own dinosaur does
     * @return the base, or null when the Edit data have none and the drive has no dinosaur DNA
     */
    public static @Nullable EntityType<?> forEdits(
            DinoData stored,
            DriveData drive,
            Predicate<EntityType<?>> isDinosaur,
            EditGates gates,
            @Nullable EntityType<?> selected) {
        EntityType<?> base = stored.getBaseDino();
        boolean hasBase = base != null && isDinosaur.test(base);
        if (hasBase && (!EditRules.isOfAnotherDrive(stored, drive) || makes(drive, base, gates))) {
            return base;
        }
        EntityType<?> own = of(drive, isDinosaur, gates, selected);
        return hasBase && (own == null || !makes(drive, own, gates)) ? base : own;
    }

    /**
     * Returns whether the server takes a request of the Edit tab that names the dinosaur which the
     * tab shows, such as a press of Random. It takes only a request for the base that the Edit data
     * have on the drive in the slot ({@link #forEdits}). Where the drive's own dinosaur is the
     * base, that is each dinosaur that the drive can make. Where the stored edits give the base, a
     * request for another dinosaur comes from a page that shows older edits.
     *
     * @param stored the Sequencer's stored Edit data
     * @param drive the drive in the slot
     * @param isDinosaur true for a dinosaur of the mod ({@link #isDinosaur})
     * @param gates the editing values
     * @param shown the dinosaur that the request names
     * @return {@link EditVerdict#OK}, or the reason of the refusal
     */
    public static EditVerdict checkShown(
            DinoData stored,
            DriveData drive,
            Predicate<EntityType<?>> isDinosaur,
            EditGates gates,
            EntityType<?> shown) {
        EntityType<?> base = forEdits(stored, drive, isDinosaur, gates, shown);
        if (base == shown) {
            return EditVerdict.OK;
        }
        if (!isDinosaur.test(shown)) {
            return EditVerdict.BASE_NOT_DINOSAUR;
        }
        return base != null && base == stored.getBaseDino()
                ? EditVerdict.STALE_VIEW
                : EditVerdict.BASE_BELOW_CLONE_THRESHOLD;
    }

    /** Whether Begin makes the species: it asks for some DNA also with a clone threshold of 0. */
    private static boolean makes(DriveData drive, EntityType<?> type, EditGates gates) {
        return drive.speciesHundredths(type) > 0 && clonable(drive, type, gates);
    }

    /**
     * Returns what a genome with no dinosaur base misses for synthesis: Begin refuses it unless the
     * drive's default base ({@link #of}, with no selection, as the server has none) has DNA at the
     * clone threshold. The server refuses Begin by it, and the Synthesis tab shows why.
     *
     * @param drive the drive in the slot, or null when the slot holds none
     * @param isDinosaur true for a dinosaur of the mod ({@link #isDinosaur})
     * @param gates the editing values
     * @return {@link Missing#NONE} when the default base can be synthesized, else what is missing
     */
    public static Missing missing(
            @Nullable DriveData drive, Predicate<EntityType<?>> isDinosaur, EditGates gates) {
        if (drive == null) {
            return Missing.DRIVE;
        }
        EntityType<?> base = of(drive, isDinosaur, gates, null);
        if (base == null) {
            return Missing.DINOSAUR;
        }
        return clonable(drive, base, gates) ? Missing.NONE : Missing.DNA;
    }

    /**
     * Returns true for a dinosaur of the mod, the only base that an egg can hatch ({@link
     * BaseSpecies}); false for null.
     *
     * @param type an entity type, or null for none
     */
    public static boolean isDinosaur(@Nullable EntityType<?> type) {
        return type != null
                && BaseSpecies.isDinosaurId(EntityType.getKey(type))
                && EntityInit.dinosaurTypes().contains(type);
    }

    /**
     * Returns a clean genome of a base dinosaur (D840): the base at 100 %, with no donor, edit,
     * colour, gender pick or look pick.
     *
     * @param base the base dinosaur
     * @return a new genome
     * @throws NullPointerException if {@code base} is null
     */
    public static DinoData cleanGenome(EntityType<?> base) {
        Objects.requireNonNull(base, "base");
        DinoData genome = new DinoData();
        genome.setBaseDino(base);
        genome.setBasePercentage(FULL_PERCENT);
        return genome;
    }

    /** The dinosaurs of the drive, one per species with any variant, by id. */
    private static List<EntityType<?>> dinosaursById(
            DriveData drive, Predicate<EntityType<?>> isDinosaur) {
        Set<EntityType<?>> species = new LinkedHashSet<>();
        for (String id : drive.ids()) {
            DriveData.Entry entry = drive.entry(id);
            if (entry != null && isDinosaur.test(entry.entityType())) {
                species.add(entry.entityType());
            }
        }
        List<EntityType<?>> sorted = new ArrayList<>(species);
        sorted.sort(
                Comparator.comparing((EntityType<?> type) -> EntityType.getKey(type).toString()));
        return sorted;
    }

    /** What a genome with no dinosaur base misses for synthesis ({@link #missing}). */
    public enum Missing {
        /** Nothing: the drive's default base has DNA at the clone threshold. */
        NONE,
        /** The slot holds no drive. */
        DRIVE,
        /** The drive holds no dinosaur DNA. */
        DINOSAUR,
        /** No dinosaur on the drive has DNA at the clone threshold. */
        DNA
    }

    /** True when the drive holds DNA of the species at the clone threshold, over all variants. */
    private static boolean clonable(DriveData drive, EntityType<?> type, EditGates gates) {
        return EditRules.canClone(drive.speciesHundredths(type) / HUNDREDTHS_PER_PERCENT, gates);
    }
}
