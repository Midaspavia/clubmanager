package ch.ssgn.clubmanager.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.mapper.LogEntryMapper;
import ch.ssgn.clubmanager.backend.mapper.LogEntryMapperImpl;
import ch.ssgn.clubmanager.backend.model.LogPageDto;
import ch.ssgn.clubmanager.backend.repository.LogRepository;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class LogServiceTest {
    @Mock
    private LogRepository logRepository;

    private final LogEntryMapper logEntryMapper = new LogEntryMapperImpl();

    private LogsService logsService;

    @BeforeEach
    void setUp() {
        logsService = new LogsService(logRepository, logEntryMapper);
    }

    private Page<LogEntry> pageOf(int count, Pageable pageable) {
        List<LogEntry> entries = Collections.nCopies(count, new LogEntry());
        return new PageImpl<>(entries, pageable, count);
    }

    @Test
    void searchLogs_pageNumberIsConverted() {
        int requestedPage = 3;
        int size = 10;
        Pageable expectedPageable = PageRequest.of(2, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        Page<LogEntry> repoPage = pageOf(size, expectedPageable);

        when(logRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(repoPage);

        LogPageDto result = logsService.searchLogs(requestedPage, size, null, null, null, null);

        // Output must be 1-based again
        assertThat(result.getPageNumber()).isEqualTo(requestedPage);
    }

    @Test
    void searchLogs_pageSizeIsPropagated() {
        int size = 25;
        Pageable pageable = PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        Page<LogEntry> repoPage = pageOf(size, pageable);

        when(logRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(repoPage);

        LogPageDto result = logsService.searchLogs(1, size, null, null, null, null);

        assertThat(result.getPageSize()).isEqualTo(size);
    }

    @Test
    void searchLogs_totalElementsAndPagesArePropagatedFromRepositoryPage() {
        int size = 10;
        int total = 47; // 5 pages of 10
        Pageable pageable = PageRequest.of(0, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        Page<LogEntry> repoPage = new PageImpl<>(Collections.nCopies(size, new LogEntry()), pageable, total);

        when(logRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(repoPage);

        LogPageDto result = logsService.searchLogs(1, size, null, null, null, null);

        assertThat(result.getTotalElements()).isEqualTo(total);
        assertThat(result.getTotalPages()).isEqualTo(5);
    }

    @Test
    void searchLogs_emptyPage_returnsEmptyPage() {
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "timestamp"));
        when(logRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), pageable, 0));

        LogPageDto result = logsService.searchLogs(1, 10, null, null, null, null);

        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        assertThat(result.getTotalPages()).isZero();
    }
}
