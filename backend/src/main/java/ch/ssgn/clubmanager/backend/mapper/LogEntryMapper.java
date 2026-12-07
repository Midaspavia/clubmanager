package ch.ssgn.clubmanager.backend.mapper;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.entity.LogLevel;
import ch.ssgn.clubmanager.backend.model.LogEntryDto;
import ch.ssgn.clubmanager.backend.model.LogTypeDto;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LogEntryMapper {
    @Mapping(target = "id", source = "id")
    @Mapping(target = "source", source = "logger")
    @Mapping(target = "type", source = "level")
    LogEntryDto toDto(LogEntry entity);

    @Mapping(target = "logger", source = "source")
    @Mapping(target = "level", source = "type")
    @Mapping(target = "exception", ignore = true)
    LogEntry toEntity(LogEntryDto dto);

    List<LogEntryDto> toDtoList(List<LogEntry> entities);

    default LogTypeDto logLevelToLogType(LogLevel level) {
        if (level == null) {
            return LogTypeDto.INFO;
        }

        return switch (level) {
            case ERROR -> LogTypeDto.ERROR;
            case WARN -> LogTypeDto.WARN;
            case INFO -> LogTypeDto.INFO;
            default -> LogTypeDto.INFO;
        };
    }

    default LogLevel logTypeToLogLevel(LogTypeDto logType) {
        if (logType == null) {
            return LogLevel.INFO;
        }

        return switch (logType) {
            case ERROR -> LogLevel.ERROR;
            case WARN -> LogLevel.WARN;
            case INFO -> LogLevel.INFO;
        };
    }
}
