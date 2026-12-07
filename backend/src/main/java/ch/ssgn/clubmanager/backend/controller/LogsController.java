package ch.ssgn.clubmanager.backend.controller;

import ch.ssgn.clubmanager.backend.api.LogsApi;
import ch.ssgn.clubmanager.backend.model.LogPageDto;
import ch.ssgn.clubmanager.backend.model.LogSearchRequestDto;
import ch.ssgn.clubmanager.backend.model.LogTypeDto;
import ch.ssgn.clubmanager.backend.service.LogsService;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for handling log-related API requests.
 */
@RestController
public class LogsController implements LogsApi {
    private static final Logger LOGGER = LoggerFactory.getLogger(LogsController.class);
    private final LogsService logsService;

    /**
     * Constructor for LogsController.
     *
     * @param logsService The service for logging operations.
     */
    public LogsController(LogsService logsService) {
        this.logsService = logsService;
    }

    /**
     * Search logs based on the provided criteria.
     *
     * @param logSearchRequestDto LogSearchRequestDto containing the search criteria
     * @return LogPageDto
     */
    @Override
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<LogPageDto> searchLogs(LogSearchRequestDto logSearchRequestDto) {
        Integer page = logSearchRequestDto.getPage();
        Integer size = logSearchRequestDto.getSize();
        LogTypeDto type = logSearchRequestDto.getType();
        OffsetDateTime from = logSearchRequestDto.getFrom();
        OffsetDateTime to = logSearchRequestDto.getTo();
        String search = logSearchRequestDto.getSearchString();

        LOGGER.info(
                "GET /logs called with page={} size={} type={} from={} to={} search={}",
                page,
                size,
                type,
                from,
                to,
                search);
        LogPageDto result = logsService.searchLogs(page, size, type, from, to, search);
        return ResponseEntity.ok(result);
    }
}
