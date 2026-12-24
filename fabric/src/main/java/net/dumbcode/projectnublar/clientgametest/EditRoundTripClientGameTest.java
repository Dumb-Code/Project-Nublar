package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest.hasEdit;
import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.sliders;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesLayers;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntityTypes;

/**
 * F1.5 P5. Reopening the real menu restores the edited genome and its widget values.
 *
 * <p>{@code f15_p5_before} shows the edited Basic view with Brachiosaurus and Turtle at 50% each, a
 * two-part DNA mix bar and the tinted preview.
 *
 * <p>{@code f15_p5_reopened} shows the same shares, mix and tint after opening a new screen.
 */
public final class EditRoundTripClientGameTest implements FabricClientGameTest {
    private static final DinoData.EntityInfo TURTLE =
            new DinoData.EntityInfo(EntityTypes.TURTLE, null);
    private static final int MAX_SHARE = 50;
    private static final int MAX_EDIT = 30;
    private static final int BACK_ROW_CENTRE = 45;
    private static final double PICKED_SATURATION = 0.5;
    private static final double WHEEL_TOLERANCE = 0.04;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                rig(test);
                test.openEdit();
                edit(test);
                var initialScreen = context.computeOnClient(Playtest::screen);
                var before = test.serverGenome();
                checkBasic(test, before);
                test.capture("f15_p5_before");
                test.close();
                test.openEdit();
                context.runOnClient(client ->
                        require(
                                Playtest.screen(client) != initialScreen,
                                "The Edit view reopened on the old screen"));
                checkBasic(test, before);
                test.capture("f15_p5_reopened");
                checkAdvanced(test, before);
            }
        }
    }

    private static void rig(Playtest test) {
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        var brachiosaurus = EntityInit.BRACHIOSAURUS.get();
        var drive = Playtest.sample(EditToHatchClientGameTest.colourDrive(), rex, 1.0);
        // Three clones earn the third slot for Immunity, gender and colour.
        drive =
                Playtest.sample(drive, brachiosaurus, 1.0)
                        .withHatch(brachiosaurus)
                        .withHatch(brachiosaurus)
                        .withHatch(brachiosaurus);
        for (var source : GeneTable.current().donors(GeneInit.IMMUNITY.get())) {
            drive = Playtest.sample(drive, source, 1.0);
        }
        test.place(drive, Playtest.genome(rex));
    }

    private static void edit(Playtest test) {
        test.addDonor(0);
        test.clickPickerRow(0);
        test.syncGenome(genome -> genome.getBaseDino() == EntityInit.BRACHIOSAURUS.get());
        test.addDonor(1);
        var donors = GeneTable.current().donors(GeneInit.IMMUNITY.get());
        // The fixture has only Immunity donors, and Turtle sorts last.
        test.clickPickerRow(donors.size() - 1);
        test.syncGenome(genome -> genome.getEntityPercentages().containsKey(TURTLE));
        test.dragDonorToMaximum();
        test.syncGenome(genome -> genome.donorSharePercent() == MAX_SHARE);
        test.named("Advanced");
        test.gene(GeneInit.IMMUNITY.get());
        test.maximiseNumber();
        test.syncGenome(genome -> hasEdit(genome, GeneInit.IMMUNITY.get(), MAX_EDIT));
        test.escape();
        test.chooseMale();
        test.escape();
        test.look(LookChoice.PHENOTYPE);
        var layers = test.box("Layers");
        test.click(layers.left() + layers.width() / 2, layers.top() + BACK_ROW_CENTRE);
        test.syncGenome(EditRoundTripClientGameTest::hasEveryLayerButBack);
        test.escape();
        EditToHatchClientGameTest.applyBaseColour(test);
        test.named("Basic");
    }

    private static boolean hasEveryLayerButBack(DinoData genome) {
        List<VariantLayer> expected = maleLayersWithoutBack();
        return genome.lookChoices()
                .phenotype()
                .layers()
                .map(picks -> picks.order().equals(expected))
                .orElse(false);
    }

    /**
     * Returns the layers that stay on, in the order of the Phenotype list: Belly at its start, then
     * the patterns of the male in the order of the layer table.
     */
    private static List<VariantLayer> maleLayersWithoutBack() {
        List<VariantLayer> layers = new ArrayList<>();
        for (var layer :
                SpeciesLayers.of(
                        Constants.modLoc("brachiosaurus"), VariantLayer.OWN_SET, Gender.MALE)) {
            VariantLayer key = VariantLayer.ownSet(layer.name());
            switch (layer.kind()) {
                case BELLY -> layers.addFirst(key);
                case PATTERN -> layers.add(key);
                case BASE, DETAIL -> {
                    // Always on: the list has no tick box for them.
                }
            }
        }
        require(
                layers.getFirst().equals(VariantLayer.ownSet("belly"))
                        && layers.remove(VariantLayer.ownSet("back")),
                "The male Brachiosaurus has no Belly and Back layer: " + layers);
        return List.copyOf(layers);
    }

    private static void checkBasic(Playtest test, DinoData expected) {
        test.syncGenome(expected::equals);
        test.check(frame ->
                require(
                        frame.hasText("Turtle")
                                && sliders(frame.client()).stream()
                                        .map(ShareSlider::value)
                                        .toList()
                                        .equals(List.of(MAX_SHARE, MAX_SHARE)),
                        "The restored mix must show both shares and the donor name"));
    }

    private static void checkAdvanced(Playtest test, DinoData expected) {
        test.named("Advanced");
        test.gene(GeneInit.IMMUNITY.get());
        test.check(frame ->
                require(
                        Playtest.widgets(frame.client(), CentredSlider.class).getFirst().value()
                                == MAX_EDIT,
                        "The Immunity slider lost the approved edit"));
        test.escape();
        test.gene(GeneInit.GENDER.get());
        test.check(frame ->
                require(
                        frame.hasText("‹ Male ›") && frame.hasSprite("chip_tick"),
                        "The gender control lost its sure Male edit"));
        test.escape();
        test.look(LookChoice.PHENOTYPE);
        test.check(frame ->
                require(
                        frame.count("tick_box_off") == 1 && frame.hasText("Back"),
                        "Phenotype did not restore the disabled Back pattern"));
        test.escape();
        test.gene(GeneInit.COLOR.get());
        test.check(frame -> {
            var wheel = Playtest.widgets(frame.client(), ColourWheel.class).getFirst();
            require(
                    Math.abs(wheel.saturation() - PICKED_SATURATION) < WHEEL_TOLERANCE
                            && Math.min(wheel.hue(), 1 - wheel.hue()) < WHEEL_TOLERANCE,
                    "The colour wheel did not restore the red Base pick at half saturation");
            require(
                    frame.count("edit_pip_filled") == 3 && !frame.hasText("Unapplied changes"),
                    "The accepted Base colour must reopen as stored and use its edit slot");
        });
        require(expected.equals(test.serverGenome()), "Reopening a control changed the genome");
    }
}
