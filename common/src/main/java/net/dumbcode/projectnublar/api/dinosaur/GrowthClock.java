package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.function.ObjLongConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * The clock that the animals grow by (F2.1): the game time plus the ticks that the day time skipped
 * ({@link #now}). A night that the players sleep through, or a {@code /time add}, moves the day
 * time forward and not the game time, so without the skipped ticks no animal would grow in it. A
 * day time that goes back or stands still adds nothing, so no animal gets younger.
 *
 * <p>There is one clock per world, in the saved data of the overworld, and every dimension reads
 * it, so an animal that goes through a portal keeps its age. The clock looks at the times once per
 * overworld tick ({@link #tick}); nothing is counted per animal.
 *
 * <p>The clock also knows how much of its time passed with {@code growth.enabled} off, so an animal
 * that is not loaded gets older only by the time in which growth was on ({@link #growingTime}). The
 * save holds the skipped ticks, the ticks with growth off, and since when growth is off. The server
 * keeps the last two for itself.
 *
 * <p>Each change goes to every player at once as one 8-byte packet, and a joining player gets the
 * value from the loader's join hook. A client keeps the last value ({@link #acceptSynced}) until it
 * leaves the server ({@link #clearSynced}) and adds its own game time, so nothing is sent while the
 * day time runs as usual. This class names no payload, because that would close a package cycle: it
 * sends through a hook ({@link #setSender}).
 *
 * <p>Game-thread only: the server methods on the server thread, and {@link #now} on the thread of
 * the level that it gets.
 */
public final class GrowthClock extends SavedData {
    /** {@link #offSince} while growth is on. */
    private static final long GROWTH_IS_ON = -1;

    /** A world in which growth was always on saves the skipped ticks alone. */
    private static final Codec<GrowthClock> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    ExtraCodecs.NON_NEGATIVE_LONG
                                            .fieldOf("skipped_ticks")
                                            .forGetter(GrowthClock::skippedTicks),
                                    ExtraCodecs.NON_NEGATIVE_LONG
                                            .optionalFieldOf("off_ticks", 0L)
                                            .forGetter(clock -> clock.offTicks),
                                    Codec.LONG
                                            .optionalFieldOf("off_since", GROWTH_IS_ON)
                                            .forGetter(clock -> clock.offSince))
                            .apply(instance, GrowthClock::new));

    /** The saved data type; package-private for the save test. */
    static final SavedDataType<GrowthClock> TYPE =
            new SavedDataType<>(
                    Constants.modLoc("growth_clock"), () -> new GrowthClock(0), CODEC, null);

    /**
     * Sends the skipped ticks to every player of a server. The payload's set-up sets it before a
     * server starts, and the server thread reads it.
     */
    private static ObjLongConsumer<MinecraftServer> sender =
            (server, skippedTicks) -> {
                throw new IllegalStateException(
                        "The growth clock has no sender for " + skippedTicks + " skipped ticks");
            };

    /** The skipped ticks that the server sent to this client; 0 before the first payload. */
    private static volatile long syncedSkippedTicks;

    private long skippedTicks;

    /** The ticks of this clock with growth off, without those since {@link #offSince}. */
    private long offTicks;

    /** The value of this clock when growth went off, or {@link #GROWTH_IS_ON}. */
    private long offSince;

    /** The server of this clock; {@link #get} sets it on every call, so it is never null there. */
    private MinecraftServer server;

    /** False until the first tick after a load: the times before are not known, so no jump is. */
    private boolean timesKnown;

    private long dayBefore;
    private long gameBefore;
    private int packetsSent;

    /** Makes the clock of a world in which growth was always on; package-private for the tests. */
    GrowthClock(long skippedTicks) {
        this(skippedTicks, 0, GROWTH_IS_ON);
    }

    private GrowthClock(long skippedTicks, long offTicks, long offSince) {
        this.skippedTicks = skippedTicks;
        this.offTicks = offTicks;
        this.offSince = offSince;
    }

    /**
     * Returns the world's clock, made on the first call.
     *
     * @param server the server of the world
     * @return the server's one clock
     */
    public static GrowthClock get(MinecraftServer server) {
        GrowthClock clock = server.overworld().getDataStorage().computeIfAbsent(TYPE);
        clock.server = server;
        return clock;
    }

    /**
     * Returns the time that the animals of {@code level} grow by: the game time plus the skipped
     * ticks. It is the same in every dimension. A client uses the skipped ticks of the last payload
     * from its server. It allocates nothing.
     *
     * @param level a level of the server or the client
     * @return the growth clock in ticks
     */
    public static long now(Level level) {
        long skipped =
                level instanceof ServerLevel serverLevel
                        ? get(serverLevel.getServer()).skippedTicks
                        : syncedSkippedTicks;
        return level.getGameTime() + skipped;
    }

    /**
     * Returns the part of {@link #now} in which {@code growth.enabled} was on: it stands still
     * while growth is off, also over a restart. The age of an animal counts in it. It allocates
     * nothing.
     *
     * @param level a level of the server; a client does not know when growth was off, so it gets
     *     the whole clock
     * @return the growing time in ticks
     */
    public static long growingTime(Level level) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return now(level);
        }
        GrowthClock clock = get(serverLevel.getServer());
        long now = level.getGameTime() + clock.skippedTicks;
        return clock.growingTime(now, NublarConfig.species().growthEnabled());
    }

    /**
     * Returns the growing time at a value of this clock, and follows the switch on the way: the
     * first look after a change sees it. Package-private for the test.
     *
     * @param now the value of this clock now
     * @param isGrowthOn the value of {@code growth.enabled} now
     */
    long growingTime(long now, boolean isGrowthOn) {
        boolean wasGrowthOn = this.offSince == GROWTH_IS_ON;
        if (isGrowthOn != wasGrowthOn) {
            if (isGrowthOn) {
                this.offTicks += now - this.offSince;
            }
            this.offSince = isGrowthOn ? GROWTH_IS_ON : now;
            setDirty();
        }
        return (isGrowthOn ? now : this.offSince) - this.offTicks;
    }

    /**
     * Returns how many ticks the day time jumped forward between two looks, beyond the ticks that
     * the game time counted.
     *
     * @param dayNow the day time now
     * @param dayBefore the day time at the last look
     * @param gameNow the game time now
     * @param gameBefore the game time at the last look
     * @return the skipped ticks; 0 for a usual tick, a backward jump or a stopped daylight cycle
     */
    public static long jump(long dayNow, long dayBefore, long gameNow, long gameBefore) {
        return Math.max(0, (dayNow - dayBefore) - (gameNow - gameBefore));
    }

    /**
     * Adds the jump of the day time since the last tick, and sends one payload to every player when
     * there is one. The first tick after a load only keeps the two times. It also follows {@code
     * growth.enabled}. Each loader calls it at the end of each server level's tick; a level that is
     * not the overworld does nothing here.
     *
     * @param overworld the level that ticked
     */
    public void tick(ServerLevel overworld) {
        if (overworld.dimension() != Level.OVERWORLD) {
            return;
        }
        // Before the jump: a night that is skipped after a change of the switch is on its new side.
        growingTime(overworld);
        if (addJump(overworld.getOverworldClockTime(), overworld.getGameTime())) {
            sendToEveryPlayer();
        }
    }

    /**
     * Keeps the two times as the last look and adds the jump since the look before. The first look
     * after a load adds nothing: the times before it are not known, and with 0 in their place each
     * load would add the skipped nights again. Package-private for the test.
     *
     * @param dayNow the day time now
     * @param gameNow the game time now
     * @return true if the skipped ticks changed, so the players need the new value
     */
    boolean addJump(long dayNow, long gameNow) {
        long jump = this.timesKnown ? jump(dayNow, this.dayBefore, gameNow, this.gameBefore) : 0;
        keepTimes(dayNow, gameNow);
        if (jump == 0) {
            return false;
        }
        this.skippedTicks += jump;
        setDirty();
        return true;
    }

    /** Returns the ticks that the day time skipped since the world was made. */
    public long skippedTicks() {
        return this.skippedTicks;
    }

    /**
     * Returns how many times this clock sent its value to every player since the load; the payload
     * of a joining player does not count. For tests.
     */
    public int packetsSent() {
        return this.packetsSent;
    }

    /**
     * Sets the skipped ticks and the ticks with growth off, keeps the day time and the game time of
     * now as the last look, and sends one payload to every player. Only the teardown of the {@code
     * growth_clock} test environment calls it, after it put the day time back, so its own move adds
     * nothing.
     *
     * @param skippedTicks the skipped ticks at the start of the test
     * @param offTicks the ticks with growth off at the start of the test
     */
    public void restoreForTest(long skippedTicks, long offTicks) {
        ServerLevel overworld = this.server.overworld();
        keepTimes(overworld.getOverworldClockTime(), overworld.getGameTime());
        this.skippedTicks = skippedTicks;
        this.offTicks = offTicks;
        // The next look sees a switch that is off.
        this.offSince = GROWTH_IS_ON;
        setDirty();
        sendToEveryPlayer();
    }

    private void keepTimes(long dayNow, long gameNow) {
        this.dayBefore = dayNow;
        this.gameBefore = gameNow;
        this.timesKnown = true;
    }

    private void sendToEveryPlayer() {
        sender.accept(this.server, this.skippedTicks);
        this.packetsSent++;
    }

    /**
     * Sets how the clock sends its skipped ticks to every player of a server. Call it once, before
     * a server starts.
     *
     * @param newSender sends the value on the server thread
     */
    public static void setSender(ObjLongConsumer<MinecraftServer> newSender) {
        sender = Objects.requireNonNull(newSender, "newSender");
    }

    /**
     * Keeps the server's skipped ticks for {@link #now} on this client. Client thread only.
     *
     * @param skippedTicks the value of the payload
     */
    public static void acceptSynced(long skippedTicks) {
        syncedSkippedTicks = skippedTicks;
    }

    /** Puts the client's value back to 0; a client calls it when it leaves a server. */
    public static void clearSynced() {
        syncedSkippedTicks = 0;
    }

    /** Returns the skipped ticks that a client uses; package-private for the test. */
    static long syncedSkippedTicks() {
        return syncedSkippedTicks;
    }
}
