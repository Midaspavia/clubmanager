package ch.ssgn.clubmanager.backend.mapper;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.entity.LogLevel;
import ch.ssgn.clubmanager.backend.model.LogEntryDto;
import ch.ssgn.clubmanager.backend.model.LogTypeDto;
import java.lang.reflect.Field;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LogEntryMapperTest {

    private static final UUID LOG_ENTRY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID LOG_ENTRY_ID2 = UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final LogEntryMapper logEntryMapper = new LogEntryMapperImpl();

    private LogEntryDto logEntryDto;
    private LogEntry logEntry;

    @BeforeEach
    void setUp() {
        logEntryDto = new LogEntryDto();
        logEntryDto.setId(LOG_ENTRY_ID);
        logEntryDto.setType(LogTypeDto.INFO);
        logEntryDto.setMessage("Test log message");
        logEntryDto.setTimestamp(
                OffsetDateTime.of(2024, 6, 1, 12, 0, 0, 0, OffsetDateTime.now().getOffset()));
        logEntryDto.setSource("TestLogger");

        logEntry = new LogEntry();
        logEntry.setMessage("Test log message");
        logEntry.setTimestamp(
                OffsetDateTime.of(2024, 6, 1, 12, 0, 0, 0, OffsetDateTime.now().getOffset()));
        logEntry.setLogger("TestLogger");
        logEntry.setLevel(LogLevel.INFO);
        logEntry.setException("Long Exception Message");
        setID(logEntry, LOG_ENTRY_ID);
    }

    @Test
    void toDto_allFieldsMapped() {
        LogEntryDto dto = logEntryMapper.toDto(logEntry);
        assertEquals(LOG_ENTRY_ID, dto.getId(), "ID should be mapped");
        assertEquals(logEntry.getMessage(), dto.getMessage(), "Message should be mapped");
        assertEquals(logEntry.getTimestamp(), dto.getTimestamp(), "Timestamp should be mapped");
        assertEquals(logEntry.getLogger(), dto.getSource(), "Logger should be mapped to source");
        assertEquals(LogTypeDto.INFO, dto.getType(), "Log level should be mapped to LogTypeDto");
    }

    @Test
    void toEntity_allFieldsMapped() {
        LogEntry entity = logEntryMapper.toEntity(logEntryDto);
        assertEquals(logEntryDto.getMessage(), entity.getMessage(), "Message should be mapped");
        assertEquals(logEntryDto.getTimestamp(), entity.getTimestamp(), "Timestamp should be mapped");
        assertEquals(logEntryDto.getSource(), entity.getLogger(), "Logger should be mapped to source");
        assertEquals(LogLevel.INFO, entity.getLevel(), "Log level should be mapped to level");
    }

    @Test
    void toEntry_allTypesMapped() {
        logEntryDto.setType(LogTypeDto.ERROR);
        LogEntry entity = logEntryMapper.toEntity(logEntryDto);
        assertEquals(LogLevel.ERROR, entity.getLevel(), "Log level should be mapped to level");

        logEntryDto.setType(LogTypeDto.WARN);
        entity = logEntryMapper.toEntity(logEntryDto);
        assertEquals(LogLevel.WARN, entity.getLevel(), "Log level should be mapped to level");

        logEntryDto.setType(LogTypeDto.INFO);
        entity = logEntryMapper.toEntity(logEntryDto);
        assertEquals(LogLevel.INFO, entity.getLevel(), "Log level should be mapped to level");
    }

    @Test
    void toDto_allTypesMapped() {
        logEntry.setLevel(LogLevel.ERROR);
        LogEntryDto dto = logEntryMapper.toDto(logEntry);
        assertEquals(LogTypeDto.ERROR, dto.getType(), "Log level should be mapped to LogTypeDto");

        logEntry.setLevel(LogLevel.WARN);
        dto = logEntryMapper.toDto(logEntry);
        assertEquals(LogTypeDto.WARN, dto.getType(), "Log level should be mapped to LogTypeDto");

        logEntry.setLevel(LogLevel.INFO);
        dto = logEntryMapper.toDto(logEntry);
        assertEquals(LogTypeDto.INFO, dto.getType(), "Log level should be mapped to LogTypeDto");
    }

    @Test
    void toDtoList_allEntriesMapped() {
        LogEntry logEntry2 = new LogEntry();
        logEntry2.setMessage("Test log message 2");
        logEntry2.setTimestamp(
                OffsetDateTime.of(2024, 6, 1, 12, 0, 0, 0, OffsetDateTime.now().getOffset()));
        logEntry2.setLogger("TestLogger2");
        logEntry2.setLevel(LogLevel.INFO);
        logEntry2.setException("Long Exception Message");
        setID(logEntry2, LOG_ENTRY_ID2);

        List<LogEntry> logEntries = List.of(logEntry, logEntry2);
        List<LogEntryDto> dtos = logEntryMapper.toDtoList(logEntries);
        assertEquals(2, dtos.size(), "Should map one log entry");

        for (int i = 0; i < logEntries.size(); i++) {
            LogEntry entry = logEntries.get(i);
            LogEntryDto dto = dtos.get(i);
            assertEquals(entry.getMessage(), dto.getMessage(), "Message should be mapped");
            assertEquals(entry.getTimestamp(), dto.getTimestamp(), "Timestamp should be mapped");
            assertEquals(entry.getLogger(), dto.getSource(), "Logger should be mapped to source");
        }
    }

    private static void setID(LogEntry entry, UUID id) {
        try {
            Field field = LogEntry.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(entry, id);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
