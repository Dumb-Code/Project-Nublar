package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.lwjgl.glfw.GLFW;

/**
 * {@code f15b_colour_full} shows the blue back over a purple base at full colour settings. {@code
 * f15b_colour_saturation_zero} shows a gray back still covering the layer below. {@code
 * f15b_colour_tint_zero} shows the back in the texture's own colours. {@code
 * f15b_colour_opacity_half} shows the purple coat through the partly transparent blue back. {@code
 * f15b_colour_opacity_zero} shows the fully exposed coat under the back layer.
 *
 * <p>{@code f15b_colour_no_donor} shows the purple base with natural detail colours. {@code
 * f15b_colour_wolf_ten} shows a faint Wolf tint on the unpainted layers. {@code
 * f15b_colour_wolf_fifty} shows a stronger Wolf tint with the same purple base.
 *
 * <p>{@code f114_wolf_coats} shows one unpainted Brachiosaurus with 50 % of four Wolf coats, from
 * left to right Black, Spotted, Pale and Snowy (F1.14, P40). Each is easy to tell from the one
 * beside it: Spotted is brown beside the dark gray of Black, and Snowy is whiter than Pale.
 */
public final class F15bAnimalColourClientGameTest implements FabricClientGameTest {
    private static final VariantLayer BASE = VariantLayer.ownSet("base");
    private static final VariantLayer BACK = VariantLayer.ownSet("back");
    private static final LayerColour PURPLE = LayerColour.of(0xA046B7);
    private static final LayerColour BLUE = LayerColour.of(0x2763C4);
    // EditRules puts Base and Belly before Back. LayerList lays out 11-pixel rows.
    private static final int BACK_ROW = 2;
    private static final int LAYER_ROW_PITCH = 11;

    // The visible colour sliders are registered in ColourTools.SETTINGS order.
    private static final int SATURATION_SLIDER = 0;
    private static final int OPACITY_SLIDER = 1;
    private static final int TINT_STRENGTH_SLIDER = 2;
    private static final int COLOUR_SLIDER_COUNT = 3;

    /** The coats of the sheet; each two that follow each other were hard to tell apart. */
    private static final List<String> COATS = List.of("black", "spotted", "pale", "snowy");

    private static final int COAT_SHARE = 50;

    /**
     * The least difference of a pair, as a share of the difference between Black and Pale. By their
     * colours a pair has 0.3 or more now and had 0.05 before the change.
     */
    private static final double LEAST_COAT_SHARE = 0.15;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            try (var motion = test.scene.reducedMotion();
                    var window = test.scene.window(Playtest.WIDE)) {
                var type = EntityInit.BRACHIOSAURUS.get();
                DriveData drive =
                        Playtest.sample(
                                EditToHatchClientGameTest.colourDrive(), EntityTypes.WOLF, 1.0);
                drive = Playtest.sample(drive, type, 1.0).withHatch(type);
                var plain = Playtest.genome(type);
                test.place(drive, plain.withLayerColours(Map.of(BASE, PURPLE, BACK, BLUE)));
                checkSliders(test);
                test.close();
                checkDonors(test, drive, plain);
                checkWolfCoats(test, type);
            }
        }
    }

    private static void checkSliders(Playtest test) {
        EditColourTryClientGameTest.openColour(test);
        var layers = test.box("LayerList");
        test.click(
                layers.left() + layers.width() / 2,
                layers.top() + BACK_ROW * LAYER_ROW_PITCH + LAYER_ROW_PITCH / 2);
        var full = picture(test, "f15b_colour_full");
        setSlider(test, SATURATION_SLIDER, 0);
        var gray = picture(test, "f15b_colour_saturation_zero");
        setSlider(test, SATURATION_SLIDER, 100);
        setSlider(test, TINT_STRENGTH_SLIDER, 0);
        var natural = picture(test, "f15b_colour_tint_zero");
        setSlider(test, TINT_STRENGTH_SLIDER, 100);
        setSlider(test, OPACITY_SLIDER, 50);
        var half = picture(test, "f15b_colour_opacity_half");
        setSlider(test, OPACITY_SLIDER, 0);
        var clear = picture(test, "f15b_colour_opacity_zero");
        long fullToClear = distance(full, clear);
        require(
                distance(full, half) < fullToClear && distance(clear, half) < fullToClear,
                "Half opacity must blend the blue back with the coat beneath it");
        require(
                distance(full, gray) > 0
                        && distance(full, natural) > 0
                        && distance(full, half) > 0
                        && distance(gray, natural) > 0
                        && distance(gray, half) > 0
                        && distance(natural, half) > 0,
                "Saturation, tint strength and opacity must make distinct animal pictures");
    }

    private static void setSlider(Playtest test, int index, int percent) {
        ShareSlider slider =
                test.context.computeOnClient(client -> {
                    var sliders = Playtest.widgets(client, ShareSlider.class);
                    require(
                            sliders.size() == COLOUR_SLIDER_COUNT,
                            "Expected the three colour sliders");
                    return sliders.get(index);
                });
        var box = test.context.computeOnClient(client -> slider.getRectangle());
        int y = box.top() + box.height() / 2;
        int button = GLFW.GLFW_MOUSE_BUTTON_LEFT;
        test.fixture.pointAtGui(box.left() + box.width() / 2, y);
        test.context.waitTick();
        test.context.getInput().holdMouse(button);
        try {
            test.context.waitTick();
            test.fixture.pointAtGui(box.left() + box.width() * percent / 100, y);
            test.context.waitTick();
        } finally {
            test.context.getInput().releaseMouse(button);
        }
        test.fixture.sync();
        test.context.runOnClient(client ->
                require(
                        slider.value() == percent,
                        slider.getMessage().getString() + " did not move to " + percent + "%"));
    }

    private static void checkDonors(Playtest test, DriveData drive, DinoData plain) {
        var unpainted = plain.withLayerColours(Map.of(BASE, PURPLE));
        test.load(drive, unpainted);
        test.openEdit();
        var noDonor = picture(test, "f15b_colour_no_donor");
        Integer baseTint =
                test.context.computeOnClient(
                        client -> EditPreviewClientGameTest.tint(Playtest.frame(client)));
        var faint = donorPicture(test, drive, plain, 10, baseTint, "f15b_colour_wolf_ten");
        var clear = donorPicture(test, drive, plain, 50, baseTint, "f15b_colour_wolf_fifty");
        long faintDistance = distance(noDonor, faint);
        require(
                faintDistance > 0 && distance(noDonor, clear) > faintDistance,
                "Wolf at 50% must shift the animal more than Wolf at 10%");
    }

    private static BufferedImage donorPicture(
            Playtest test,
            DriveData drive,
            DinoData plain,
            int share,
            Integer baseTint,
            String name) {
        var genome =
                Playtest.genome(plain.getBaseDino(), EntityTypes.WOLF, share)
                        .withLayerColours(Map.of(BASE, PURPLE));
        test.load(drive, genome);
        test.syncGenome(data -> data.donorSharePercent() == share);
        test.check(frame ->
                require(
                        Objects.equals(baseTint, EditPreviewClientGameTest.tint(frame)),
                        "Wolf changed the player's base colour"));
        return picture(test, name);
    }

    /** Loads the same animal with each coat and compares the pictures of its preview. */
    private static void checkWolfCoats(Playtest test, EntityType<?> type) {
        DriveData drive = Playtest.sample(EditToHatchClientGameTest.colourDrive(), type, 1.0);
        for (String coat : COATS) {
            DNAData sample = new DNAData();
            sample.setEntityType(EntityTypes.WOLF);
            sample.setVariant("minecraft:" + coat);
            sample.setDnaPercentage(1.0);
            drive = drive.withSample(sample);
        }
        List<BufferedImage> pictures = new ArrayList<>();
        for (String coat : COATS) {
            var donor = new DinoData.EntityInfo(EntityTypes.WOLF, "minecraft:" + coat);
            var genome = Playtest.genome(type);
            genome.setBasePercentage(100 - COAT_SHARE);
            genome.addEntity(donor, COAT_SHARE);
            test.load(drive, genome);
            test.syncGenome(data -> data.getEntityPercentage(donor) == COAT_SHARE);
            pictures.add(picture(test, "f114_wolf_coat_" + coat));
        }
        Path last = ClientGameTestScreenshots.capture(test.context, "f114_wolf_coats_screen");
        PictureSheet.beside(last, "f114_wolf_coats", pictures.toArray(BufferedImage[]::new));
        long wide = distance(pictures.get(0), pictures.get(2));
        require(wide > 0, "A Wolf coat does not colour the animal");
        for (int pair = 0; pair < COATS.size(); pair += 2) {
            double share = (double) distance(pictures.get(pair), pictures.get(pair + 1)) / wide;
            require(
                    share >= LEAST_COAT_SHARE,
                    COATS.get(pair) + " and " + COATS.get(pair + 1) + " look alike: " + share);
        }
    }

    private static BufferedImage picture(Playtest test, String name) {
        test.fixture.pointAtGui(2, 2);
        test.context.waitTick();
        var bounds =
                test.context.computeOnClient(client ->
                        EditPreviewClientGameTest.preview(Playtest.frame(client)).bounds());
        var scale = test.context.computeOnClient(client -> client.getWindow().getGuiScale());
        var picture = Pictures.read(ClientGameTestScreenshots.capture(test.context, name));
        require(bounds != null, "The preview has no picture bounds");
        int left = (int) (bounds.left() * scale);
        int top = (int) (bounds.top() * scale);
        return picture.getSubimage(
                left, top, (int) (bounds.width() * scale), (int) (bounds.height() * scale));
    }

    private static long distance(BufferedImage first, BufferedImage second) {
        require(
                first.getWidth() == second.getWidth() && first.getHeight() == second.getHeight(),
                "The preview changed size between pictures");
        long sum = 0;
        for (int y = 0; y < first.getHeight(); y++) {
            for (int x = 0; x < first.getWidth(); x++) {
                int before = first.getRGB(x, y);
                int after = second.getRGB(x, y);
                for (int bit = 0; bit < 24; bit += 8) {
                    sum += Math.abs(((before >>> bit) & 255) - ((after >>> bit) & 255));
                }
            }
        }
        return sum;
    }
}
