package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.GenderChoice;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.PreviewShots.Shot;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.registry.CreativeTabInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;

/**
 * Lines A5, B5 and B6 of the 0.0.34 checklist: the Wolf's coats, the turn of the preview and the
 * six colour layers of a female Velociraptor. Each part has a world of its own, and a part that
 * fails does not stop the next one. The wide 351 px frame, drawn 3 times.
 *
 * <p><b>A5.</b> A Brachiosaurus at 50 % with a Wolf at 50 %, with the coat list open right of the
 * preview.
 *
 * <ul>
 *   <li>{@code w34_a5_drive}: the Sequence tab after the run of the creative tube; the list has
 *       rows of wolves.
 *   <li>{@code w34_a5_wolf_start}: the Woods coat is the blue chosen row; the Wolf's row at the
 *       left says 50 %.
 *   <li>{@code w34_a5_wolf_start_again}: equal to {@code w34_a5_wolf_start}; only the arms of the
 *       player figure may differ.
 *   <li>{@code w34_a5_wolf_<coat>}, for ashen, black, chestnut, pale, rusty, snowy, spotted,
 *       striped and woods: that coat is the chosen row, the Wolf's row still says 50 %, and the
 *       Brachiosaurus has another tint than in the picture before.
 *   <li>{@code w34_a5_sheet}: the previews of the nine coats side by side, in the order above. The
 *       animal and its angle are the same in all nine; only its tint changes.
 * </ul>
 *
 * <p><b>B5.</b> A Tyrannosaurus in the wide preview, with motion on.
 *
 * <ul>
 *   <li>{@code w34_b5_turning_1} and {@code w34_b5_turning_2}: the same animal at two angles.
 *   <li>{@code w34_b5_paused_1} and {@code w34_b5_paused_2}: the animal at one and the same angle
 *       in both.
 *   <li>{@code w34_b5_paused_button}: the pointer is on the left one of the two buttons at the
 *       bottom right of the preview, and that button has the play icon (a triangle). The buttons
 *       show only while the pointer is on the preview, so the other pictures have none.
 *   <li>{@code w34_b5_again}: another angle than in the paused pictures.
 * </ul>
 *
 * <p><b>B6.</b> A female Velociraptor beside the open colour window.
 *
 * <ul>
 *   <li>{@code w34_b6_clean}: the animal side-on in its natural colours, with its head at the
 *       right, away from the player figure.
 *   <li>{@code w34_b6_clean_again}: equal to {@code w34_b6_clean}, but for the player's arms.
 *   <li>{@code w34_b6_<layer>}, for base, belly, back, stripes, head and feet: that layer is the
 *       selected row, and only that part of the animal is magenta. The other rows keep their
 *       natural colours.
 *   <li>{@code w34_b6_<layer>_<angle>} and {@code w34_b6_clean_<angle>}: only for a layer that does
 *       not show side-on; the same animal from the angle that shows it, with and without the
 *       colour.
 *   <li>{@code w34_b6_sheet}: the six animals side by side in the order above, each with one
 *       magenta part.
 * </ul>
 */
public final class EditCoatsTurnAndLayersClientGameTest implements FabricClientGameTest {
    private static final int DONOR_SHARE = 50;
    private static final int TUBE_SLOT = 20;
    private static final int RUN_TIMEOUT_TICKS = 200;
    private static final int MESSAGE_TIMEOUT_TICKS = 400;

    /** The ticks in which the page draws the message of an answer that has come. */
    private static final int MESSAGE_START_TICKS = 5;

    private static final int REST_TICKS = 10;
    private static final int REST_TIMEOUT_TICKS = 200;

    /** A channel difference above this is a change of a still animal's colour. */
    private static final int STILL_SLACK = 6;

    /**
     * With motion on, the rings of the frame turn behind the preview's box, which covers 85 % of
     * them. A pure white ring would so change a channel by 38 at most.
     */
    private static final int MOVING_SLACK = 40;

    private static final int MIN_CHANGED_PIXELS = 200;
    private static final int TURN_SAMPLES = 40;
    private static final int HOLD_SAMPLES = 30;
    private static final double NANOS_PER_SECOND = 1.0e9;
    private static final double SAME_ANGLE_DEGREES = 0.01;
    private static final double OTHER_ANGLE_DEGREES = 45;

    /** The forced sex and the colour gene use one slot each. */
    private static final int COLOUR_EDITS = 2;

    /** Side-on with the head at the right: at 90 degrees it is behind the player figure. */
    private static final int SIDE_ON = 270;

    private static final List<Integer> OTHER_ANGLES = List.of(0, 90, 180);
    private static final List<String> LAYERS =
            List.of("Base", "Belly", "Back", "Stripes", "Head", "Feet");

    /** Magenta on the wheel: hue 300 degrees, counted from the right against the clock. */
    private static final double MAGENTA_ANGLE = Math.toRadians(300);

    private static final double WHEEL_SHARE = 0.9;
    private static final int MAGENTA_LEAD = 80;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        LineFaults faults = new LineFaults();
        faults.part("A5", () -> coats(context, faults));
        faults.part("B5", () -> turn(context, faults));
        faults.part("B6", () -> layers(context, faults));
        faults.report();
    }

    // ---- A5: the coats of the Wolf -------------------------------------------------------------

    private static void coats(ClientGameTestContext context, LineFaults faults) {
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            try (Restore _ = test.scene.reducedMotion();
                    Restore _ = test.scene.window(Playtest.WIDE)) {
                var base = EntityInit.BRACHIOSAURUS.get();
                test.place(Playtest.sample(Playtest.driveWith(), base, 1.0), Playtest.genome(base));
                List<Coat> coats = sequenceWolfTube(test);
                test.named("Edit");
                context.waitFor(client -> !Playtest.widgets(client, ShareSlider.class).isEmpty());

                // The add row takes the first coat; the sweep starts from the last one, so each
                // click of it is a change.
                Coat last = coats.getLast();
                test.addDonor(1);
                PreviewShots.clickRow(test, "AnimalPicker", "Wolf");
                PreviewShots.clickRow(test, "AnimalPicker", last.label());
                test.syncGenome(genome -> wolves(genome).containsKey(last.donor()));
                test.escape();
                test.dragDonorToMaximum();
                test.syncGenome(genome -> isOnlyWolf(genome, last));
                openCoats(test);
                awaitNoMessage(test, "added as");

                Shot start = PreviewShots.take(test, "w34_a5_wolf_start");
                checkStill(test, faults, start, "A5", "w34_a5_wolf_start_again");
                List<Shot> shots = new ArrayList<>(List.of(start));
                for (Coat coat : coats) {
                    faults.part(
                            "A5 " + coat.label(),
                            () -> shots.add(pickCoat(test, faults, coat, shots.getLast())));
                }
                PictureSheet.beside(
                        start.file(),
                        "w34_a5_sheet",
                        shots.stream().skip(1).map(Shot::preview).toArray(BufferedImage[]::new));
            }
        }
    }

    /**
     * Puts the creative tube of every Wolf into the sample slot by hand, waits for its run with
     * turbo on, and returns the coats that the drive has then, by name.
     */
    private static List<Coat> sequenceWolfTube(Playtest test) {
        var input = new PlayerInput(test.context, test.world);
        var player = new SequencerPlayer(input);
        ItemStack tube =
                test.context.computeOnClient(EditCoatsTurnAndLayersClientGameTest::wolfTube);
        input.put(Map.of(TUBE_SLOT, tube));
        test.open();
        player.insert(menu -> menu.dnaInputDisplaySlot, TUBE_SLOT);
        require(input.stack(TUBE_SLOT).isEmpty(), "The Wolf tube stayed in the inventory");
        int variants =
                test.world
                        .getServer()
                        .computeOnServer(server ->
                                (int)
                                        server.registryAccess()
                                                .lookupOrThrow(Registries.WOLF_VARIANT)
                                                .listElementIds()
                                                .count());
        input.command("projectnublar machine turbo on");
        try {
            test.world
                    .getServer()
                    .waitFor(
                            server -> coatsOf(drive(server.overworld())).size() == variants,
                            RUN_TIMEOUT_TICKS);
        } finally {
            input.command("projectnublar machine turbo off");
        }
        test.fixture.sync();
        List<Coat> coats =
                test.world
                        .getServer()
                        .computeOnServer(server -> coatsOf(drive(server.overworld())));
        LineFaults.log("A5", "the drive has " + coats.size() + " coats: " + coats);
        test.capture("w34_a5_drive");
        return coats;
    }

    private static ItemStack wolfTube(Minecraft client) {
        CreativeModeTab tab = CreativeTabInit.DNA_TAB.get();
        tab.buildContents(
                new CreativeModeTab.ItemDisplayParameters(
                        client.level.enabledFeatures(), false, client.level.registryAccess()));
        for (ItemStack stack : tab.getDisplayItems()) {
            DNAData sample = stack.get(DataComponentInit.DNA_DATA.get());
            if (sample != null
                    && sample.getEntityType() == EntityTypes.WOLF
                    && !sample.getAllVariants().isEmpty()) {
                return stack.copy();
            }
        }
        throw new IllegalStateException("The creative tab has no Wolf DNA tube of every coat");
    }

    private static DriveData drive(BlockGetter level) {
        return DriveData.fromStack(
                SequencerScreensClientGameTest.sequencer(level)
                        .getItem(SequencerMachine.SLOT_STORAGE));
    }

    private static List<Coat> coatsOf(DriveData drive) {
        List<Coat> coats = new ArrayList<>();
        for (String id : drive.ids()) {
            var entry = drive.entry(id);
            if (entry != null && entry.entityType() == EntityTypes.WOLF) {
                DNAData sample = new DNAData();
                sample.setEntityType(entry.entityType());
                sample.setVariant(entry.variant());
                coats.add(
                        new Coat(
                                sample.getCoatLabel().getString(),
                                new DinoData.EntityInfo(entry.entityType(), entry.variant())));
            }
        }
        coats.sort(Comparator.comparing(Coat::label));
        return List.copyOf(coats);
    }

    /** Clicks the name of the Wolf's row; the middle of the row is its slider. */
    private static void openCoats(Playtest test) {
        ScreenRectangle row =
                test.context.computeOnClient(client ->
                        Playtest.widgets(client, AbstractWidget.class).stream()
                                .filter(widget ->
                                        widget.getClass().getSimpleName().equals("DonorRowWidget"))
                                .toList()
                                .get(1)
                                .getRectangle());
        test.click(row.left() + row.width() / 3, row.top() + 5);
        require(test.box("AnimalPicker").width() > 0, "The Wolf's row did not open its coats");
    }

    private static Shot pickCoat(Playtest test, LineFaults faults, Coat coat, Shot before) {
        PreviewShots.clickRow(test, "AnimalPicker", coat.label());
        test.syncGenome(genome -> isOnlyWolf(genome, coat));
        String name = coat.label().toLowerCase(Locale.ROOT);
        Shot after = PreviewShots.take(test, "w34_a5_wolf_" + name);
        int changed = after.changedFrom(before, STILL_SLACK);
        LineFaults.log(
                "A5", coat + ": share " + DONOR_SHARE + " %, preview pixels changed: " + changed);
        faults.check(
                "A5 " + coat.label(),
                changed >= MIN_CHANGED_PIXELS,
                "The preview of "
                        + coat
                        + " differs from the one before in "
                        + changed
                        + " pixels");
        return after;
    }

    private static Map<DinoData.EntityInfo, Double> wolves(DinoData genome) {
        return genome.getEntityPercentages();
    }

    /** True for a mix of the base and this coat alone, at the full donor share. */
    private static boolean isOnlyWolf(DinoData genome, Coat coat) {
        return wolves(genome).equals(Map.of(coat.donor(), (double) DONOR_SHARE))
                && genome.getBasePercentage() == 100 - DONOR_SHARE;
    }

    /**
     * A sampled coat of the Wolf.
     *
     * @param label the name of its row
     * @param donor what the mix holds after a pick of the row
     */
    private record Coat(String label, DinoData.EntityInfo donor) {}

    // ---- B5: the turn and the pause ------------------------------------------------------------

    private static void turn(ClientGameTestContext context, LineFaults faults) {
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            require(
                    !context.computeOnClient(client -> MotionSettings.reducedMotion()),
                    "The turn needs full motion; reduced motion is on");
            try (Restore _ = test.scene.window(Playtest.WIDE)) {
                var type = EntityInit.TYRANNOSAURUS_REX.get();
                test.place(Playtest.sample(Playtest.driveWith(), type, 1.0), Playtest.genome(type));
                test.openEdit();
                awaitPageAtRest(test);
                double start = PreviewShots.degrees(test);
                Shot first = PreviewShots.take(test, "w34_b5_turning_1");
                faults.part("B5 turn", () -> requireTurning(test, "before the pause"));
                faults.part("B5 turn", () -> awaitAngleAwayFrom(test, start));
                Shot second = PreviewShots.take(test, "w34_b5_turning_2");
                int turned = second.changedFrom(first, MOVING_SLACK);
                LineFaults.log("B5", "pixels changed by the turn: " + turned);
                faults.check(
                        "B5",
                        turned >= MIN_CHANGED_PIXELS,
                        "Two pictures of the turning animal differ in only " + turned + " pixels");
                faults.part("B5 icon", () -> requireIcon(test, "icon_pause", "icon_play"));

                test.click(test.box("PreviewPauseButton"));
                faults.part("B5 icon", () -> requireIcon(test, "icon_play", "icon_pause"));
                faults.part("B5 pause", () -> checkPaused(test, faults));

                test.click(test.box("PreviewPauseButton"));
                faults.part("B5 icon", () -> requireIcon(test, "icon_pause", "icon_play"));
                faults.part("B5 turn", () -> requireTurning(test, "after the pause"));
                PreviewShots.take(test, "w34_b5_again");
            }
        }
    }

    /** Waits until the page of the tab has slid to its place, so a crop fits its picture. */
    private static void awaitPageAtRest(Playtest test) {
        int still = 0;
        ScreenRectangle last = null;
        for (int tick = 0; tick < REST_TIMEOUT_TICKS; tick++) {
            test.context.waitTick();
            ScreenRectangle now =
                    test.context.computeOnClient(client ->
                            EditPreviewClientGameTest.preview(Playtest.frame(client)).bounds());
            still = now != null && now.equals(last) ? still + 1 : 0;
            if (still >= REST_TICKS) {
                return;
            }
            last = now;
        }
        throw new IllegalStateException("The preview still moves, at " + last);
    }

    /** Waits for a clearly other angle: a slow run can be near a whole turn after the samples. */
    private static void awaitAngleAwayFrom(Playtest test, double start) {
        for (int tick = 0; tick < REST_TIMEOUT_TICKS; tick++) {
            double turned = Math.IEEEremainder(PreviewShots.degrees(test) - start, 360);
            if (Math.abs(turned) >= OTHER_ANGLE_DEGREES) {
                return;
            }
            test.context.waitTick();
        }
        throw new IllegalStateException("The animal stays near its first angle, " + start);
    }

    /** Requires the icon of the pause button while the pointer is on it. */
    private static void requireIcon(Playtest test, String wanted, String other) {
        ScreenRectangle button = test.box("PreviewPauseButton");
        int x = button.left() + button.width() / 2;
        int y = button.top() + button.height() / 2;
        test.context.runOnClient(client -> {
            var frame = Playtest.frame(client, x, y);
            require(
                    frame.count(wanted) == 1 && frame.count(other) == 0,
                    "The pause button draws "
                            + frame.count(wanted)
                            + " "
                            + wanted
                            + " and "
                            + frame.count(other)
                            + " "
                            + other);
        });
    }

    /** The angle holds and two pictures of the animal are equal; then the button's picture. */
    private static void checkPaused(Playtest test, LineFaults faults) {
        faults.part("B5 hold", () -> requireHeld(test));
        double start = PreviewShots.degrees(test);
        Shot paused = PreviewShots.take(test, "w34_b5_paused_1");
        test.context.waitTicks(20);
        Shot later = PreviewShots.take(test, "w34_b5_paused_2");
        double end = PreviewShots.degrees(test);
        int moved = later.changedFrom(paused, MOVING_SLACK);
        LineFaults.log("B5", "pixels changed while paused: " + moved);
        ScreenRectangle button = test.box("PreviewPauseButton");
        test.fixture.pointAtGui(
                button.left() + button.width() / 2, button.top() + button.height() / 2);
        test.context.waitTicks(2);
        ClientGameTestScreenshots.capture(test.context, "w34_b5_paused_button");
        faults.check("B5", moved == 0, "The paused animal changed " + moved + " pixels");
        faults.check(
                "B5",
                Math.abs(Math.IEEEremainder(end - start, 360)) <= SAME_ANGLE_DEGREES,
                "The paused angle went from " + start + " to " + end);
    }

    /** Requires that the angle grows from each tick to the next, and logs the speed. */
    private static void requireTurning(Playtest test, String when) {
        Angle first = angle(test);
        Angle last = first;
        double sum = 0;
        for (int sample = 0; sample < TURN_SAMPLES; sample++) {
            test.context.waitTick();
            Angle next = angle(test);
            double step = Math.IEEEremainder(next.degrees() - last.degrees(), 360);
            require(
                    step > 0,
                    "The animal turned by " + step + " degrees in tick " + sample + " " + when);
            sum += step;
            last = next;
        }
        double seconds = (last.nanos() - first.nanos()) / NANOS_PER_SECOND;
        LineFaults.log(
                "B5",
                String.format(
                        Locale.ROOT,
                        "speed %s: %.2f degrees per second (%.1f degrees in %.2f s)",
                        when,
                        sum / seconds,
                        sum,
                        seconds));
    }

    /** Requires one and the same angle over some ticks. */
    private static void requireHeld(Playtest test) {
        double held = PreviewShots.degrees(test);
        for (int sample = 0; sample < HOLD_SAMPLES; sample++) {
            test.context.waitTick();
            double now = PreviewShots.degrees(test);
            require(
                    Math.abs(Math.IEEEremainder(now - held, 360)) <= SAME_ANGLE_DEGREES,
                    "The paused animal went from " + held + " to " + now + " degrees");
        }
        LineFaults.log("B5", "paused at " + held + " degrees for " + HOLD_SAMPLES + " ticks");
    }

    private static Angle angle(Playtest test) {
        return test.context.computeOnClient(client -> {
            // The screen reads the same clock at the start of the frame that this call draws.
            long now = System.nanoTime();
            var preview = EditPreviewClientGameTest.preview(Playtest.frame(client));
            return new Angle(now, EditPreviewClientGameTest.degrees(preview));
        });
    }

    /**
     * The animal's angle in one frame.
     *
     * @param nanos the time of the frame
     * @param degrees the angle
     */
    private record Angle(long nanos, double degrees) {}

    // ---- B6: the six layers of a female Velociraptor -------------------------------------------

    private static void layers(ClientGameTestContext context, LineFaults faults) {
        try (var world = Fixture.createWorld(context)) {
            var test = new Playtest(context, world);
            try (Restore _ = test.scene.reducedMotion();
                    Restore _ = test.scene.window(Playtest.WIDE)) {
                var type = EntityInit.VELOCIRAPTOR.get();
                DinoData natural =
                        Playtest.genome(type).withGenderChoice(GenderChoice.FEMALE, true);
                test.place(colourDrive(type), natural);
                EditColourTryClientGameTest.openColour(test);
                PreviewShots.turnTo(test, SIDE_ON);
                Shot clean = PreviewShots.take(test, "w34_b6_clean");
                int noise = checkStill(test, faults, clean, "B6", "w34_b6_clean_again");

                List<BufferedImage> sheet = new ArrayList<>();
                Shot any = clean;
                for (String layer : LAYERS) {
                    List<Shot> shown = new ArrayList<>();
                    faults.part(
                            "B6 " + layer,
                            () -> {
                                setGenome(test, natural);
                                shown.add(colourLayer(test, layer, natural, clean, noise));
                            });
                    for (Shot shot : shown) {
                        sheet.add(shot.preview());
                        any = shot;
                    }
                }
                if (!sheet.isEmpty()) {
                    PictureSheet.beside(
                            any.file(), "w34_b6_sheet", sheet.toArray(BufferedImage[]::new));
                }
            }
        }
    }

    /** A drive with every fish colour, the whole animal, and hatches for the two edits. */
    private static DriveData colourDrive(EntityType<?> type) {
        DriveData drive = Playtest.sample(EditToHatchClientGameTest.colourDrive(), type, 1.0);
        var gates = NublarConfig.editing().gates();
        do {
            drive = drive.withHatch(type);
        } while (EditRules.editSlots(drive.cloneCount(type), gates) < COLOUR_EDITS);
        return drive;
    }

    /** Gives the Sequencer this genome and waits until the open colour window shows it. */
    private static void setGenome(Playtest test, DinoData genome) {
        test.world
                .getServer()
                .runOnServer(server ->
                        SequencerScreensClientGameTest.sequencer(server.overworld())
                                .setDinoData(genome.copy()));
        test.syncGenome(stored -> stored.layerColours().equals(genome.layerColours()));
        test.context.waitFor(client ->
                !Playtest.widgets(client, ColourWheel.class).isEmpty()
                        && !Playtest.frame(client).hasText("Unapplied changes"));
    }

    /**
     * Picks magenta for one layer with the mouse and applies it. Returns the picture that shows it:
     * the one side-on, or the first one from another angle that has more changed pixels than a
     * still preview, {@code noise}.
     */
    private static Shot colourLayer(
            Playtest test, String layer, DinoData natural, Shot clean, int noise) {
        VariantLayer key = VariantLayer.ownSet(layer.toLowerCase(Locale.ROOT));
        PreviewShots.turnTo(test, SIDE_ON);
        PreviewShots.clickRow(test, "LayerList", layer);
        ScreenRectangle strip = test.box("BrightnessStrip");
        test.click(strip.left() + strip.width() / 2, strip.top() + 1);
        ScreenRectangle wheel = test.box("ColourWheel");
        double radius = WHEEL_SHARE * wheel.width() / 2;
        test.click(
                wheel.left()
                        + wheel.width() / 2
                        + (int) Math.round(radius * Math.cos(MAGENTA_ANGLE)),
                wheel.top()
                        + wheel.height() / 2
                        - (int) Math.round(radius * Math.sin(MAGENTA_ANGLE)));
        test.check(frame ->
                require(frame.hasText("Unapplied changes"), "The wheel made no try for " + layer));
        require(
                test.serverGenome().layerColours().isEmpty(),
                "The wheel sent the colour of " + layer + " before Apply");
        test.named("Apply");
        test.syncGenome(genome -> genome.layerColours().containsKey(key));
        DinoData coloured = test.serverGenome();
        LineFaults.log("B6", layer + " stored: " + coloured.layerColours());
        require(
                coloured.layerColours().keySet().equals(Set.of(key))
                        && isMagenta(coloured.layerColours().get(key)),
                "A magenta " + layer + " stored " + coloured.layerColours());
        String name = "w34_b6_" + layer.toLowerCase(Locale.ROOT);
        // "2 of 2 edits used" shows over the preview after each Apply.
        awaitNoMessage(test, "edits used");
        Shot sideOn = PreviewShots.take(test, name);
        int changed = sideOn.changedFrom(clean, STILL_SLACK);
        LineFaults.log("B6", layer + " changes " + changed + " pixels side-on");
        if (changed > noise) {
            return sideOn;
        }
        LineFaults.log("B6", "FINDING: " + layer + " changes no pixel of the side-on preview");
        return fromAnotherSide(test, name, natural, coloured, noise);
    }

    private static Shot fromAnotherSide(
            Playtest test, String name, DinoData natural, DinoData coloured, int noise) {
        for (int angle : OTHER_ANGLES) {
            PreviewShots.turnTo(test, angle);
            Shot painted = PreviewShots.take(test, name + "_" + angle);
            setGenome(test, natural);
            Shot plain = PreviewShots.take(test, "w34_b6_clean_" + angle);
            setGenome(test, coloured);
            int changed = painted.changedFrom(plain, STILL_SLACK);
            LineFaults.log("B6", name + " changes " + changed + " pixels at " + angle + " degrees");
            if (changed > noise) {
                return painted;
            }
        }
        throw new IllegalStateException(name + " changes no pixel of the preview from any side");
    }

    /** The server may move a colour a little away from a close one, so this is no exact match. */
    private static boolean isMagenta(LayerColour colour) {
        int rgb = colour.rgb();
        return ARGB.red(rgb) > ARGB.green(rgb) + MAGENTA_LEAD
                && ARGB.blue(rgb) > ARGB.green(rgb) + MAGENTA_LEAD;
    }

    /** Waits until an event message, which lies over the preview, has gone. */
    private static void awaitNoMessage(Playtest test, String part) {
        test.context.waitTicks(MESSAGE_START_TICKS);
        test.context.waitFor(
                client ->
                        Playtest.frame(client).texts().stream()
                                .noneMatch(line -> line.value().contains(part)),
                MESSAGE_TIMEOUT_TICKS);
    }

    /**
     * Takes a second picture of the same state, which must be equal, and returns the number of
     * pixels that changed all the same.
     */
    private static int checkStill(
            Playtest test, LineFaults faults, Shot first, String line, String name) {
        int noise = PreviewShots.take(test, name).changedFrom(first, STILL_SLACK);
        LineFaults.log(line, "pixels that change with no edit: " + noise);
        faults.check(
                line, noise == 0, "The still preview changed " + noise + " pixels with no edit");
        return noise;
    }
}
