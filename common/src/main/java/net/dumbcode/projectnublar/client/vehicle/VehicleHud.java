package net.dumbcode.projectnublar.client.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

/**
 * What a rider reads on the screen: the list of his keys while the vehicle stands, and for the
 * driver the gauge in the lower right corner ({@link GaugeLayout}). Both go away while a screen is
 * open and with their settings. Who carries the hook of a winch reads its line ({@link WinchHud});
 * the server takes the hook from him when he gets in, so he never has both.
 *
 * <p>Each loader draws {@link #extract} as a HUD layer above the hotbar ({@link #LAYER_ID}). So the
 * chat, the boss bars and the subtitles are drawn over it, never under it. Client thread only.
 */
public final class VehicleHud {
    /** The id of the HUD layer. */
    public static final Identifier LAYER_ID = Constants.modLoc("vehicle_hud");

    private static final int WHITE = 0xFFFFFFFF;

    /** Lines of this age are made anew, in case a key has changed while the HUD was hidden. */
    private static final int LIST_LIFE_TICKS = 20;

    /**
     * A vehicle that goes less than this in a tick stands, in blocks. The place of a parked one can
     * change by a hair when the server sends it again.
     */
    private static final double STILL_WAY = 0.01;

    /** The vehicle under the player; no entity has the id 0. */
    private static int vehicleId;

    /** The tick of that vehicle in which it was last seen to move. */
    private static int movedAt;

    /** The lines of the list that shows; empty while none does. */
    private static List<Component> lines = List.of();

    /** The seat of the rider for whom the lines were made: a passenger has fewer. */
    private static int listedSeat;

    /** The variation of the vehicle for which they were made. */
    private static int listedVariation;

    /** Whether they were made with the hook of the winch on a block. */
    private static KeyList.Hook listedHook = KeyList.Hook.FREE;

    private static int listedAt;

    /** The width of the widest of the lines. */
    private static int listWidth;

    /** What the driver's client knows of his vehicle, and what his gauge shows of it. */
    private static final Dashboard.Car car = new Dashboard.Car();

    private static final Dashboard dashboard = new Dashboard();

    /** The gauge of the running ride, or null while the player drives nothing. */
    private static @Nullable GaugeLayout gauge;

    private VehicleHud() {
        throw new AssertionError("No instances");
    }

    /**
     * Draws the layer, for the rider of a vehicle and for who carries a hook.
     *
     * @param graphics the HUD's graphics
     * @param deltaTracker the time of the frame
     */
    public static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        WinchHud.draw(graphics);
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !(player.getVehicle() instanceof VehicleEntity vehicle)) {
            vehicleId = 0;
            lines = List.of();
            gauge = null;
            return;
        }

        int stillTicks = stillTicks(vehicle);
        if (minecraft.gui.screen() != null || minecraft.gui.hud.isHidden()) {
            // The screen can be the one that changes a key or the language.
            lines = List.of();
            if (gauge != null) {
                gauge.forgetTexts();
            }
            return;
        }

        int seat = vehicle.seatOf(player);
        if (KeyList.shows(VehicleConfig.looks().keyList(), stillTicks, seat)) {
            listKeys(graphics, vehicle, seat);
        } else {
            lines = List.of();
        }
        if (showsSpeed(seat, VehicleConfig.looks().speedDisplay())) {
            // A vehicle with a player in it moves on in a frozen game.
            car.read(vehicle, deltaTracker.getGameTimeDeltaPartialTick(true));
            Dashboard.of(car, dashboard);
            drawGauge(graphics, vehicle);
        } else {
            gauge = null;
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
            movedAt = tick - KeyList.STILL_TICKS;
            lines = List.of();
            gauge = null;
        }
        if (way > STILL_WAY) {
            movedAt = tick;
        }
        return tick - movedAt;
    }

    // ---- The list of the keys ----

    /** Draws the lines under one another. */
    private static void listKeys(GuiGraphicsExtractor graphics, VehicleEntity vehicle, int seat) {
        Minecraft minecraft = Minecraft.getInstance();
        KeyList.Hook hook = hookOf(vehicle);
        boolean isOld = vehicle.tickCount - listedAt >= LIST_LIFE_TICKS;
        if (lines.isEmpty()
                || isOld
                || seat != listedSeat
                || vehicle.variation() != listedVariation
                || hook != listedHook) {
            lines = KeyList.lines(vehicle.kind(), seat, hook, minecraft.options.keyShift);
            listedSeat = seat;
            listedVariation = vehicle.variation();
            listedHook = hook;
            listedAt = vehicle.tickCount;
            listWidth = widest(minecraft.font);
        }

        int x = KeyList.left(vehicle.kind(), graphics.guiWidth(), listWidth);
        int y = KeyList.top(lines.size(), graphics.guiHeight());
        for (int i = 0; i < lines.size(); i++) {
            graphics.text(minecraft.font, lines.get(i), x, y + i * KeyList.LINE_STEP, WHITE, true);
        }
    }

    private static KeyList.Hook hookOf(VehicleEntity vehicle) {
        if (!VehicleWinch.isHooked(vehicle)) {
            return KeyList.Hook.FREE;
        }
        return vehicle.winchBlock() != null ? KeyList.Hook.ON_BLOCK : KeyList.Hook.ON_VEHICLE;
    }

    private static int widest(Font font) {
        int widest = 0;
        for (Component line : lines) {
            widest = Math.max(widest, font.width(line));
        }
        return widest;
    }

    // ---- The gauge ----

    /**
     * Returns whether a rider sees the gauge.
     *
     * @param seat his seat; 0 is the driver's
     * @param wanted the setting "speed_display"
     */
    static boolean showsSpeed(int seat, boolean wanted) {
        return seat == 0 && wanted;
    }

    private static void drawGauge(GuiGraphicsExtractor graphics, VehicleEntity vehicle) {
        Font font = Minecraft.getInstance().font;
        if (gauge == null) {
            gauge = new GaugeLayout(font);
        }
        gauge.fit(vehicle.kind(), graphics.guiWidth(), graphics.guiHeight());
        gauge.show(dashboard, Util.getMillis(), vehicle.tickCount, MotionSettings.reducedMotion());
        for (int i = 0; i < gauge.size(); i++) {
            draw(graphics, font, gauge.item(i));
        }
    }

    private static void draw(GuiGraphicsExtractor graphics, Font font, GaugeLayout.Item item) {
        GaugeLayout.Sprite sprite = item.sprite;
        if (sprite == null) {
            write(graphics, font, item);
        } else if (sprite.frames() == 1) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    sprite.id(),
                    item.x,
                    item.y,
                    item.width,
                    item.height);
        } else {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    sprite.id(),
                    sprite.width(),
                    sprite.height(),
                    sprite.frameX(item.frame),
                    sprite.frameY(item.frame),
                    item.x,
                    item.y,
                    item.width,
                    item.height);
        }
    }

    private static void write(GuiGraphicsExtractor graphics, Font font, GaugeLayout.Item item) {
        if (item.scale == 1) {
            graphics.text(font, item.text, item.x, item.y, item.colour, false);
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(item.x, item.y);
        graphics.pose().scale(item.scale);
        graphics.text(font, item.text, 0, 0, item.colour, false);
        graphics.pose().popMatrix();
    }
}
