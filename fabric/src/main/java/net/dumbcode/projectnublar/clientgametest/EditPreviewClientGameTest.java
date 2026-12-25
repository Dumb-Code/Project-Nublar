package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.constant.DataTickets;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.api.dinosaur.LookChoice;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.client.sequencer.screen.PreviewFit;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * F1.5 P10. Adult preview fit through a turn, the exact DNA censor boundary, and the whole animal
 * with every layer in the preview and on the Sequence tab's card.
 *
 * <p>{@code f15_p10_brachiosaurus_angle_1} shows the whole adult Brachiosaurus beside the player.
 * {@code f15_p10_brachiosaurus_angle_2} shows both still in frame after a 60-degree turn.
 *
 * <p>{@code f15_p10_tyrannosaurus_angle_1} shows the whole adult Tyrannosaurus beside the player.
 * {@code f15_p10_tyrannosaurus_angle_2} shows both still in frame after a 60-degree turn.
 *
 * <p>{@code f15_p10_censored_29} shows a black Brachiosaurus silhouette under the static, with the
 * chip "Brachiosaurus · 29%".
 *
 * <p>{@code f114_edit_title_wide} and {@code f114_edit_title_narrow} show the chip "Brachiosaurus ·
 * 100%" whole in the top left of the preview, in the 351 px and in the 320 px frame. {@code
 * f114_edit_title_cut_wide} and {@code f114_edit_title_cut_narrow} show it beside the open animal
 * picker: the name is cut with "…", the percent after it is whole, and the chip ends inside the
 * narrowed preview (P35).
 *
 * <p>{@code f114_edit_horn_set_wide}, {@code _narrow}, {@code f114_edit_horn_colour_wide} and
 * {@code _narrow} show the open horn lists of a Triceratops: the header is the whole "Horn set" or
 * "Horn color" and the close mark, with no "Edits" and no small edit squares between them (P35).
 *
 * <p>{@code f15_p10_layers_brachiosaurus}, {@code f15_p10_layers_triceratops} and {@code
 * f15_p10_layers_dilophosaurus} show each animal side-on in the preview, whole: its skin and every
 * pattern, with no hole through which the box shows (lead, 2026-12-13). {@code
 * f15_p10_card_brachiosaurus}, {@code f15_p10_card_triceratops} and {@code
 * f15_p10_card_dilophosaurus} show the same animals whole on the Sequence tab's card. The code
 * check of both reads the game's own draw of the animal into the picture: one pass with opaque
 * vertices draws a finished skin that is made of every layer file ({@link DinosaurPasses}).
 */
public final class EditPreviewClientGameTest implements FabricClientGameTest {
    private static final int TURN_DEGREES = 60;
    private static final int SIDE_ON_DEGREES = 90;
    private static final int CENSORED_TINT = 0xFF000000;
    private static final float SCALE_TOLERANCE = 0.01F;
    private static final int WIDE_ROOM_WIDTH = 236;
    private static final int WIDE_ROOM_HEIGHT = 101;
    private static final int SIDE_MARGIN = 2;
    private static final int VERTICAL_MARGIN = 15 + 12;

    /** The window of the 320 px frame. */
    private static final WindowSize NARROW = new WindowSize(668, 520, 2);

    /** The narrowest window of the 351 px frame, in GUI pixels. */
    private static final int WIDE_THRESHOLD = 351;

    /** The close mark of a panel starts here, from the left edge of the choice list under it. */
    private static final int CLOSE_MARK_X = 94;

    /** The header row of a panel, from the top of its title. */
    private static final int HEADER_HEIGHT = 9;

    /** The most edit squares that a header shows, the state with the least room for its title. */
    private static final int SHOWN_EDIT_SQUARES = 5;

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
                var triceratops = EntityInit.TRICERATOPS.get();
                var dilophosaurus = EntityInit.DILOPHOSAURUS.get();
                checkPreviewLayers(test, brachiosaurus);
                checkPreviewLayers(test, triceratops);
                checkPreviewLayers(test, dilophosaurus);
                checkCensor(test, brachiosaurus, 0.30, false);
                checkCensor(test, brachiosaurus, 0.29, true);
                test.capture("f15_p10_censored_29");
                checkHornHeaders(test);
                checkTitles(test);
                test.named("Sequence");
                test.context.waitFor(client -> Playtest.frame(client).hasSprite("card_panel"));
                // The card shows the Brachiosaurus of the last drive: each card below is new.
                checkCardLayers(test, triceratops);
                checkCardLayers(test, dilophosaurus);
                checkCardLayers(test, brachiosaurus);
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
                            // The room for its idle too: the head goes up while it breathes.
                            return PreviewFit.sizeOf(
                                    adult.drawnModel(),
                                    adult.modelBounds(),
                                    adult.adultScaleOffset());
                        });
        test.context.waitFor(client -> Playtest.syncedGenome(client).getBaseDino() == type);
        double angle =
                test.context.computeOnClient(
                        client -> checkFit(Playtest.frame(client), type, bounds));
        test.capture("f15_p10_" + name + "_angle_1");
        drag(test, TURN_DEGREES);
        test.check(frame -> {
            double turned = checkFit(frame, type, bounds);
            require(
                    Math.abs(Math.IEEEremainder(turned - angle - TURN_DEGREES, 360)) < 1,
                    "The preview did not change by 60 degrees");
        });
        test.capture("f15_p10_" + name + "_angle_2");
    }

    /** Drags the preview's animal from the middle of its picture, a degree per GUI pixel. */
    private static void drag(Playtest test, int pixels) {
        var area = test.context.computeOnClient(client -> preview(Playtest.frame(client)).bounds());
        require(area != null, "The preview has no picture bounds");
        int x = area.left() + area.width() / 2;
        int y = area.top() + area.height() / 2;
        var input = test.context.getInput();
        test.fixture.pointAtGui(x, y);
        test.context.waitTick();
        input.holdMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        test.context.waitTick();
        test.fixture.pointAtGui(x + pixels, y);
        test.context.waitTick();
        input.releaseMouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    /**
     * Shows a species alone on the drive and turns it side-on, then checks the game's own next draw
     * of it into the preview's picture: one opaque pass, whose skin has every layer.
     */
    private static void checkPreviewLayers(Playtest test, EntityType<? extends Dinosaur> type) {
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        test.load(Playtest.sample(Playtest.driveWith(), type, 1.0), Playtest.genome(type));
        test.context.waitFor(client -> shownType(Playtest.frame(client)) == type);
        double degrees =
                test.context.computeOnClient(client -> degrees(preview(Playtest.frame(client))));
        drag(test, (int) Math.round(Math.IEEEremainder(SIDE_ON_DEGREES - degrees, 360)));
        test.check(frame -> {
            var group = preview(frame);
            double off = Math.IEEEremainder(degrees(group) - SIDE_ON_DEGREES, 360);
            require(
                    group.entities().size() == 2 && Math.abs(off) < 1,
                    "The preview of " + name + " does not show it side-on beside the player");
        });
        DinosaurPasses passes =
                test.context.computeOnClient(client -> DinosaurPasses.arm(client, type));
        test.context.waitFor(client -> passes.hasDrawn());
        String where = "The preview of " + name;
        test.context.runOnClient(client -> passes.requireEveryLayer(where));
        test.capture("f15_p10_layers_" + name);
    }

    /**
     * Shows a species alone on the drive while the Sequence tab shows, then checks the game's own
     * draw of the card's new picture: one animal of the species alone in the card, in one opaque
     * pass, whose skin has every layer.
     */
    private static void checkCardLayers(Playtest test, EntityType<? extends Dinosaur> type) {
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        DinosaurPasses passes =
                test.context.computeOnClient(client -> DinosaurPasses.arm(client, type));
        test.load(Playtest.sample(Playtest.driveWith(), type, 1.0), Playtest.genome(type));
        test.context.waitFor(client -> passes.hasDrawn());
        test.check(frame -> {
            require(
                    frame.hasSprite("card_panel")
                            && Playtest.widgets(frame.client(), ShareSlider.class).isEmpty(),
                    "The Sequence tab does not show for the card of " + name);
            List<GuiEntityGroupRenderState> groups = groups(frame);
            require(
                    groups.size() == 1
                            && groups.getFirst().entities().size() == 1
                            && shownType(frame) == type,
                    "The card does not draw one " + name + " alone: " + groups.size() + " groups");
        });
        String where = "The card of " + name;
        test.context.runOnClient(client -> passes.requireEveryLayer(where));
        test.capture("f15_p10_card_" + name);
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
        return degrees(group);
    }

    /** Returns the animal's turn in degrees: its rotation is rotationZ(PI), then rotateY. */
    private static double degrees(GuiEntityGroupRenderState group) {
        var turn = group.entities().getFirst().rotation();
        return Math.toDegrees(2 * Math.atan2(-turn.x(), turn.z()));
    }

    private static void checkCensor(
            Playtest test, EntityType<?> base, double fraction, boolean censored) {
        test.load(Playtest.sample(Playtest.driveWith(), base, fraction), Playtest.genome(base));
        String chip = base.getDescription().getString() + " · " + Math.round(100 * fraction) + "%";
        test.context.waitFor(client -> Playtest.frame(client).hasText(chip));
        test.check(frame -> {
            require((frame.count("censor_static") > 0) == censored, "Wrong static at " + chip);
            require(
                    Integer.valueOf(CENSORED_TINT).equals(tint(frame)) == censored,
                    "Wrong black silhouette at " + chip);
        });
    }

    /** P35: the title of the preview keeps its percent in both frames, also beside the picker. */
    private static void checkTitles(Playtest test) {
        var base = EntityInit.BRACHIOSAURUS.get();
        var drive = Playtest.sample(Playtest.driveWith(EntityTypes.TURTLE), base, 1.0);
        test.named("Basic");
        test.load(drive, Playtest.genome(base));
        checkTitle(test, "wide");
        try (Restore _ = test.scene.window(NARROW)) {
            waitForFrame(test, true);
            checkTitle(test, "narrow");
        }
        waitForFrame(test, false);
    }

    private static void waitForFrame(Playtest test, boolean narrow) {
        test.context.waitFor(client ->
                Playtest.screen(client).width < WIDE_THRESHOLD == narrow
                        && !groups(Playtest.frame(client)).isEmpty());
    }

    private static void checkTitle(Playtest test, String frameName) {
        String whole = "Brachiosaurus · 100%";
        test.context.waitFor(client -> Playtest.frame(client).hasText(whole));
        test.check(frame -> requireInPreview(frame, line(frame, whole)));
        test.capture("f114_edit_title_" + frameName);
        test.addDonor(1);
        test.context.waitFor(client -> !Playtest.frame(client).hasText(whole));
        require(test.box("AnimalPicker").width() > 0, "The animal picker did not open");
        test.check(frame -> {
            DrawnText cut =
                    frame.texts().stream()
                            .filter(text -> text.value().matches("Brach.*… · 100%"))
                            .findFirst()
                            .orElseThrow(() ->
                                    new IllegalStateException(
                                            "The cut title lost its name or its percent: "
                                                    + frame.texts()));
            requireInPreview(frame, cut);
        });
        test.capture("f114_edit_title_cut_" + frameName);
        test.escape();
        test.context.waitFor(client -> Playtest.frame(client).hasText(whole));
    }

    /** Requires a text inside the part of the preview that shows now. */
    private static void requireInPreview(Playtest.Frame frame, DrawnText text) {
        var group = preview(frame);
        var cut = group.scissorArea();
        int left = cut == null ? group.x0() : cut.left();
        int right = cut == null ? group.x1() : cut.right();
        int end = text.x() + frame.client().font.width(text.value());
        require(
                text.x() >= left && end <= right && text.y() >= group.y0(),
                "\"" + text.value() + "\" ends at " + end + ", the preview at " + right);
    }

    private static DrawnText line(Playtest.Frame frame, String value) {
        return frame.texts().stream()
                .filter(text -> text.value().equals(value))
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("Missing \"" + value + "\" in " + frame.texts()));
    }

    /**
     * P35: the headers of the two horn lists are whole and have no edit squares, in both frames.
     * The header of the Gender gene has them, so the check sees squares where they are.
     */
    private static void checkHornHeaders(Playtest test) {
        var type = EntityInit.TRICERATOPS.get();
        var drive = Playtest.sample(Playtest.driveWith(), type, 1.0);
        var gates = NublarConfig.editing().gates();
        while (EditRules.editSlots(drive.cloneCount(type), gates) < SHOWN_EDIT_SQUARES) {
            drive = drive.withHatch(type);
        }
        test.load(drive, Playtest.genome(type));
        test.context.waitFor(client -> shownType(Playtest.frame(client)) == type);
        test.named("Advanced");
        test.gene(GeneInit.GENDER.get());
        test.check(frame ->
                require(
                        editSquares(frame, line(frame, "Edits")) > 0,
                        "The header of the Gender gene has no edit squares: the check is blind"));
        test.escape();
        checkHornHeader(test, LookChoice.HORN_SET, "Horn set", "horn_set_wide");
        checkHornHeader(test, LookChoice.HORN_COLOUR, "Horn color", "horn_colour_wide");
        try (Restore _ = test.scene.window(NARROW)) {
            waitForFrame(test, true);
            checkHornHeader(test, LookChoice.HORN_SET, "Horn set", "horn_set_narrow");
            checkHornHeader(test, LookChoice.HORN_COLOUR, "Horn color", "horn_colour_narrow");
        }
        waitForFrame(test, false);
    }

    private static void checkHornHeader(
            Playtest test, LookChoice choice, String title, String picture) {
        test.look(choice);
        int close = test.box("ChoiceList").left() + CLOSE_MARK_X;
        test.check(frame -> {
            DrawnText header = line(frame, title);
            var bold = Component.literal(title).withStyle(ChatFormatting.BOLD);
            require(
                    header.x() + frame.client().font.width(bold) <= close,
                    "\"" + title + "\" runs into the close mark at " + close);
            require(
                    !frame.hasText("Edits") && editSquares(frame, header) == 0,
                    "The header \"" + title + "\" has edit squares");
        });
        test.capture("f114_edit_" + picture);
        test.escape();
    }

    /** Returns the number of edit squares in the header row of a text, right of its start. */
    private static long editSquares(Playtest.Frame frame, DrawnText header) {
        return Stream.of("edit_pip", "edit_pip_filled")
                .map(name -> Constants.modLoc("sequencer/edit/" + name))
                .flatMap(id -> GuiProbe.blits(frame.client(), frame.state(), id).stream())
                .filter(blit ->
                        blit.x0() > header.x()
                                && blit.y0() >= header.y() - 1
                                && blit.y1() <= header.y() + HEADER_HEIGHT)
                .count();
    }

    static GuiEntityGroupRenderState preview(Playtest.Frame frame) {
        List<GuiEntityGroupRenderState> groups = groups(frame);
        require(!groups.isEmpty(), "Missing the preview's entity group");
        return groups.getLast();
    }

    /** Returns the type of the animal that the frame's last entity group draws first, or null. */
    private static @Nullable EntityType<?> shownType(Playtest.Frame frame) {
        List<GuiEntityGroupRenderState> groups = groups(frame);
        if (groups.isEmpty() || groups.getLast().entities().isEmpty()) {
            return null;
        }
        return groups.getLast().entities().getFirst().renderState().entityType;
    }

    private static List<GuiEntityGroupRenderState> groups(Playtest.Frame frame) {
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
        return groups;
    }

    /** Returns the vertex colour of the shown animal: black for a censored one, else white. */
    static Integer tint(Playtest.Frame frame) {
        var dinosaur = (LivingEntityRenderState) animal(frame);
        return dinosaur.getGeckolibData(DataTickets.RENDER_COLOR);
    }

    /** Returns the render state of the animal of the preview. */
    static EntityRenderState animal(Playtest.Frame frame) {
        return preview(frame).entities().getFirst().renderState();
    }

    /** Returns the key of the finished skin that the animal of the preview draws. */
    static BakeKey skin(Playtest.Frame frame) {
        BakeKey key = BakedSkins.keyOf(animal(frame));
        require(key != null, "The preview draws no finished skin");
        return key;
    }

    /**
     * Returns the colour in which the skin of the preview has its Base layer, packed as {@link
     * LayerTint#pack} does; {@link LayerTint#NONE} for the painted colour.
     */
    static int baseColour(Playtest.Frame frame) {
        return skin(frame).layers().getFirst().packedColour();
    }
}
