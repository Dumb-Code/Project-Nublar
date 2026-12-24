package net.dumbcode.projectnublar.client.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

/**
 * What a rider reads on the screen: the list of his keys while the vehicle stands, and for the
 * driver his speed in a small dark disc in the lower right corner. Both go away while a screen is
 * open and with their settings.
 *
 * <p>Each loader draws {@link #extract} as a HUD layer above the hotbar ({@link #LAYER_ID}). So the
 * chat, the boss bars and the subtitles are drawn over it, never under it. Client thread only.
 */
public final class VehicleHud {
    /** The id of the HUD layer. */
    public static final Identifier LAYER_ID = Constants.modLoc("vehicle_hud");

    private static final int WHITE = 0xFFFFFFFF;

    /** The middle of the disc, from the right and from the lower edge, in GUI pixels. */
    static final int DISC_INSET = 26;

    static final int DISC_RADIUS = 20;
    private static final int DISC_COLOUR = 0xD913161B;
    private static final int RIM_COLOUR = 0xFFB7BDC2;

    /** The digits are drawn at this scale; they are 7 pixels high in the font. */
    private static final int DIGIT_SCALE = 2;

    private static final int DIGIT_HEIGHT = 7;

    /** The disc cannot change, so its rows are worked out once. */
    private static final List<Strip> DISC = disc();

    /** The top of the first line above the lower edge. */
    static final int LIST_HEIGHT = 99;

    /** The right end of the longest line, from the right edge. */
    private static final int LIST_INSET = 9;

    /** Lines of this age are made anew, in case a key has changed while the HUD was hidden. */
    private static final int LIST_LIFE_TICKS = 20;

    /** Half of vanilla's hotbar, and the slot for the other hand beside it, in GUI pixels. */
    private static final int HALF_HOTBAR = 91;

    private static final int OTHER_HAND_SLOT = 29;

    /** The hotbar with its frame for the chosen slot. */
    private static final int HOTBAR_HEIGHT = 23;

    /**
     * A vehicle that goes less than this in a tick stands, in blocks. The place of a parked one can
     * change by a hair when the server sends it again.
     */
    private static final double STILL_WAY = 0.01;

    /** The vehicle under the player; no entity has the id 0. */
    private static int vehicleId;

    /** The tick of that vehicle in which the player was first seen in it. */
    private static int boardedAt;

    /** The tick of that vehicle in which it was last seen to move. */
    private static int movedAt;

    /** The lines of the list that shows; empty while none does. */
    private static List<Component> lines = List.of();

    /** The seat of the rider for whom the lines were made: a passenger has fewer. */
    private static int listedSeat;

    private static int listedAt;
    private static int listWidth;

    /** The width of the game's own line for a player who gets in, "Press ... to Dismount". */
    private static int hintWidth;

    /** The number in the disc. */
    private static int shownSpeed;

    private static Component speedText = Component.literal("0");

    private VehicleHud() {
        throw new AssertionError("No instances");
    }

    /**
     * Draws the layer, for the rider of a vehicle.
     *
     * @param graphics the HUD's graphics
     * @param deltaTracker the time of the frame
     */
    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !(player.getVehicle() instanceof VehicleEntity vehicle)) {
            vehicleId = 0;
            lines = List.of();
            return;
        }

        int stillTicks = stillTicks(vehicle);
        if (minecraft.gui.screen() != null || minecraft.gui.hud.isHidden()) {
            // The screen can be the one that changes a key or the language.
            lines = List.of();
            return;
        }

        int up = lift(graphics.guiWidth(), player.getMainArm());
        int seat = vehicle.seatOf(player);
        // A vehicle with a player in it moves on in a frozen game.
        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        if (KeyList.shows(VehicleConfig.looks().keyList(), stillTicks, seat)) {
            listKeys(graphics, up, vehicle, seat, partialTick);
        } else {
            lines = List.of();
        }
        if (showsSpeed(seat, VehicleConfig.looks().speedDisplay())) {
            CarState car = vehicle.car();
            int speed = wholeSpeed(Mth.lerp(partialTick, car.oldSpeed, car.speed));
            drawSpeed(graphics, up, minecraft.font, speed);
        }
    }

    private static int stillTicks(VehicleEntity vehicle) {
        double way =
                Mth.length(
                        vehicle.getX() - vehicle.xo,
                        vehicle.getY() - vehicle.yo,
                        vehicle.getZ() - vehicle.zo);
        return stillTicks(vehicle.getId(), vehicle.tickCount, way);
    }

    /**
     * Returns for how many ticks the vehicle under the player has not moved. One that he has just
     * got into counts as parked for long, unless it moves now.
     *
     * @param id the entity id of the vehicle
     * @param tick its count of ticks
     * @param way how far it moved in the last tick, in blocks
     */
    static int stillTicks(int id, int tick, double way) {
        // The count of ticks starts anew when the same vehicle comes back into view.
        if (id != vehicleId || tick < movedAt) {
            vehicleId = id;
            boardedAt = tick;
            movedAt = tick - KeyList.STILL_TICKS;
            lines = List.of();
        }
        if (way > STILL_WAY) {
            movedAt = tick;
        }
        return tick - movedAt;
    }

    /**
     * Returns for how many ticks the player has been in the vehicle that {@link #stillTicks} saw.
     *
     * @param tick its count of ticks
     * @param partialTick the part of the running tick, 0 to 1
     */
    static float ridingTicks(int tick, float partialTick) {
        return tick - boardedAt + partialTick;
    }

    /**
     * Returns by how much both stand higher than usual, in GUI pixels. In a narrow window the slot
     * for the other hand of a left-handed player would lie under the disc.
     *
     * @param guiWidth the width of the window in GUI pixels
     * @param mainArm the main hand of the player; the other hand's slot is on the opposite side
     */
    static int lift(int guiWidth, HumanoidArm mainArm) {
        int hotbarEnd = guiWidth / 2 + HALF_HOTBAR;
        if (mainArm == HumanoidArm.LEFT) {
            hotbarEnd += OTHER_HAND_SLOT;
        }
        if (hotbarEnd <= guiWidth - DISC_INSET - DISC_RADIUS) {
            return 0;
        }
        int freeUnderDisc = DISC_INSET - DISC_RADIUS - 1;
        return HOTBAR_HEIGHT + 1 - freeUnderDisc;
    }

    // ---- The list of the keys ----

    /** Draws the lines under one another; the longest one ends at the right edge. */
    private static void listKeys(
            GuiGraphicsExtractor graphics,
            int up,
            VehicleEntity vehicle,
            int seat,
            float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        boolean old = vehicle.tickCount - listedAt >= LIST_LIFE_TICKS;
        if (lines.isEmpty() || seat != listedSeat || old) {
            lines = KeyList.lines(seat, minecraft.options.keyShift);
            listedSeat = seat;
            listedAt = vehicle.tickCount;
            listWidth = widest(font);
            hintWidth = font.width(KeyList.hint(minecraft.options.keyShift));
        }

        int x = Math.max(0, graphics.guiWidth() - LIST_INSET - listWidth);
        int y = graphics.guiHeight() - LIST_HEIGHT - up;
        if (KeyList.hintReaches(graphics.guiWidth(), hintWidth, x)) {
            float ridingTicks = ridingTicks(vehicle.tickCount, partialTick);
            y = KeyList.topAboveHint(y, lines.size(), graphics.guiHeight(), ridingTicks);
        }
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(font, lines.get(i), x, y + i * KeyList.LINE_STEP, WHITE, true);
        }
    }

    private static int widest(Font font) {
        int widest = 0;
        for (Component line : lines) {
            widest = Math.max(widest, font.width(line));
        }
        return widest;
    }

    // ---- The speed ----

    /**
     * Returns whether a rider sees the disc.
     *
     * @param seat his seat; 0 is the driver's
     * @param wanted the setting "speed_display"
     */
    static boolean showsSpeed(int seat, boolean wanted) {
        return seat == 0 && wanted;
    }

    /** Returns the number that the driver reads for a speed; reverse has no sign. */
    static int wholeSpeed(double blocksPerSecond) {
        return (int) Math.round(Math.abs(blocksPerSecond));
    }

    private static void drawSpeed(GuiGraphicsExtractor graphics, int up, Font font, int speed) {
        if (speed != shownSpeed) {
            shownSpeed = speed;
            speedText = Component.literal(Integer.toString(speed));
        }
        int x = graphics.guiWidth() - DISC_INSET;
        int y = graphics.guiHeight() - DISC_INSET - up;
        for (int i = 0; i < DISC.size(); i++) {
            Strip strip = DISC.get(i);
            graphics.fill(
                    x + strip.left, y + strip.top, x + strip.right, y + strip.bottom, strip.colour);
        }

        // The width in the font ends with the gap after the last digit, one pixel wide.
        int half = (font.width(speedText) - 1) * DIGIT_SCALE / 2;
        graphics.pose().pushMatrix();
        graphics.pose().translate(x - half, y - DIGIT_HEIGHT * DIGIT_SCALE / 2);
        graphics.pose().scale(DIGIT_SCALE);
        graphics.text(font, speedText, 0, 0, WHITE, false);
        graphics.pose().popMatrix();
    }

    /**
     * One filled rectangle of the disc, seen from its middle pixel. The right and the lower edge do
     * not belong to it.
     */
    record Strip(int left, int top, int right, int bottom, int colour) {}

    /**
     * Returns the disc as rectangles that do not overlap: a dark inside and a rim one pixel wide.
     * Rows that look the same are one rectangle.
     */
    static List<Strip> disc() {
        List<Strip> strips = new ArrayList<>();
        int top = -DISC_RADIUS;
        while (top <= DISC_RADIUS) {
            int outer = halfWidth(top);
            int inner = halfInside(top);
            int bottom = top + 1;
            while (halfWidth(bottom) == outer && halfInside(bottom) == inner) {
                bottom++;
            }
            if (inner < 0) {
                strips.add(new Strip(-outer, top, outer + 1, bottom, RIM_COLOUR));
            } else {
                strips.add(new Strip(-outer, top, -inner, bottom, RIM_COLOUR));
                strips.add(new Strip(-inner, top, inner + 1, bottom, DISC_COLOUR));
                strips.add(new Strip(inner + 1, top, outer + 1, bottom, RIM_COLOUR));
            }
            top = bottom;
        }
        return List.copyOf(strips);
    }

    /** Returns how far a row of the disc reaches to each side of its middle; −1 = no pixel. */
    private static int halfWidth(int row) {
        if (Math.abs(row) > DISC_RADIUS) {
            return -1;
        }
        // Almost half a pixel more than the radius makes a rounder circle.
        int square = DISC_RADIUS * (DISC_RADIUS + 1) - row * row;
        return (int) Math.round(Math.sqrt(square));
    }

    /**
     * Returns how far the dark inside of a row reaches; −1 = the row is rim only. A pixel of the
     * inside has a pixel of the disc on every side, so the rim is closed.
     */
    private static int halfInside(int row) {
        return Math.min(halfWidth(row) - 1, halfWidth(Math.abs(row) + 1));
    }
}
