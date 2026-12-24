package net.dumbcode.projectnublar.clientgametest;

import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

/**
 * The lines that the game writes to its log while a test listens: a rule such as "one notice for
 * each broken file" shows only there. Safe on every thread.
 */
final class LogLines implements Restore {
    private static final String NAME = "nublar_client_test";

    private final Queue<String> lines = new ConcurrentLinkedQueue<>();
    private final Logger root = (Logger) LogManager.getRootLogger();
    private final AbstractAppender appender =
            new AbstractAppender(NAME, null, null, true, Property.EMPTY_ARRAY) {
                @Override
                public void append(LogEvent event) {
                    LogLines.this.lines.add(event.getMessage().getFormattedMessage());
                }
            };

    private LogLines() {}

    /** Starts to listen, until {@link #close}. */
    static LogLines start() {
        LogLines log = new LogLines();
        log.appender.start();
        log.root.addAppender(log.appender);
        return log;
    }

    /** Forgets the lines so far. */
    void clear() {
        this.lines.clear();
    }

    /** Returns the lines since the start or the last {@link #clear} that hold all these texts. */
    List<String> with(String... texts) {
        return this.lines.stream()
                .filter(line -> List.of(texts).stream().allMatch(line::contains))
                .toList();
    }

    @Override
    public void close() {
        this.root.removeAppender(this.appender);
        this.appender.stop();
    }
}
