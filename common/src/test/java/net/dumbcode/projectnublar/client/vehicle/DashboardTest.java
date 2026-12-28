package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Charge;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Gear;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Message;
import net.dumbcode.projectnublar.client.vehicle.Dashboard.Winch;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

/** What the instruments of a vehicle show for the values of one car. */
class DashboardTest {
    private static final String WORDS = "gui.projectnublar.vehicle.";

    /** A parked Jeep that may drift. */
    private final Dashboard.Car car = new Dashboard.Car();

    private final Dashboard dashboard = new Dashboard();

    DashboardTest() {
        car.topSpeed = 28.0;
        car.driftAllowed = true;
        car.longestCable = 24.0;
    }

    private Dashboard shown() {
        return Dashboard.of(car, dashboard);
    }

    private Dashboard at(double speed) {
        car.speed = speed;
        return shown();
    }

    @Test
    void reverseShowsR() {
        assertEquals(Gear.REVERSE, at(-9.33).gear);
        assertEquals("R", dashboard.gear.letter());
        assertEquals(9, dashboard.speed, "with no sign");
        assertEquals("D", at(0.2).gear.letter());
    }

    @Test
    void atRestItShowsN() {
        assertEquals("N", at(0.0).gear.letter());
        assertEquals(0, dashboard.speed);
        assertEquals(0.0, dashboard.speedShare);
    }

    @Test
    void theSpeedIsInWholeBlocksPerSecond() {
        assertEquals(0, at(0.49).speed);
        assertEquals(1, at(0.51).speed);
        assertEquals(28, at(27.6).speed);
        assertEquals(35, at(35.0).speed);
        assertEquals(35, at(60.0).speed, "at most 1.25 times the top speed");
        assertEquals(1.0, dashboard.speedShare);
        assertEquals(0.5, at(-14.0).speedShare, 1.0E-9);
        car.topSpeed = 20.0;
        assertEquals(25, at(60.0).speed);
        assertEquals(20, dashboard.topSpeed);
    }

    @Test
    void withTheDriftOffNoDriftLampEverShows() {
        for (Charge charge : Charge.values()) {
            car.drift = charge;
            car.driftAllowed = true;
            assertEquals(charge, shown().drift);
            car.driftAllowed = false;
            assertEquals(Charge.NONE, shown().drift);
        }
    }

    @Test
    void aStallWinsOverTheWinchAndTheWinchOverTheSong() {
        assertEquals(Message.NONE, shown().message);
        assertNull(dashboard.messageText());

        car.song = Component.literal("Precipice");
        assertEquals(Message.SONG, shown().message);
        assertEquals("Precipice", dashboard.messageText().getString());

        car.winch = Winch.HOOKED;
        assertEquals(Message.WINCH, shown().message);

        car.speed = 3.0;
        car.gas = true;
        car.stalled = true;
        assertEquals(Message.STALL, shown().message);
        assertEquals(WORDS + "stalled", dashboard.messageText().getString());
        assertEquals(0, dashboard.speed);
        assertEquals("N", dashboard.gear.letter());
        assertEquals(0.0, dashboard.revs);
        assertEquals(0, dashboard.rpm);
    }

    /** "Winch: 7 of 24 blocks", and from 10 blocks on "Winch: 12/24 blocks". */
    @Test
    void theWinchLineHasTheCableInWholeBlocks() {
        car.winch = Winch.PULLS;
        assertCable(6.1, "cable", 7);
        assertCable(7.0, "cable", 7);
        assertCable(9.2, "cable_long", 10);
        assertCable(11.5, "cable_long", 12);
    }

    private void assertCable(double length, String words, int blocks) {
        car.cable = length;
        var line =
                assertInstanceOf(TranslatableContents.class, shown().messageText().getContents());
        assertEquals(WORDS + words, line.getKey());
        assertEquals(List.of(blocks, 24), List.of(line.getArgs()));
    }

    /** The gas makes 0.25 of the 0.4 between the lowest and the highest sound of the engine. */
    @Test
    void halfRevsAtFullGasAndRest() {
        assertEquals(0.0, shown().revs, 1.0E-9);
        assertEquals(700, dashboard.rpm);
        car.gas = true;
        assertEquals(0.625, shown().revs, 1.0E-9);
        assertEquals(2010, dashboard.rpm);
        assertEquals(0.8125, at(14.0).revs, 1.0E-9);
        assertEquals(1.0, at(28.0).revs, 1.0E-9);
        assertEquals(1.0, at(35.0).revs, 1.0E-9);
        assertEquals(2800, dashboard.rpm);
    }
}
