package net.dumbcode.projectnublar.client.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachinePartBlockEntity;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The hover box: after the player looks at a machine or a generator for
 * {@link HoverLook#SHOW_AFTER_TICKS} ticks, its lines ({@link HoverInfoProvider}) show near the
 * crosshair on the {@code machine/hover_box} frame (G7). A look at any cell of a machine counts
 * as a look at its master.
 * <p>
 * Each loader calls {@link #clientTick} at the end of each client tick and draws
 * {@link #extract} as a HUD layer above the crosshair ({@link #LAYER_ID}). The tick counts the
 * look and, while the box shows, asks the target for its lines when the box first shows and
 * again only when the target's {@link HoverInfoProvider#hoverLinesKey} or the part of it that the
 * player holds ({@link HoverInfoProvider#heldPart}) changes; a frame only draws them. The
 * box draws while {@code hover_box.enabled} is on, no screen is open and the HUD shows. The text
 * starts at the screen centre plus the offset ({@code hover_box.offset_x},
 * {@code hover_box.offset_y}); the frame's border is the padding, and the box moves back from an
 * edge so that it stays on the screen ({@link #place}). Each line keeps its own colour: white,
 * unless its style has one (a fault, a detail).
 * <p>
 * Client thread only.
 */
public final class HoverBoxOverlay {
    /** The id of the HUD layer. */
    public static final Identifier LAYER_ID = Constants.modLoc("hover_box");

    /** The colour of a line whose style has none: white. */
    private static final int TEXT_COLOUR = 0xFFFFFFFF;
    /** The step from one line to the next, in GUI pixels: vanilla's tooltip line step. */
    private static final int LINE_STEP = 10;

    private static final HoverLook look = new HoverLook();
    /** The lines of the box that shows; empty while no box shows. */
    private static final List<Component> lines = new ArrayList<>();
    private static final Consumer<Component> addLine = lines::add;
    /** The width of the widest line, in GUI pixels. */
    private static int textWidth;
    /** The target's {@link HoverInfoProvider#hoverLinesKey} when it gave {@link #lines}. */
    private static long linesKey;

    /** The part of the target that the player held when it gave {@link #lines}. */
    private static int linesPart;

    private HoverBoxOverlay() {
        throw new AssertionError("No instances");
    }

    /**
     * Counts this tick's look. When the box shows, it takes the target's lines if it has none yet
     * or the target's lines key or the held part changed; while the box does not show or a screen
     * is open, it drops the lines. A new
     * target starts the count again, so its lines are always its own. Call it at the end of each
     * client tick.
     *
     * @param minecraft the client
     */
    public static void clientTick(Minecraft minecraft) {
        ClientLevel level = minecraft.level;
        BlockEntity target = level == null ? null : lookedAt(level, minecraft.hitResult);
        int ticks = look.tick(target == null ? null : target.getBlockPos());
        // A screen (the language or options screen too) drops the lines, so the box builds them
        // again, in the language now, when it closes.
        if (ticks < HoverLook.SHOW_AFTER_TICKS || !NublarConfig.hoverBoxEnabled()
                || minecraft.gui.screen() != null
                || !(target instanceof HoverInfoProvider provider)) {
            lines.clear();
            return;
        }
        long gameTime = ClientClock.ticks(level, 0);
        long key = provider.hoverLinesKey(gameTime);
        int heldPart = provider.heldPart(minecraft.player);
        if (lines.isEmpty() || key != linesKey || heldPart != linesPart) {
            lines.clear();
            provider.addHoverLines(addLine, gameTime, heldPart);
            linesKey = key;
            linesPart = heldPart;
            textWidth = widest(minecraft.font);
        }
    }

    /**
     * Draws the box, when it shows: the frame nine-sliced to the text, then each line. Allocates
     * nothing.
     *
     * @param graphics     the HUD's graphics
     * @param deltaTracker the frame's time; unused, the lines change only on a client tick
     */
    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (lines.isEmpty() || !NublarConfig.hoverBoxEnabled() || minecraft.gui.screen() != null
                || minecraft.gui.hud.isHidden()) {
            return;
        }
        Font font = minecraft.font;
        int border = MachineSprites.HOVER_BORDER;
        int boxWidth = textWidth + 2 * border;
        int boxHeight = (lines.size() - 1) * LINE_STEP + font.lineHeight + 2 * border;
        int boxX = place(graphics.guiWidth() / 2 + NublarConfig.hoverBoxOffsetX() - border,
                boxWidth, graphics.guiWidth());
        int boxY = place(graphics.guiHeight() / 2 + NublarConfig.hoverBoxOffsetY() - border,
                boxHeight, graphics.guiHeight());
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, MachineSprites.HOVER_BOX, boxX, boxY,
                boxWidth, boxHeight);
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), boxX + border, boxY + border + i * LINE_STEP,
                    TEXT_COLOUR, true);
        }
    }

    /**
     * Returns where the box starts on one screen axis: at its own place while the whole box fits,
     * else moved back so that it ends at the screen's far edge, and never before 0. A box larger
     * than the screen starts at 0.
     *
     * @param origin     where the box would start, in GUI pixels
     * @param boxSize    the box's size on this axis
     * @param screenSize the screen's size on this axis, in GUI pixels
     * @return the box start, 0 or more
     */
    static int place(int origin, int boxSize, int screenSize) {
        return Math.max(0, Math.min(origin, screenSize - boxSize));
    }

    /**
     * Returns the block entity that the player looks at when it has a hover box: for a machine's
     * part cell, its master; null for anything else or a master that is not loaded.
     */
    private static @Nullable BlockEntity lookedAt(ClientLevel level, @Nullable HitResult hit) {
        if (!(hit instanceof BlockHitResult blockHit) || hit.getType() != HitResult.Type.BLOCK) {
            return null;
        }
        BlockEntity blockEntity = level.getBlockEntity(blockHit.getBlockPos());
        if (blockEntity instanceof MachinePartBlockEntity part) {
            blockEntity = part.master();
        }
        return blockEntity instanceof HoverInfoProvider ? blockEntity : null;
    }

    private static int widest(Font font) {
        int widest = 0;
        for (int i = 0; i < lines.size(); i++) {
            widest = Math.max(widest, font.width(lines.get(i)));
        }
        return widest;
    }
}
