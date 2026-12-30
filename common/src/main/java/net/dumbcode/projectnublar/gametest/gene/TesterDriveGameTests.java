package net.dumbcode.projectnublar.gametest.gene;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.CrestLook;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.PigmentCondition;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * GameTest of {@code /projectnublar drive <dinosaur>} (F1.4d A5): for each dinosaur the command
 * gives a Hard Drive that opens every control of the Edit tab. It lives in this package because no
 * other package of the mod names it, so it may use the gene and edit rules.
 */
public final class TesterDriveGameTests {
    private static final BlockPos PLAYER = new BlockPos(6, 1, 6);
    private static final double FULL_PERCENT = 100;

    /** An edit inside the slider range at 100 % DNA, in percent. */
    private static final double SMALL_EDIT = 5;

    /** The edits of the horn set, the horn colour and the yellow tips, one each. */
    private static final int HORN_EDITS = 3;

    /** The edit of the pigment pick: an animal has one picked condition at most. */
    private static final int PIGMENT_EDITS = 1;

    /** Every condition that the Pigment row can offer. */
    private static final int CONDITIONS = 14;

    private TesterDriveGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * The command's drive opens the edit of each gene, the colours, the Phenotype gene with every
     * pigment condition and the special genes of every dinosaur, and the three horn lists of the
     * Triceratops only, with the crests of the Parasaurolophus in the place of the horn sets. It
     * has an edit slot for each edit, and the server's check takes a genome with all of them at
     * once.
     */
    public static void theDriveOpensEveryEdit(GameTestHelper helper) {
        Set<EntityType<?>> dinosaurs =
                Set.of(
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get(),
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.PARASAUROLOPHUS.get());
        helper.assertValueEqual(
                SpeciesRegistry.records().keySet(), dinosaurs, "the loaded species records");
        for (EntityType<?> dinosaur : dinosaurs) {
            assertOpensEveryEdit(helper, dinosaur);
        }
        helper.succeed();
    }

    private static void assertOpensEveryEdit(GameTestHelper helper, EntityType<?> dinosaur) {
        String of = " of " + EntityType.getKey(dinosaur);
        DriveData drive = driveFromCommand(helper, dinosaur);
        GeneTable table = GeneTable.current();
        EditGates gates = NublarConfig.editing().gates();
        BaseSpecies species = BaseSpecies.of(dinosaur, SpeciesRegistry::get);

        helper.assertValueEqual(
                drive.speciesHundredths(dinosaur), DriveData.FULL_HUNDREDTHS, "DNA" + of);
        helper.assertTrue(EditRules.canEdit(FULL_PERCENT, gates), "no gene edit" + of);
        helper.assertTrue(
                EditRules.canColourFreely(drive, FULL_PERCENT, gates), "no free colour" + of);
        helper.assertValueEqual(
                EditRules.pigmentEntries(dinosaur, drive).size(),
                CONDITIONS,
                "the unlocked conditions" + of);
        int mostEdits = HORN_EDITS + PIGMENT_EDITS + EditRules.specialSlots(FULL_PERCENT, gates);
        for (Genes.Gene gene : GeneInit.getList()) {
            if (gene.kind() != GeneKind.GENDER && hasSource(gene, table)) {
                helper.assertTrue(
                        EditRules.isIsolated(drive, gene, table),
                        "the gene " + gene.name() + " is not isolated" + of);
            }
            // Each number gene, the colour gene and the gender take one slot each.
            mostEdits++;
        }
        helper.assertTrue(
                EditRules.editSlots(drive.cloneCount(dinosaur), gates) >= mostEdits,
                "fewer than " + mostEdits + " edit slots" + of);

        assertLists(helper, dinosaur, species, gates);
        DinoData wish = editOfEverything(dinosaur, species, table);
        helper.assertValueEqual(
                EditRules.firstUnhatched(wish, species, drive),
                Optional.empty(),
                "the first variant with no hatch" + of);
        helper.assertValueEqual(
                EditRules.check(wish, new EditContext(drive, table, gates, species)),
                EditVerdict.OK,
                "the check of an edit of everything" + of);
    }

    private static void assertLists(
            GameTestHelper helper, EntityType<?> dinosaur, BaseSpecies species, EditGates gates) {
        boolean horns = dinosaur == EntityInit.TRICERATOPS.get();
        for (LookChoice choice : LookChoice.values()) {
            boolean open =
                    switch (choice) {
                        case PHENOTYPE, SPECIAL_GENE -> true;
                        case HORN_SET -> horns || species.hasCrests();
                        case HORN_COLOUR, YELLOW_TIPS -> horns;
                    };
            helper.assertValueEqual(
                    EditRules.isOpen(choice, FULL_PERCENT, species, gates),
                    open,
                    choice + " open for " + EntityType.getKey(dinosaur));
        }
    }

    /** Runs the command as a player and returns what the drive in the player's inventory holds. */
    private static DriveData driveFromCommand(GameTestHelper helper, EntityType<?> dinosaur) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, PLAYER);
        MinecraftServer server = helper.getLevel().getServer();
        CommandSourceStack source =
                server.createCommandSourceStack().withEntity(player).withSuppressedOutput();
        server.getCommands()
                .performPrefixedCommand(
                        source, "projectnublar drive " + EntityType.getKey(dinosaur).getPath());
        ItemStack drive = player.getInventory().getItem(0);
        helper.assertTrue(
                drive.is(ItemInit.HARD_DRIVE.get()),
                "the command for " + EntityType.getKey(dinosaur) + " gave " + drive);
        return DriveData.fromStack(drive);
    }

    /**
     * Returns a genome with an edit of each gene that the species may edit, a sure gender, a
     * pigment pick and, for a species with horns, a pick from each horn list.
     */
    private static DinoData editOfEverything(
            EntityType<?> dinosaur, BaseSpecies species, GeneTable table) {
        DinoData wish = new DinoData();
        wish.setBaseDino(dinosaur);
        wish.setBasePercentage(FULL_PERCENT);
        for (Genes.Gene gene : GeneInit.getList()) {
            boolean refusedJump = species.noDonorJump() && gene == GeneInit.JUMP.get();
            if (gene.kind() == GeneKind.NUMBER && hasSource(gene, table) && !refusedJump) {
                wish.addGeneValue(gene, SMALL_EDIT);
            }
        }
        DinoData male = wish.withGenderChoice(GenderChoice.MALE, true);
        List<VariantLayer> layers = EditRules.colourLayers(male, species);
        return male.withLayerColours(Map.of(layers.getFirst(), LayerColour.of(0x3A5F2B)))
                .withLookChoices(looksOfEverything(species));
    }

    private static LookChoices looksOfEverything(BaseSpecies species) {
        Phenotype albino = Phenotype.NONE.withPigment(PigmentCondition.ALBINO);
        if (species.hasCrests()) {
            return new LookChoices(
                    albino,
                    Optional.of(CrestLook.SHAPES.getFirst()),
                    Optional.empty(),
                    Optional.empty(),
                    List.of());
        }
        return species.hornLists()
                ? new LookChoices(
                        albino,
                        Optional.of(HornLook.SETS.getFirst()),
                        Optional.of(HornLook.COLOURS.getFirst()),
                        Optional.of(true),
                        List.of())
                : LookChoices.NONE.withPhenotype(albino);
    }

    /** Returns whether a drive can isolate the gene: an animal gives it, or fish colours do. */
    private static boolean hasSource(Genes.Gene gene, GeneTable table) {
        return DriveData.isColourGene(gene) || !table.donors(gene).isEmpty();
    }
}
