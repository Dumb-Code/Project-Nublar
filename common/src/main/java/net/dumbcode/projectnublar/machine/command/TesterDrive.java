package net.dumbcode.projectnublar.machine.command;

import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * The Hard Drive of {@code /projectnublar drive <dinosaur>}: one that opens every control of the
 * Sequencer's Edit tab for a dinosaur, so a tester need not sequence and hatch for it.
 */
final class TesterDrive {
    private static final double FULL_PERCENT = 100;
    private static final double FULL_SAMPLE = 1;

    /** The saved form's name of the fish colours ({@link DriveData#CODEC}), a frozen contract. */
    private static final String FISH_COLOURS_KEY = "fish_colours";

    /**
     * The edits of no number gene and no special gene: colour, gender, horn set, horn colour,
     * yellow tips and pigment condition.
     */
    private static final int LOOK_EDITS = 6;

    private TesterDrive() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns a Hard Drive with 100 % DNA of {@code dinosaur} and of every animal that gives a
     * gene, every fish colour of the colour gene, a hatch of each look variant of the dinosaur,
     * each pigment condition unlocked, and enough hatches for an edit of everything at once. The
     * drive has no id, as a new drive has none. It needs the loaded species records.
     *
     * @param dinosaur one of the mod's dinosaurs
     * @param table the gene data that names the animals that give the genes
     * @param gates the editing values that set how many clones open an edit slot
     */
    static ItemStack of(EntityType<?> dinosaur, GeneTable table, EditGates gates) {
        DriveData data = withEveryFishColour().withSample(fullSample(dinosaur));
        for (EntityType<?> donor : table.animals().keySet()) {
            data = data.withSample(fullSample(donor));
        }
        BaseSpecies species = BaseSpecies.of(dinosaur, SpeciesRegistry::get);
        for (String variant : species.variants()) {
            data = data.withHatch(dinosaur, variant);
        }
        for (PigmentCondition condition : PigmentCondition.values()) {
            if (condition != PigmentCondition.NORMAL) {
                data = data.withUnlockedPigment(dinosaur, condition);
            }
        }
        int edits = mostEdits(gates);
        while (EditRules.editSlots(data.cloneCount(dinosaur), gates) < edits) {
            data = data.withHatch(dinosaur, species.variants().getFirst());
        }
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        data.saveTo(drive);
        return drive;
    }

    /**
     * Returns an empty drive with every fish colour. It comes in through the saved form, because a
     * sample has the colours of one fish only.
     */
    private static DriveData withEveryFishColour() {
        CompoundTag saved = new CompoundTag();
        saved.store(FISH_COLOURS_KEY, DyeColor.CODEC.listOf(), EditRules.colourNeeds());
        return DriveData.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
    }

    private static DNAData fullSample(EntityType<?> animal) {
        DNAData sample = new DNAData();
        sample.setEntityType(animal);
        sample.setDnaPercentage(FULL_SAMPLE);
        return sample;
    }

    /**
     * Returns the most edit slots that one genome can use ({@code DinoData.editCount}): every
     * number gene, the look edits and a special gene in each special slot.
     */
    private static int mostEdits(EditGates gates) {
        int edits = LOOK_EDITS + EditRules.specialSlots(FULL_PERCENT, gates);
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() == GeneKind.NUMBER) {
                edits++;
            }
        }
        return edits;
    }
}
