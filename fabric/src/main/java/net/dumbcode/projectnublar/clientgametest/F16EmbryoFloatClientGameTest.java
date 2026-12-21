package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.client.sequencer.screen.EmbryoPicture;
import net.dumbcode.projectnublar.client.sequencer.screen.SequencerScreen;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * F1.6 scene P3: the floating embryo glides between screen pixels and never steps (D930). The
 * Sequencer has the dev chip (a run of 10 ticks); the world's ticks are frozen and the run is moved
 * by hand to tick 4 of 10 (40 %). Reduced motion is on, so the rings stand still, and the float is
 * held with {@link EmbryoPicture#holdFloatForTest} at 0, half a screen pixel and one screen pixel
 * down. This is done at GUI scales 2 and 3 (the 351 px frame) and 4 (the 320 px frame).
 *
 * <p>At each scale the half frame must show intermediate shades along strong edges and intermediate
 * cyan coverage across the two rows swept by the top of the fill. The one-pixel frame must match
 * the still frame shifted down one row. The output well must stay sharp and unchanged.
 *
 * <p>{@code f16_p3_scale_<n>_0}, {@code _half} and {@code _one} for n = 2, 3, 4: the Synthesis tab
 * of a run at 40 %, "Synthesizing 40%" on the chip, "Cancel" on the button, the cyan rings standing
 * still, the embryo with its bottom two fifths cyan and a soft cyan glow. The three pictures of one
 * scale look the same at a glance; the embryo is half and then one screen pixel lower, with soft
 * edges in the half picture, and the slots, bars and texts do not move.
 */
public final class F16EmbryoFloatClientGameTest implements FabricClientGameTest {
    private static final List<WindowSize> WINDOWS =
            List.of(
                    new WindowSize(900, 540, 2),
                    SynthesisScene.WIDE_WINDOW,
                    ProcessorScene.LARGE_ICONS);
    private static final int RUN_TICKS = 10;
    private static final int HELD_TICKS = 4;
    private static final int MAX_STEPS = 40;
    private static final float CUT_FROM_OUTLINE_TOP = 1 + 128 * (1 - 0.4F);
    private static final int STRONG = 48;
    private static final int SHIFT_SLACK = 12;
    private static final int MIN_EDGES = 40;
    private static final int MIN_CUT_COLUMNS = 3;
    private static final double GLIDE_SHARE = 0.9;
    private static final double SHIFT_SHARE = 0.85;
    private static final int OUTPUT_WELL_X = 93;
    private static final int WELL_TOP = 168;
    private static final int WELL_SIZE = 18;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            SynthesisScene scene = new SynthesisScene(context, world);
            try (Restore motion = scene.scene.reducedMotion();
                    Restore window = scene.scene.window(SynthesisScene.WIDE_WINDOW)) {
                scene.place(machine ->
                        machine.setItem(
                                SequencerMachine.SLOT_CHIP,
                                new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get())));
                scene.openSynthesis();
                scene.waitForReason(SynthesisBlock.NONE);
                try (Restore frozen = scene.scene.frozenTicks()) {
                    holdRunAtFortyPercent(scene);
                    for (WindowSize size : WINDOWS) {
                        try (Restore scaled = scene.scene.window(size)) {
                            checkGlide(scene, size.scale());
                        }
                    }
                } finally {
                    context.runOnClient(client -> EmbryoPicture.releaseFloatForTest());
                }
            }
        }
    }

    /** Begins the run in the frozen world and pays its ticks by hand up to tick 4 of 10. */
    private static void holdRunAtFortyPercent(SynthesisScene scene) {
        scene.world
                .getServer()
                .runOnServer(server -> {
                    ServerLevel level = server.overworld();
                    require(level.tickRateManager().isFrozen(), "Freeze the ticks first");
                    var machine = (SequencerBlockEntity) level.getBlockEntity(Fixture.MASTER);
                    require(machine.beginSynthesis(null), "Begin did not start the run");
                    var task = machine.tasks().get(SequencerMachine.SYNTHESIS_TASK);
                    for (int step = 0;
                            step < MAX_STEPS && task.progressTicks() < HELD_TICKS;
                            step++) {
                        ProcessorScene.charge(machine);
                        MachineBlockEntity.serverTick(
                                level, Fixture.MASTER, machine.getBlockState(), machine);
                    }
                    ProcessorScene.charge(machine);
                    require(
                            task.progressTicks() == HELD_TICKS && machine.isSynthesizing(),
                            "The run stopped at tick " + task.progressTicks());
                    // Frozen game time cannot reach the pending block update's due tick.
                    // The switch and run clock travel separately from the menu's progress.
                    var player = scene.world.getConnection().getServerPlayer();
                    require(
                            player.containerMenu instanceof SequencerMenu menu
                                    && menu.machine() == machine,
                            "The player is no longer viewing the held Sequencer");
                    player.connection.send(machine.getUpdatePacket());
                    player.containerMenu.broadcastChanges();
                });
        scene.fixture.sync();
        scene.context.waitFor(client -> {
            SequencerMenu menu = SynthesisScene.screen(client).getMenu();
            return ((SequencerBlockEntity) menu.machine()).isSynthesizing()
                    && menu.machine().clock(SequencerMachine.SYNTHESIS_TASK).running()
                    && menu.getDataSlot(SequencerBlockEntity.DATA_SYNTH_TIME) == HELD_TICKS
                    && menu.getDataSlot(SequencerBlockEntity.DATA_MAX_SYNTH_TIME) == RUN_TICKS;
        });
    }

    private static void checkGlide(SynthesisScene scene, int scale) {
        String prefix = "f16_p3_scale_" + scale;
        scene.context.waitFor(client -> {
            SequencerScreen screen = SynthesisScene.screen(client);
            return client.getWindow().getGuiScale() == scale
                    && screen.getMenu().waterInputDisplaySlot.isActive();
        });
        float screenPixel = 1F / scale;
        BufferedImage still = shot(scene, 0, prefix + "_0");
        Region region = scene.context.computeOnClient(client -> region(client, scale));
        BufferedImage half = shot(scene, screenPixel / 2, prefix + "_half");
        BufferedImage moved = shot(scene, screenPixel, prefix + "_one");
        require(
                still.getWidth() == moved.getWidth() && still.getWidth() == half.getWidth(),
                prefix + ": the pictures have different sizes");
        checkEdgesGlide(still, half, moved, region, prefix);
        checkFillGlides(still, half, moved, region, prefix);
        checkWellStaysSharp(still, half, moved, region.well(), scale, prefix);
    }

    /** Holds the float, lets two frames draw and saves a picture; returns its pixels. */
    private static BufferedImage shot(SynthesisScene scene, float down, String name) {
        scene.context.runOnClient(client -> EmbryoPicture.holdFloatForTest(0, down));
        scene.park();
        scene.context.waitTicks(2);
        return Pictures.read(ClientGameTestScreenshots.capture(scene.context, name));
    }

    /**
     * Finds the embryo's drawn box (its outline copy), the screen row of the fill's top, and the
     * output well, all in screen pixels. Client thread only.
     */
    private static Region region(Minecraft client, int scale) {
        SequencerScreen screen = SynthesisScene.screen(client);
        GuiRenderState state = SynthesisScene.frame(client);
        int factor = Math.clamp(scale, 2, 4);
        List<BlitRenderState> outline =
                SynthesisScene.textureBlits(
                        client,
                        state,
                        Constants.modLoc(
                                "textures/gui/synthesis/embryo_outline_" + factor + "x.png"));
        require(outline.size() == 1, "Expected one embryo outline, found " + outline.size());
        ScreenRectangle box = SynthesisScene.boundsOf(outline.getFirst());
        int cutRow = (int) Math.floor((box.top() + CUT_FROM_OUTLINE_TOP) * scale);
        ScreenRectangle well =
                new ScreenRectangle(
                        SynthesisScene.stripLeft(screen) + OUTPUT_WELL_X,
                        screen.topPos() + WELL_TOP,
                        WELL_SIZE,
                        WELL_SIZE);
        return new Region(
                box.left() * scale,
                box.top() * scale,
                box.right() * scale,
                box.bottom() * scale,
                cutRow,
                well);
    }

    /** Checks intermediate shades and the one-row shift over all strong edge pixels. */
    private static void checkEdgesGlide(
            BufferedImage still,
            BufferedImage half,
            BufferedImage moved,
            Region region,
            String prefix) {
        int edges = 0;
        int glides = 0;
        int shifted = 0;
        int bottom = Math.min(region.bottom() + 2, still.getHeight());
        int right = Math.min(region.right(), still.getWidth());
        for (int y = Math.max(region.top(), 1); y < bottom; y++) {
            for (int x = Math.max(region.left(), 0); x < right; x++) {
                int a = still.getRGB(x, y);
                int b = moved.getRGB(x, y);
                int channel = strongestChannel(a, b);
                int low = Math.min(part(a, channel), part(b, channel));
                int high = Math.max(part(a, channel), part(b, channel));
                if (high - low < STRONG) {
                    continue;
                }
                edges++;
                int middle = part(half.getRGB(x, y), channel);
                if (inMiddleHalf(low, middle, high)) {
                    glides++;
                }
                if (!Pictures.differs(b, still.getRGB(x, y - 1), SHIFT_SLACK)) {
                    shifted++;
                }
            }
        }
        String counts =
                " ("
                        + edges
                        + " edge pixels, "
                        + glides
                        + " glide, "
                        + shifted
                        + " moved by one row)";
        require(edges >= MIN_EDGES, prefix + ": the embryo did not move" + counts);
        require(glides >= GLIDE_SHARE * edges, prefix + ": the edges step, not glide" + counts);
        require(
                shifted >= SHIFT_SHARE * edges,
                prefix + ": the 1 pixel frame is not the still frame one row down" + counts);
    }

    /**
     * The cut can leave one row before the half frame. Sum both rows in each column so a half-pixel
     * change in coverage still gives an intermediate shade in the strongest channel.
     */
    private static void checkFillGlides(
            BufferedImage still,
            BufferedImage half,
            BufferedImage moved,
            Region region,
            String prefix) {
        int y = region.cutRow();
        require(y >= 0 && y + 1 < still.getHeight(), prefix + ": missing fill rows at " + y);
        int columns = 0;
        int glides = 0;
        int right = Math.min(region.right(), still.getWidth());
        for (int x = Math.max(region.left(), 0); x < right; x++) {
            int channel = 0;
            int low = 0;
            int high = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int a = rowSum(still, x, y, shift);
                int b = rowSum(moved, x, y, shift);
                if (Math.abs(a - b) > high - low) {
                    low = Math.min(a, b);
                    high = Math.max(a, b);
                    channel = shift;
                }
            }
            if (high - low < STRONG) {
                continue;
            }
            columns++;
            if (inMiddleHalf(low, rowSum(half, x, y, channel), high)) {
                glides++;
            }
        }
        require(
                columns >= MIN_CUT_COLUMNS && glides >= GLIDE_SHARE * columns,
                prefix
                        + ": the top of the cyan fill steps ("
                        + glides
                        + " of "
                        + columns
                        + " strong columns glide across rows "
                        + y
                        + " and "
                        + (y + 1)
                        + ")");
    }

    private static int rowSum(BufferedImage frame, int x, int y, int channel) {
        return part(frame.getRGB(x, y), channel) + part(frame.getRGB(x, y + 1), channel);
    }

    private static boolean inMiddleHalf(int low, int middle, int high) {
        int room = (high - low) / 4;
        return middle >= low + room && middle <= high - room;
    }

    /** The well has the same pixels in all frames, and each GUI pixel is one flat block. */
    private static void checkWellStaysSharp(
            BufferedImage still,
            BufferedImage half,
            BufferedImage moved,
            ScreenRectangle well,
            int scale,
            String prefix) {
        int colours = 0;
        int first = still.getRGB(well.left() * scale, well.top() * scale);
        for (int gy = well.top(); gy < well.bottom(); gy++) {
            for (int gx = well.left(); gx < well.right(); gx++) {
                int block = still.getRGB(gx * scale, gy * scale);
                if (Pictures.differs(block, first, 1)) {
                    colours++;
                }
                for (int dy = 0; dy < scale; dy++) {
                    for (int dx = 0; dx < scale; dx++) {
                        int x = gx * scale + dx;
                        int y = gy * scale + dy;
                        int pixel = still.getRGB(x, y);
                        require(
                                !Pictures.differs(pixel, block, 1)
                                        && !Pictures.differs(pixel, half.getRGB(x, y), 1)
                                        && !Pictures.differs(pixel, moved.getRGB(x, y), 1),
                                prefix + ": the output well is soft or moves at " + x + ", " + y);
                    }
                }
            }
        }
        require(colours > 0, prefix + ": the output well is one flat colour, so it shows nothing");
    }

    private static int strongestChannel(int a, int b) {
        int best = 0;
        int bestDifference = -1;
        for (int shift = 0; shift <= 16; shift += 8) {
            int difference = Math.abs(((a >> shift) & 0xFF) - ((b >> shift) & 0xFF));
            if (difference > bestDifference) {
                bestDifference = difference;
                best = shift;
            }
        }
        return best;
    }

    private static int part(int colour, int shift) {
        return (colour >> shift) & 0xFF;
    }

    /**
     * The places of one scale's checks in screen pixels.
     *
     * @param cutRow the screen row of the cyan fill's top in the still frame
     * @param well the output well in GUI pixels
     */
    private record Region(
            int left, int top, int right, int bottom, int cutRow, ScreenRectangle well) {}
}
