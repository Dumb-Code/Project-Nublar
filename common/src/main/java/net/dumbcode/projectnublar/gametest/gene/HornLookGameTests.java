package net.dumbcode.projectnublar.gametest.gene;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.EggOrigin;
import net.dumbcode.projectnublar.api.dinosaur.HornLook;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.LookChoices;
import net.dumbcode.projectnublar.api.dinosaur.Phenotype;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/**
 * GameTest of the horn picks of the Triceratops (F1.5b, D571, D921), from the Edit tab's lists and
 * the server's check to the hatched animal. Run it with {@code /test run
 * projectnublar:thehatchedtriceratopshasthepickedhorns}.
 */
public final class HornLookGameTests {
    /** The Sequencer's master cell, as the other Sequencer tests place it in the herd arena. */
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);

    private static final String PICKED_SET = "horn3";
    private static final String PICKED_COLOUR = "grey";

    /** What {@link HornLook#set} and {@link HornLook#colour} give for the two picks. */
    private static final int SET_NUMBER = 3;

    private static final int COLOUR_PLACE = 1;

    /** The eggs to try for one that hatches into an animal with other horns of its own. */
    private static final int MAX_EGGS = 1000;

    private HornLookGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * With the tester's Triceratops drive the server stores a pick of the third horn set in grey,
     * and the egg of that genome hatches a Triceratops that has both, though its own UUID gives
     * another set and another colour. The renderer asks the animal for the same two numbers. The
     * two lists offer every horn set and horn colour.
     */
    public static void theHatchedTriceratopsHasThePickedHorns(GameTestHelper helper) {
        EntityType<?> triceratops = EntityInit.TRICERATOPS.get();
        SpeciesData data = SpeciesRegistry.get(triceratops);
        BaseSpecies species = BaseSpecies.of(triceratops, SpeciesRegistry::get);
        helper.assertValueEqual(
                EditRules.lookEntries(LookChoice.HORN_SET, species),
                HornLook.SETS,
                "the Horn set list");
        helper.assertValueEqual(
                EditRules.lookEntries(LookChoice.HORN_COLOUR, species),
                HornLook.COLOURS,
                "the Horn colour list");

        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, testerDrive(helper, triceratops));
        LookChoices picks =
                new LookChoices(
                        Phenotype.NONE,
                        Optional.of(PICKED_SET),
                        Optional.of(PICKED_COLOUR),
                        List.of());
        DinoData wish = DefaultBase.cleanGenome(triceratops).withLookChoices(picks);
        helper.assertValueEqual(
                sequencer.applyEdit(wish, species), EditVerdict.OK, "the edit with the horn picks");

        UUID egg = eggOfOtherHorns(helper, data);
        EggHatch.Result baby = EggHatch.roll(sequencer.getDinoData(), data, egg, EggOrigin.LAB);
        helper.assertTrue(baby.hatched(), "the egg did not hatch");
        DinoData genome = baby.rolled();
        helper.assertValueEqual(genome.lookChoices(), picks, "the baby's look picks");
        helper.assertValueEqual(
                HornLook.set(genome, baby.babyId()), SET_NUMBER, "the baby's horn set");
        helper.assertValueEqual(
                HornLook.colour(genome, baby.babyId()), COLOUR_PLACE, "the baby's horn colour");

        Dinosaur animal = hatchling(helper, triceratops, baby);
        helper.assertValueEqual(animal.hornSet(), SET_NUMBER, "the horn set on the animal");
        helper.assertValueEqual(animal.hornColour(), COLOUR_PLACE, "the horn colour on the animal");
        helper.succeed();
    }

    /** Makes the animal of a hatch as the placed egg does, but puts it in no level. */
    private static Dinosaur hatchling(
            GameTestHelper helper, EntityType<?> type, EggHatch.Result baby) {
        Entity made = type.create(helper.getLevel(), EntitySpawnReason.BREEDING);
        if (!(made instanceof Dinosaur animal)) {
            throw helper.assertionException(Component.literal("the hatch made " + made));
        }
        animal.setUUID(baby.babyId());
        animal.prepareHatchling(baby.rolled());
        return animal;
    }

    /** Returns the drive that {@code /projectnublar drive <dinosaur>} gives a player. */
    private static ItemStack testerDrive(GameTestHelper helper, EntityType<?> dinosaur) {
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        MinecraftServer server = helper.getLevel().getServer();
        CommandSourceStack source =
                server.createCommandSourceStack().withEntity(player).withSuppressedOutput();
        server.getCommands()
                .performPrefixedCommand(
                        source, "projectnublar drive " + EntityType.getKey(dinosaur).getPath());
        ItemStack drive = player.getInventory().getItem(0);
        helper.assertTrue(drive.is(ItemInit.HARD_DRIVE.get()), "the command gave " + drive);
        return drive;
    }

    /**
     * Returns the id of an egg that hatches, and whose baby would have neither the picked set nor
     * the picked colour by its UUID alone: the horns that the test sees come from the picks.
     */
    private static UUID eggOfOtherHorns(GameTestHelper helper, SpeciesData data) {
        DinoData unpicked = DefaultBase.cleanGenome(EntityInit.TRICERATOPS.get());
        double rate = EggHatch.rate(data, EggOrigin.LAB);
        for (int i = 0; i < MAX_EGGS; i++) {
            UUID egg = UUID.nameUUIDFromBytes(("horn-egg-" + i).getBytes(StandardCharsets.UTF_8));
            UUID baby = EggHatch.babyId(egg);
            if (EggHatch.hatches(egg, rate)
                    && HornLook.set(unpicked, baby) != SET_NUMBER
                    && HornLook.colour(unpicked, baby) != COLOUR_PLACE) {
                return egg;
            }
        }
        throw helper.assertionException(
                Component.literal("no egg of " + MAX_EGGS + " hatches with other horns"));
    }
}
