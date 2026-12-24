package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.sequencer.screen.BeginButton;
import net.dumbcode.projectnublar.clientgametest.EditGatesClientGameTest.Playtest;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Lines C1 and C3 of the 0.0.34 checklist: why Begin is dim, and a power cut during a synthesis
 * run. Each part has a world of its own, and a part that fails does not stop the next one. The
 * Synthesis tab in the 351 px frame, drawn 3 times.
 *
 * <p><b>C1.</b> The Sequencer starts with nothing in it and gets one more thing for each picture.
 * In each picture the pointer is on Begin at the top middle, Begin is dim blue-grey, and a tooltip
 * beside the pointer says "Begin is off:" and the reason:
 *
 * <ul>
 *   <li>{@code w34_c1_empty_no_power}: "Insert a drive"; no power, no drive, four empty bars.
 *   <li>{@code w34_c1_empty_powered}: "Insert a drive"; the same with power.
 *   <li>{@code w34_c1_blank_drive}: "Sequence a dinosaur".
 *   <li>{@code w34_c1_little_dna}: "Needs 50% DNA".
 *   <li>{@code w34_c1_no_water}: "Add water".
 *   <li>{@code w34_c1_no_sugar}: "Add sugar"; the water bar is full from here on.
 *   <li>{@code w34_c1_no_bone}: "Add bone matter".
 *   <li>{@code w34_c1_no_plant}: "Add plant matter".
 *   <li>{@code w34_c1_no_embryo}: "Insert a bird embryo"; four full bars.
 *   <li>{@code w34_c1_no_power}: "No power"; every input is in.
 *   <li>{@code w34_c1_output_full}: "Output full"; a syringe lies in the output slot.
 *   <li>{@code w34_c1_ready}: the opposite: Begin is green and has no tooltip.
 * </ul>
 *
 * <p><b>C3.</b> A run with motion on.
 *
 * <ul>
 *   <li>{@code w34_c3_running_1} and {@code w34_c3_running_2}: "Synthesizing" in a cyan chip at the
 *       top left; the embryo in the middle floats, so it can be a little higher or lower in the
 *       second picture.
 *   <li>{@code w34_c3_no_power_chip}: the chip is red with a red "!" and says "No power".
 *   <li>{@code w34_c3_no_power_1} and {@code w34_c3_no_power_2}: the same chip; the embryo is at
 *       the same place in both. The rings behind it may turn.
 *   <li>{@code w34_c3_back}: the chip says "Synthesizing" again, with the same or a higher percent.
 * </ul>
 */
public final class SynthesisReasonsAndPowerCutClientGameTest implements FabricClientGameTest {
    private static final double LITTLE_DNA = 0.2;
    private static final int INGREDIENTS = 16;
    private static final int SETTLE_TICKS = 5;
    private static final int POWER_TIMEOUT_TICKS = 300;

    /**
     * "No power" comes at the latest after the 100 ticks of {@code power.unpowered_run_ticks} and a
     * short sync. The buffer of 1,000 FE pays only 50 ticks of a run with no chip, and 20 unpaid
     * ticks follow, so about 70 are expected.
     */
    private static final int LATEST_NO_POWER_TICKS = 110;

    private static final int FLOAT_TIMEOUT_TICKS = 300;

    /** The ticks in a row with the same place that count as a stop. */
    private static final int STILL_TICKS = 20;

    private static final int HELD_TICKS = 40;
    private static final int GUI_SCALE = 3;
    private static final Identifier OUTLINE =
            Constants.modLoc("textures/gui/synthesis/embryo_outline_3x.png");

    private static final int OPAQUE = 255;
    private static final int PIXEL_SLACK = 8;

    /** The status chip in the frame (SynthesisLayout): its left top corner, and a part of it. */
    private static final int CHIP_X = 6;

    private static final int CHIP_Y = 20;
    private static final int CHIP_WIDTH = 20;
    private static final int CHIP_HEIGHT = 11;
    private static final int RED_LEAD = 80;
    private static final int MIN_RED_PIXELS = 20;

    /** The states of line C1 in their order: each one builds on the one before. */
    private static final List<Stage> STAGES =
            List.of(
                    new Stage(
                            "empty_no_power",
                            SynthesisBlock.DRIVE,
                            "Insert a drive",
                            machine -> setPower(machine, false)),
                    new Stage(
                            "empty_powered",
                            SynthesisBlock.DRIVE,
                            "Insert a drive",
                            machine -> setPower(machine, true)),
                    new Stage(
                            "blank_drive",
                            SynthesisBlock.DINOSAUR,
                            "Sequence a dinosaur",
                            machine ->
                                    machine.setItem(
                                            SequencerMachine.SLOT_STORAGE,
                                            new ItemStack(ItemInit.HARD_DRIVE.get()))),
                    new Stage(
                            "little_dna",
                            SynthesisBlock.DNA,
                            "Needs 50% DNA",
                            machine -> putDrive(machine, LITTLE_DNA)),
                    new Stage(
                            "no_water",
                            SynthesisBlock.WATER,
                            "Add water",
                            machine -> putDrive(machine, 1)),
                    new Stage(
                            "no_sugar",
                            SynthesisBlock.SUGAR,
                            "Add sugar",
                            machine ->
                                    machine.setItem(
                                            SequencerMachine.SLOT_WATER,
                                            new ItemStack(Items.WATER_BUCKET))),
                    new Stage(
                            "no_bone",
                            SynthesisBlock.BONE_MATTER,
                            "Add bone matter",
                            machine ->
                                    machine.setItem(
                                            SequencerMachine.SLOT_SUGAR,
                                            new ItemStack(Items.SUGAR, INGREDIENTS))),
                    new Stage(
                            "no_plant",
                            SynthesisBlock.PLANT_MATTER,
                            "Add plant matter",
                            machine ->
                                    machine.setItem(
                                            SequencerMachine.SLOT_BONE_MATTER,
                                            new ItemStack(Items.BONE_MEAL, INGREDIENTS))),
                    new Stage(
                            "no_embryo",
                            SynthesisBlock.EMBRYO,
                            "Insert a bird embryo",
                            machine ->
                                    machine.setItem(
                                            SequencerMachine.SLOT_PLANT_MATTER,
                                            new ItemStack(Items.OAK_LEAVES, INGREDIENTS))),
                    new Stage(
                            "no_power",
                            SynthesisBlock.NO_POWER,
                            "No power",
                            machine -> {
                                machine.setItem(
                                        SequencerMachine.SLOT_EMBRYO_INPUT,
                                        SequencerPlayer.birdEmbryo());
                                setPower(machine, false);
                            }),
                    new Stage(
                            "output_full",
                            SynthesisBlock.OUTPUT_FULL,
                            "Output full",
                            machine -> {
                                setPower(machine, true);
                                machine.setItem(
                                        SequencerMachine.SLOT_SYNTHESIS_OUTPUT,
                                        EggPrinterMachine.embryoSyringe(
                                                EntityInit.TYRANNOSAURUS_REX.get()));
                            }));

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        LineFaults faults = new LineFaults();
        faults.part("C1", () -> reasons(context, faults));
        faults.part("C3", () -> powerCut(context, faults));
        faults.report();
    }

    // ---- C1: each reason that can come first ---------------------------------------------------

    /**
     * One state of the Sequencer.
     *
     * @param name the end of the picture's name
     * @param reason the first reason in this state
     * @param text what the tooltip says after "Begin is off: "
     * @param change makes the state from the one before, on the server
     */
    private record Stage(
            String name,
            SynthesisBlock reason,
            String text,
            Consumer<SequencerBlockEntity> change) {}

    private static void reasons(ClientGameTestContext context, LineFaults faults) {
        try (var world = Fixture.createWorld(context)) {
            SynthesisScene scene = new SynthesisScene(context, world);
            try (Restore _ = scene.scene.reducedMotion();
                    Restore _ = scene.scene.window(SynthesisScene.WIDE_WINDOW)) {
                scene.place(machine -> {
                    for (int slot = 0; slot < SequencerMachine.SLOT_COUNT; slot++) {
                        machine.setItem(slot, ItemStack.EMPTY);
                    }
                    machine.setDinoData(new DinoData());
                    setPower(machine, false);
                });
                scene.openSynthesis();
                for (Stage stage : STAGES) {
                    // Outside the part: the next stage builds on this one, also after a fault.
                    scene.change(stage.change());
                    faults.part("C1 " + stage.name(), () -> checkStage(scene, stage));
                }
                scene.change(machine ->
                        machine.setItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, ItemStack.EMPTY));
                faults.part("C1 ready", () -> checkReady(scene));
            }
        }
    }

    /** Points at Begin, reads its tooltip, clicks it, and requires that no run starts. */
    private static void checkStage(SynthesisScene scene, Stage stage) {
        scene.waitForReason(stage.reason());
        ScreenRectangle begin = pointAtBegin(scene);
        String wanted = "Begin is off: " + stage.text();
        String shown =
                scene.context.computeOnClient(client -> {
                    GuiRenderState state = hovered(client, begin);
                    BeginButton button = SynthesisScene.begin(SynthesisScene.screen(client));
                    require(
                            button.visible
                                    && !button.active
                                    && !SynthesisScene.sprites(client, state, "begin_dim").isEmpty()
                                    && GuiProbe.blits(client, state, BeginButton.READY_SPRITE)
                                            .isEmpty(),
                            "Begin is not dim with the reason " + stage.reason());
                    return words(state);
                });
        LineFaults.log(
                "C1",
                stage.name() + ": the tooltip has \"" + wanted + "\": " + shown.contains(wanted));
        scene.fixture.capture("w34_c1_" + stage.name());
        require(
                shown.contains(wanted),
                "The hover text on Begin is not \"" + wanted + "\"; the tab shows: " + shown);
        scene.click(begin.left() + begin.width() / 2, begin.top() + begin.height() / 2);
        scene.checkServer(machine ->
                require(!machine.isSynthesizing(), "A click on the dim Begin started a run"));
    }

    private static void checkReady(SynthesisScene scene) {
        scene.waitForReason(SynthesisBlock.NONE);
        ScreenRectangle begin = pointAtBegin(scene);
        scene.context.runOnClient(client -> {
            GuiRenderState state = hovered(client, begin);
            String shown = words(state);
            require(
                    SynthesisScene.begin(SynthesisScene.screen(client)).active
                            && !GuiProbe.blits(client, state, BeginButton.READY_SPRITE).isEmpty()
                            && !shown.contains("Begin is off"),
                    "Begin is not green with every input in; the tab shows: " + shown);
        });
        scene.fixture.capture("w34_c1_ready");
    }

    private static ScreenRectangle pointAtBegin(SynthesisScene scene) {
        // The page takes the new reason at its next tick.
        scene.context.waitTicks(SETTLE_TICKS);
        ScreenRectangle begin =
                scene.context.computeOnClient(client ->
                        SynthesisScene.begin(SynthesisScene.screen(client)).getRectangle());
        scene.fixture.pointAtGui(
                begin.left() + begin.width() / 2, begin.top() + begin.height() / 2);
        scene.context.waitTicks(2);
        return begin;
    }

    private static GuiRenderState hovered(Minecraft client, ScreenRectangle box) {
        return GuiProbe.screen(
                client,
                SynthesisScene.screen(client),
                box.left() + box.width() / 2,
                box.top() + box.height() / 2);
    }

    /** Every text of a frame in the order of drawing: a tooltip of two lines reads as one text. */
    private static String words(GuiRenderState state) {
        return String.join(" ", GuiProbe.text(state).stream().map(DrawnText::value).toList());
    }

    private static void putDrive(SequencerBlockEntity machine, double dna) {
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData data =
                Playtest.sample(Playtest.driveWith(), EntityInit.TYRANNOSAURUS_REX.get(), dna);
        data.saveTo(drive);
        machine.setItem(SequencerMachine.SLOT_STORAGE, drive);
    }

    /** Puts the Creative Generator beside the Sequencer and fills it, or takes both away. */
    private static void setPower(SequencerBlockEntity machine, boolean on) {
        machine.getLevel()
                .setBlockAndUpdate(
                        Fixture.MASTER.east(),
                        on
                                ? BlockInit.CREATIVE_GENERATOR.get().defaultBlockState()
                                : Blocks.AIR.defaultBlockState());
        machine.getEnergyStorage().setEnergy(on ? machine.getEnergyStorage().getCapacity() : 0);
    }

    // ---- C3: the power goes during a run -------------------------------------------------------

    private static void powerCut(ClientGameTestContext context, LineFaults faults) {
        require(
                !context.computeOnClient(client -> MotionSettings.reducedMotion()),
                "The embryo floats only with full motion; reduced motion is on");
        try (var world = Fixture.createWorld(context)) {
            SynthesisScene scene = new SynthesisScene(context, world);
            try (Restore _ = scene.scene.window(SynthesisScene.WIDE_WINDOW)) {
                scene.place(machine -> {});
                scene.openSynthesis();
                scene.waitForReason(SynthesisBlock.NONE);
                scene.pressBegin();
                scene.park();
                faults.part("C3 float", () -> checkRunning(scene));

                int stopped = cutPower(scene, faults);
                faults.part("C3 chip", () -> checkRedChip(scene));
                faults.part("C3 embryo", () -> checkStillEmbryo(scene));
                faults.part("C3 run", () -> checkHeldRun(scene, stopped));
                faults.part("C3 power back", () -> powerBack(scene, stopped));
                faults.part("C3 float again", () -> awaitFloat(scene, "after the power came back"));
            }
        }
    }

    private static void checkRunning(SynthesisScene scene) {
        awaitFloat(scene, "after Begin");
        BufferedImage first = picture(scene, "w34_c3_running_1");
        scene.context.waitTicks(STILL_TICKS);
        BufferedImage second = picture(scene, "w34_c3_running_2");
        LineFaults.log(
                "C3",
                "embryo pixels changed while it runs: "
                        + changedEmbryoPixels(scene, first, second));
    }

    /**
     * Takes the generator away, as a player breaks it, waits for "No power" and returns the run's
     * tick at which it came.
     */
    private static int cutPower(SynthesisScene scene, LineFaults faults) {
        int before = progress(scene);
        long start = gameTime(scene);
        scene.change(machine ->
                machine.getLevel()
                        .setBlockAndUpdate(Fixture.MASTER.east(), Blocks.AIR.defaultBlockState()));
        scene.context.waitFor(
                client ->
                        SynthesisScene.screen(client)
                                        .getMenu()
                                        .getDataSlot(SequencerBlockEntity.DATA_SYNTHESIS_BLOCK)
                                == SynthesisBlock.NO_POWER.id(),
                POWER_TIMEOUT_TICKS);
        long passed = gameTime(scene) - start;
        int stopped = progress(scene);
        LineFaults.log(
                "C3",
                "\"No power\" came "
                        + passed
                        + " ticks after the cut; the run went from tick "
                        + before
                        + " to "
                        + stopped);
        faults.check(
                "C3",
                passed <= LATEST_NO_POWER_TICKS,
                "\"No power\" came only " + passed + " ticks after the cut");
        return stopped;
    }

    private static void checkRedChip(SynthesisScene scene) {
        // The page takes the new reason at its next tick.
        scene.context.waitTicks(SETTLE_TICKS);
        int red = redChipPixels(scene, picture(scene, "w34_c3_no_power_chip"));
        LineFaults.log("C3", "red chip pixels: " + red);
        scene.context.runOnClient(client -> {
            GuiRenderState state = SynthesisScene.frame(client);
            String shown = words(state);
            require(
                    shown.contains("No power") && !shown.contains("Synthesizing"),
                    "The chip does not say No power: " + shown);
            require(
                    GuiProbe.hasSprite(
                            client, state, Constants.modLoc("sequencer/chip_alert_fault")),
                    "The chip has no red \"!\"");
        });
        require(red >= MIN_RED_PIXELS, "The chip has only " + red + " red pixels");
    }

    /** With no power the embryo stops at one place, and two pictures of it are equal. */
    private static void checkStillEmbryo(SynthesisScene scene) {
        awaitStill(scene);
        Place place = place(scene);
        BufferedImage first = picture(scene, "w34_c3_no_power_1");
        for (int tick = 0; tick < HELD_TICKS; tick++) {
            scene.context.waitTick();
            Place now = place(scene);
            require(
                    now.equals(place),
                    "With no power the embryo went from " + place + " to " + now);
        }
        BufferedImage second = picture(scene, "w34_c3_no_power_2");
        int changed = changedEmbryoPixels(scene, first, second);
        LineFaults.log("C3", "embryo pixels changed with no power: " + changed);
        require(changed == 0, "With no power the embryo changed " + changed + " pixels");
    }

    /** With no power the run stays on, at the tick of the stop. */
    private static void checkHeldRun(SynthesisScene scene, int stopped) {
        scene.context.waitTicks(HELD_TICKS);
        int later = progress(scene);
        LineFaults.log("C3", "with no power the run stays at tick " + later);
        require(
                later == stopped,
                "With no power the run went from tick " + stopped + " to " + later);
        scene.checkServer(
                machine -> require(machine.isSynthesizing(), "The power cut ended the run"));
    }

    /** Puts the generator back and requires that the run goes on from the tick of the stop. */
    private static void powerBack(SynthesisScene scene, int stopped) {
        long start = gameTime(scene);
        scene.change(machine -> setPower(machine, true));
        int now = stopped;
        for (int tick = 0; tick < POWER_TIMEOUT_TICKS && now == stopped; tick++) {
            scene.context.waitTick();
            now = progress(scene);
        }
        long passed = gameTime(scene) - start;
        LineFaults.log(
                "C3",
                "the run went on from tick "
                        + stopped
                        + " to "
                        + now
                        + ", "
                        + passed
                        + " ticks later");
        require(
                now > stopped && now - stopped <= passed + 1,
                "After the power came back the run went from tick " + stopped + " to " + now);
        scene.waitForReason(SynthesisBlock.NONE);
        scene.context.waitTicks(SETTLE_TICKS);
        scene.context.runOnClient(client -> {
            String shown = words(SynthesisScene.frame(client));
            require(
                    shown.contains("Synthesizing") && !shown.contains("No power"),
                    "The chip does not say Synthesizing again: " + shown);
        });
        picture(scene, "w34_c3_back");
    }

    /** Waits until the embryo has its full size and moves from tick to tick. */
    private static void awaitFloat(SynthesisScene scene, String when) {
        Place last = place(scene);
        int moves = 0;
        for (int tick = 0; tick < FLOAT_TIMEOUT_TICKS; tick++) {
            scene.context.waitTick();
            Place now = place(scene);
            // The top corner also moves while the size changes at the start.
            moves = now.scale() == last.scale() && !now.equals(last) ? moves + 1 : 0;
            if (moves >= STILL_TICKS) {
                LineFaults.log("C3", "the embryo floats " + when + ": " + now);
                return;
            }
            last = now;
        }
        throw new IllegalStateException("The embryo does not float " + when + ": " + last);
    }

    private static void awaitStill(SynthesisScene scene) {
        Place last = place(scene);
        int still = 0;
        for (int tick = 0; tick < FLOAT_TIMEOUT_TICKS; tick++) {
            scene.context.waitTick();
            Place now = place(scene);
            still = now.equals(last) ? still + 1 : 0;
            if (still >= STILL_TICKS) {
                LineFaults.log("C3", "the embryo stands still at " + now);
                return;
            }
            last = now;
        }
        throw new IllegalStateException("With no power the embryo still floats: " + last);
    }

    /** Returns where a frame that is drawn now has the embryo's outline. */
    private static Place place(SynthesisScene scene) {
        return scene.context.computeOnClient(client -> {
            var outline =
                    SynthesisScene.textureBlits(client, SynthesisScene.frame(client), OUTLINE);
            require(outline.size() == 1, "Expected one embryo, found " + outline.size());
            var pose = outline.getFirst().pose();
            return new Place(pose.m20(), pose.m21(), SynthesisScene.scaleOf(pose));
        });
    }

    /**
     * The left top corner of the embryo's outline and its size.
     *
     * @param x in GUI pixels, with its fraction
     * @param y in GUI pixels, with its fraction
     * @param scale the GUI pixels of one texel
     */
    private record Place(float x, float y, float scale) {}

    private static BufferedImage picture(SynthesisScene scene, String name) {
        scene.park();
        scene.context.waitTick();
        return Pictures.read(ClientGameTestScreenshots.capture(scene.context, name));
    }

    /**
     * Counts the changed pixels among those that the opaque texels of the embryo's outline cover at
     * its present place. The rings turn behind the embryo, so its whole box is not still.
     */
    private static int changedEmbryoPixels(
            SynthesisScene scene, BufferedImage first, BufferedImage second) {
        Place place = place(scene);
        BufferedImage outline =
                scene.context.computeOnClient(
                        SynthesisReasonsAndPowerCutClientGameTest::readOutline);
        int left = Math.round(place.x() * GUI_SCALE);
        int top = Math.round(place.y() * GUI_SCALE);
        int covered = 0;
        int changed = 0;
        for (int y = 0; y < outline.getHeight(); y++) {
            for (int x = 0; x < outline.getWidth(); x++) {
                if (ARGB.alpha(outline.getRGB(x, y)) < OPAQUE) {
                    continue;
                }
                covered++;
                if (Pictures.differs(
                        first.getRGB(left + x, top + y),
                        second.getRGB(left + x, top + y),
                        PIXEL_SLACK)) {
                    changed++;
                }
            }
        }
        require(covered > 0, "The embryo's outline has no opaque texel");
        return changed;
    }

    private static BufferedImage readOutline(Minecraft client) {
        try (InputStream file = client.getResourceManager().open(OUTLINE)) {
            return ImageIO.read(file);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + OUTLINE, exception);
        }
    }

    /** Counts the clearly red pixels at the left end of the status chip, where its icon is. */
    private static int redChipPixels(SynthesisScene scene, BufferedImage picture) {
        ScreenRectangle chip =
                scene.context.computeOnClient(client ->
                        SynthesisScene.inFrame(
                                SynthesisScene.screen(client),
                                CHIP_X,
                                CHIP_Y,
                                CHIP_WIDTH,
                                CHIP_HEIGHT));
        int red = 0;
        for (int y = chip.top() * GUI_SCALE; y < chip.bottom() * GUI_SCALE; y++) {
            for (int x = chip.left() * GUI_SCALE; x < chip.right() * GUI_SCALE; x++) {
                int rgb = picture.getRGB(x, y);
                if (ARGB.red(rgb) > Math.max(ARGB.green(rgb), ARGB.blue(rgb)) + RED_LEAD) {
                    red++;
                }
            }
        }
        return red;
    }

    private static int progress(SynthesisScene scene) {
        return scene.world
                .getServer()
                .computeOnServer(server ->
                        SequencerScreensClientGameTest.sequencer(server.overworld())
                                .tasks()
                                .get(SequencerMachine.SYNTHESIS_TASK)
                                .progressTicks());
    }

    private static long gameTime(SynthesisScene scene) {
        return scene.world.getServer().computeOnServer(server -> server.overworld().getGameTime());
    }
}
