package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.sliders;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.Comparator;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.world.entity.EntityTypes;
import org.lwjgl.glfw.GLFW;

/**
 * {@code f15b_basic_floor} shows Basic underlined beside Advanced, Brachiosaurus at 50%, whole
 * Turtle and Wolf names with a cross on each row, and smooth colour changes in bars and swatches.
 * {@code f15b_basic_removed} shows Wolf gone after one click, with its DNA returned to the base.
 */
public final class F15bBasicEditClientGameTest implements FabricClientGameTest {
    private static final int START_SHARE = 10;
    private static final int BASE_FLOOR = 50;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            try (var motion = test.scene.reducedMotion();
                    var window = test.scene.window(Playtest.WIDE)) {
                var base = EntityInit.BRACHIOSAURUS.get();
                var wolf = new DinoData.EntityInfo(EntityTypes.WOLF, null);
                var genome = Playtest.genome(base, EntityTypes.TURTLE, START_SHARE);
                genome.addEntity(wolf, START_SHARE);
                genome.setBasePercentage(100 - 2 * START_SHARE);
                test.place(
                        Playtest.sample(
                                Playtest.driveWith(EntityTypes.TURTLE, EntityTypes.WOLF),
                                base,
                                1.0),
                        genome);
                test.openEdit();
                dragToEnd(test, 1);
                test.syncGenome(data -> data.getBasePercentage() == BASE_FLOOR);
                dragToEnd(test, 2);
                test.syncGenome(data -> data.getBasePercentage() == BASE_FLOOR);
                test.check(F15bBasicEditClientGameTest::checkFloor);
                test.capture("f15b_basic_floor");
                var cross =
                        context.computeOnClient(client ->
                                crosses(Playtest.frame(client)).stream()
                                        .max(Comparator.comparingInt(BlitRenderState::y0))
                                        .orElseThrow());
                test.click((cross.x0() + cross.x1()) / 2, (cross.y0() + cross.y1()) / 2);
                test.syncGenome(data ->
                        !data.getEntityPercentages().containsKey(wolf)
                                && data.getEntityPercentages().size() == 1
                                && data.getBasePercentage() == BASE_FLOOR + START_SHARE);
                test.check(frame ->
                        require(
                                crosses(frame).size() == 1 && !frame.hasText("Wolf"),
                                "One click must remove Wolf and its cross"));
                test.capture("f15b_basic_removed");
            }
        }
    }

    private static void dragToEnd(Playtest test, int index) {
        var box = test.context.computeOnClient(client -> sliders(client).get(index).getRectangle());
        int y = box.top() + box.height() / 2;
        int button = GLFW.GLFW_MOUSE_BUTTON_LEFT;
        test.fixture.pointAtGui(box.left() + box.width() / 2, y);
        test.context.waitTick();
        test.context.getInput().holdMouse(button);
        try {
            test.context.waitTick();
            test.fixture.pointAtGui(box.right() + 1, y);
            test.context.waitTick();
        } finally {
            test.context.getInput().releaseMouse(button);
        }
        test.fixture.sync();
    }

    private static void checkFloor(Playtest.Frame frame) {
        var basic =
                frame.texts().stream()
                        .filter(line -> line.value().equals("Basic"))
                        .findFirst()
                        .orElseThrow(() -> new IllegalStateException("Missing Basic"));
        require(frame.hasText("Advanced"), "Missing Advanced");
        boolean underline =
                GuiProbe.blits(
                                frame.client(),
                                frame.state(),
                                Constants.modLoc("sequencer/marker_line"))
                        .stream()
                        .anyMatch(blit ->
                                blit.x0() == basic.x()
                                        && blit.y0() > basic.y()
                                        && blit.x1()
                                                == basic.x() + frame.client().font.width("Basic"));
        require(underline, "The cyan underline must be under Basic");
        require(
                frame.hasText("Brachiosaurus") && frame.hasText("Turtle") && frame.hasText("Wolf"),
                "The DNA rows must show the whole names");
        require(crosses(frame).size() == 2, "Both donor rows must show a cross");
        require(
                sliders(frame.client()).stream()
                        .map(ShareSlider::value)
                        .toList()
                        .equals(List.of(BASE_FLOOR, 40, START_SHARE)),
                "Wrong shares after both drags");
        long colours =
                GuiProbe.blits(
                                frame.client(),
                                frame.state(),
                                Constants.modLoc("sequencer/edit/mix_part"))
                        .stream()
                        .map(BlitRenderState::color)
                        .distinct()
                        .count();
        require(colours > 9, "Mix bar still uses flat colour bands");
        long swatchColours =
                GuiProbe.blits(
                                frame.client(),
                                frame.state(),
                                Constants.modLoc("sequencer/edit/swatch_band"))
                        .stream()
                        .map(BlitRenderState::color)
                        .distinct()
                        .count();
        require(swatchColours > 9, "Donor swatches still use flat colour bands");
    }

    private static List<BlitRenderState> crosses(Playtest.Frame frame) {
        return GuiProbe.blits(
                frame.client(), frame.state(), Constants.modLoc("sequencer/edit/icon_close"));
    }
}
