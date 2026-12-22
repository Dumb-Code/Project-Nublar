package net.dumbcode.projectnublar.client.printer;

import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.Map;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;

/** The two front panels of one printer in view. Client render thread only. */
final class EggPrinterScreens {
    private static final int STEP_TICKS = 10;
    private static final int CELLS = 4;
    private static final int TRACK = 0x23262C;
    private static final Box RED = new Box(61, 55, 3, 4);
    private static final Box BLUE = new Box(60, 35, 5, 3);
    private static final Box LEFT = new Box(61, 55, 3, 9);
    private static final Box RIGHT = new Box(60, 35, 5, 9);
    private static final ScreenLayer leftLayer = new ScreenLayer("Body", LEFT);
    private static final ScreenLayer rightLayer = new ScreenLayer("Body", RIGHT);
    private static final Map<EggPrinterShades, Palette> PALETTES = palettes();

    final Panel left;
    final Panel right;
    private boolean printing;

    EggPrinterScreens(ScreenState state) {
        left = new Panel(leftLayer, state, LEFT);
        right = new Panel(rightLayer, state, RIGHT);
    }

    void sample(
            boolean powered,
            EggShow egg,
            RunClock clock,
            @Nullable DyeColor body,
            long gameTime,
            float partialTick) {
        // The clock can still run for one tick after an egg reaches the output.
        printing = powered && egg == EggShow.PRINTING && clock.running();
        if (!printing) {
            return;
        }
        Palette palette = PALETTES.get(EggPrinterShades.forBody(body));
        long step = gameTime / STEP_TICKS;
        left.scroll(RED, palette.red, 0, Math.floorMod(step, RED.height()));
        right.scroll(BLUE, palette.blue, Math.floorMod(step, BLUE.width()), 0);
        meters(palette, clock.fractionAt(gameTime, partialTick));
        lamps(palette, Math.floorMod(step, palette.lamps.length));
    }

    private void meters(Palette palette, float progress) {
        int lit = (int) Math.ceil(progress * CELLS);
        for (int cell = 0; cell < CELLS; cell++) {
            int colour = cell < lit ? palette.meter : TRACK;
            left.put(61, 63 - cell, colour);
            left.put(63, 63 - cell, colour);
        }
    }

    private void lamps(Palette palette, int off) {
        for (int i = 0; i < palette.lamps.length; i++) {
            Lamp lamp = palette.lamps[i];
            right.put(61 + 2 * (i % 2), 39 + 2 * (i / 2), i == off ? lamp.off : lamp.lit);
        }
    }

    boolean paints() {
        return printing;
    }

    /** Submits the moving lights at the housing's powered share, so they fade in with it. */
    void submit(RenderPassInfo<?> pass, SubmitNodeCollector tasks, int order, float light) {
        if (paints()) {
            left.submitWhole(pass, tasks, order, light);
            right.submitWhole(pass, tasks, order, light);
        }
    }

    private static Map<EggPrinterShades, Palette> palettes() {
        var result = new EnumMap<EggPrinterShades, Palette>(EggPrinterShades.class);
        for (var shade : EggPrinterShades.values()) {
            result.put(shade, new Palette(shade));
        }
        return Map.copyOf(result);
    }

    private record Lamp(int lit, int off) {}

    /** Colours from the painted texture and its lights-off, lit shade and dark shade files. */
    private static final class Palette {
        private final int[] red;
        private final int[] blue;
        private final int meter;
        private final Lamp[] lamps;

        Palette(EggPrinterShades shade) {
            boolean orange = shade == EggPrinterShades.LIGHT_ORANGE;
            boolean amber = shade == EggPrinterShades.DARK_AMBER;
            boolean green = shade == EggPrinterShades.BRIGHT_GREEN;
            boolean royal = shade == EggPrinterShades.ROYAL_BLUE;
            red =
                    orange
                            ? redScreen(0xFFB05A, 0xFF9F55, 0xFF8C51, 0xF1825D)
                            : redScreen(0xB65231, 0xB13F2D, 0xA82929, 0x932032);
            blue =
                    royal
                            ? blueScreen(0x0F5BAB, 0x104BA1, 0x143999, 0x16188B)
                            : blueScreen(0x4AB5CB, 0x44A5C3, 0x3F95BC, 0x347CB0);
            meter = green ? 0x44FF56 : 0x248A2C;
            lamps =
                    new Lamp[] {
                        royal ? new Lamp(0x080B7A, 0x1F1F1F) : new Lamp(0x1B719E, 0x282828),
                        orange ? new Lamp(0xFF9455, 0x404040) : new Lamp(0xBF2D2D, 0x303030),
                        green ? new Lamp(0x3BFF84, 0x404040) : new Lamp(0x1EA152, 0x282828),
                        amber ? new Lamp(0xB03809, 0x2C2C2C) : new Lamp(0xCC921B, 0x333333),
                        orange ? new Lamp(0xFF8A69, 0x404040) : new Lamp(0xAD233D, 0x2B2B2B),
                        amber ? new Lamp(0xB55B08, 0x2D2D2D) : new Lamp(0xCBAF1B, 0x333333)
                    };
        }

        private static int[] redScreen(int a, int b, int c, int d) {
            return new int[] {b, b, a, c, c, b, c, c, b, d, d, c};
        }

        private static int[] blueScreen(int a, int b, int c, int d) {
            return new int[] {a, a, b, b, c, a, a, b, b, c, b, b, c, c, d};
        }
    }

    /** One draw per wall. Zero pixels leave the underlying texture and glow visible. */
    static final class Panel extends ScreenLayer.Picture {
        final Box box;
        private final int[] pixels;
        private final CustomGeometryRenderer draw = this::draw;

        private Panel(ScreenLayer layer, ScreenState state, Box box) {
            super(layer, state);
            this.box = box;
            pixels = new int[box.width() * box.height()];
        }

        private void scroll(Box screen, int[] colours, int across, int up) {
            for (int y = 0; y < screen.height(); y++) {
                int row = (y + up) % screen.height();
                for (int x = 0; x < screen.width(); x++) {
                    int column = (x + across) % screen.width();
                    put(screen.u() + x, screen.v() + y, colours[row * screen.width() + column]);
                }
            }
        }

        private void put(int u, int v, int rgb) {
            pixels[(v - box.v()) * box.width() + u - box.u()] = rgb;
        }

        int pixel(int u, int v) {
            return pixels[(v - box.v()) * box.width() + u - box.u()];
        }

        /** Draws the moving lights over the steady glow of the model. */
        @Override
        protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
            tasks.order(order).submitCustomGeometry(poses, RenderTypes.textBackground(), draw);
        }

        private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
            for (int y = 0; y < box.height(); y++) {
                for (int x = 0; x < box.width(); x++) {
                    int rgb = pixel(box.u() + x, box.v() + y);
                    if (rgb != 0) {
                        colour(pose, buffer, x, y, 1, 1, rgb);
                    }
                }
            }
        }
    }
}
