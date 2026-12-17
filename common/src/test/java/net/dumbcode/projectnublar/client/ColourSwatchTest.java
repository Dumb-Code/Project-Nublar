package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sun.reflect.ReflectionFactory;

/** The gradient of an animal's three colours: the 6 x 6 swatch and the filled strip. */
class ColourSwatchTest {
    private static final int FIRST = 0xFF7FE6F7;
    private static final int SECOND = 0xFF3FA6E0;
    private static final int THIRD = 0xFF2E6FD0;
    private static final ColourSwatch REX = new ColourSwatch(FIRST, SECOND, THIRD);
    private static final Identifier SPRITE =
            Identifier.fromNamespaceAndPath("projectnublar", "test/strip");
    private static final int X = 12;
    private static final int Y = 40;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theGradientGoesThroughTheThreeColours() {
        assertEquals(FIRST, REX.colourAt(0));
        assertEquals(SECOND, REX.colourAt(0.5F));
        assertEquals(THIRD, REX.colourAt(1));
        assertEquals(ARGB.srgbLerp(0.5F, FIRST, SECOND), REX.colourAt(0.25F));
        assertEquals(ARGB.srgbLerp(0.5F, SECOND, THIRD), REX.colourAt(0.75F));
    }

    @Test
    void theSwatchHasSixRowsFromTopToBottom() {
        RecordedGraphics graphics = RecordedGraphics.create();

        REX.extract(graphics, SPRITE, X, Y, 1);

        List<Draw> draws = graphics.drawsOf(SPRITE);
        assertEquals(6, draws.size());
        for (int row = 0; row < 6; row++) {
            Draw draw = draws.get(row);
            assertEquals(new ScreenRectangle(X, Y + row, 6, 1), draw.shown(), "row " + row);
            assertEquals(
                    new ScreenRectangle(X, Y + row / 2 * 2, 6, 2),
                    draw.whole(),
                    "the band sprite under row " + row);
            assertEquals(REX.colourAt((row + 0.5F) / 6), draw.colour(), "row " + row);
        }
    }

    @Test
    void aDimSwatchKeepsItsColoursAtItsOpacity() {
        RecordedGraphics graphics = RecordedGraphics.create();

        REX.extract(graphics, SPRITE, X, Y, 0.55F);

        assertEquals(
                ARGB.multiplyAlpha(REX.colourAt(0.5F / 6), 0.55F),
                graphics.drawsOf(SPRITE).getFirst().colour());
    }

    @Test
    void aBarOfOnePixelTakesTheMiddleColour() {
        RecordedGraphics graphics = RecordedGraphics.create();

        REX.extractGradient(graphics, SPRITE, X, Y, 1, 4);

        ScreenRectangle pixel = new ScreenRectangle(X, Y, 1, 4);
        assertEquals(List.of(new Draw(SPRITE, pixel, pixel, SECOND)), graphics.drawsOf(SPRITE));
    }

    @Test
    void aBarOfNoWidthDrawsNothing() {
        RecordedGraphics graphics = RecordedGraphics.create();

        REX.extractGradient(graphics, SPRITE, X, Y, 0, 4);
        REX.extractGradient(graphics, SPRITE, X, Y, -3, 4);
        assertEquals(List.of(), graphics.drawsOf(SPRITE));

        // The same recorder does see a bar that has a width.
        REX.extractGradient(graphics, SPRITE, X, Y, 12, 4);
        assertGradient(graphics.drawsOf(SPRITE), REX, new ScreenRectangle(X, Y, 12, 4));
    }

    /**
     * Checks that a bar shows the gradient over its own width: one draw per GUI pixel column, each
     * of another colour and each the whole sprite cut to its column, so the round ends stay.
     *
     * @param draws the draws of the bar's sprite
     * @param colours the colours of the bar, different enough that no two columns are the same
     * @param bar the place of the whole bar
     */
    static void assertGradient(List<Draw> draws, ColourSwatch colours, ScreenRectangle bar) {
        assertEquals(bar.width(), draws.size(), "one draw per column");
        assertEquals(
                bar.width(),
                draws.stream().map(Draw::colour).distinct().count(),
                "each column has its own colour");
        for (int column = 0; column < bar.width(); column++) {
            Draw draw = draws.get(column);
            assertEquals(bar, draw.whole(), "the whole sprite under column " + column);
            assertEquals(
                    new ScreenRectangle(bar.left() + column, bar.top(), 1, bar.height()),
                    draw.shown(),
                    "column " + column);
            assertEquals(
                    colours.colourAt((column + 0.5F) / bar.width()),
                    draw.colour(),
                    "column " + column);
        }
    }

    /**
     * One cut draw of a sprite.
     *
     * @param sprite the sprite
     * @param whole the place of the whole sprite
     * @param shown the part of it that shows
     * @param colour the ARGB tint
     */
    record Draw(Identifier sprite, ScreenRectangle whole, ScreenRectangle shown, int colour) {}

    /** Graphics that keep each cut sprite draw in a list and draw nothing. */
    static final class RecordedGraphics extends GuiGraphicsExtractor {
        private List<Draw> draws;

        /** Never runs: the vanilla constructor needs a running client. See {@link #create}. */
        private RecordedGraphics(Minecraft minecraft, GuiRenderState state) {
            super(minecraft, state, 0, 0);
        }

        /** Returns graphics with no draw yet, made without the vanilla constructor. */
        static RecordedGraphics create() {
            try {
                RecordedGraphics graphics =
                        (RecordedGraphics)
                                ReflectionFactory.getReflectionFactory()
                                        .newConstructorForSerialization(
                                                RecordedGraphics.class,
                                                Object.class.getDeclaredConstructor())
                                        .newInstance();
                graphics.draws = new ArrayList<>();
                return graphics;
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("no recording graphics", e);
            }
        }

        /** Returns the cut draws of one sprite, in their order. */
        List<Draw> drawsOf(Identifier sprite) {
            return this.draws.stream().filter(draw -> draw.sprite().equals(sprite)).toList();
        }

        @Override
        public boolean containsPointInScissor(int x, int y) {
            return true;
        }

        @Override
        public void blitSprite(
                RenderPipeline pipeline,
                Identifier sprite,
                int x,
                int y,
                int width,
                int height,
                int colour) {
            // A whole sprite, such as a slider's track: only the gradient's cut draws count.
        }

        @Override
        public void blitSprite(
                RenderPipeline pipeline,
                Identifier sprite,
                int spriteWidth,
                int spriteHeight,
                int textureX,
                int textureY,
                int x,
                int y,
                int width,
                int height,
                int colour) {
            this.draws.add(
                    new Draw(
                            sprite,
                            new ScreenRectangle(
                                    x - textureX, y - textureY, spriteWidth, spriteHeight),
                            new ScreenRectangle(x, y, width, height),
                            colour));
        }
    }
}
