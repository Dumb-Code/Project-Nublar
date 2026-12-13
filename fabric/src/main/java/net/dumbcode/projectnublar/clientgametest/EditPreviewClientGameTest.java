package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.DataTickets;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.lwjgl.glfw.GLFW;

/**
 * F1.5 P10. Adult preview fit through a turn and the exact DNA censor boundary.
 *
 * <p>{@code f15_p10_brachiosaurus_angle_1} shows the whole adult Brachiosaurus beside the player.
 * {@code f15_p10_brachiosaurus_angle_2} shows both still in frame after a 60-degree turn.
 *
 * <p>{@code f15_p10_tyrannosaurus_angle_1} shows the whole adult Tyrannosaurus beside the player.
 * {@code f15_p10_tyrannosaurus_angle_2} shows both still in frame after a 60-degree turn.
 *
 * <p>{@code f15_p10_censored_29} shows a black Brachiosaurus silhouette under the static, with the
 * 29% DNA label.
 */
public final class EditPreviewClientGameTest implements FabricClientGameTest {
    private static final int TURN_DEGREES = 60;
    private static final int CENSORED_TINT = 0xFF000000;
    private static final float SCALE_TOLERANCE = 0.01F;
    private static final int WIDE_ROOM_WIDTH = 236;
    private static final int WIDE_ROOM_HEIGHT = 101;
    private static final int SIDE_MARGIN = 2;
    private static final int VERTICAL_MARGIN = 15 + 12;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                var brachiosaurus = EntityInit.BRACHIOSAURUS.get();
                var tyrannosaurus = EntityInit.TYRANNOSAURUS_REX.get();
                var drive = Playtest.sample(Playtest.driveWith(), brachiosaurus, 1.0);
                drive = Playtest.sample(drive, tyrannosaurus, 1.0);
                test.place(drive, Playtest.genome(brachiosaurus));
                test.openEdit();
                checkTurns(test, brachiosaurus, "brachiosaurus");
                test.load(drive, Playtest.genome(tyrannosaurus));
                checkTurns(test, tyrannosaurus, "tyrannosaurus");
                checkCensor(test, brachiosaurus, 0.30, false);
                checkCensor(test, brachiosaurus, 0.29, true);
                test.capture("f15_p10_censored_29");
            }
        }
    }

    private static void checkTurns(
            Playtest test, EntityType<? extends Dinosaur> type, String name) {
        var bounds =
                test.world
                        .getServer()
                        .computeOnServer(server -> {
                            Dinosaur adult =
                                    type.create(
                                            server.overworld(),
                                            new EntitySpawnRequest(EntitySpawnReason.LOAD, true));
                            require(adult != null, "Could not create the adult for " + name);
                            return adult.modelBounds().scale(adult.adultScaleOffset());
                        });
        test.context.waitFor(client -> Playtest.syncedGenome(client).getBaseDino() == type);
        double angle =
                test.context.computeOnClient(
                        client -> checkFit(Playtest.frame(client), type, bounds));
        test.capture("f15_p10_" + name + "_angle_1");
        var area = test.context.computeOnClient(client -> preview(Playtest.frame(client)).bounds());
        require(area != null, "The preview has no picture bounds");
        int x = area.left() + area.width() / 2;
        int y = area.top() + area.height() / 2;
        var input = test.context.getInput();
        test.fixture.pointAtGui(x, y);
        test.context.waitTick();
        input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        test.context.waitTick();
        test.fixture.pointAtGui(x + TURN_DEGREES, y);
        test.context.waitTick();
        input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        test.check(frame -> {
            double turned = checkFit(frame, type, bounds);
            require(
                    Math.abs(Math.IEEEremainder(turned - angle - TURN_DEGREES, 360)) < 1,
                    "The preview did not change by 60 degrees");
        });
        test.capture("f15_p10_" + name + "_angle_2");
    }

    private static double checkFit(
            Playtest.Frame frame, EntityType<?> type, EntityDimensions bounds) {
        var group = preview(frame);
        require(
                group.entities().size() == 2 && group.scissorArea() == null,
                "The wide preview must draw the animal and player together without cropping");
        var animal = group.entities().getFirst();
        require(animal.renderState().entityType == type, "The preview drew the wrong dinosaur");
        require(
                group.entities().getLast().renderState().entityType == EntityTypes.PLAYER,
                "The second preview figure must be the player");
        float verticalRoom = WIDE_ROOM_HEIGHT - VERTICAL_MARGIN;
        float horizontalRoom = WIDE_ROOM_WIDTH - SIDE_MARGIN;
        float scale = Math.min(horizontalRoom / bounds.width(), verticalRoom / bounds.height());
        require(
                Math.abs(group.scale() - scale) <= SCALE_TOLERANCE,
                "Wrong adult fit scale: " + group.scale() + ", expected " + scale);
        float halfWidth = scale * bounds.width() / 2;
        require(
                animal.x() - halfWidth >= group.x0() - SCALE_TOLERANCE
                        && animal.x() + halfWidth <= group.x1() + SCALE_TOLERANCE
                        && animal.y() - scale * bounds.height() >= group.y0()
                        && animal.y() < group.y1(),
                "The adult turning bounds overflow the preview picture");
        var turn = animal.rotation();
        return Math.toDegrees(2 * Math.atan2(-turn.x(), turn.z()));
    }

    private static void checkCensor(
            Playtest test, EntityType<?> base, double fraction, boolean censored) {
        test.load(Playtest.sample(Playtest.driveWith(), base, fraction), Playtest.genome(base));
        String chip =
                base.getDescription().getString() + " · " + Math.round(100 * fraction) + "% DNA";
        test.context.waitFor(client -> Playtest.frame(client).hasText(chip));
        test.check(frame -> {
            require((frame.count("censor_static") > 0) == censored, "Wrong static at " + chip);
            require(
                    Integer.valueOf(CENSORED_TINT).equals(tint(frame)) == censored,
                    "Wrong black silhouette at " + chip);
        });
    }

    static GuiEntityGroupRenderState preview(Playtest.Frame frame) {
        List<GuiEntityGroupRenderState> groups = new ArrayList<>();
        frame.client()
                .gameRenderer
                .gameRenderState()
                .guiRenderState
                .forEachPictureInPicture(state -> {
                    if (state instanceof GuiEntityGroupRenderState group) {
                        groups.add(group);
                    }
                });
        require(!groups.isEmpty(), "Missing the preview's entity group");
        return groups.getLast();
    }

    static Integer tint(Playtest.Frame frame) {
        var dinosaur = (LivingEntityRenderState) preview(frame).entities().getFirst().renderState();
        return dinosaur.getGeckolibData(DataTickets.RENDER_COLOR);
    }
}
