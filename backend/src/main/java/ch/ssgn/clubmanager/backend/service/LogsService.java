package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.entity.LogLevel;
import ch.ssgn.clubmanager.backend.mapper.LogEntryMapper;
import ch.ssgn.clubmanager.backend.model.LogEntryDto;
import ch.ssgn.clubmanager.backend.model.LogPageDto;
import ch.ssgn.clubmanager.backend.model.LogTypeDto;
import ch.ssgn.clubmanager.backend.repository.LogEntrySpecification;
import ch.ssgn.clubmanager.backend.repository.LogRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service class for handling log-related operations.
 */
@Service
@Transactional(readOnly = true)
public class LogsService {
    private static final Logger LOGGER = LoggerFactory.getLogger(LogsService.class);
    private final LogRepository logRepository;
    private final LogEntryMapper logEntryMapper;

    /**
     * Constructor for LogsService.
     *
     * @param logRepository  logs repository
     * @param logEntryMapper logs mapper
     */
    public LogsService(LogRepository logRepository, LogEntryMapper logEntryMapper) {
        this.logRepository = logRepository;
        this.logEntryMapper = logEntryMapper;
    }

    /**
     * Search logs based on the provided criteria.
     *
     * @param page   1-based page number
     * @param size   page size
     * @param type   log type
     * @param from   start timestamp
     * @param to     end timestamp
     * @param search search string
     * @return LogPageDto containing the search results
     */
    public LogPageDto searchLogs(
            Integer page, Integer size, LogTypeDto type, OffsetDateTime from, OffsetDateTime to, String search) {
        Pageable pageable = PageRequest.of(
                page - 1, // convert 1-based -> 0-based
                size);

        String searchType;
        if (type == null) {
            searchType = null;
        } else {
            searchType = type.name();
        }

        Specification<LogEntry> spec = LogEntrySpecification.searchLogEntries(searchType, from, to, search);

        Page<LogEntry> logEntries = logRepository.findAll(spec, pageable);
        long totalErrors = logRepository.countByLevel(LogLevel.ERROR);
        long totalWarnings = logRepository.countByLevel(LogLevel.WARN);
        long totalInfos = logRepository.countByLevel(LogLevel.INFO);

        List<LogEntryDto> logEntryDtos = logEntryMapper.toDtoList(logEntries.getContent());
        LogPageDto logPageDto = new LogPageDto();
        logPageDto.setContent(logEntryDtos);
        logPageDto.setTotalErrors((int) totalErrors);
        logPageDto.setTotalWarnings((int) totalWarnings);
        logPageDto.setTotalInfos((int) totalInfos);
        logPageDto.setPageNumber(logEntries.getNumber() + 1); // convert 0-based -> 1-based
        logPageDto.setPageSize(logEntries.getSize());
        logPageDto.setTotalElements((int) logEntries.getTotalElements());
        logPageDto.setTotalPages(logEntries.getTotalPages());

        LOGGER.info("searchLogs returning {} logs for page={} size={}", logEntryDtos.size(), page, size);
        return logPageDto;
    }
}
