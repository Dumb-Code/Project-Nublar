package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.incubator.rule.IncubatorRules.EGG_PLACES;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/**
 * The blue screen on the arm base of one Incubator in view. While an egg incubates, it fills from
 * the bottom with the progress of the egg that is nearest to its end. At a power loss these rows
 * fade out. At all other times nothing is painted here, and the texture with its glow shows. Client
 * render thread only.
 */
final class IncubatorScreens extends ScreenLayer.Picture {
    /** The screen in pixels of the texture. */
    static final Box SCREEN = new Box(5, 81, 5, 6);

    static final ScreenLayer screenLayer = new ScreenLayer("arm_base", SCREEN);

    /** The width of the left part of each row, which is one shade lighter than the rest. */
    private static final int LEFT_WIDTH = 3;

    /** How long before a power loss a frame can be and still show the rows of that moment. */
    private static final int RECENT_TICKS = 20;

    // The colours of the painted texture, of its royal blue shade and of its unlit screen.
    private static final int[] painted = rows(0x46B8DA, 0x3C9BCF, 0x3780C5, 0x2C64B2, 0x234B9E);
    private static final int[] royalBlue = rows(0x0B7AB7, 0x0C5DAB, 0x1541A0, 0x14208C, 0x140078);
    private static final int[] unlit = rows(0x373737, 0x343434, 0x313131, 0x2D2D2D, 0x282828);

    private final RunClock[] clocks = new RunClock[EGG_PLACES];
    private final CustomGeometryRenderer draw = this::draw;
    private int[] lit = painted;

    /** The powered share of the lights: they fade in and out with the housing. */
    private float light;

    // What the last powered frame of this Incubator showed, and when it was.
    private boolean progressShows;
    private int litRows;
    private long poweredAt = Long.MIN_VALUE;

    IncubatorScreens(ScreenState state) {
        super(screenLayer, state);
    }

    /** Returns the left and the right colour of each row, from the top. */
    private static int[] rows(int a, int b, int c, int d, int e) {
        return new int[] {a, b, b, c, c, d, b, c, d, e, c, d};
    }

    /**
     * Works out the rows of this frame from the synced values.
     *
     * @param light the powered share of the housing light, from 0 for dark to 1 for fully lit
     */
    void sample(IncubatorBlockEntity machine, float light, long gameTime, float partialTick) {
        for (int place = 0; place < EGG_PLACES; place++) {
            clocks[place] = machine.clock(place);
        }
        sample(
                machine.isPowered(),
                machine.powerFlipGameTime(),
                light,
                clocks,
                IncubatorRenderer.screenPaint(machine),
                gameTime,
                partialTick);
    }

    void sample(
            boolean powered,
            long powerFlipTime,
            float light,
            RunClock[] clocks,
            @Nullable DyeColor bodyDye,
            long gameTime,
            float partialTick) {
        this.light = light;
        lit = IncubatorLooks.hasRoyalBlueScreen(bodyDye) ? royalBlue : painted;
        if (powered) {
            readProgress(clocks, gameTime, partialTick);
            poweredAt = gameTime;
        } else if (poweredAt < powerFlipTime - RECENT_TICKS) {
            // Nobody saw what the screen showed at the power loss, so no light may flash up.
            progressShows = true;
            litRows = 0;
        }
    }

    private void readProgress(RunClock[] clocks, long gameTime, float partialTick) {
        boolean running = false;
        float share = 0;
        for (RunClock clock : clocks) {
            running |= clock.running();
            share = Math.max(share, clock.fractionAt(gameTime, partialTick));
        }
        progressShows = running;
        litRows = IncubatorRules.screenRows(share);
    }

    /** Returns whether the screen shows a progress in this frame, or fades out with one. */
    boolean paints() {
        return progressShows && light > 0;
    }

    /** Returns the colour that a pixel of the texture has in the picture. */
    int pixel(int u, int v) {
        int row = v - SCREEN.v();
        int side = u - SCREEN.u() < LEFT_WIDTH ? 0 : 1;
        int off = unlit[2 * row + side];
        return row < SCREEN.height() - litRows
                ? off
                : ARGB.srgbLerp(light, off, lit[2 * row + side]);
    }

    /** Draws the rows over the steady glow of the model. */
    @Override
    protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
        tasks.order(order).submitCustomGeometry(poses, RenderTypes.textBackground(), draw);
    }

    private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
        for (int y = 0; y < SCREEN.height(); y++) {
            for (int x = 0; x < SCREEN.width(); x++) {
                colour(pose, buffer, x, y, 1, 1, pixel(SCREEN.u() + x, SCREEN.v() + y));
            }
        }
    }
}
