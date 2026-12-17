package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DnaState;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;

/**
 * F1.4d survival inventory hovers.
 *
 * <p>{@code f14d_rex} shows Tyrannosaurus DNA and 50% DNA only. {@code f14d_amber} shows
 * Unidentified DNA and 50% DNA without revealing the animal. {@code f14d_fish} shows Tropical Fish
 * DNA, 100% DNA and Every variant once.
 *
 * <p>{@code f14d_wolf}, {@code f14d_sheep}, {@code f14d_horse} and {@code f14d_llama} show DNA
 * Filled Syringe and 100% DNA from a Pale Wolf, Pink Sheep, Chestnut Horse with White Dots and
 * Creamy Llama respectively. {@code f14d_ssd}, {@code f14d_copper} and {@code f14d_gold} show the
 * names SSD, Power Cable and Gold Power Cable respectively.
 */
public final class F14dNamesClientGameTest implements FabricClientGameTest {
    private static final int SLOT = 10;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = ProcessorScene.createWorld(context)) {
            var test = new SyringeScene(context, world);
            test.survival();
            var rex = new DNAData();
            rex.setEntityType(EntityInit.TYRANNOSAURUS_REX.get());
            rex.setSource(DnaSource.FOSSIL);
            rex.setDnaPercentage(0.5);
            tube(test, rex, "f14d_rex", List.of("Tyrannosaurus DNA", "50% DNA"));

            var amber = new DNAData();
            amber.setEntityType(EntityInit.VELOCIRAPTOR.get());
            amber.setSource(DnaSource.AMBER);
            amber.setState(DnaState.UNIDENTIFIED);
            amber.setDnaPercentage(0.5);
            tube(test, amber, "f14d_amber", List.of("Unidentified DNA", "50% DNA"));

            variant(test, EntityTypes.WOLF, "minecraft:pale", "Pale Wolf", "f14d_wolf");
            variant(test, EntityTypes.SHEEP, "pink", "Pink Sheep", "f14d_sheep");
            variant(
                    test,
                    EntityTypes.HORSE,
                    "chestnut.white_dots",
                    "Chestnut Horse with White Dots",
                    "f14d_horse");
            variant(test, EntityTypes.LLAMA, "creamy", "Creamy Llama", "f14d_llama");

            var fish = new DNAData();
            fish.setEntityType(EntityTypes.TROPICAL_FISH);
            fish.setDnaPercentage(1);
            fish.setAllVariants(DriveData.GENE_COLOURS.stream().map(DyeColor::getName).toList());
            tube(
                    test,
                    fish,
                    "f14d_fish",
                    List.of("Tropical Fish DNA", "100% DNA", "Every variant"));
            hover(test, new ItemStack(ItemInit.SSD.get()), "f14d_ssd", List.of("SSD"));
            hover(
                    test,
                    new ItemStack(BlockInit.POWER_CONDUIT.get()),
                    "f14d_copper",
                    List.of("Power Cable"));
            hover(
                    test,
                    new ItemStack(BlockInit.GOLD_POWER_CONDUIT.get()),
                    "f14d_gold",
                    List.of("Gold Power Cable"));
        }
    }

    private static void tube(SyringeScene test, DNAData sample, String name, List<String> lines) {
        var stack = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(stack);
        hover(test, stack, name, lines);
    }

    private static void variant(
            SyringeScene test, EntityType<?> type, String variant, String donor, String name) {
        hover(
                test,
                F14dWorldLooksClientGameTest.blood(type, variant),
                name,
                List.of("DNA Filled Syringe", "100% " + donor + " DNA"));
    }

    private static void hover(SyringeScene test, ItemStack stack, String name, List<String> lines) {
        test.scene.give(Map.of(SLOT, stack));
        test.awaitClientSlot(SLOT, stack);
        test.context.runOnClient(client -> {
            var actual = SyringeScene.tooltip(client, client.player.getInventory().getItem(SLOT));
            require(
                    !actual.isEmpty()
                            && actual.getFirst().equals(lines.getFirst())
                            && (lines.size() == 1 || actual.equals(lines)),
                    name + " expected " + lines + " but found " + actual);
        });
        test.showTooltip(SLOT, lines, name);
    }
}
