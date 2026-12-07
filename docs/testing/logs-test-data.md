# Logs Test Data Documentation

This file serves as an overview of the log test dataset instead of having to crawl through the Liquibase
changelogs or reading the DB tables.

## Overview

25 log entries exist in the test data, providing comprehensive test coverage for log filtering, pagination, and
retrieval functionality.

## Log Levels Distribution

| Level | Count | Purpose                                                  |
|-------|-------|----------------------------------------------------------|
| INFO  | 12    | Normal operational logs                                  |
| WARN  | 6     | Warning messages (security, performance, deprecated API) |
| ERROR | 3     | Error messages with exception stack traces               |
| DEBUG | 4     | Debug-level diagnostic information                       |

## Complete Log Entries

### Entry 1 - INFO

- **ID**: 10000000-0000-0000-0000-000000000001
- **Logger**: ch.ssgn.clubmanager.backend.Application
- **Message**: Application started successfully
- **Timestamp**: 2026-05-08T08:00:00+02:00

### Entry 2 - INFO

- **ID**: 10000000-0000-0000-0000-000000000002
- **Logger**: com.zaxxer.hikari.HikariDataSource
- **Message**: Database connection pool initialized
- **Timestamp**: 2026-05-08T08:01:00+02:00

### Entry 3 - WARN

- **ID**: 10000000-0000-0000-0000-000000000003
- **Logger**: ch.ssgn.clubmanager.backend.security.AuthService
- **Message**: User authentication attempt failed for user: invalid@example.com
- **Timestamp**: 2026-05-08T08:02:00+02:00

### Entry 4 - INFO

- **ID**: 10000000-0000-0000-0000-000000000004
- **Logger**: ch.ssgn.clubmanager.backend.service.MemberService
- **Message**: Member record updated: John Doe (id: 22222222-2222-2222-2222-222222222222)
- **Timestamp**: 2026-05-08T08:03:00+02:00

### Entry 5 - ERROR

- **ID**: 10000000-0000-0000-0000-000000000005
- **Logger**: ch.ssgn.clubmanager.backend.service.GroupService
- **Message**: NullPointerException while processing group assignment
- **Timestamp**: 2026-05-08T08:04:00+02:00
- **Exception**: Includes full stack trace for error testing

### Entry 6 - DEBUG

- **ID**: 10000000-0000-0000-0000-000000000006
- **Logger**: ch.ssgn.clubmanager.backend.health.HealthCheck
- **Message**: Health check passed
- **Timestamp**: 2026-05-08T08:05:00+02:00

### Entry 7 - INFO

- **ID**: 10000000-0000-0000-0000-000000000007
- **Logger**: ch.ssgn.clubmanager.backend.scheduler.ReportScheduler
- **Message**: Scheduled task executed: generate monthly reports
- **Timestamp**: 2026-05-08T08:06:00+02:00

### Entry 8 - WARN

- **ID**: 10000000-0000-0000-0000-000000000008
- **Logger**: ch.ssgn.clubmanager.backend.security.SecurityAudit
- **Message**: Potential security issue: Multiple failed login attempts from IP 192.168.1.100
- **Timestamp**: 2026-05-08T08:07:00+02:00

### Entry 9 - INFO

- **ID**: 10000000-0000-0000-0000-000000000009
- **Logger**: ch.ssgn.clubmanager.backend.notification.EmailService
- **Message**: Email notification sent to admin@clubmanager.ch
- **Timestamp**: 2026-05-08T08:08:00+02:00

### Entry 10 - INFO

- **ID**: 10000000-0000-0000-0000-000000000010
- **Logger**: org.liquibase.Liquibase
- **Message**: Database migration completed successfully version: 1.5.2
- **Timestamp**: 2026-05-08T08:09:00+02:00

### Entry 11 - DEBUG

- **ID**: 10000000-0000-0000-0000-000000000011
- **Logger**: ch.ssgn.clubmanager.backend.cache.CacheManager
- **Message**: Cache invalidated for member profiles
- **Timestamp**: 2026-05-08T08:10:00+02:00

### Entry 12 - INFO

- **ID**: 10000000-0000-0000-0000-000000000012
- **Logger**: ch.ssgn.clubmanager.backend.service.EventService
- **Message**: Event created: Annual General Meeting on 2026-06-15
- **Timestamp**: 2026-05-08T08:11:00+02:00

### Entry 13 - WARN

- **ID**: 10000000-0000-0000-0000-000000000013
- **Logger**: ch.ssgn.clubmanager.backend.repository.MemberRepository
- **Message**: Database query timeout: Member list query exceeded 5000ms
- **Timestamp**: 2026-05-08T08:12:00+02:00

### Entry 14 - DEBUG

- **ID**: 10000000-0000-0000-0000-000000000014
- **Logger**: ch.ssgn.clubmanager.backend.interceptor.PerformanceMonitor
- **Message**: API endpoint response time: GET /members took 234ms
- **Timestamp**: 2026-05-08T08:13:00+02:00

### Entry 15 - ERROR

- **ID**: 10000000-0000-0000-0000-000000000015
- **Logger**: ch.ssgn.clubmanager.backend.service.FileUploadService
- **Message**: File upload failed: Unsupported file format .exe
- **Timestamp**: 2026-05-08T08:14:00+02:00
- **Exception**: Includes IOException stack trace for file handling error testing

### Entry 16 - INFO

- **ID**: 10000000-0000-0000-0000-000000000016
- **Logger**: ch.ssgn.clubmanager.backend.config.ConfigurationManager
- **Message**: Configuration reloaded successfully
- **Timestamp**: 2026-05-08T08:15:00+02:00

### Entry 17 - INFO

- **ID**: 10000000-0000-0000-0000-000000000017
- **Logger**: ch.ssgn.clubmanager.backend.maintenance.BackupService
- **Message**: Backup started for database: clubmanager_db
- **Timestamp**: 2026-05-08T08:16:00+02:00

### Entry 18 - WARN

- **ID**: 10000000-0000-0000-0000-000000000018
- **Logger**: ch.ssgn.clubmanager.backend.controller.UserController
- **Message**: Deprecated API endpoint used: GET /api/v1/users
- **Timestamp**: 2026-05-08T08:17:00+02:00

### Entry 19 - WARN

- **ID**: 10000000-0000-0000-0000-000000000019
- **Logger**: ch.ssgn.clubmanager.backend.security.CertificateMonitor
- **Message**: SSL certificate will expire in 30 days
- **Timestamp**: 2026-05-08T08:18:00+02:00

### Entry 20 - INFO

- **ID**: 10000000-0000-0000-0000-000000000020
- **Logger**: ch.ssgn.clubmanager.backend.service.ReportService
- **Message**: Report generated: Membership Statistics for Q2 2026
- **Timestamp**: 2026-05-08T08:19:00+02:00

### Entry 21 - ERROR

- **ID**: 10000000-0000-0000-0000-000000000021
- **Logger**: ch.ssgn.clubmanager.backend.integration.PaymentGateway
- **Message**: External API call failed: Payment gateway timeout
- **Timestamp**: 2026-05-08T08:20:00+02:00
- **Exception**: Includes SocketTimeoutException stack trace for network error testing

### Entry 22 - DEBUG

- **ID**: 10000000-0000-0000-0000-000000000022
- **Logger**: ch.ssgn.clubmanager.backend.security.SessionManager
- **Message**: User session created for john.doe@example.com
- **Timestamp**: 2026-05-08T08:21:00+02:00

### Entry 23 - INFO

- **ID**: 10000000-0000-0000-0000-000000000023
- **Logger**: ch.ssgn.clubmanager.backend.service.ImportService
- **Message**: Data import completed: 150 members imported from CSV
- **Timestamp**: 2026-05-08T08:22:00+02:00

### Entry 24 - WARN

- **ID**: 10000000-0000-0000-0000-000000000024
- **Logger**: ch.ssgn.clubmanager.backend.validation.DataValidator
- **Message**: Inconsistent data detected: Member without assigned group
- **Timestamp**: 2026-05-08T08:23:00+02:00

### Entry 25 - INFO

- **ID**: 10000000-0000-0000-0000-000000000025
- **Logger**: ch.ssgn.clubmanager.backend.service.InvoiceService
- **Message**: Invoice generated: #INV-2026-05-001
- **Timestamp**: 2026-05-08T08:24:00+02:00

---

**Last Updated**: 08 May 2026

