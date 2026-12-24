package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The picks of the Pigment row of the Phenotype list ({@link ChoiceList.Layers}): "none", then each
 * condition that the drive has unlocked, such as albino. A null condition stands for "none". Pure
 * functions of the page's model.
 */
final class PigmentPicks {
    private static final String KEY = GeneGrid.KEY;

    /** The name of the row. */
    static final Component ROW = Component.translatable(KEY + "pigment");

    private PigmentPicks() {
        throw new AssertionError("No PigmentPicks instances");
    }

    /** Returns the conditions that the row offers: the server's check reads the same list. */
    static List<PigmentCondition> entries(EditModel model) {
        return EditRules.pigmentEntries(model.candidate().getBaseDino(), model.sources().drive());
    }

    /**
     * Returns the candidate with a pigment condition, which the clone then shows for sure. It takes
     * an edit slot. The other picks stay.
     *
     * @param model the page's model
     * @param condition the condition, or null to take the pick off
     * @return a new genome; the candidate as it is below 100 % DNA, with no free slot, or for a
     *     condition that the drive has not unlocked
     */
    static DinoData pick(EditModel model, @Nullable PigmentCondition condition) {
        DinoData genome = model.candidate();
        if (!model.isLookOpen(LookChoice.PHENOTYPE)
                || (condition != null && !entries(model).contains(condition))) {
            return genome;
        }
        Phenotype next = genome.lookChoices().phenotype().withPigment(condition);
        return ChoiceList.withFreeSlot(model, ChoiceList.withPicked(model, next));
    }

    /**
     * Returns the entry that a click on the row goes to: "none" follows the last condition, and a
     * condition that the drive does not have.
     */
    static @Nullable PigmentCondition next(EditModel model, @Nullable PigmentCondition picked) {
        List<PigmentCondition> entries = entries(model);
        int place = picked == null ? 0 : entries.indexOf(picked) + 1;
        boolean isUnlisted = picked != null && place == 0;
        return isUnlisted || place >= entries.size() ? null : entries.get(place);
    }

    /**
     * Returns why a click on the row changes nothing: too little DNA, no condition unlocked or no
     * free edit slot; null when it does change the pick.
     */
    static @Nullable Component locked(EditModel model, @Nullable PigmentCondition picked) {
        if (!model.isLookOpen(LookChoice.PHENOTYPE)) {
            return GeneGrid.needs(ROW, GeneGrid.PHENOTYPE_DNA);
        }
        if (picked != null) {
            return null;
        }
        if (entries(model).isEmpty()) {
            return Component.translatable(KEY + "pigment.hatch");
        }
        return model.editSlotsFree() == 0 ? ChoiceList.NO_SLOT : null;
    }

    /** Returns the name of a condition, "Albino", or "None". */
    static Component name(@Nullable PigmentCondition condition) {
        if (condition == null) {
            return Component.translatable(KEY + "pigment.none");
        }
        return Component.translatable(
                "pigment_condition." + Constants.MODID + "." + condition.getSerializedName());
    }
}
