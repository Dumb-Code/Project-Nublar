package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.geckolib.util.ClientUtil;
import java.lang.reflect.Field;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.Difficulty;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Guards the GeckoLib version pin. GeckoLib 5.5.6 adds the partial tick to the game time as a
 * float, so the dinosaur feeder's clip moves in half-tick steps in an old world.
 *
 * <p>{@link ClientUtil} reads the running client, which a unit test does not have. The constructors
 * of {@link Minecraft} and {@link ClientLevel} need a window and a server connection, so the test
 * makes both objects without a constructor call and sets the private fields by reflection.
 */
class GeckoLibTickTest {
    /** The game time of a world after 58 hours and 20 minutes at 20 ticks a second. */
    private static final long GAME_TIME_TICKS = 4_200_000L;

    private static final double TOLERANCE_TICKS = 1.0E-6;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void twoPartialTicksPast58HoursGiveTwoTicks() throws ReflectiveOperationException {
        assertEquals(
                GAME_TIME_TICKS + 0.1F,
                GAME_TIME_TICKS + 0.2F,
                "control: at this game time a float has steps of half a tick");

        Field instance = accessible(Minecraft.class, "instance");
        Object previousClient = instance.get(null);
        try {
            instance.set(null, clientAt(GAME_TIME_TICKS));
            double early = ClientUtil.getCurrentTick(0.1F);
            double late = ClientUtil.getCurrentTick(0.2F);

            assertEquals(4_200_000.1, early, TOLERANCE_TICKS, "the tick at partial tick 0.1");
            assertEquals(0.1, late - early, TOLERANCE_TICKS, "from partial tick 0.1 to 0.2");
        } finally {
            // A later test of this JVM must not see the made client.
            instance.set(null, previousClient);
        }
    }

    /** Returns a client that has a level with this game time and nothing else. */
    private static Minecraft clientAt(long gameTimeTicks) throws ReflectiveOperationException {
        var levelData = new ClientLevel.ClientLevelData(Difficulty.NORMAL, false, false);
        levelData.setGameTime(gameTimeTicks);
        ClientLevel level = withoutConstructor(ClientLevel.class);
        accessible(ClientLevel.class, "clientLevelData").set(level, levelData);

        Minecraft client = withoutConstructor(Minecraft.class);
        client.level = level;
        return client;
    }

    /**
     * Makes an object with every field at its default value, without a constructor call.
     *
     * @param <T> the type of the object
     * @throws ReflectiveOperationException when this JVM does not allow it
     */
    private static <T> T withoutConstructor(Class<T> type) throws ReflectiveOperationException {
        // By name, because javac warns on a direct use of Unsafe.
        Class<?> unsafeType = Class.forName("sun.misc.Unsafe");
        Object unsafe = accessible(unsafeType, "theUnsafe").get(null);
        return type.cast(
                unsafeType.getMethod("allocateInstance", Class.class).invoke(unsafe, type));
    }

    private static Field accessible(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
