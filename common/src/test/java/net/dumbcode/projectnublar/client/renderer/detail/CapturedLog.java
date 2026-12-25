package net.dumbcode.projectnublar.client.renderer.detail;

import java.io.StringWriter;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.appender.WriterAppender;

/** The lines that the mod's logger writes while a test runs something. */
final class CapturedLog {
    private CapturedLog() {
        throw new AssertionError();
    }

    /** Runs a task and returns the lines that it logs. */
    static List<String> linesOf(Runnable task) {
        var output = new StringWriter();
        var appender = WriterAppender.newBuilder().setName("detail-test").setTarget(output).build();
        var logger = (Logger) LogManager.getLogger("Project Nublar");
        appender.start();
        logger.addAppender(appender);
        try {
            task.run();
        } finally {
            logger.removeAppender(appender);
            appender.stop();
        }
        return output.toString().lines().toList();
    }
}
