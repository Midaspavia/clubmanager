package ch.ssgn.clubmanager.backend.logging;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.entity.LogLevel;
import ch.ssgn.clubmanager.backend.repository.LogRepository;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Core;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.config.plugins.PluginAttribute;
import org.apache.logging.log4j.core.config.plugins.PluginElement;
import org.apache.logging.log4j.core.config.plugins.PluginFactory;

/**
 * Custom Log4j appender that writes log events to the database.
 */
@Plugin(name = "DatabaseAppender", category = Core.CATEGORY_NAME, elementType = Appender.ELEMENT_TYPE)
public class DatabaseAppender extends AbstractAppender {

    private static LogRepository logRepository;

    protected DatabaseAppender(String name, Filter filter) {
        super(name, filter, null, true, Property.EMPTY_ARRAY);
    }

    /**
     * Set the log repository to be used by this appender.
     * @param repo the log repository
     */
    public static void setLogRepository(LogRepository repo) {
        logRepository = repo;
    }

    /**
     * Factory method for creating a DatabaseAppender instance.
     *
     * @param name   the name of the appender
     * @param filter the filter to apply to log events
     * @return a new DatabaseAppender instance
     */
    @PluginFactory
    public static DatabaseAppender createAppender(
            @PluginAttribute("name") String name, @PluginElement("Filter") Filter filter) {
        return new DatabaseAppender(name, filter);
    }

    /**
     * Appends the given LogEvent to the database.
     * @param event The LogEvent.
     */
    @Override
    public void append(LogEvent event) {
        if (logRepository == null) {
            return;
        }

        LogEntry log = new LogEntry();
        log.setTimestamp(OffsetDateTime.now(ZoneId.systemDefault()));
        log.setLevel(LogLevel.valueOf(event.getLevel().name()));
        log.setLogger(event.getLoggerName());
        log.setMessage(event.getMessage().getFormattedMessage());

        if (event.getThrown() != null) {
            StringWriter sw = new StringWriter();
            event.getThrown().printStackTrace(new PrintWriter(sw));
            log.setException(sw.toString());
        }

        try {
            logRepository.save(log);
        } catch (Exception e) {
            // avoid infinite loop, don't log here
            System.err.println("Failed to persist log: " + e.getMessage());
        }
    }
}
