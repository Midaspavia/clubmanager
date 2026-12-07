package ch.ssgn.clubmanager.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Entity class representing an application log.
 */
@Entity
@Table(name = "log_entry")
public class LogEntry {

    @Id
    private UUID id;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LogLevel level;

    @Column(nullable = false)
    private OffsetDateTime timestamp;

    @Column(nullable = false)
    private String logger;

    @Column(columnDefinition = "TEXT")
    private String exception;

    /**
     * Default constructor for JPA.
     */
    public LogEntry() {}

    /**
     * Constructor for LogEntry.
     *
     * @param message   the log message
     * @param level     the log level
     * @param timestamp the timestamp of the log
     * @param logger    the logger name
     * @param exception the exception stack trace
     */
    public LogEntry(String message, LogLevel level, OffsetDateTime timestamp, String logger, String exception) {
        this.message = message;
        this.level = level;
        this.timestamp = timestamp;
        this.logger = logger;
        this.exception = exception;
    }

    /**
     * Getter for the exception stack trace.
     *
     * @return the exception stack trace
     */
    public String getException() {
        return exception;
    }

    /**
     * Setter for the exception stack trace.
     *
     * @param exception the exception stack trace
     */
    public void setException(String exception) {
        this.exception = exception;
    }

    /**
     * Getter for the ID of the LogEntry.
     *
     * @return the ID of the LogEntry
     */
    public UUID getId() {
        return id;
    }

    /**
     * Getter for the log level.
     *
     * @return the log level
     */
    public LogLevel getLevel() {
        return level;
    }

    /**
     * Setter for the log level.
     *
     * @param level the log level
     */
    public void setLevel(LogLevel level) {
        this.level = level;
    }

    /**
     * Getter for the logger name.
     *
     * @return the logger name
     */
    public String getLogger() {
        return logger;
    }

    /**
     * Setter for the logger name.
     *
     * @param logger the logger name
     */
    public void setLogger(String logger) {
        this.logger = logger;
    }

    /**
     * Getter for the log message.
     *
     * @return the log message
     */
    public String getMessage() {
        return message;
    }

    /**
     * Setter for the log message.
     *
     * @param message the log message
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * Getter for the timestamp of the log.
     *
     * @return the timestamp of the log
     */
    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    /**
     * Setter for the timestamp of the log.
     *
     * @param timestamp the timestamp of the log
     */
    public void setTimestamp(OffsetDateTime timestamp) {
        this.timestamp = timestamp;
    }

    @PrePersist
    private void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
