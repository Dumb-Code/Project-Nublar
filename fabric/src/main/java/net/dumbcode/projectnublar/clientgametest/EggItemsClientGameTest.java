package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.Species;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

/**
 * F1.9 P15 and P16 (D894): the names and the tooltips of the two egg items, and the Eggs creative
 * tab.
 *
 * <p>P15: a survival player holds a male and a female incubated egg of each of the six species and
 * an unincubated Velociraptor egg with a donor and an edit. Each incubated egg has the name "{@code
 * <Species>} Egg", its sex and the species' hatch chance, and no other line; the unincubated egg
 * has its species, donor, edit, sex and the incubation-failure line. No line holds a translation
 * key or an unfilled place. The player then points the mouse at three of them, and the screen draws
 * each line of the tooltip.
 *
 * <p>P16: the open Eggs tab shows, for each species, one male and one female incubated egg and no
 * other incubated egg.
 *
 * <ul>
 *   <li>{@code f19_p15_incubated_male}: the tooltip "Tyrannosaurus Egg" with the lines "Male" and
 *       "Hatch chance: N%".
 *   <li>{@code f19_p15_incubated_female}: the same tooltip with "Female" in place of "Male".
 *   <li>{@code f19_p15_unincubated}: the tooltip of the unincubated Velociraptor egg with a donor
 *       line, an edit line and "Incubation failure: N%".
 *   <li>{@code f19_p16_eggs_tab}: the open Eggs tab with fourteen icons: one Cracked Artificial
 *       Egg, twelve incubated eggs and one Dev Stick; none is checkered.
 * </ul>
 */
public final class EggItemsClientGameTest implements FabricClientGameTest {
    private static final int FIRST_SLOT = 9;
    private static final double DONOR_PERCENT = 20;
    private static final double SPEED_PERCENT = 30;

    /** The names that the player reads; the D894 example is "Tyrannosaurus Egg". */
    private static final Map<Species, String> NAMES =
            Map.of(
                    Species.BRACHIOSAURUS, "Brachiosaurus",
                    Species.TYRANNOSAURUS, "Tyrannosaurus",
                    Species.TRICERATOPS, "Triceratops",
                    Species.GALLIMIMUS, "Gallimimus",
                    Species.VELOCIRAPTOR, "Velociraptor",
                    Species.DILOPHOSAURUS, "Dilophosaurus");

    /** A translation key such as {@code gene.projectnublar.speed}, or an unfilled {@code %s}. */
    private static final Pattern RAW_TEXT =
            Pattern.compile("[a-z_]+\\.(projectnublar|minecraft)\\.|%(\\d\\$)?s");

    /** An edit's line: the name of the gene and its percent. */
    private static final Pattern EDIT_LINE =
            Pattern.compile("(?!Donor|Incubation)[A-Z][A-Za-z ]+: -?\\d+%");

    private static final Pattern FAILURE_LINE = Pattern.compile("Incubation failure: \\d{1,3}%");

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            SyringeScene scene = new SyringeScene(context, world);
            PlayerInput input = new PlayerInput(context, world);
            try (Restore _ = scene.scene.window(ProcessorScene.LARGE_ICONS)) {
                tooltips(scene, input);
                creativeTab(scene.scene, input);
            }
        }
    }

    private static void tooltips(SyringeScene scene, PlayerInput input) {
        input.gameMode(GameType.SURVIVAL);
        List<SpeciesEgg> eggs = new ArrayList<>();
        Map<Integer, ItemStack> stacks = new HashMap<>();
        for (Species species : Species.values()) {
            for (GenderChoice choice : List.of(GenderChoice.MALE, GenderChoice.FEMALE)) {
                stacks.put(FIRST_SLOT + eggs.size(), species.stack(choice));
                eggs.add(new SpeciesEgg(species, choice));
            }
        }
        int unincubated = FIRST_SLOT + eggs.size();
        stacks.put(unincubated, unincubatedEgg());
        input.give(stacks);

        input.context.runOnClient(client -> {
            for (int index = 0; index < eggs.size(); index++) {
                checkIncubated(client, FIRST_SLOT + index, eggs.get(index));
            }
            checkUnincubated(client, unincubated);
        });
        int male = eggs.indexOf(new SpeciesEgg(Species.TYRANNOSAURUS, GenderChoice.MALE));
        int female = eggs.indexOf(new SpeciesEgg(Species.TYRANNOSAURUS, GenderChoice.FEMALE));
        show(scene, FIRST_SLOT + male, "f19_p15_incubated_male");
        show(scene, FIRST_SLOT + female, "f19_p15_incubated_female");
        show(scene, unincubated, "f19_p15_unincubated");
    }

    /** Points the mouse at an inventory slot, requires each line of its tooltip; a picture. */
    private static void show(SyringeScene scene, int slot, String picture) {
        List<String> lines = scene.context.computeOnClient(client -> eggLines(client, slot));
        scene.showTooltip(slot, lines, picture);
    }

    /** Returns a Velociraptor egg with a donor and an edit, so that all line types show. */
    private static ItemStack unincubatedEgg() {
        DinoData genome =
                DefaultBase.cleanGenome(Species.VELOCIRAPTOR.type())
                        .withGenderChoice(GenderChoice.FEMALE, true);
        genome.setBasePercentage(100 - DONOR_PERCENT);
        genome.addEntity(new DinoData.EntityInfo(EntityTypes.CHICKEN, null), DONOR_PERCENT);
        genome.setGeneValue(GeneInit.SPEED.get(), SPEED_PERCENT);
        ItemStack stack = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        genome.saveTo(stack);
        return stack;
    }

    private static void checkIncubated(Minecraft client, int slot, SpeciesEgg egg) {
        String name = NAMES.get(egg.species());
        var projection = Dinosaur.speciesProjection(egg.species().type());
        require(projection != null, "The client has no data of " + egg.species());
        List<String> expected =
                List.of(
                        name + " Egg",
                        egg.choice() == GenderChoice.MALE ? "Male" : "Female",
                        "Hatch chance: " + Math.round(projection.labHatchSuccess() * 100) + "%");
        List<String> lines = eggLines(client, slot);
        require(lines.equals(expected), egg + " has the tooltip " + lines + ", not " + expected);
    }

    private static void checkUnincubated(Minecraft client, int slot) {
        List<String> lines = eggLines(client, slot);
        require(
                lines.contains("Velociraptor")
                        && lines.contains("Female")
                        && lines.contains("Donor: Chicken (20%)")
                        && lines.stream().anyMatch(line -> EDIT_LINE.matcher(line).matches())
                        && lines.stream().anyMatch(line -> FAILURE_LINE.matcher(line).matches()),
                "The unincubated egg has the tooltip " + lines);
        require(
                lines.stream().noneMatch(line -> line.startsWith("Hatch chance")),
                "The unincubated egg shows a hatch chance: " + lines);
    }

    /** Returns the tooltip of an inventory slot; fails on a raw translation key in it. */
    private static List<String> eggLines(Minecraft client, int slot) {
        ItemStack stack = client.player.getInventory().getItem(slot);
        ItemQuads.of(client, stack);
        List<String> lines = SyringeScene.tooltip(client, stack);
        for (String line : lines) {
            require(!RAW_TEXT.matcher(line).find(), "The tooltip has raw text: " + lines);
        }
        return lines;
    }

    private static void creativeTab(ProcessorScene scene, PlayerInput input) {
        input.gameMode(GameType.CREATIVE);
        input.context.runOnClient(client ->
                client.gui.setScreen(
                        new CreativeModeInventoryScreen(
                                client.player,
                                client.player.connection.enabledFeatures(),
                                client.options.operatorItemsTab().get())));
        input.context.waitForScreen(CreativeModeInventoryScreen.class);
        input.context.runOnClient(
                client -> creativeScreen(client).setSelectedTab(CreativeTabInit.EGG_TAB.get()));
        scene.parkMouse();
        input.context.waitTicks(2);
        input.context.runOnClient(EggItemsClientGameTest::checkTab);
        scene.capture("f19_p16_eggs_tab");
        input.context.runOnClient(client -> client.gui.screen().onClose());
    }

    private static CreativeModeInventoryScreen creativeScreen(Minecraft client) {
        if (client.gui.screen() instanceof CreativeModeInventoryScreen screen) {
            return screen;
        }
        throw new IllegalStateException("The creative inventory is closed");
    }

    /** Requires the twelve incubated eggs in the grid that shows, each with its name and icon. */
    private static void checkTab(Minecraft client) {
        CreativeModeInventoryScreen screen = creativeScreen(client);
        require(
                screen.getSelectedTab() == CreativeTabInit.EGG_TAB.get(),
                "The Eggs tab is not open");
        List<String> missing = new ArrayList<>();
        for (Species species : Species.values()) {
            missing.add(NAMES.get(species) + " Egg MALE");
            missing.add(NAMES.get(species) + " Egg FEMALE");
        }
        for (Slot slot : screen.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (slot.container == client.player.getInventory()
                    || !stack.is(ItemInit.INCUBATED_EGG.get())) {
                continue;
            }
            ItemQuads.of(client, stack);
            DinoData genome =
                    EggHatch.validGenome(stack)
                            .orElseThrow(() ->
                                    new IllegalStateException("The tab shows an empty " + stack));
            String shown = stack.getHoverName().getString() + " " + genome.genderChoice();
            require(missing.remove(shown), "The Eggs tab shows a second or unknown " + shown);
        }
        require(missing.isEmpty(), "The Eggs tab does not show " + missing);
    }

    /**
     * One incubated egg of the player.
     *
     * @param species the species that it holds
     * @param choice the sure pick of its sex
     */
    private record SpeciesEgg(Species species, GenderChoice choice) {}
}
