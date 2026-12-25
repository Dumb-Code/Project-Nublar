package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.sliders;
import static net.dumbcode.projectnublar.clientgametest.EditPreviewClientGameTest.preview;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MachineSprites;
import net.dumbcode.projectnublar.client.screen.GuiEntityGroupRenderState;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

/**
 * The F1.4d Sequencer input, edit and isolation checks.
 *
 * <p>{@code f14d_popup} shows the sample dialog and carried stone. {@code f14d_tab} shows Edit with
 * the stone still on the cursor and no dialog. {@code f14d_losses} shows Turtle's Speed loss
 * entirely red and Defense in Turtle colours. {@code f14d_slider} shows the resulting 50/50 mix and
 * {@code f14d_picker} the animal picker opened from the donor name.
 *
 * <p>{@code f14d_row_wide} and {@code f14d_row_narrow} show the full Cave Spider name and share on
 * the third row. {@code f14d_donor_wide} and {@code f14d_donor_narrow} show the third donor,
 * Tropical Fish. Both names are whole in their rows, so the pointer on them shows no tooltip.
 * {@code f14d_tooltip_right} shows the entire Female hover frame at the right edge.
 *
 * <p>{@code f14d_zoom} shows the head at the zoom point at 1.5x. {@code f14d_pan} shows the same
 * pose shifted right and {@code f14d_turn} a different angle. {@code f14d_gene} and {@code
 * f14d_colour} show the Male/Random control and colour wheel respectively still open after a
 * preview click. {@code f14d_closed} shows the unobstructed grid after clicking away.
 *
 * <p>{@code f14d_full_75} and {@code f14d_free_75} show Male with the full 30% random line. {@code
 * f14d_full_80} and {@code f14d_full_reopen} retain that line with No free edit slot above Reset.
 * {@code f14d_free_80} retains it too, with the Make sure (1 slot) button above Reset. {@code
 * f14d_free_sure} and {@code f14d_free_reopen} show a tick and Sure at 80% DNA after its click.
 * {@code f14d_squares_1} through {@code f14d_squares_5} show successive sets of genes with one
 * common left edge for the squares and all names ending before them.
 */
public final class F14dSequencerClientGameTest implements FabricClientGameTest {
    private static final int LEFT = GLFW.GLFW_MOUSE_BUTTON_LEFT;
    private static final int LOSS = 0xFFE08080;
    private static final int ROWS = 6;

    /** How far over its box a colour slider still takes a press. */
    private static final int GRAB_ABOVE = 3;

    private static final String MAKE_SURE = "Make sure (1 slot)";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (var world = Fixture.createWorld(context)) {
            Playtest test = new Playtest(context, world);
            try (Restore motion = test.scene.reducedMotion();
                    Restore window = test.scene.window(Playtest.WIDE)) {
                var base = EntityInit.BRACHIOSAURUS.get();
                test.place(
                        Playtest.driveWith(base, EntityTypes.TURTLE),
                        Playtest.genome(base, EntityTypes.TURTLE, 10));
                test.open();
                popup(test);
                donor(test);
                test.close();
                tooltips(test);
                test.load(
                        Playtest.sample(EditToHatchClientGameTest.colourDrive(), base, 1),
                        Playtest.genome(base));
                test.openEdit();
                controls(test, 2, "f14d_");
                panels(test);
                test.close();
                threshold(test, 2, "f14d_full_");
                threshold(test, 1, "f14d_free_");
                test.open();
                squares(test);
            }
        }
    }

    static GuiPoint inputSlot(Playtest test) {
        return test.context.computeOnClient(client -> {
            var screen = Playtest.screen(client);
            var slot = screen.getMenu().dnaInputDisplaySlot;
            require(slot.isActive(), "No live DNA display slot");
            return new GuiPoint(screen.leftPos() + slot.x + 8, screen.topPos() + slot.y + 8);
        });
    }

    private static void popup(Playtest test) {
        var slot = inputSlot(test);
        test.click(slot.x(), slot.y());
        test.context.waitFor(SequencerPlayer::showsPopup);
        carry(test, new ItemStack(Items.STONE));
        test.fixture.capture("f14d_popup");
        test.named("Edit");
        test.check(frame -> {
            var client = frame.client();
            require(
                    !SequencerPlayer.showsPopup(client) && sliders(client).size() == 2,
                    "One Edit click did not replace the dialog with Basic");
            require(
                    Playtest.screen(client).getMenu().getCarried().is(Items.STONE),
                    "Tab release dropped the stone");
        });
        require(
                test.world
                        .getServer()
                        .computeOnServer(server ->
                                test.world
                                        .getConnection()
                                        .getServerPlayer()
                                        .containerMenu
                                        .getCarried()
                                        .is(Items.STONE)),
                "Server lost the carried stone");
        test.fixture.capture("f14d_tab");
        carry(test, ItemStack.EMPTY);
    }

    private static void carry(Playtest test, ItemStack stack) {
        test.world
                .getServer()
                .runOnServer(server ->
                        test.world
                                .getConnection()
                                .getServerPlayer()
                                .containerMenu
                                .setCarried(stack));
        test.fixture.sync();
        test.context.waitFor(
                client -> ItemStack.matches(Playtest.screen(client).getMenu().getCarried(), stack));
    }

    private static void donor(Playtest test) {
        var track = test.context.computeOnClient(client -> sliders(client).get(1).getRectangle());
        drag(test, LEFT, track.left() + 10, track.bottom() + 2, track.width() - 12);
        test.syncGenome(genome -> genome.donorSharePercent() == 50);
        test.check(frame -> {
            require(frame.hasText("Turtle"), "Missing Turtle");
            checkBar(frame, "Speed", true);
            checkBar(frame, "Defense", false);
        });
        test.capture("f14d_losses");
        test.fixture.pointAtGui(track.right() - 2, track.bottom() + 2);
        test.fixture.capture("f14d_slider");
        test.click(track.left() + 10, track.top() - 4);
        require(test.box("AnimalPicker").width() > 0, "No picker after name click");
        test.capture("f14d_picker");
        test.escape();
    }

    private static void checkBar(Playtest.Frame frame, String gene, boolean loss) {
        var name = line(frame, gene);
        var track =
                GuiProbe.blits(
                                frame.client(),
                                frame.state(),
                                Constants.modLoc("sequencer/edit/effect_track"))
                        .stream()
                        .filter(b -> b.x0() == name.x() && b.y0() == name.y() + 9)
                        .findFirst()
                        .orElseThrow();
        var parts =
                GuiProbe.blits(
                                frame.client(),
                                frame.state(),
                                Constants.modLoc("sequencer/edit/effect_fill"))
                        .stream()
                        .filter(b ->
                                b.x0() >= track.x0()
                                        && b.x1() <= track.x1()
                                        && b.y0() >= track.y0()
                                        && b.y1() <= track.y1())
                        .toList();
        require(
                !parts.isEmpty() && parts.stream().allMatch(b -> (b.color() == LOSS) == loss),
                "Missing or wrongly tinted " + gene + " fill " + parts);
        if (!loss) {
            var turtle = AnimalCard.of(EntityTypes.TURTLE);
            require(turtle != null, "No Turtle card for the Defense check");
            var colours = turtle.colours().orElseThrow();
            require(
                    parts.stream()
                            .anyMatch(part -> {
                                int rgb = part.color() & 0xFFFFFF;
                                return (part.color() >>> 24) > 0
                                        && (rgb == colours.first()
                                                || rgb == colours.second()
                                                || rgb == colours.third());
                            }),
                    "No Turtle colour in the Defense bar " + parts);
        }
    }

    private static void tooltips(Playtest test) {
        var base = EntityInit.BRACHIOSAURUS.get();
        var genome = Playtest.genome(base);
        genome.setBasePercentage(70);
        var donors =
                List.of(EntityTypes.ARMADILLO, EntityTypes.CAVE_SPIDER, EntityTypes.TROPICAL_FISH);
        var drive = Playtest.driveWith(base);
        for (var type : donors) {
            genome.addEntity(new DinoData.EntityInfo(type, null), 10);
            drive = Playtest.sample(drive, type, 1);
        }
        test.load(drive, genome);
        test.openEdit();
        test.syncGenome(stored ->
                stored.getEntityPercentages().size() == 3 && stored.donorSharePercent() == 30);
        donorHovers(test, "wide", 351);
        try (Restore window = test.scene.window(new WindowSize(668, 520, 2))) {
            donorHovers(test, "narrow", 320);
        }
        test.close();
        var rex = EntityInit.TYRANNOSAURUS_REX.get();
        test.load(Playtest.driveWith(rex), Playtest.genome(rex));
        test.open();
        rightEdge(test);
        test.close();
    }

    private static void donorHovers(Playtest test, String layout, int width) {
        // The column begins with the base. Check both the third widget and the third donor.
        for (int index : List.of(2, 3)) {
            var point =
                    test.context.computeOnClient(client -> {
                        var screen = Playtest.screen(client);
                        var rows =
                                Playtest.widgets(client, AbstractWidget.class).stream()
                                        .filter(widget ->
                                                widget.getClass()
                                                        .getSimpleName()
                                                        .equals("DonorRowWidget"))
                                        .toList();
                        require(
                                rows.size() == 4 && (screen.width < 351) == (width == 320),
                                "Wrong donor column in " + layout);
                        var row = rows.get(index);
                        int frameLeft = screen.leftPos() + (351 - width) / 2;
                        require(
                                row.getX() == frameLeft + 10 && row.getRight() == frameLeft + 100,
                                "Donor row outside frame x 10 to 99 in " + layout);
                        return new GuiPoint(frameLeft + 45, row.getY() + 5);
                    });
            String animal = index == 2 ? "Cave Spider" : "Tropical Fish";
            String name = (index == 2 ? "f14d_row_" : "f14d_donor_") + layout;
            wholeName(test, point, animal, name);
        }
    }

    /** Requires a donor's whole name in its row and no tooltip with the pointer on it (D926). */
    private static void wholeName(Playtest test, GuiPoint point, String animal, String name) {
        test.fixture.pointAtGui(point.x(), point.y());
        test.context.waitTicks(5);
        test.context.runOnClient(client -> {
            var frame = Playtest.frame(client, point.x(), point.y());
            require(frame.hasText(animal), "Cut donor name at " + name);
            require(
                    !GuiProbe.hasSprite(client, frame.state(), MachineSprites.HOVER_BOX),
                    "A tooltip on a whole donor name at " + name);
        });
        test.fixture.capture(name);
    }

    private static void rightEdge(Playtest test) {
        // The vanilla positioner starts the text 12 px to the right of the pointer.
        // Leave two pixels after the text, too few for the four-pixel frame. A centred
        // screen moves only one pixel for every two pixels added to the window.
        var button = test.box("SexButton");
        int offset = 12 + test.context.computeOnClient(client -> client.font.width("Female")) + 2;
        int width = test.context.computeOnClient(client -> Playtest.screen(client).width);
        int wider = width + 2 * (button.left() + button.width() / 2 + offset - width);
        try (Restore window = test.scene.window(new WindowSize(wider * 3, 720, 3))) {
            var placed = test.box("SexButton");
            int x = wider - offset;
            require(
                    x >= placed.left()
                            && x < placed.right()
                            && x + offset - 2 + MachineSprites.HOVER_BORDER > wider,
                    "The hover would not cross the right edge");
            hover(test, new GuiPoint(x, placed.top() + 5), "Female", "f14d_tooltip_right");
        }
    }

    private static void hover(Playtest test, GuiPoint point, String expected, String name) {
        test.fixture.pointAtGui(point.x(), point.y());
        test.context.waitTicks(5);
        test.context.runOnClient(client -> {
            var frame = Playtest.frame(client, point.x(), point.y());
            var screen = Playtest.screen(client);
            var corners = GuiProbe.blits(client, frame.state(), MachineSprites.HOVER_BOX);
            require(corners.size() == 4, "Missing hover frame corners at " + name);
            int left = screen.width;
            int right = 0;
            int top = screen.height;
            int bottom = 0;
            for (var corner : corners) {
                int dx = Math.round(corner.pose().m20());
                int dy = Math.round(corner.pose().m21());
                left = Math.min(left, corner.x0() + dx);
                right = Math.max(right, corner.x1() + dx);
                top = Math.min(top, corner.y0() + dy);
                bottom = Math.max(bottom, corner.y1() + dy);
            }
            require(
                    left >= 0 && right <= screen.width && top >= 0 && bottom <= screen.height,
                    name
                            + " outside window at "
                            + left
                            + ","
                            + top
                            + " to "
                            + right
                            + ","
                            + bottom);
            int border = MachineSprites.HOVER_BORDER;
            if (expected.equals("Female")) {
                require(right == screen.width, "The right-edge tooltip did not reach the edge");
            }
            var text =
                    frame.texts().stream()
                            .filter(line -> line.value().contains(expected))
                            .findFirst()
                            .orElseThrow(
                                    () -> new IllegalStateException("Missing hover " + expected));
            require(
                    text.x() >= left + border
                            && text.y() >= top + border
                            && text.x() + client.font.width(text.value()) <= right - border
                            && text.y() + client.font.lineHeight <= bottom - border,
                    "Text not inside the hover frame at " + name);
        });
        test.fixture.capture(name);
    }

    static void drag(Playtest test, int button, int x, int y, int delta) {
        var input = test.context.getInput();
        test.fixture.pointAtGui(x, y);
        test.context.waitTick();
        input.holdMouse(button);
        try {
            test.context.waitTick();
            test.fixture.pointAtGui(x + delta, y);
            test.context.waitTick();
        } finally {
            input.releaseMouse(button);
        }
        test.fixture.sync();
    }

    static GuiEntityGroupRenderState picture(Playtest test) {
        return test.context.computeOnClient(client -> preview(Playtest.frame(client)));
    }

    static double angle(GuiEntityGroupRenderState group) {
        var turn = group.entities().getFirst().rotation();
        return Math.toDegrees(2 * Math.atan2(-turn.x(), turn.z()));
    }

    static void controls(Playtest test, int steps, String prefix) {
        var original = picture(test);
        var animal = original.entities().getFirst();
        int middle = (original.x0() + original.x1()) / 2;
        int y = (original.y0() + original.y1()) / 2;
        // The head is above and off centre in the starting three-quarter view.
        int headX = middle + (original.x1() - original.x0()) / 8;
        int headY = y - (original.y1() - original.y0()) / 5;
        test.fixture.pointAtGui(headX, headY);
        test.context.waitTick();
        for (int step = 1; step <= steps; step++) {
            test.context.getInput().scroll(1);
            test.context.waitTick();
            double zoom = 1 + step * 0.25;
            var group = picture(test);
            var feet = group.entities().getFirst();
            require(
                    Math.abs(group.scale() / original.scale() - zoom) < 0.01
                            && Math.abs(feet.x() - headX - zoom * (animal.x() - headX)) < 2
                            && Math.abs(feet.y() - headY - zoom * (animal.y() - headY)) < 2,
                    "Zoom drift at " + zoom);
        }
        test.fixture.capture(prefix + "zoom");
        var zoomed = picture(test);
        // The preview reuses its rotation object, so read each angle before the next drag.
        double zoomedAngle = angle(zoomed);
        drag(test, GLFW.GLFW_MOUSE_BUTTON_RIGHT, middle, y, 12);
        var panned = picture(test);
        double pannedAngle = angle(panned);
        float shift = panned.entities().getFirst().x() - zoomed.entities().getFirst().x();
        require(
                Math.abs(shift - 12) < 2 && Math.abs(pannedAngle - zoomedAngle) < 1,
                "Right drag failed to pan without turning");
        test.capture(prefix + "pan");
        drag(test, LEFT, middle, y, 24);
        double turned = Math.IEEEremainder(angle(picture(test)) - pannedAngle, 360);
        require(Math.abs(turned - 24) < 1, "A left drag of 24 px turned " + turned + " degrees");
        test.capture(prefix + "turn");
    }

    private static void clickPreview(Playtest test) {
        var group = picture(test);
        var cut = group.scissorArea();
        int right = cut == null ? group.x1() : cut.right();
        int left = cut == null ? group.x0() : cut.left();
        test.click((left + right) / 2, (group.y0() + group.y1()) / 2);
    }

    private static void panels(Playtest test) {
        test.named("Advanced");
        test.gene(GeneInit.GENDER.get());
        test.box("CycleChip");
        clickPreview(test);
        test.box("CycleChip");
        test.capture("f14d_gene");
        test.click(2, 2);
        test.check(frame -> require(frame.count("panel_raised") == 0, "Gene stayed open"));
        test.gene(GeneInit.COLOR.get());
        var slider =
                test.context.computeOnClient(client ->
                        sliders(client).stream()
                                .filter(widget -> widget.getWidth() == 68 && widget.active)
                                .findFirst()
                                .orElseThrow());
        int value = test.context.computeOnClient(client -> slider.value());
        // The slider's grab area reaches over the last 3 of the 9 rows of its name (P37).
        test.context.runOnClient(client ->
                require(
                        !slider.isMouseOver(slider.getX() + 5, slider.getY() - GRAB_ABOVE - 1)
                                && slider.isMouseOver(
                                        slider.getX() + 5, slider.getY() - GRAB_ABOVE),
                        "Colour slider takes the letters of its name"));
        var box = test.context.computeOnClient(client -> slider.getRectangle());
        test.click(value > 50 ? box.left() + 2 : box.right() - 2, box.top() - GRAB_ABOVE - 2);
        clickPreview(test);
        test.check(frame ->
                require(
                        frame.count("colour_wheel") == 1 && slider.value() == value,
                        "Name click moved the slider or preview closed Colour"));
        test.capture("f14d_colour");
        test.click(2, 2);
        test.check(frame ->
                require(
                        frame.count("colour_wheel") == 0 && frame.count("gene_bar") > 0,
                        "Click beside Colour did not restore the grid"));
        test.capture("f14d_closed");
    }

    private static void threshold(Playtest test, int edits, String prefix) {
        var base = EntityInit.BRACHIOSAURUS.get();
        DriveData drive = Playtest.sample(Playtest.driveWith(), base, 0.75);
        for (var gene : List.of(GeneInit.SPEED.get(), GeneInit.IMMUNITY.get())) {
            for (var donor : GeneTable.current().donors(gene)) {
                drive = Playtest.sample(drive, donor, 1);
            }
        }
        var genome = Playtest.genome(base);
        genome.setGeneValue(GeneInit.SPEED.get(), 10);
        if (edits == 2) {
            genome.setGeneValue(GeneInit.IMMUNITY.get(), 5);
        }
        test.load(drive, genome);
        openSex(test);
        test.click(test.box("CycleChip"));
        checkSex(test, edits, 75, false, prefix + "75");

        // Leave the stored genome alone. New DNA must never make the choice sure (D906).
        var raised = Playtest.sample(drive, base, 0.05);
        test.world
                .getServer()
                .runOnServer(server -> {
                    var machine = SequencerScreensClientGameTest.sequencer(server.overworld());
                    ItemStack stack = new ItemStack(ItemInit.SSD.get());
                    raised.saveTo(stack);
                    machine.setItem(SequencerMachine.SLOT_STORAGE, stack);
                    machine.setChanged();
                });
        test.fixture.sync();
        test.context.waitFor(client -> {
            var machine = SequencerScreensClientGameTest.sequencer(client.level);
            var current = DriveData.fromStack(machine.getItem(SequencerMachine.SLOT_STORAGE));
            return current.id().equals(raised.id()) && current.speciesHundredths(base) == 8000;
        });
        checkSex(test, edits, 80, false, prefix + "80");
        boolean free = edits == 1;
        if (free) {
            test.named(MAKE_SURE);
            checkSex(test, edits, 80, true, prefix + "sure");
        }
        test.close();
        openSex(test);
        checkSex(test, edits, 80, free, prefix + "reopen");
        test.close();
    }

    private static void openSex(Playtest test) {
        test.openEdit();
        test.named("Advanced");
        test.gene(GeneInit.GENDER.get());
    }

    private static void checkSex(Playtest test, int edits, int dna, boolean sure, String name) {
        boolean locked = edits == 2 && dna == 80;
        boolean canMakeSure = edits == 1 && dna == 80 && !sure;
        test.syncGenome(genome ->
                genome.genderChoice() == GenderChoice.MALE
                        && genome.genderSure() == sure
                        && genome.getAdvancedGenes().size() == edits
                        && Playtest.hasEdit(genome, GeneInit.SPEED.get(), 10)
                        && (edits == 1 || Playtest.hasEdit(genome, GeneInit.IMMUNITY.get(), 5)));
        test.check(frame -> {
            var chip = line(frame, "‹ Male ›");
            var chance = line(frame, sure ? "Sure at 80% DNA" : "30% random");
            require(
                    chance.y() > chip.y()
                            && frame.hasSprite("chip_tick") == sure
                            && frame.hasText(MAKE_SURE) == canMakeSure
                            && frame.hasText("No free edit slot") == locked,
                    "Wrong Male hint at " + name);
            if (locked) {
                int lockY = line(frame, "No free edit slot").y();
                require(
                        lockY >= chance.y() + 9 && line(frame, "Reset Gene").y() >= lockY + 9,
                        "Overlapping lock or Reset at " + name);
            }
        });
        test.capture(name);
    }

    private static GuiProbe.DrawnText line(Playtest.Frame frame, String text) {
        return frame.texts().stream()
                .filter(row -> row.value().equals(text))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Missing " + text + frame.texts()));
    }

    private static void squares(Playtest test) {
        test.named("Isolated");
        var list = test.box("GeneList");
        Set<String> names = new HashSet<>();
        Set<Integer> starts = new HashSet<>();
        Set<Integer> sizes = new HashSet<>();
        for (int page = 1; page <= 5; page++) {
            test.check(frame -> {
                Map<Integer, List<Integer>> rows = new HashMap<>();
                for (String sprite :
                        List.of("gene_square", "gene_square_filled", "gene_square_isolated")) {
                    for (var square :
                            GuiProbe.blits(
                                    frame.client(),
                                    frame.state(),
                                    Constants.modLoc("sequencer/" + sprite))) {
                        int y = Math.round(square.pose().m21());
                        if (y >= list.top() && y < list.bottom()) {
                            rows.computeIfAbsent(y, key -> new ArrayList<>()).add(square.x0());
                        }
                    }
                }
                require(!rows.isEmpty(), "Missing isolated progress squares");
                for (var row : rows.values()) {
                    starts.add(Collections.min(row));
                    sizes.add(row.size());
                }
                require(starts.size() == 1, "Square columns differ " + starts);
                int left = starts.iterator().next();
                for (var text : frame.texts()) {
                    // ScrollingRows translates the pose. Text and squares are row-local.
                    if (text.x() == 4 && text.y() == 4) {
                        int end = text.x() + frame.client().font.width(text.value());
                        require(
                                !text.value().isBlank() && end < left,
                                "Name overlaps squares " + text);
                        names.add(text.value());
                    }
                }
            });
            test.capture("f14d_squares_" + page);
            if (page < 5) {
                test.fixture.pointAtGui(list.left() + 10, list.top() + 10);
                test.context.getInput().scroll(-ROWS);
                test.fixture.sync();
            }
        }
        require(
                names.size() == GeneInit.getList().size() && sizes.contains(15),
                "Incomplete isolated list " + names + ", row sizes " + sizes);
    }
}
