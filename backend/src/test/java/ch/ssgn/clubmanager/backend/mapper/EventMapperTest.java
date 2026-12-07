package ch.ssgn.clubmanager.backend.mapper;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.EventEntry;
import ch.ssgn.clubmanager.backend.entity.EventLocation;
import ch.ssgn.clubmanager.backend.entity.EventParticipationStatus;
import ch.ssgn.clubmanager.backend.entity.EventType;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.model.EventDetailDto;
import ch.ssgn.clubmanager.backend.model.EventDto;
import ch.ssgn.clubmanager.backend.model.EventLocationDto;
import ch.ssgn.clubmanager.backend.model.EventParticipantDto;
import ch.ssgn.clubmanager.backend.model.EventStatisticsDto;
import ch.ssgn.clubmanager.backend.model.EventTypeDto;
import ch.ssgn.clubmanager.backend.model.EventWriteDto;
import ch.ssgn.clubmanager.backend.model.ParticipationStatusDto;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EventMapperTest {
    private static final UUID ORGANISER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private final EventMapper eventMapper = new EventMapperImpl();
    private EventWriteDto eventWriteDto;
    private Event event;

    @BeforeEach
    void setUp() {
        Member organiser = new Member("John", "Doe", "john.doe@example.com");
        ReflectionTestUtils.setField(organiser, "id", ORGANISER_ID);

        LocalDate date = LocalDate.of(2026, 12, 1);
        EventLocationDto locationDto = new EventLocationDto()
                .name("Test Location")
                .street("Test Street")
                .city("Test City")
                .postcode("8000")
                .country("CH");

        eventWriteDto = new EventWriteDto()
                .name("Test Event")
                .description("This is a test event.")
                .type(EventTypeDto.COMPETITION)
                .date(date)
                .startTime("12:00")
                .endTime("14:00")
                .assemblyTime("11:30")
                .location(locationDto)
                .registrationDeadline(date.minusDays(7))
                .invitedGroupIds(List.of(UUID.randomUUID()))
                .invitedMemberIds(List.of(UUID.randomUUID()))
                .organiserId(UUID.randomUUID())
                .material("Water, Snacks")
                .misc("Bring your own towel");

        event = new Event("Entity Event", "Entity Description", LocalDateTime.of(2026, 12, 1, 12, 0));
        event.setType(EventType.COMPETITION);
        event.setEndTime(LocalDateTime.of(2026, 12, 1, 14, 0));
        event.setAssemblyTime(LocalDateTime.of(2026, 12, 1, 11, 30));
        event.setLocation(new EventLocation("Entity Name", "Entity Street", "Entity City", "9000", "CH"));
        event.setRegistrationDeadline(date.minusDays(7));
        event.setOrganiser(organiser);
        event.setMaterial("Entity Material");
        event.setMisc("Entity Misc");

        event.inviteMember(event.getOrganiser());
        event.setParticipationStatus(event.getOrganiser(), EventParticipationStatus.ACCEPTED);

        for (int i = 0; i < 5; i++) {
            Member member = new Member("Member", "Accepted" + i, "accepted" + i + "@example.com");
            event.inviteMember(member);
            event.setParticipationStatus(member, EventParticipationStatus.ACCEPTED);
        }

        for (int i = 0; i < 2; i++) {
            Member member = new Member("Member", "Declined" + i, "declined" + i + "@example.com");
            event.inviteMember(member);
            event.setParticipationStatus(member, EventParticipationStatus.DECLINED);
        }

        for (int i = 0; i < 10; i++) {
            Member member = new Member("Member", "Open" + i, "open" + i + "@example.com");
            event.inviteMember(member);
        }
    }

    /**
     * Helper method to set Member ID via reflection for testing purposes.
     */
    private static void setMemberId(Member member, UUID id) throws NoSuchFieldException, IllegalAccessException {
        var field = Member.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(member, id);
    }

    @Test
    void toEvent_allFieldsMapped() {
        Event mappedEvent = eventMapper.toEvent(eventWriteDto);

        assertNotNull(mappedEvent);

        assertEquals(eventWriteDto.getName(), mappedEvent.getName(), "Name should be mapped");
        assertEquals(eventWriteDto.getDescription(), mappedEvent.getDescription(), "Description should be mapped");
        assertNotNull(eventWriteDto.getType(), "Event type DTO should not be null");
        assertNotNull(mappedEvent.getType(), "Mapped event type should not be null");
        assertEquals(
                EventType.valueOf(eventWriteDto.getType().name()),
                mappedEvent.getType(),
                "Event type should be mapped correctly");
        assertEquals(EventType.COMPETITION, mappedEvent.getType(), "Event type should be mapped");

        assertEquals(
                LocalDateTime.of(eventWriteDto.getDate(), LocalTime.parse(eventWriteDto.getStartTime())),
                mappedEvent.getStartTime(),
                "Start time should be mapped");
        assertNotNull(eventWriteDto.getEndTime(), "End time should not be null");
        assertEquals(
                LocalDateTime.of(eventWriteDto.getDate(), LocalTime.parse(eventWriteDto.getEndTime())),
                mappedEvent.getEndTime(),
                "End time should be mapped");
        assertNotNull(eventWriteDto.getAssemblyTime(), "Assembly time should not be null");
        assertEquals(
                LocalDateTime.of(eventWriteDto.getDate(), LocalTime.parse(eventWriteDto.getAssemblyTime())),
                mappedEvent.getAssemblyTime(),
                "Assembly time should be mapped");

        assertNotNull(mappedEvent.getLocation(), "Location should not be null");
        assertNotNull(eventWriteDto.getLocation(), "Location in DTO should not be null");
        assertEquals(
                eventWriteDto.getLocation().getName(),
                mappedEvent.getLocation().getName(),
                "Location name should be mapped");
        assertEquals(
                eventWriteDto.getLocation().getStreet(),
                mappedEvent.getLocation().getStreet(),
                "Location street should be mapped");
        assertEquals(
                eventWriteDto.getLocation().getCity(),
                mappedEvent.getLocation().getCity(),
                "Location city should be mapped");
        assertEquals(
                eventWriteDto.getLocation().getPostcode(),
                mappedEvent.getLocation().getPostcode(),
                "Location postcode should be mapped");
        assertEquals(
                eventWriteDto.getLocation().getCountry(),
                mappedEvent.getLocation().getCountry(),
                "Location country should be mapped");

        assertEquals(
                eventWriteDto.getRegistrationDeadline(),
                mappedEvent.getRegistrationDeadline(),
                "Registration deadline should be mapped");
        assertEquals(eventWriteDto.getMaterial(), mappedEvent.getMaterial(), "Material should be mapped");
        assertEquals(eventWriteDto.getMisc(), mappedEvent.getMisc(), "Misc information should be mapped");

        assertNull(mappedEvent.getOrganiser(), "Organiser should be null (handled in service)");
        assertEquals(0, mappedEvent.getInvitedGroups().size(), "Invited groups should be empty (handled in service)");
        assertEquals(0, mappedEvent.getEventEntries().size(), "Event entries should be empty (ignored in mapper)");
    }

    @Test
    void toEventDto_allFieldsMapped() {
        EventDto mappedDto = eventMapper.toEventDto(event, ORGANISER_ID);

        assertNotNull(mappedDto, "Mapped EventDto should not be null");

        assertEquals(event.getId(), mappedDto.getId(), "ID should be mapped");
        assertEquals(event.getName(), mappedDto.getName(), "Name should be mapped");
        assertEquals(EventTypeDto.COMPETITION, mappedDto.getType(), "Type should be mapped");

        assertEquals(LocalDate.of(2026, 12, 1), mappedDto.getDate(), "Date should be extracted from start time");
        assertEquals("12:00", mappedDto.getStartTime(), "Start time should be mapped in HH:mm format");
        assertEquals(
                LocalDate.of(2026, 11, 24),
                mappedDto.getRegistrationDeadline(),
                "Registration deadline should be mapped");

        assertNotNull(mappedDto.getLocation(), "Location should not be null");
        assertEquals(
                event.getLocation().getStreet(),
                mappedDto.getLocation().getStreet(),
                "Location street should be mapped");
        assertEquals(
                event.getLocation().getCity(), mappedDto.getLocation().getCity(), "Location city should be mapped");
        assertEquals(
                event.getLocation().getPostcode(),
                mappedDto.getLocation().getPostcode(),
                "Location postcode should be mapped");
        assertEquals(
                event.getLocation().getCountry(),
                mappedDto.getLocation().getCountry(),
                "Location country should be mapped");

        assertEquals(
                event.getInvitedGroups().size(),
                mappedDto.getInvitedGroups().size(),
                "Invited groups should be mapped");

        assertNotNull(mappedDto.getStatistics(), "Statistics should be mapped from event entries");
        assertEquals(18, mappedDto.getStatistics().getTotalInvited(), "Total invited should be 17");
        assertEquals(6, mappedDto.getStatistics().getAccepted(), "Accepted count should be 5");
        assertEquals(2, mappedDto.getStatistics().getDeclined(), "Declined count should be 2");
        assertEquals(10, mappedDto.getStatistics().getOpen(), "Open count should be 10");

        assertEquals(
                ParticipationStatusDto.ACCEPTED, mappedDto.getMyParticipation(), "My participation should be mapped");
    }

    @Test
    void toEventStatisticsDto_allFieldsMapped() {
        Set<EventEntry> entrySet = new HashSet<>();

        for (int i = 0; i < 5; i++) {
            EventEntry entry = new EventEntry();
            entry.setStatus(EventParticipationStatus.ACCEPTED);
            entrySet.add(entry);
        }

        for (int i = 0; i < 3; i++) {
            EventEntry entry = new EventEntry();
            entry.setStatus(EventParticipationStatus.DECLINED);
            entrySet.add(entry);
        }

        for (int i = 0; i < 7; i++) {
            EventEntry entry = new EventEntry();
            entry.setStatus(EventParticipationStatus.OPEN);
            entrySet.add(entry);
        }

        EventStatisticsDto statistics = eventMapper.toEventStatisticsDto(entrySet);

        assertNotNull(statistics, "Statistics should not be null");
        assertEquals(15, statistics.getTotalInvited(), "Total invited should be 15");
        assertEquals(5, statistics.getAccepted(), "Accepted count should be 5");
        assertEquals(3, statistics.getDeclined(), "Declined count should be 3");
        assertEquals(7, statistics.getOpen(), "Open count should be 7");
    }

    @Test
    void toEventStatisticsDto_withNullSet() {
        EventStatisticsDto statistics = eventMapper.toEventStatisticsDto(null);

        assertNull(statistics, "Statistics should be null when entry set is null");
    }

    @Test
    void toEventStatisticsDto_withEmptySet() {
        Set<EventEntry> entrySet = new HashSet<>();

        EventStatisticsDto statistics = eventMapper.toEventStatisticsDto(entrySet);

        assertNotNull(statistics, "Statistics should not be null for empty set");
        assertEquals(0, statistics.getTotalInvited(), "Total invited should be 0");
        assertEquals(0, statistics.getAccepted(), "Accepted count should be 0");
        assertEquals(0, statistics.getDeclined(), "Declined count should be 0");
        assertEquals(0, statistics.getOpen(), "Open count should be 0");
    }

    @Test
    void toEventDetailDto_allFieldsMapped() {
        ParticipationStatusDto myParticipation = ParticipationStatusDto.DECLINED;
        EventDetailDto mappedDetailDto = eventMapper.toEventDetailDto(event, myParticipation);

        assertNotNull(mappedDetailDto, "Mapped EventDetailDto should not be null");

        assertEquals(event.getId(), mappedDetailDto.getId(), "ID should be mapped");
        assertEquals(event.getName(), mappedDetailDto.getName(), "Name should be mapped");
        assertEquals(event.getDescription(), mappedDetailDto.getDescription(), "Description should be mapped");
        assertNotNull(event.getType(), "Event type should not be null");
        assertNotNull(mappedDetailDto.getType(), "Mapped detail event type should not be null");
        assertEquals(event.getType().name(), mappedDetailDto.getType().name(), "Event type should be mapped");

        assertEquals(
                event.getStartTime().toLocalDate(),
                mappedDetailDto.getDate(),
                "Date should be extracted from start time");
        assertEquals("12:00", mappedDetailDto.getStartTime(), "Start time should be in HH:mm format");
        assertEquals("14:00", mappedDetailDto.getEndTime(), "End time should be in HH:mm format");
        assertEquals("11:30", mappedDetailDto.getAssemblyTime(), "Assembly time should be in HH:mm format");

        assertNotNull(mappedDetailDto.getLocation(), "Location should not be null");
        assertEquals(
                event.getLocation().getName(),
                mappedDetailDto.getLocation().getName(),
                "Location name should be mapped");
        assertEquals(
                event.getLocation().getStreet(),
                mappedDetailDto.getLocation().getStreet(),
                "Location street should be mapped");
        assertEquals(
                event.getLocation().getCity(),
                mappedDetailDto.getLocation().getCity(),
                "Location city should be mapped");
        assertEquals(
                event.getLocation().getPostcode(),
                mappedDetailDto.getLocation().getPostcode(),
                "Location postcode should be mapped");
        assertEquals(
                event.getLocation().getCountry(),
                mappedDetailDto.getLocation().getCountry(),
                "Location country should be mapped");

        assertEquals(
                event.getRegistrationDeadline(),
                mappedDetailDto.getRegistrationDeadline(),
                "Registration deadline should be mapped");
        assertEquals(event.getMaterial(), mappedDetailDto.getMaterial(), "Material should be mapped");
        assertEquals(event.getMisc(), mappedDetailDto.getMisc(), "Misc information should be mapped");

        assertNotNull(mappedDetailDto.getResponsibleContact(), "Responsible contact should not be null");
        assertEquals(
                event.getOrganiser().getEmail(),
                mappedDetailDto.getResponsibleContact().getEmail(),
                "Organiser email should be mapped");
        assertEquals(
                event.getOrganiser().getFirstName(),
                mappedDetailDto.getResponsibleContact().getFirstName(),
                "Organiser first name should be mapped");
        assertEquals(
                event.getOrganiser().getLastName(),
                mappedDetailDto.getResponsibleContact().getLastName(),
                "Organiser last name should be mapped");

        assertEquals(
                event.getInvitedGroups().size(),
                mappedDetailDto.getInvitedGroups().size(),
                "Invited groups should be mapped");
        assertEquals(
                event.getEventEntries().size(),
                mappedDetailDto.getParticipants().size(),
                "Event entries should be mapped");
        assertEquals(myParticipation, mappedDetailDto.getMyParticipation(), "My participation should be mapped");
    }

    @Test
    void toEventParticipantDto_allFieldsMapped() throws Exception {
        Member participant = new Member("Jane", "Smith", "jane.smith@example.com");
        setMemberId(participant, UUID.randomUUID());

        EventEntry entry = new EventEntry(participant, event, EventParticipationStatus.ACCEPTED);

        List<EventParticipantDto> result = eventMapper.toEventParticipantDtos(List.of(entry));

        assertNotNull(result, "Result should not be null");
        assertEquals(1, result.size(), "Should map 1 participant");

        EventParticipantDto mappedParticipant = result.getFirst();
        assertEquals(participant.getId(), mappedParticipant.getMemberId(), "Member ID should be mapped");
        assertEquals(participant.getFirstName(), mappedParticipant.getFirstName(), "First name should be mapped");
        assertEquals(participant.getLastName(), mappedParticipant.getLastName(), "Last name should be mapped");
        assertEquals(participant.getEmail(), mappedParticipant.getEmail(), "Email should be mapped");
        assertEquals(participant.getPhone(), mappedParticipant.getPhone(), "Phone should be mapped");
        assertEquals(
                ParticipationStatusDto.ACCEPTED,
                mappedParticipant.getStatus(),
                "Participation status should be mapped");
    }

    @Test
    void toEventParticipantDtos_multipleParticipants() {
        Member participant1 = new Member("John", "Doe", "john@example.com");
        EventEntry entry1 = new EventEntry(participant1, event, EventParticipationStatus.ACCEPTED);

        Member participant2 = new Member("Jane", "Smith", "jane@example.com");
        EventEntry entry2 = new EventEntry(participant2, event, EventParticipationStatus.DECLINED);

        List<EventParticipantDto> result = eventMapper.toEventParticipantDtos(List.of(entry1, entry2));

        assertEquals(2, result.size(), "Should map 2 participants");
        assertEquals(
                ParticipationStatusDto.ACCEPTED,
                result.get(0).getStatus(),
                "First participant status should be ACCEPTED");
        assertEquals(
                ParticipationStatusDto.DECLINED,
                result.get(1).getStatus(),
                "Second participant status should be DECLINED");
    }

    @Test
    void toEventParticipantDtos_emptyList() {
        List<EventParticipantDto> result = eventMapper.toEventParticipantDtos(List.of());

        assertNotNull(result, "Result should not be null");
        assertEquals(0, result.size(), "Should return empty list");
    }

    @Test
    void toMyParticipation_memberFound() throws Exception {
        Member participant = new Member("John", "Doe", "john@example.com");
        setMemberId(participant, UUID.randomUUID());

        Event testEvent = new Event("Test Event", "Description", LocalDateTime.now());
        testEvent.inviteMember(participant);
        testEvent.setParticipationStatus(participant, EventParticipationStatus.ACCEPTED);

        ParticipationStatusDto result = eventMapper.toMyParticipation(testEvent, participant.getId());

        assertEquals(ParticipationStatusDto.ACCEPTED, result, "Should return ACCEPTED status");
    }

    @Test
    void toMyParticipation_memberNotFound() {
        Event testEvent = new Event("Test Event", "Description", LocalDateTime.now());
        UUID randomMemberId = UUID.randomUUID();

        ParticipationStatusDto result = eventMapper.toMyParticipation(testEvent, randomMemberId);

        assertNull(result, "Should return null when member is not in event");
    }

    @Test
    void toMyParticipation_requesterNull_returnsNull() {
        ParticipationStatusDto result = eventMapper.toMyParticipation(event, null);

        assertNull(result, "Should return null when requesterMemberId is null");
    }

    @Test
    void toMyParticipation_multipleMembers() throws Exception {
        Member member1 = new Member("John", "Doe", "john@example.com");
        setMemberId(member1, UUID.randomUUID());

        Member member2 = new Member("Jane", "Smith", "jane@example.com");
        setMemberId(member2, UUID.randomUUID());

        Event testEvent = new Event("Test Event", "Description", LocalDateTime.now());
        testEvent.inviteMember(member1);
        testEvent.inviteMember(member2);
        testEvent.setParticipationStatus(member1, EventParticipationStatus.ACCEPTED);
        testEvent.setParticipationStatus(member2, EventParticipationStatus.DECLINED);

        ParticipationStatusDto result = eventMapper.toMyParticipation(testEvent, member2.getId());

        assertEquals(ParticipationStatusDto.DECLINED, result, "Should return DECLINED status for member2");
    }

    @Test
    void combineDateAndTime_validInputs() {
        LocalDate date = LocalDate.of(2026, 12, 1);
        String time = "14:30";

        LocalDateTime result = eventMapper.combineDateAndTime(date, time);

        assertNotNull(result, "Result should not be null");
        assertEquals(LocalDateTime.of(2026, 12, 1, 14, 30), result, "Should combine date and time correctly");
    }

    @Test
    void combineDateAndTime_nullDate() {
        String time = "14:30";

        LocalDateTime result = eventMapper.combineDateAndTime(null, time);

        assertNull(result, "Should return null when date is null");
    }

    @Test
    void combineDateAndTime_nullTime() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        LocalDateTime result = eventMapper.combineDateAndTime(date, null);

        assertNull(result, "Should return null when time is null");
    }

    @Test
    void combineDateAndTime_blankTime() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        LocalDateTime result = eventMapper.combineDateAndTime(date, "   ");

        assertNull(result, "Should return null when time is blank");
    }

    @Test
    void combineDateAndTime_bothNull() {
        LocalDateTime result = eventMapper.combineDateAndTime(null, null);

        assertNull(result, "Should return null when both date and time are null");
    }

    @Test
    void combineDateAndTime_midnight() {
        LocalDate date = LocalDate.of(2026, 1, 15);
        String time = "00:00";

        LocalDateTime result = eventMapper.combineDateAndTime(date, time);

        assertEquals(LocalDateTime.of(2026, 1, 15, 0, 0), result, "Should handle midnight correctly");
    }

    @Test
    void combineDateAndTime_endOfDay() {
        LocalDate date = LocalDate.of(2026, 6, 30);
        String time = "23:59";

        LocalDateTime result = eventMapper.combineDateAndTime(date, time);

        assertEquals(LocalDateTime.of(2026, 6, 30, 23, 59), result, "Should handle end of day correctly");
    }

    @Test
    void extractTime_validDateTime() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 12, 1, 14, 30);

        String result = eventMapper.extractTime(dateTime);

        assertEquals("14:30", result, "Should extract time in HH:mm format");
    }

    @Test
    void extractTime_midnight() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 1, 15, 0, 0);

        String result = eventMapper.extractTime(dateTime);

        assertEquals("00:00", result, "Should format midnight correctly");
    }

    @Test
    void extractTime_endOfDay() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 6, 30, 23, 59);

        String result = eventMapper.extractTime(dateTime);

        assertEquals("23:59", result, "Should format end of day correctly");
    }

    @Test
    void extractTime_singleDigitHour() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 3, 15, 9, 5);

        String result = eventMapper.extractTime(dateTime);

        assertEquals("09:05", result, "Should pad single digit hours and minutes with zeros");
    }

    @Test
    void extractTime_null_returnsNull() {
        String result = eventMapper.extractTime(null);

        assertNull(result, "Should return null when dateTime is null");
    }

    @Test
    void extractDate_null_returnsNull() {
        LocalDate result = eventMapper.extractDate(null);

        assertNull(result, "Should return null when dateTime is null");
    }

    @Test
    void extractDate_validDateTime() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 12, 1, 14, 30);

        LocalDate result = eventMapper.extractDate(dateTime);

        assertEquals(LocalDate.of(2026, 12, 1), result, "Should extract date from datetime");
    }

    @Test
    void extractDate_differentTimes() {
        LocalDateTime dateTime1 = LocalDateTime.of(2026, 5, 15, 0, 0);
        LocalDateTime dateTime2 = LocalDateTime.of(2026, 5, 15, 23, 59);

        LocalDate result1 = eventMapper.extractDate(dateTime1);
        LocalDate result2 = eventMapper.extractDate(dateTime2);

        assertEquals(LocalDate.of(2026, 5, 15), result1, "Should extract same date regardless of time");
        assertEquals(LocalDate.of(2026, 5, 15), result2, "Should extract same date regardless of time");
        assertEquals(result1, result2, "Should extract the same date");
    }

    @Test
    void toParticipationStatusDto_accepted() {
        ParticipationStatusDto result = eventMapper.toParticipationStatusDto(EventParticipationStatus.ACCEPTED);

        assertEquals(ParticipationStatusDto.ACCEPTED, result, "Should map ACCEPTED status");
    }

    @Test
    void toParticipationStatusDto_declined() {
        ParticipationStatusDto result = eventMapper.toParticipationStatusDto(EventParticipationStatus.DECLINED);

        assertEquals(ParticipationStatusDto.DECLINED, result, "Should map DECLINED status");
    }

    @Test
    void toParticipationStatusDto_open() {
        ParticipationStatusDto result = eventMapper.toParticipationStatusDto(EventParticipationStatus.OPEN);

        assertEquals(ParticipationStatusDto.OPEN, result, "Should map OPEN status");
    }

    @Test
    void toEvent_withNullLocation() {
        EventWriteDto dto = new EventWriteDto()
                .name("Test Event")
                .date(LocalDate.of(2026, 12, 1))
                .startTime("12:00")
                .endTime("14:00")
                .assemblyTime("11:30")
                .location(null);

        Event result = eventMapper.toEvent(dto);

        assertNotNull(result);
        assertNull(result.getLocation(), "Location should be null when not provided in DTO");
    }

    @Test
    void toEventLocation_withNull_returnsNull() {
        assertNull(eventMapper.toEventLocation(null));
    }

    @Test
    void toEventLocation_mapsAllFields() {
        EventLocationDto dto = new EventLocationDto()
                .name("Arena")
                .street("Main Street")
                .city("Zurich")
                .postcode("8000")
                .country("CH");

        EventLocation result = eventMapper.toEventLocation(dto);

        assertNotNull(result);
        assertEquals("Arena", result.getName());
        assertEquals("Main Street", result.getStreet());
        assertEquals("Zurich", result.getCity());
        assertEquals("8000", result.getPostcode());
        assertEquals("CH", result.getCountry());
    }

    @Test
    void toEventType_withNull_returnsNull() {
        assertNull(eventMapper.toEventType(null));
    }

    @Test
    void toEventType_mapsEnumValue() {
        assertEquals(EventType.MEETING, eventMapper.toEventType(EventTypeDto.MEETING));
    }

    @Test
    void toEvent_withPartialNullTimeFields() {
        EventWriteDto dto = new EventWriteDto()
                .name("Test Event")
                .date(LocalDate.of(2026, 12, 1))
                .startTime("12:00")
                .endTime(null)
                .assemblyTime("11:30");

        Event result = assertDoesNotThrow(() -> eventMapper.toEvent(dto));
        assertNotNull(result);
        assertNull(result.getEndTime());
        assertEquals(LocalDateTime.of(2026, 12, 1, 11, 30), result.getAssemblyTime());

        dto.setEndTime("14:00");
        dto.setStartTime(null);

        assertThrows(ApiException.class, () -> eventMapper.toEvent(dto));
    }

    @Test
    void updateEventFromDto_updatesFieldsAndClearsOptionalFields() {
        Event target = new Event("Old Event", "Old Description", LocalDateTime.of(2026, 12, 1, 10, 0));
        target.setType(EventType.TRAINING);
        target.setEndTime(LocalDateTime.of(2026, 12, 1, 12, 0));
        target.setAssemblyTime(LocalDateTime.of(2026, 12, 1, 9, 30));
        target.setLocation(new EventLocation("Old Hall", "Old Street", "Old City", "3000", "CH"));
        target.setRegistrationDeadline(LocalDate.of(2026, 11, 20));
        target.setMaterial("Old Material");
        target.setMisc("Old Misc");

        EventWriteDto source = new EventWriteDto()
                .name("Updated Event")
                .description("Updated Description")
                .type(EventTypeDto.MEETING)
                .date(LocalDate.of(2026, 12, 3))
                .startTime("18:15")
                .endTime(null)
                .assemblyTime(null)
                .location(new EventLocationDto()
                        .name("New Hall")
                        .street("New Street")
                        .city("New City")
                        .postcode("9000")
                        .country("CH"))
                .registrationDeadline(LocalDate.of(2026, 11, 30))
                .material("Updated Material")
                .misc("Updated Misc");

        eventMapper.updateEventFromDto(source, target);

        assertEquals("Updated Event", target.getName());
        assertEquals("Updated Description", target.getDescription());
        assertEquals(EventType.MEETING, target.getType());
        assertEquals(LocalDateTime.of(2026, 12, 3, 18, 15), target.getStartTime());
        assertNull(target.getEndTime());
        assertNull(target.getAssemblyTime());
        assertEquals("New Hall", target.getLocation().getName());
        assertEquals(LocalDate.of(2026, 11, 30), target.getRegistrationDeadline());
        assertEquals("Updated Material", target.getMaterial());
        assertEquals("Updated Misc", target.getMisc());
    }

    @Test
    void toEventDto_withoutInvitedGroups() {
        Event testEvent = new Event("Test", "Desc", LocalDateTime.of(2026, 12, 1, 12, 0));
        testEvent.setType(EventType.TRAINING);
        testEvent.setEndTime(LocalDateTime.of(2026, 12, 1, 14, 0));
        testEvent.setLocation(new EventLocation("Name", "Street", "City", "1000", "CH"));

        EventDto result = eventMapper.toEventDto(testEvent, null);

        assertNotNull(result);
        assertEquals(0, result.getInvitedGroups().size(), "Should have no invited groups");
    }

    @Test
    void toEventStatisticsDto_singleStatus() {
        Set<EventEntry> entries = new HashSet<>();
        EventEntry entry = new EventEntry();
        entry.setStatus(EventParticipationStatus.OPEN);
        entries.add(entry);

        EventStatisticsDto result = eventMapper.toEventStatisticsDto(entries);

        assertNotNull(result);
        assertEquals(1, result.getTotalInvited());
        assertEquals(0, result.getAccepted());
        assertEquals(0, result.getDeclined());
        assertEquals(1, result.getOpen());
    }

    @Test
    void toEventParticipationStatusDto_mapStatus() {
        assertEquals(
                ParticipationStatusDto.ACCEPTED,
                eventMapper.toParticipationStatusDto(EventParticipationStatus.ACCEPTED));
        assertEquals(
                ParticipationStatusDto.DECLINED,
                eventMapper.toParticipationStatusDto(EventParticipationStatus.DECLINED));
        assertEquals(ParticipationStatusDto.OPEN, eventMapper.toParticipationStatusDto(EventParticipationStatus.OPEN));
    }

    @Test
    void toEventStatisticsDto_withNullStatus_throwsNullPointerException() {
        EventEntry entry = mock(EventEntry.class);
        when(entry.getStatus()).thenReturn(null);
        Set<EventEntry> entries = Set.of(entry);
        ApiException ex = assertThrows(ApiException.class, () -> eventMapper.toEventStatisticsDto(entries));
        assertEquals(ErrorCode.EVENT_PARTICIPATION_STATUS_UNKNOWN, ex.getErrorCode());
    }
}
