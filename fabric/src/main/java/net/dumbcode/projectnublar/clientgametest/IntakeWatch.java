package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.frame;
import static net.dumbcode.projectnublar.clientgametest.IncubatorScreenClientGameTest.screen;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe;
import net.dumbcode.projectnublar.clientgametest.MachineScreenClientGameTest.GuiProbe.DrawnText;
import net.dumbcode.projectnublar.clientgametest.PlayerInput.GuiPoint;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.Util;

/**
 * Reads the open Incubator screen once in each tick while plant matter goes in. The message and the
 * leaf that flies to the bar go by real time, so one look after the last unit can come too late.
 * Make it before the plant matter goes into the slot. GameTest thread only.
 */
final class IntakeWatch {
    private static final Pattern MESSAGE = Pattern.compile("\\+\\d+ plant matter");

    /**
     * A leaf flies for 400 ms and is clear of both ends for a little less. Looks that are further
     * apart than this can miss it.
     */
    private static final long SLOW_LOOK_MS = 200;

    private static final int FILL_LIMIT_TICKS = 100;
    private static final int MESSAGE_LIMIT_TICKS = 200;

    /** The screen notes a new unit in the tick after the look that sees it. */
    private static final int TICKS_AFTER_LAST_UNIT = 2;

    // Between the plant slot and the place where the leaf ends, from the panel's corner.
    private static final int LEAF_LEFT = 7;
    private static final int LEAF_RIGHT = 24;
    private static final int LEAF_TOP = 95;
    private static final int LEAF_BOTTOM = 110;

    private final ClientGameTestContext context;
    private final List<Look> looks = new ArrayList<>();

    IntakeWatch(ClientGameTestContext context) {
        this.context = context;
        look();
    }

    /**
     * One drawn frame.
     *
     * @param millis the real time since the look before, 0 for the first
     * @param units the plant matter that the screen has
     * @param messages the plant matter messages in this frame
     * @param leaves the places of the flying leaves between the slot and the bar
     */
    private record Look(
            long at, long millis, int units, List<DrawnText> messages, List<GuiPoint> leaves) {
        @Override
        public String toString() {
            return units + " units after " + millis + " ms " + messages + " " + leaves;
        }
    }

    private Look look() {
        long before = looks.isEmpty() ? Util.getMillis() : looks.getLast().at();
        looks.add(context.computeOnClient(client -> read(client, before)));
        return looks.getLast();
    }

    private static Look read(Minecraft client, long before) {
        GuiRenderState state = frame(client);
        GuiPoint corner = PlayerInput.corner(screen(client));
        List<DrawnText> messages =
                GuiProbe.text(state).stream()
                        .filter(text -> MESSAGE.matcher(text.value()).matches())
                        .toList();
        List<GuiPoint> leaves = new ArrayList<>();
        state.forEachItem(item -> {
            int x = item.x() - corner.x();
            int y = item.y() - corner.y();
            if (x > LEAF_LEFT && x < LEAF_RIGHT && y > LEAF_TOP && y < LEAF_BOTTOM) {
                leaves.add(new GuiPoint(x, y));
            }
        });
        long now = Util.getMillis();
        return new Look(
                now,
                now - before,
                screen(client).getMenu().plantMatter(),
                messages,
                List.copyOf(leaves));
    }

    /** Looks once in each tick until the last unit is in and the screen has noted it. */
    void untilUnits(int units) {
        for (int tick = 0; looks.getLast().units() != units; tick++) {
            require(
                    tick < FILL_LIMIT_TICKS,
                    "The plant matter did not reach " + units + ": " + looks);
            context.waitTick();
            look();
        }
        for (int tick = 0; tick < TICKS_AFTER_LAST_UNIT; tick++) {
            context.waitTick();
            look();
        }
    }

    /** Looks once in each tick until no message shows. */
    void untilNoMessage() {
        for (int tick = 0; !looks.getLast().messages().isEmpty(); tick++) {
            require(tick < MESSAGE_LIMIT_TICKS, "The message does not go: " + looks);
            context.waitTick();
            look();
        }
    }

    /**
     * Requires this message alone, from the first unit on, and only once.
     *
     * @param unitsBefore the plant matter before the first unit
     */
    void requireOneMessage(String expected, int unitsBefore) {
        int firstUnit = 0;
        while (looks.get(firstUnit).units() == unitsBefore) {
            firstUnit++;
        }
        require(
                !looks.get(firstUnit).messages().isEmpty()
                        || !looks.get(firstUnit + 1).messages().isEmpty(),
                "No message at the first unit: " + looks);
        int starts = 0;
        boolean shows = false;
        boolean leaves = false;
        int lastY = 0;
        for (Look look : looks) {
            if (look.messages().isEmpty()) {
                shows = false;
                continue;
            }
            require(
                    look.messages().size() == 1
                            && look.messages().getFirst().value().equals(expected),
                    "Expected only the message " + expected + ", drawn were " + looks);
            int y = look.messages().getFirst().y();
            // A message comes up into its place and goes down out of it.
            if (!shows || leaves && y < lastY) {
                starts++;
                leaves = false;
            } else if (y > lastY) {
                leaves = true;
            }
            shows = true;
            lastY = y;
        }
        require(starts == 1, "The message came " + starts + " times: " + looks);
    }

    /**
     * Returns whether a leaf flew between the slot and the bar.
     *
     * @param canRetry whether the caller can try again; only slow frames give a reason for that
     * @throws IllegalStateException when no leaf flew and the frames were fast enough to see one,
     *     or when the caller cannot try again
     */
    boolean sawLeaf(boolean canRetry) {
        if (looks.stream().anyMatch(look -> !look.leaves().isEmpty())) {
            return true;
        }
        long slowest = looks.stream().mapToLong(Look::millis).max().orElse(0);
        require(
                canRetry && slowest > SLOW_LOOK_MS,
                "No leaf flew from the slot to the bar, slowest frame "
                        + slowest
                        + " ms: "
                        + looks);
        Constants.LOG.info("No flying leaf seen, slowest frame {} ms; one more try", slowest);
        return false;
    }
}
