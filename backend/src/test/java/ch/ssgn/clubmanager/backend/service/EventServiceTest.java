package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.EventEntry;
import ch.ssgn.clubmanager.backend.entity.EventLocation;
import ch.ssgn.clubmanager.backend.entity.EventParticipationStatus;
import ch.ssgn.clubmanager.backend.entity.EventType;
import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.mapper.EventMapper;
import ch.ssgn.clubmanager.backend.mapper.EventMapperImpl;
import ch.ssgn.clubmanager.backend.model.EventDetailDto;
import ch.ssgn.clubmanager.backend.model.EventDto;
import ch.ssgn.clubmanager.backend.model.EventLocationDto;
import ch.ssgn.clubmanager.backend.model.EventPageDto;
import ch.ssgn.clubmanager.backend.model.EventParticipantDto;
import ch.ssgn.clubmanager.backend.model.EventSearchRequestDto;
import ch.ssgn.clubmanager.backend.model.EventStatisticsDto;
import ch.ssgn.clubmanager.backend.model.EventTypeDto;
import ch.ssgn.clubmanager.backend.model.EventWriteDto;
import ch.ssgn.clubmanager.backend.model.ParticipationStatusDto;
import ch.ssgn.clubmanager.backend.model.SetEventParticipationRequestDto;
import ch.ssgn.clubmanager.backend.repository.EventRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class EventServiceTest {

    private static final UUID DELETE_EVENT_ID = UUID.fromString("e9999999-9999-9999-9999-999999999999");
    private static final UUID DELETING_USER_ACCOUNT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID PARTICIPANT_ONE_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PARTICIPANT_TWO_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final UUID EVENT_ID = UUID.fromString("e1111111-1111-1111-1111-111111111111");
    private static final UUID GROUP_ID = UUID.fromString("78787878-7878-7878-7878-787878787878");
    private static final UUID REQUESTER_USER_ACCOUNT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID REQUESTER_MEMBER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID INVITED_MEMBER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID ORGANISER_MEMBER_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID GROUP_ID_1 = UUID.fromString("78787878-7878-7878-7878-787878787878");
    private static final UUID GROUP_ID_2 = UUID.fromString("87878787-8787-8787-8787-878787878787");
    private static final UUID MEMBER_ID_1 = UUID.fromString("55555555-5555-5555-5555-555555555555");
    private static final UUID MEMBER_ID_2 = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final EventLocationDto LOCATION_DTO = new EventLocationDto()
            .name("Test Location")
            .street("Test Street")
            .city("Test City")
            .postcode("8000")
            .country("CH");

    @Mock
    private EventRepository eventRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private MemberService memberService;

    @Mock
    private GroupService groupService;

    @Mock
    private UserAccount requesterUserAccountMock;

    private final EventMapper eventMapper = new EventMapperImpl();

    private EventService eventService;
    private Member deletingMember;
    private Member participantOne;
    private Member participantTwo;
    private Event deleteEvent;
    private Group visibleGroup;
    private EventWriteDto eventWriteDto;
    private Event createdEvent;
    private Member organiserMember;
    private Group group1;
    private Group group2;
    private Member member1;
    private Member member2;
    private Member requesterMember;
    private Event getEventTestEvent;

    @BeforeEach
    void setUp() {
        eventService = new EventService(
                eventRepository, memberRepository, emailService, eventMapper, memberService, groupService);

        deletingMember = createMember(DELETING_USER_ACCOUNT_ID, "Trainer", "One", "trainer.one@example.com");
        participantOne = createMember(PARTICIPANT_ONE_ID, "Alice", "Artist", "alice.artist@example.com");
        participantTwo = createMember(PARTICIPANT_TWO_ID, "Bob", "Balance", "bob.balance@example.com");

        deleteEvent = new Event("Fruehlingsshow", "Generalprobe", LocalDateTime.of(2026, 5, 1, 8, 0));
        deleteEvent.setEndTime(LocalDateTime.of(2026, 5, 1, 10, 0));
        ReflectionTestUtils.setField(deleteEvent, "id", DELETE_EVENT_ID);

        visibleGroup = new Group("Visible Group", "Shown in event", "VIS");
        deleteEvent.inviteGroup(visibleGroup);

        requesterMember = new Member("Anna", "Admin", "anna.admin@example.com");
        requesterMember.setPhone("+41 79 111 11 11");
        ReflectionTestUtils.setField(requesterMember, "id", REQUESTER_MEMBER_ID);

        organiserMember = new Member("Tina", "Trainer", "tina.trainer@example.com");
        organiserMember.setPhone("+41 79 333 33 33");
        ReflectionTestUtils.setField(organiserMember, "id", ORGANISER_MEMBER_ID);

        Member invitedMember = new Member("Ben", "Member", "ben.member@example.com");
        invitedMember.setPhone("+41 79 222 22 22");
        ReflectionTestUtils.setField(invitedMember, "id", INVITED_MEMBER_ID);
        group1 = new Group("Group 1", "Description 1", "G1");
        ReflectionTestUtils.setField(group1, "id", GROUP_ID_1);
        group2 = new Group("Group 2", "Description 2", "G2");
        ReflectionTestUtils.setField(group2, "id", GROUP_ID_2);
        member1 = new Member("Member", "One", "member1@example.com");
        ReflectionTestUtils.setField(member1, "id", MEMBER_ID_1);
        member2 = new Member("Member", "Two", "member2@example.com");
        ReflectionTestUtils.setField(member2, "id", MEMBER_ID_2);
        group1.addMember(member1, false);
        group1.addMember(member2, false);
        group2.addMember(member2, false);

        LocalDate date = LocalDate.of(2026, 12, 1);
        eventWriteDto = new EventWriteDto()
                .name("Test Event")
                .description("This is a test event.")
                .type(EventTypeDto.COMPETITION)
                .date(date)
                .startTime("12:00")
                .endTime("14:00")
                .assemblyTime("11:30")
                .location(LOCATION_DTO)
                .registrationDeadline(date.minusDays(7))
                .invitedGroupIds(List.of(GROUP_ID_1, GROUP_ID_2))
                .invitedMemberIds(List.of(MEMBER_ID_1, MEMBER_ID_2))
                .organiserId(ORGANISER_MEMBER_ID)
                .material("Water, Snacks")
                .misc("Bring your own towel");

        createdEvent = spy(new Event("Test Event", "This is a test event.", LocalDateTime.of(2026, 12, 1, 12, 0)));
        createdEvent.setType(EventType.COMPETITION);
        createdEvent.setLocation(new EventLocation("Test Location", "Test Street", "Test City", "8000", "CH"));
        createdEvent.setOrganiser(organiserMember);

        Group invitedGroup = new Group("Test Group", "Event visibility group", "TST");
        invitedGroup.setColor("#112233");
        ReflectionTestUtils.setField(invitedGroup, "id", GROUP_ID);

        getEventTestEvent =
                new Event("Training Tuesday", "Weekly training session", LocalDateTime.of(2026, 5, 10, 16, 30));
        getEventTestEvent.setEndTime(LocalDateTime.of(2026, 5, 10, 18, 0));
        getEventTestEvent.setLocation(new EventLocation("Sporthalle Mitte", "Test Street", "Test City", "12345", "CH"));
        getEventTestEvent.setOrganiser(organiserMember);
        getEventTestEvent.inviteGroup(invitedGroup);
        getEventTestEvent.inviteMember(requesterMember);
        getEventTestEvent.setParticipationStatus(requesterMember, EventParticipationStatus.ACCEPTED);
        getEventTestEvent.inviteMember(organiserMember);
        getEventTestEvent.setParticipationStatus(organiserMember, EventParticipationStatus.ACCEPTED);
        getEventTestEvent.inviteMember(invitedMember);
        getEventTestEvent.setParticipationStatus(invitedMember, EventParticipationStatus.DECLINED);
        ReflectionTestUtils.setField(getEventTestEvent, "id", EVENT_ID);
    }

    @Test
    void deleteById_rejectsNullEventId() {
        assertThrows(ApiException.class, () -> eventService.deleteById(null, requesterUserAccountMock));

        verifyNoInteractions(eventRepository, memberRepository, emailService, memberService, groupService);
    }

    @Test
    void deleteById_throwsNotFoundWhenEventDoesNotExist() {
        when(eventRepository.findById(DELETE_EVENT_ID)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> eventService.deleteById(DELETE_EVENT_ID, requesterUserAccountMock));

        verify(eventRepository).findById(DELETE_EVENT_ID);
        verify(memberRepository, never()).findByUserAccountId(any());
        verifyNoInteractions(emailService, memberService, groupService);
    }

    @Test
    void deleteById_deletesEventClearsInvitedGroupsAndNotifiesParticipants_whenDeletedByAdmin() {
        when(requesterUserAccountMock.getId()).thenReturn(DELETING_USER_ACCOUNT_ID);
        when(requesterUserAccountMock.getRole()).thenReturn(Role.ADMIN);
        when(eventRepository.findById(DELETE_EVENT_ID)).thenReturn(Optional.of(deleteEvent));
        when(memberRepository.findByUserAccountId(DELETING_USER_ACCOUNT_ID)).thenReturn(Optional.of(deletingMember));
        deleteEvent.setOrganiser(participantOne);

        deleteEvent.inviteMember(participantOne);
        deleteEvent.inviteMember(participantOne);
        deleteEvent.inviteMember(participantTwo);

        eventService.deleteById(DELETE_EVENT_ID, requesterUserAccountMock);

        assertTrue(deleteEvent.getInvitedGroups().isEmpty());
        assertFalse(visibleGroup.getVisibleEvents().contains(deleteEvent));
        verify(emailService)
                .notifyParticipantsAboutEventDeletion(
                        eq(deleteEvent),
                        eq(deletingMember),
                        argThat(participants -> participants.size() == 2
                                && participants.contains(participantOne)
                                && participants.contains(participantTwo)));
        verify(eventRepository).delete(deleteEvent);
        verify(eventRepository).flush();
        verify(memberRepository).findByUserAccountId(DELETING_USER_ACCOUNT_ID);
    }

    @Test
    void deleteById_deletesEvent_whenDeletedByOrganiser() {
        when(requesterUserAccountMock.getId()).thenReturn(DELETING_USER_ACCOUNT_ID);
        when(requesterUserAccountMock.getRole()).thenReturn(Role.TRAINER);
        when(eventRepository.findById(DELETE_EVENT_ID)).thenReturn(Optional.of(deleteEvent));
        when(memberRepository.findByUserAccountId(DELETING_USER_ACCOUNT_ID)).thenReturn(Optional.of(deletingMember));
        deleteEvent.setOrganiser(deletingMember);

        eventService.deleteById(DELETE_EVENT_ID, requesterUserAccountMock);

        verify(emailService).notifyParticipantsAboutEventDeletion(eq(deleteEvent), eq(deletingMember), any());
        verify(eventRepository).delete(deleteEvent);
        verify(eventRepository).flush();
    }

    @Test
    void deleteById_throwsForbidden_whenDeletedByTrainerWhoIsNotOrganiser() {
        when(requesterUserAccountMock.getId()).thenReturn(DELETING_USER_ACCOUNT_ID);
        when(requesterUserAccountMock.getRole()).thenReturn(Role.TRAINER);
        when(eventRepository.findById(DELETE_EVENT_ID)).thenReturn(Optional.of(deleteEvent));
        when(memberRepository.findByUserAccountId(DELETING_USER_ACCOUNT_ID)).thenReturn(Optional.of(deletingMember));
        deleteEvent.setOrganiser(participantOne);

        ApiException exception = assertThrows(
                ApiException.class, () -> eventService.deleteById(DELETE_EVENT_ID, requesterUserAccountMock));

        assertEquals(ErrorCode.INSUFFICIENT_PERMISSIONS, exception.getErrorCode());
        verify(memberRepository).findByUserAccountId(DELETING_USER_ACCOUNT_ID);
        verifyNoInteractions(emailService);
        verify(eventRepository, never()).delete((Event) any());
        verify(eventRepository, never()).flush();
    }

    @Test
    void createEvent_successfullyCreatesEventWithAllDetails() {
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_1)).thenReturn(group1);
        when(groupService.findEntityById(GROUP_ID_2)).thenReturn(group2);
        when(memberService.findEntityById(MEMBER_ID_1)).thenReturn(member1);
        when(memberService.findEntityById(MEMBER_ID_2)).thenReturn(member2);
        when(eventRepository.save(any())).thenReturn(createdEvent);

        EventDto result = eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID);

        assertNotNull(result);
        assertEquals("Test Event", result.getName());
        verify(memberService, times(3)).findEntityById(any());
        verify(groupService, times(2)).findEntityById(any());
        verify(eventRepository).save(any());
    }

    @Test
    void createEvent_createsEventWithNoGroups() {
        EventWriteDto writeDto = createEventWriteDtoWithoutGroups();

        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(memberService.findEntityById(MEMBER_ID_1)).thenReturn(member1);
        when(eventRepository.save(any())).thenReturn(createdEvent);

        EventDto result = eventService.createEvent(writeDto, REQUESTER_USER_ACCOUNT_ID);

        assertNotNull(result);
        verify(createdEvent, never()).inviteGroup(any());
        verify(groupService, never()).findEntityById(any());
        verify(eventRepository).save(any());
    }

    @Test
    void createEvent_createsEventWithNoMembers() {
        EventWriteDto writeDto = createEventWriteDtoWithoutMembers();

        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_1)).thenReturn(group1);
        when(eventRepository.save(any())).thenReturn(createdEvent);

        EventDto result = eventService.createEvent(writeDto, REQUESTER_USER_ACCOUNT_ID);

        assertNotNull(result);
        verify(createdEvent, never()).inviteMember(any());
        verify(memberService).findEntityById(ORGANISER_MEMBER_ID);
        verify(eventRepository).save(any());
    }

    @Test
    void createEvent_createsEventWithNoGroupsAndNoMembers() {
        EventWriteDto writeDto = createEventWriteDtoWithoutGroupsAndMembers();

        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(eventRepository.save(any())).thenReturn(createdEvent);

        EventDto result = eventService.createEvent(writeDto, REQUESTER_USER_ACCOUNT_ID);

        assertNotNull(result);
        verify(groupService, never()).findEntityById(any());
        verify(memberService).findEntityById(ORGANISER_MEMBER_ID);
        verify(eventRepository).save(any());
    }

    @Test
    void createEvent_createsEventWithNoOrganiser_requesterUserAccountIdIsUsed() {
        EventWriteDto writeDto = createEventWriteDtoWithoutGroupsAndMembers();
        writeDto.setOrganiserId(null);

        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);
        when(eventRepository.save(any())).thenReturn(createdEvent);

        EventDto result = eventService.createEvent(writeDto, REQUESTER_USER_ACCOUNT_ID);

        assertNotNull(result);
        verify(groupService, never()).findEntityById(any());
        verify(memberService).findEntityById(REQUESTER_USER_ACCOUNT_ID);
        verify(eventRepository).save(any());
    }

    @Test
    void createEvent_throwsException_whenOrganiserNotFound() {
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenThrow(new ApiException(ErrorCode.MEMBER_NOT_FOUND));

        ApiException exception = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));

        assertEquals(ErrorCode.MEMBER_NOT_FOUND, exception.getErrorCode());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEvent_throwsException_whenGroupNotFound() {
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_1)).thenThrow(new ApiException(ErrorCode.GROUP_NOT_FOUND));

        ApiException exception = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));

        assertEquals(ErrorCode.GROUP_NOT_FOUND, exception.getErrorCode());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEvent_throwsExceptionWhenGroupNotFound() {
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_1)).thenThrow(new ApiException(ErrorCode.GROUP_NOT_FOUND));

        assertThrows(ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));

        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEvent_throwsExceptionWhenMemberNotFound() {
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_1)).thenReturn(group1);
        when(groupService.findEntityById(GROUP_ID_2)).thenReturn(group2);
        when(memberService.findEntityById(MEMBER_ID_1)).thenThrow(new ApiException(ErrorCode.MEMBER_NOT_FOUND));

        assertThrows(ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));

        verify(eventRepository, never()).save(any());
    }

    @Test
    void createEvent_throwsExceptionWhenInvalidDates() {
        eventWriteDto.setDate(LocalDate.now().minusDays(1));
        ApiException exception1 = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));
        assertEquals(ErrorCode.EVENT_DATE_PAST, exception1.getErrorCode());

        eventWriteDto.setDate(LocalDate.now().plusDays(1));

        eventWriteDto.setStartTime("14:00");
        eventWriteDto.setEndTime("12:00");
        ApiException exception2 = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));
        assertEquals(ErrorCode.EVENT_END_BEFORE_START, exception2.getErrorCode());

        eventWriteDto.setEndTime("14:00");
        ApiException exception3 = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));
        assertEquals(ErrorCode.EVENT_END_BEFORE_START, exception3.getErrorCode());

        eventWriteDto.setStartTime("invalid");
        ApiException exception4 = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));
        assertEquals(ErrorCode.EVENT_TIME_FORMATTING, exception4.getErrorCode());

        eventWriteDto.setStartTime("12:00");
        eventWriteDto.setEndTime("invalid");
        ApiException exception5 = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));
        assertEquals(ErrorCode.EVENT_TIME_FORMATTING, exception5.getErrorCode());

        eventWriteDto.setEndTime("14:00");
        eventWriteDto.setAssemblyTime("invalid");
        ApiException exception6 = assertThrows(
                ApiException.class, () -> eventService.createEvent(eventWriteDto, REQUESTER_USER_ACCOUNT_ID));
        assertEquals(ErrorCode.EVENT_TIME_FORMATTING, exception6.getErrorCode());

        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_updatesFieldsAndPreservesParticipationStatuses() {
        Event existingEvent = new Event("Existing Event", "Old Description", LocalDateTime.of(2026, 12, 1, 10, 0));
        ReflectionTestUtils.setField(existingEvent, "id", EVENT_ID);
        existingEvent.setType(EventType.TRAINING);
        existingEvent.setEndTime(LocalDateTime.of(2026, 12, 1, 12, 0));
        existingEvent.setAssemblyTime(LocalDateTime.of(2026, 12, 1, 9, 30));
        existingEvent.setLocation(new EventLocation("Old Hall", "Old Street", "Old City", "3000", "CH"));
        existingEvent.setRegistrationDeadline(LocalDate.of(2026, 11, 20));
        existingEvent.setOrganiser(organiserMember);
        existingEvent.inviteGroup(group1);
        existingEvent.setParticipationStatus(member1, EventParticipationStatus.ACCEPTED);
        existingEvent.setParticipationStatus(member2, EventParticipationStatus.DECLINED);
        existingEvent.inviteMember(requesterMember);
        existingEvent.setParticipationStatus(requesterMember, EventParticipationStatus.ACCEPTED);

        EventWriteDto updateDto = createUpdateEventWriteDto();

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(existingEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_2)).thenReturn(group2);
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);
        when(eventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);

        EventDto result = eventService.updateEvent(EVENT_ID, updateDto, userAccount);

        assertEquals("Updated Event", result.getName());
        assertEquals("Updated Event", existingEvent.getName());
        assertEquals("Updated Description", existingEvent.getDescription());
        assertEquals(EventType.MEETING, existingEvent.getType());
        assertEquals(LocalDateTime.of(2026, 12, 3, 18, 15), existingEvent.getStartTime());
        assertEquals(LocalDateTime.of(2026, 12, 3, 20, 0), existingEvent.getEndTime());
        assertEquals(LocalDateTime.of(2026, 12, 3, 17, 45), existingEvent.getAssemblyTime());
        assertEquals("New Hall", existingEvent.getLocation().getName());
        assertEquals(LocalDate.of(2026, 11, 30), existingEvent.getRegistrationDeadline());
        assertEquals(1, existingEvent.getInvitedGroups().size());
        assertTrue(existingEvent.getInvitedGroups().contains(group2));
        assertFalse(existingEvent.getInvitedGroups().contains(group1));
        assertEquals(2, existingEvent.getEventEntries().size());
        assertEquals(EventParticipationStatus.DECLINED, getParticipationStatus(existingEvent, MEMBER_ID_2));
        assertEquals(
                EventParticipationStatus.ACCEPTED, getParticipationStatus(existingEvent, REQUESTER_USER_ACCOUNT_ID));
        assertNull(getParticipationStatus(existingEvent, MEMBER_ID_1));
        assertNotNull(result.getStatistics());
        assertEquals(1, result.getStatistics().getAccepted());
        assertEquals(1, result.getStatistics().getDeclined());
        assertEquals(0, result.getStatistics().getOpen());
        assertEquals(2, result.getStatistics().getTotalInvited());
    }

    @Test
    void updateEvent_clearsOptionalTimes_whenPayloadOmitsThem() {
        Event existingEvent = new Event("Existing Event", "Old Description", LocalDateTime.of(2026, 12, 1, 10, 0));
        ReflectionTestUtils.setField(existingEvent, "id", EVENT_ID);
        existingEvent.setEndTime(LocalDateTime.of(2026, 12, 1, 12, 0));
        existingEvent.setAssemblyTime(LocalDateTime.of(2026, 12, 1, 9, 30));
        existingEvent.setLocation(new EventLocation("Old Hall", "Old Street", "Old City", "3000", "CH"));
        existingEvent.setOrganiser(organiserMember);

        EventWriteDto updateDto = createUpdateEventWriteDto();
        updateDto.setEndTime(null);
        updateDto.setAssemblyTime(null);

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(existingEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(GROUP_ID_2)).thenReturn(group2);
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);
        when(eventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);

        eventService.updateEvent(EVENT_ID, updateDto, userAccount);

        assertNull(existingEvent.getEndTime());
        assertNull(existingEvent.getAssemblyTime());
    }

    @Test
    void updateEvent_throwsForbidden_whenRequesterIsNotAdminOrOrganiser() {
        Event existingEvent = mock(Event.class);
        when(existingEvent.getOrganiser()).thenReturn(organiserMember);

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(existingEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);

        UserAccount userAccount = setUpUserAccount(Role.TRAINER, REQUESTER_USER_ACCOUNT_ID);

        ApiException exception = assertThrows(
                ApiException.class, () -> eventService.updateEvent(EVENT_ID, createUpdateEventWriteDto(), userAccount));

        assertEquals(HttpStatus.FORBIDDEN, exception.getErrorCode().httpStatus());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_throwsNotFound_whenInvitedGroupDoesNotExist() {
        Event existingEvent = new Event("Existing Event", "Old Description", LocalDateTime.of(2026, 12, 1, 10, 0));
        ReflectionTestUtils.setField(existingEvent, "id", EVENT_ID);
        existingEvent.setOrganiser(organiserMember);
        UUID invalidGroupId = UUID.randomUUID();

        EventWriteDto updateDto = createUpdateEventWriteDto();
        updateDto.setInvitedGroupIds(List.of(invalidGroupId));

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(existingEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(groupService.findEntityById(invalidGroupId)).thenThrow(new ApiException(ErrorCode.GROUP_NOT_FOUND));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);

        assertThrows(ApiException.class, () -> eventService.updateEvent(EVENT_ID, updateDto, userAccount));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void updateEvent_throwsNotFound_whenInvitedMemberDoesNotExist() {
        Event existingEvent = new Event("Existing Event", "Old Description", LocalDateTime.of(2026, 12, 1, 10, 0));
        ReflectionTestUtils.setField(existingEvent, "id", EVENT_ID);
        existingEvent.setOrganiser(organiserMember);
        UUID invalidMemberId = UUID.randomUUID();

        EventWriteDto updateDto = createUpdateEventWriteDto();
        updateDto.setInvitedGroupIds(List.of());
        updateDto.setInvitedMemberIds(List.of(invalidMemberId));

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(existingEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(memberService.findEntityById(invalidMemberId)).thenThrow(new ApiException(ErrorCode.MEMBER_NOT_FOUND));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);

        assertThrows(ApiException.class, () -> eventService.updateEvent(EVENT_ID, updateDto, userAccount));
        verify(eventRepository, never()).save(any());
    }

    @Test
    void getEvent_returnsBaseDetailsWithoutAdminFields_forMemberRole() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);

        EventDetailDto result = eventService.getEvent(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, Role.MEMBER);

        assertEquals(EVENT_ID, result.getId());
        assertEquals("Training Tuesday", result.getName());
        assertEquals("Weekly training session", result.getDescription());
        assertEquals("2026-05-10", result.getDate().toString());
        assertEquals("16:30", result.getStartTime());
        assertEquals("18:00", result.getEndTime());
        assertEquals("Sporthalle Mitte", result.getLocation().getName());
        assertEquals(1, result.getInvitedGroups().size());
        assertEquals(GROUP_ID, result.getInvitedGroups().getFirst().getId());
        assertEquals(ParticipationStatusDto.ACCEPTED, result.getMyParticipation());
        assertNull(result.getStatistics());
        assertNull(result.getParticipants());
        verify(eventRepository).findById(EVENT_ID);
        verify(memberService).findEntityById(REQUESTER_USER_ACCOUNT_ID);
        verifyNoInteractions(emailService, groupService);
    }

    @Test
    void getEvent_returnsStatisticsAndParticipantsForAdminRole() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);

        EventDetailDto result = eventService.getEvent(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, Role.ADMIN);

        assertEquals(2, result.getStatistics().getAccepted());
        assertEquals(1, result.getStatistics().getDeclined());
        assertEquals(0, result.getStatistics().getOpen());
        assertEquals(3, result.getStatistics().getTotalInvited());

        List<EventParticipantDto> participants = result.getParticipants();
        assertEquals(3, participants.size());
        assertEquals(REQUESTER_USER_ACCOUNT_ID, participants.getFirst().getMemberId());
        assertEquals(ParticipationStatusDto.ACCEPTED, participants.getFirst().getStatus());
        assertEquals(INVITED_MEMBER_ID, participants.get(1).getMemberId());
        assertEquals(ParticipationStatusDto.DECLINED, participants.get(1).getStatus());
    }

    @Test
    void getEvent_returnsStatisticsAndParticipantsForOrganizer() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);

        EventDetailDto result = eventService.getEvent(EVENT_ID, ORGANISER_MEMBER_ID, Role.TRAINER);

        assertEquals(2, result.getStatistics().getAccepted());
        assertEquals(1, result.getStatistics().getDeclined());
        assertEquals(0, result.getStatistics().getOpen());
        assertEquals(3, result.getStatistics().getTotalInvited());

        List<EventParticipantDto> participants = result.getParticipants();
        assertEquals(3, participants.size());
        assertEquals(REQUESTER_USER_ACCOUNT_ID, participants.getFirst().getMemberId());
        assertEquals(ParticipationStatusDto.ACCEPTED, participants.getFirst().getStatus());
        assertEquals(INVITED_MEMBER_ID, participants.get(1).getMemberId());
        assertEquals(ParticipationStatusDto.DECLINED, participants.get(1).getStatus());
    }

    @Test
    void getEvent_throwsNotFoundWhenEventDoesNotExist() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> eventService.getEvent(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, Role.ADMIN));
    }

    @Test
    void getEvent_returnsEvent_whenAdmin() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);

        EventDetailDto result = eventService.getEvent(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, Role.ADMIN);

        assertEquals(EVENT_ID, result.getId());
        assertEquals("Training Tuesday", result.getName());
        assertEquals("Weekly training session", result.getDescription());
        assertEquals("2026-05-10", result.getDate().toString());
        assertEquals("16:30", result.getStartTime());
        assertEquals("18:00", result.getEndTime());
        assertEquals("Sporthalle Mitte", result.getLocation().getName());
        assertEquals(1, result.getInvitedGroups().size());
    }

    @Test
    void getEvent_returnsEvent_whenOrganizer() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);

        EventDetailDto result = eventService.getEvent(EVENT_ID, ORGANISER_MEMBER_ID, Role.TRAINER);

        assertEquals(EVENT_ID, result.getId());
        assertEquals("Training Tuesday", result.getName());
        assertEquals("Weekly training session", result.getDescription());
    }

    @Test
    void getEvent_returnsEvent_whenInvitedMember() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);

        EventDetailDto result = eventService.getEvent(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, Role.MEMBER);

        assertEquals(EVENT_ID, result.getId());
        assertEquals("Training Tuesday", result.getName());
        assertEquals("Weekly training session", result.getDescription());
    }

    @Test
    void getEvent_throwsForbidden_whenRequesterIsNotAdminOrParticipating() {
        Member member = createMember(UUID.randomUUID(), "Non", "Participant", "non.participant@test.ch");

        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(member);

        ApiException exception = assertThrows(
                ApiException.class, () -> eventService.getEvent(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, Role.MEMBER));
        assertEquals(HttpStatus.FORBIDDEN, exception.getErrorCode().httpStatus());
    }

    @Test
    void getEventStatistics_returnsAggregatedStatisticsForAdminUser() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        UserAccount statisticsRequesterUserAccount =
                createUserAccount(REQUESTER_USER_ACCOUNT_ID, "anna.admin@example.com", Role.ADMIN);

        EventStatisticsDto result = eventService.getEventStatistics(EVENT_ID, statisticsRequesterUserAccount);

        assertEquals(2, result.getAccepted());
        assertEquals(1, result.getDeclined());
        assertEquals(0, result.getOpen());
        assertEquals(3, result.getTotalInvited());
        verify(eventRepository).findById(EVENT_ID);
    }

    @Test
    void getEventStatistics_returnsAggregatedStatisticsForOrganiserTrainer() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        UserAccount organiserUserAccount =
                createUserAccount(ORGANISER_MEMBER_ID, "tina.trainer@example.com", Role.TRAINER);
        when(memberRepository.findByUserAccount(organiserUserAccount)).thenReturn(Optional.ofNullable(organiserMember));

        EventStatisticsDto result = eventService.getEventStatistics(EVENT_ID, organiserUserAccount);

        assertEquals(2, result.getAccepted());
        assertEquals(1, result.getDeclined());
        assertEquals(0, result.getOpen());
        assertEquals(3, result.getTotalInvited());
        verify(eventRepository).findById(EVENT_ID);
        verify(memberRepository).findByUserAccount(organiserUserAccount);
    }

    @Test
    void getEventStatistics_throwsForbiddenForRequesterWhoIsNeitherAdminNorOrganiser() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        UserAccount statisticsRequesterUserAccount =
                createUserAccount(REQUESTER_USER_ACCOUNT_ID, "anna.admin@example.com", Role.TRAINER);
        when(memberRepository.findByUserAccount(statisticsRequesterUserAccount))
                .thenReturn(Optional.ofNullable(requesterMember));

        ApiException exception = assertThrows(
                ApiException.class, () -> eventService.getEventStatistics(EVENT_ID, statisticsRequesterUserAccount));

        assertEquals(ErrorCode.INSUFFICIENT_PERMISSIONS, exception.getErrorCode());
    }

    @Test
    void getEventStatistics_throwsNotFoundWhenEventDoesNotExist() {
        UserAccount statisticsRequesterUserAccount =
                createUserAccount(REQUESTER_USER_ACCOUNT_ID, "anna.admin@example.com", Role.ADMIN);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());

        assertThrows(
                ApiException.class, () -> eventService.getEventStatistics(EVENT_ID, statisticsRequesterUserAccount));
    }

    @Test
    void listEvent_failsOnInvalidPage() {
        assertThrows(ApiException.class, () -> eventService.listEvents(-1, 10, requesterUserAccountMock));
    }

    @Test
    void listEvent_failsOnInvalidPageSize() {
        assertThrows(ApiException.class, () -> eventService.listEvents(1, 0, requesterUserAccountMock));
        assertThrows(ApiException.class, () -> eventService.listEvents(1, -1, requesterUserAccountMock));
    }

    @Test
    void listEvent_failsOnNullUserAccount() {
        assertThrows(ApiException.class, () -> eventService.listEvents(1, 10, null));
    }

    @Test
    void updateParticipationStatus_updatesStatusSuccessfully_asAdmin() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);
        when(eventRepository.save(any())).thenReturn(getEventTestEvent);

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        SetEventParticipationRequestDto requestDto =
                new SetEventParticipationRequestDto().status(ParticipationStatusDto.DECLINED);

        ParticipationStatusDto result =
                eventService.updateParticipationStatus(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, userAccount, requestDto);

        assertEquals(ParticipationStatusDto.DECLINED, result);
        verify(eventRepository).findById(EVENT_ID);
    }

    @Test
    void updateParticipationStatus_updatesStatusSuccessfully_asMember() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);
        when(eventRepository.save(any())).thenReturn(getEventTestEvent);

        UserAccount userAccount = setUpUserAccount(Role.MEMBER, REQUESTER_USER_ACCOUNT_ID);
        SetEventParticipationRequestDto requestDto =
                new SetEventParticipationRequestDto().status(ParticipationStatusDto.ACCEPTED);

        ParticipationStatusDto result =
                eventService.updateParticipationStatus(EVENT_ID, REQUESTER_USER_ACCOUNT_ID, userAccount, requestDto);

        assertEquals(ParticipationStatusDto.ACCEPTED, result);
        verify(eventRepository).findById(EVENT_ID);
    }

    @Test
    void updateParticipationStatus_updateStatusSuccessfully_asOrganiser() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));
        when(memberService.findEntityById(ORGANISER_MEMBER_ID)).thenReturn(organiserMember);
        when(eventRepository.save(any())).thenReturn(getEventTestEvent);

        UserAccount userAccount = setUpUserAccount(Role.TRAINER, ORGANISER_MEMBER_ID);
        SetEventParticipationRequestDto requestDto =
                new SetEventParticipationRequestDto().status(ParticipationStatusDto.ACCEPTED);

        ParticipationStatusDto result =
                eventService.updateParticipationStatus(EVENT_ID, ORGANISER_MEMBER_ID, userAccount, requestDto);

        assertEquals(ParticipationStatusDto.ACCEPTED, result);
        verify(eventRepository).findById(EVENT_ID);
    }

    @Test
    void updateParticipationStatus_throwsNotFound_whenEventDoesNotExist() {
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.empty());
        when(memberService.findEntityById(REQUESTER_USER_ACCOUNT_ID)).thenReturn(requesterMember);

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        SetEventParticipationRequestDto requestDto =
                new SetEventParticipationRequestDto().status(ParticipationStatusDto.ACCEPTED);

        assertThrows(
                ApiException.class,
                () -> eventService.updateParticipationStatus(EVENT_ID, REQUESTER_MEMBER_ID, userAccount, requestDto));
    }

    @Test
    void updateParticipationStatus_throwsForbidden_whenRequestingMemberIsNotSelectedMember() {
        when(memberService.findEntityById(MEMBER_ID_1)).thenReturn(requesterMember);
        when(eventRepository.findById(EVENT_ID)).thenReturn(Optional.of(getEventTestEvent));

        UserAccount userAccount = setUpUserAccount(Role.MEMBER, UUID.randomUUID());
        SetEventParticipationRequestDto requestDto =
                new SetEventParticipationRequestDto().status(ParticipationStatusDto.ACCEPTED);

        ApiException responseStatusException = assertThrows(
                ApiException.class,
                () -> eventService.updateParticipationStatus(EVENT_ID, MEMBER_ID_1, userAccount, requestDto));

        assertEquals(
                HttpStatus.FORBIDDEN, responseStatusException.getErrorCode().httpStatus());
        verify(eventRepository, never()).save(any());
    }

    @Test
    void searchEvents_throwsException_whenUserAccountIsNull() {
        assertThrows(ApiException.class, () -> eventService.searchEvents(null, requesterUserAccountMock));
    }

    @Test
    void searchEvents_throwsException_whenPageIsInvalid() {
        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setPage(0);
        request.setSize(20);

        ApiException exception =
                assertThrows(ApiException.class, () -> eventService.searchEvents(request, requesterUserAccountMock));
        assertEquals(ErrorCode.PAGE_NUMBER_NOT_POSITIVE, exception.getErrorCode());
    }

    @Test
    void searchEvents_throwsException_whenSizeIsInvalid() {
        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setPage(1);
        request.setSize(0);

        ApiException exception =
                assertThrows(ApiException.class, () -> eventService.searchEvents(request, requesterUserAccountMock));
        assertEquals(ErrorCode.PAGE_SIZE_NOT_POSITIVE, exception.getErrorCode());
    }

    @Test
    void searchEvents_adminSearchByName_returnsMatchingEvents() {
        Event event1 = new Event("Training Tuesday", "Weekly training", LocalDateTime.of(2026, 5, 10, 16, 30));
        ReflectionTestUtils.setField(event1, "id", UUID.randomUUID());
        event1.setLocation(new EventLocation("Sporthalle", "Street", "City", "8000", "CH"));

        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setSearchString("Training");
        request.setPage(1);
        request.setSize(20);

        Specification<Event> eventSpecification = ArgumentMatchers.any();
        Pageable pageable = PageRequest.of(0, 20);

        when(eventRepository.findAll(eventSpecification, eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(event1), PageRequest.of(0, 20), 1));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        EventPageDto result = eventService.searchEvents(request, userAccount);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Training Tuesday", result.getContent().getFirst().getName());
        assertEquals(1, result.getPageNumber());
        assertEquals(20, result.getPageSize());
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
    }

    @Test
    void searchEvents_adminFilterByGroup_returnsGroupEvents() {
        Event event1 = new Event("Event 1", "Description", LocalDateTime.of(2026, 5, 10, 16, 30));
        ReflectionTestUtils.setField(event1, "id", UUID.randomUUID());

        Event event2 = new Event("Event 2", "Description", LocalDateTime.of(2026, 6, 15, 10, 0));
        ReflectionTestUtils.setField(event2, "id", UUID.randomUUID());

        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setGroupId(GROUP_ID);
        request.setPage(1);
        request.setSize(20);

        Specification<Event> eventSpecification = ArgumentMatchers.any();
        Pageable pageable = PageRequest.of(0, 20);

        when(eventRepository.findAll(eventSpecification, eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(event1, event2), PageRequest.of(0, 20), 2));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        EventPageDto result = eventService.searchEvents(request, userAccount);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        assertEquals(2, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
    }

    @Test
    void searchEvents_adminSearchNameAndGroup_returnsCombinedResults() {
        Event event1 = new Event("Training Event", "Description", LocalDateTime.of(2026, 5, 10, 16, 30));
        ReflectionTestUtils.setField(event1, "id", UUID.randomUUID());

        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setSearchString("Training");
        request.setGroupId(GROUP_ID);
        request.setPage(1);
        request.setSize(20);

        Specification<Event> eventSpecification = ArgumentMatchers.any();
        Pageable pageable = PageRequest.of(0, 20);

        when(eventRepository.findAll(eventSpecification, eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(event1), PageRequest.of(0, 20), 1));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        EventPageDto result = eventService.searchEvents(request, userAccount);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("Training Event", result.getContent().getFirst().getName());
    }

    @Test
    void searchEvents_adminNoFilters_returnsAllEvents() {
        Event event1 = new Event("Event 1", "Description", LocalDateTime.of(2026, 5, 10, 16, 30));
        ReflectionTestUtils.setField(event1, "id", UUID.randomUUID());

        Event event2 = new Event("Event 2", "Description", LocalDateTime.of(2026, 6, 15, 10, 0));
        ReflectionTestUtils.setField(event2, "id", UUID.randomUUID());

        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setPage(1);
        request.setSize(20);

        Specification<Event> eventSpecification = ArgumentMatchers.any();
        Pageable pageable = PageRequest.of(0, 20);

        when(eventRepository.findAll(eventSpecification, eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(event1, event2), PageRequest.of(0, 20), 2));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        EventPageDto result = eventService.searchEvents(request, userAccount);

        assertNotNull(result);
        assertEquals(2, result.getContent().size());
        assertEquals(2, result.getTotalElements());
    }

    @Test
    void searchEvents_adminSearchWithCaseInsensitiveString_returnsMatches() {
        Event event1 = new Event("TRAINING SESSION", "Description", LocalDateTime.of(2026, 5, 10, 16, 30));
        ReflectionTestUtils.setField(event1, "id", UUID.randomUUID());

        EventSearchRequestDto request = new EventSearchRequestDto();
        request.setSearchString("training");
        request.setPage(1);
        request.setSize(20);

        Specification<Event> eventSpecification = ArgumentMatchers.any();
        Pageable pageable = PageRequest.of(0, 20);

        when(eventRepository.findAll(eventSpecification, eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(event1), PageRequest.of(0, 20), 1));

        UserAccount userAccount = setUpUserAccount(Role.ADMIN, REQUESTER_USER_ACCOUNT_ID);
        EventPageDto result = eventService.searchEvents(request, userAccount);

        assertNotNull(result);
        assertEquals(1, result.getContent().size());
        assertEquals("TRAINING SESSION", result.getContent().getFirst().getName());
        assertEquals(1, result.getPageNumber());
        assertEquals(20, result.getPageSize());
        assertEquals(1, result.getTotalElements());
        assertEquals(1, result.getTotalPages());
    }

    private static EventWriteDto createEventWriteDtoWithoutGroups() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        return new EventWriteDto()
                .name("Test Event")
                .description("This is a test event.")
                .type(EventTypeDto.COMPETITION)
                .date(date)
                .startTime("12:00")
                .endTime("14:00")
                .assemblyTime("11:30")
                .location(LOCATION_DTO)
                .registrationDeadline(date.minusDays(7))
                .invitedGroupIds(List.of())
                .invitedMemberIds(List.of(MEMBER_ID_1))
                .organiserId(ORGANISER_MEMBER_ID)
                .material("Water, Snacks")
                .misc("Bring your own towel");
    }

    private static EventWriteDto createEventWriteDtoWithoutMembers() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        return new EventWriteDto()
                .name("Test Event")
                .description("This is a test event.")
                .type(EventTypeDto.COMPETITION)
                .date(date)
                .startTime("12:00")
                .endTime("14:00")
                .assemblyTime("11:30")
                .location(LOCATION_DTO)
                .registrationDeadline(date.minusDays(7))
                .invitedGroupIds(List.of(GROUP_ID_1))
                .invitedMemberIds(List.of())
                .organiserId(ORGANISER_MEMBER_ID)
                .material("Water, Snacks")
                .misc("Bring your own towel");
    }

    private static EventWriteDto createEventWriteDtoWithoutGroupsAndMembers() {
        LocalDate date = LocalDate.of(2026, 12, 1);

        return new EventWriteDto()
                .name("Test Event")
                .description("This is a test event.")
                .type(EventTypeDto.COMPETITION)
                .date(date)
                .startTime("12:00")
                .endTime("14:00")
                .assemblyTime("11:30")
                .location(LOCATION_DTO)
                .registrationDeadline(date.minusDays(7))
                .invitedGroupIds(List.of())
                .invitedMemberIds(List.of())
                .organiserId(ORGANISER_MEMBER_ID)
                .material("Water, Snacks")
                .misc("Bring your own towel");
    }

    private static Member createMember(UUID id, String firstName, String lastName, String email) {
        Member member = new Member(firstName, lastName, email);
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }

    private static UserAccount createUserAccount(UUID id, String email, Role role) {
        UserAccount userAccount = new UserAccount(email);
        userAccount.setRole(role);
        ReflectionTestUtils.setField(userAccount, "id", id);
        return userAccount;
    }

    private static EventWriteDto createUpdateEventWriteDto() {
        return new EventWriteDto()
                .name("Updated Event")
                .description("Updated Description")
                .type(EventTypeDto.MEETING)
                .date(LocalDate.of(2026, 12, 3))
                .startTime("18:15")
                .endTime("20:00")
                .assemblyTime("17:45")
                .location(new EventLocationDto()
                        .name("New Hall")
                        .street("New Street")
                        .city("New City")
                        .postcode("9000")
                        .country("CH"))
                .registrationDeadline(LocalDate.of(2026, 11, 30))
                .invitedGroupIds(List.of(GROUP_ID_2))
                .invitedMemberIds(List.of(REQUESTER_MEMBER_ID))
                .organiserId(ORGANISER_MEMBER_ID)
                .material("Updated Material")
                .misc("Updated Misc");
    }

    private static EventParticipationStatus getParticipationStatus(Event event, UUID memberId) {
        return event.getEventEntries().stream()
                .filter(entry -> memberId.equals(entry.getMember().getId()))
                .map(EventEntry::getStatus)
                .findFirst()
                .orElse(null);
    }

    private static UserAccount setUpUserAccount(Role role, UUID id) {
        return createUserAccount(id, "user@example.com", role);
    }
}
