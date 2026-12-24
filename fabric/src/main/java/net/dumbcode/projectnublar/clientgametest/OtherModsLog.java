package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * Keeps the errors that any mod writes to the game's log while a part of the scene runs. A mod
 * often catches its own exception, so the log is the only trace of it. Thread-safe: every thread of
 * the game logs.
 */
final class OtherModsLog extends AbstractAppender implements AutoCloseable {
    private static final String NUBLAR = "nublar";
    private static final int MAX_FRAMES = 40;

    /** The frames of the scene itself do not count: they name Project Nublar in every trace. */
    private static final String SCENE = OtherModsLog.class.getPackageName();

    private final Queue<Entry> entries = new ConcurrentLinkedQueue<>();

    /** Starts to listen. */
    OtherModsLog() {
        super("nublar-other-mods", null, null, true, Property.EMPTY_ARRAY);
        start();
        ((Logger) LogManager.getRootLogger()).addAppender(this);
    }

    @Override
    public void append(LogEvent event) {
        String text = event.getMessage().getFormattedMessage();
        if (!event.getLevel().isMoreSpecificThan(Level.WARN)
                || text.startsWith(OtherModsRig.PREFIX)) {
            return;
        }
        String message = event.getLoggerName() + ": " + text;
        String trace = trace(event.getThrown());
        boolean namesNublar = (message + trace).toLowerCase(Locale.ROOT).contains(NUBLAR);
        boolean error = event.getLevel().isMoreSpecificThan(Level.ERROR);
        if (error || namesNublar) {
            String thrown = event.getThrown() == null ? "" : " | " + event.getThrown();
            this.entries.add(
                    new Entry(event.getLevel() + " " + message + thrown, error && namesNublar));
        }
    }

    private static String trace(Throwable thrown) {
        StringBuilder text = new StringBuilder();
        for (Throwable cause = thrown; cause != null; cause = cause.getCause()) {
            text.append(cause).append('\n');
            StackTraceElement[] frames = cause.getStackTrace();
            for (int i = 0; i < Math.min(frames.length, MAX_FRAMES); i++) {
                if (!frames[i].getClassName().startsWith(SCENE)) {
                    text.append(frames[i]).append('\n');
                }
            }
        }
        return text.toString();
    }

    /** Returns the errors since the last call, and the warnings that name Project Nublar. */
    List<Entry> drain() {
        List<Entry> found = new ArrayList<>();
        for (Entry entry = this.entries.poll(); entry != null; entry = this.entries.poll()) {
            if (!found.contains(entry)) {
                found.add(entry);
            }
        }
        return List.copyOf(found);
    }

    @Override
    public void close() {
        ((Logger) LogManager.getRootLogger()).removeAppender(this);
        stop();
    }

    /**
     * One kept line of the log.
     *
     * @param text the level, the logger, the message and the exception
     * @param isNublarError true for an error whose message or trace names Project Nublar
     */
    record Entry(String text, boolean isNublarError) {}
}
