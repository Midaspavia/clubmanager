package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.EventEntry;
import ch.ssgn.clubmanager.backend.entity.EventParticipationStatus;
import ch.ssgn.clubmanager.backend.entity.EventType;
import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.mapper.EventMapper;
import ch.ssgn.clubmanager.backend.model.EventDetailDto;
import ch.ssgn.clubmanager.backend.model.EventDto;
import ch.ssgn.clubmanager.backend.model.EventPageDto;
import ch.ssgn.clubmanager.backend.model.EventSearchRequestDto;
import ch.ssgn.clubmanager.backend.model.EventStatisticsDto;
import ch.ssgn.clubmanager.backend.model.EventWriteDto;
import ch.ssgn.clubmanager.backend.model.ParticipationStatusDto;
import ch.ssgn.clubmanager.backend.model.SetEventParticipationRequestDto;
import ch.ssgn.clubmanager.backend.repository.EventRepository;
import ch.ssgn.clubmanager.backend.repository.EventSpecification;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service for event-specific business logic.
 */
@Service
public class EventService {
    private static final Logger LOGGER = LoggerFactory.getLogger(EventService.class);
    private static final Comparator<EventEntry> EVENT_ENTRY_COMPARATOR = Comparator.comparing(
                    (EventEntry entry) -> entry.getMember().getLastName())
            .thenComparing(entry -> entry.getMember().getFirstName())
            .thenComparing(entry -> entry.getMember().getId());
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE;

    private final EventRepository eventRepository;
    private final MemberRepository memberRepository;
    private final EmailService emailService;
    private final EventMapper eventMapper;
    private final MemberService memberService;
    private final GroupService groupService;

    /**
     * Creates a new event service.
     *
     * @param eventRepository repository for event persistence
     * @param memberRepository repository for resolving members linked to user accounts
     * @param eventMapper mapper for converting event entities to API DTOs
     * @param memberService service for resolving invited and organising members
     * @param groupService service for resolving invited groups
     */
    public EventService(
            EventRepository eventRepository,
            MemberRepository memberRepository,
            EmailService emailService,
            EventMapper eventMapper,
            MemberService memberService,
            GroupService groupService) {
        this.eventRepository = eventRepository;
        this.memberRepository = memberRepository;
        this.emailService = emailService;
        this.eventMapper = eventMapper;
        this.memberService = memberService;
        this.groupService = groupService;
    }

    /**
     * Creates a new event from the given payload.
     *
     * @param eventWriteDto event data from the API
     * @param requesterUserAccountId authenticated requester user account id
     * @return the created event
     */
    @Transactional
    public EventDto createEvent(EventWriteDto eventWriteDto, UUID requesterUserAccountId) {
        LOGGER.info("Creating event with name: {}", eventWriteDto.getName());
        LOGGER.debug("Creating event with payload: {}", eventWriteDto);

        validateEventDates(eventWriteDto);

        UUID organiserId = getOrganiserId(eventWriteDto, requesterUserAccountId);
        Member organiser = memberService.findEntityById(organiserId);

        Event event = eventMapper.toEvent(eventWriteDto);
        event.setOrganiser(organiser);

        for (UUID groupId : eventWriteDto.getInvitedGroupIds()) {
            Group group = groupService.findEntityById(groupId);
            event.inviteGroup(group);
        }

        for (UUID memberId : eventWriteDto.getInvitedMemberIds()) {
            Member member = memberService.findEntityById(memberId);
            event.inviteMember(member);
        }

        Event savedEvent = eventRepository.save(event);
        return eventMapper.toEventDto(savedEvent, null);
    }

    /**
     * Updates an existing event.
     *
     * @param eventId event identifier
     * @param eventWriteDto updated event payload
     * @param requesterUserAccount authenticated user performing the update
     * @return updated event DTO
     */
    @Transactional
    public EventDto updateEvent(UUID eventId, EventWriteDto eventWriteDto, UserAccount requesterUserAccount) {
        LOGGER.info("Updating event {}", eventId);
        LOGGER.debug("Updating event {} with payload: {}", eventId, eventWriteDto);

        Event event = findEventEntityById(eventId);
        assertUpdateAccess(event, requesterUserAccount);
        validateEventDates(eventWriteDto);

        Member organiser = resolveUpdatedOrganiser(event, eventWriteDto);
        eventMapper.updateEventFromDto(eventWriteDto, event);
        event.setOrganiser(organiser);
        event.syncInvitations(resolveInvitedGroups(eventWriteDto), resolveInvitedMembers(eventWriteDto));

        Event savedEvent = eventRepository.save(event);
        return eventMapper.toEventDto(savedEvent, null);
    }

    /**
     * Loads a single event for the authenticated requester.
     *
     * @param eventId                the identifier of the requested event
     * @param requesterUserAccountId the authenticated user account identifier from the JWT
     * @param requesterRole          the authenticated role from the JWT
     * @return the event detail DTO defined by the API contract
     */
    @Transactional(readOnly = true)
    public EventDetailDto getEvent(UUID eventId, UUID requesterUserAccountId, Role requesterRole) {
        Event event = findEventEntityById(eventId);

        Member requesterMember = memberService.findEntityById(requesterUserAccountId);
        if (!hasAccessToEvent(event, requesterMember, requesterRole)) {
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }

        LOGGER.debug(
                "Loading event {} for requester userAccountId={} with role={}",
                eventId,
                requesterUserAccountId,
                requesterRole);

        EventDetailDto eventDetail =
                eventMapper.toEventDetailDto(event, eventMapper.toMyParticipation(event, requesterMember.getId()));

        if (requesterRole == Role.ADMIN || isEventOrganiser(event, requesterMember)) {
            eventDetail.setStatistics(eventMapper.toEventStatisticsDto(event.getEventEntries()));
            eventDetail.setParticipants(eventMapper.toEventParticipantDtos(event.getEventEntries().stream()
                    .sorted(EVENT_ENTRY_COMPARATOR)
                    .toList()));
        } else {
            eventDetail.setStatistics(null);
            eventDetail.setParticipants(null);
        }

        return eventDetail;
    }

    /**
     * Deletes the requested event and notifies invited participants.
     *
     * @param eventId id of the event to delete
     * @param requesterUserAccount the authenticated user account from the JWT performing the deletion
     */
    @Transactional
    public void deleteById(UUID eventId, UserAccount requesterUserAccount) {
        if (eventId == null) {
            throw new ApiException(ErrorCode.EVENT_ID_NULL);
        }

        if (requesterUserAccount == null) {
            throw new ApiException(ErrorCode.USER_ACCOUNT_NULL);
        }

        Event event = findEventEntityById(eventId);
        Member deletingMember = memberRepository
                .findByUserAccountId(requesterUserAccount.getId())
                .orElseThrow(() -> new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND));

        if (requesterUserAccount.getRole() != Role.ADMIN
                && (event.getOrganiser() == null
                        || !deletingMember.getId().equals(event.getOrganiser().getId()))) {
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }
        List<Member> participants = event.getEventEntries().stream()
                .map(EventEntry::getMember)
                .distinct()
                .toList();

        emailService.notifyParticipantsAboutEventDeletion(event, deletingMember, participants);

        List<Group> invitedGroups = List.copyOf(event.getInvitedGroups());
        invitedGroups.forEach(event::removeGroup);
        eventRepository.delete(event);
        eventRepository.flush();

        LOGGER.info("Deleted event '{}' ({}) by user {}", event.getName(), eventId, requesterUserAccount.getId());
    }

    /**
     * Lists events with pagination for the requesting user.
     *
     * @param page Page number for pagination.
     * @param size Page size for pagination.
     * @param userAccount Account of the user requesting the list.
     * @return EventPageDto containing the paginated list of events.
     */
    @Transactional(readOnly = true)
    public EventPageDto listEvents(int page, int size, UserAccount userAccount) {
        if (userAccount == null) {
            LOGGER.warn("User account is null");
            throw new ApiException(ErrorCode.USER_ACCOUNT_NULL);
        }

        validatePage(page, size);

        Pageable pageable = PageRequest.of(page - 1, size);
        Member requesterMember = getRequesterMember(userAccount);
        Role requesterRole = userAccount.getRole();

        Specification<Event> specification = EventSpecification.upcomingEvents();
        if (requesterRole != Role.ADMIN) {
            specification = specification.and(EventSpecification.visibleToMember(requesterMember.getId()));
        }

        Page<Event> eventPage = eventRepository.findAll(specification, pageable);

        List<EventDto> eventDtos = eventPage.getContent().stream()
                .map(event -> eventMapper.toEventDto(event, requesterMember.getId()))
                .toList();

        return new EventPageDto(eventDtos, page, size, (int) eventPage.getTotalElements(), eventPage.getTotalPages());
    }

    /**
     * Searches for events matching the given criteria and that are visible to the requesting user.
     *
     * @param request the search request containing the search criteria
     * @param userAccount the user account of the user requesting the search
     * @return a page of events matching the search criteria and that are visible to the requesting user
     */
    @Transactional(readOnly = true)
    public EventPageDto searchEvents(EventSearchRequestDto request, UserAccount userAccount) {
        if (request == null) {
            LOGGER.warn("searchEvents called with null request");
            throw new ApiException(ErrorCode.EVENT_SEARCH_REQUEST_NULL);
        }

        if (userAccount == null) {
            LOGGER.warn("User account is null");
            throw new ApiException(ErrorCode.USER_ACCOUNT_NULL);
        }

        int page = request.getPage();
        int size = request.getSize();
        validatePage(page, size);

        Pageable pageable = PageRequest.of(page - 1, size);

        String searchString = request.getSearchString();
        UUID groupId = request.getGroupId();
        List<EventType> eventTypes =
                request.getTypes().stream().map(eventMapper::toEventType).toList();

        Page<Event> eventPage;
        if (userAccount.getRole() == Role.ADMIN) {
            eventPage = searchEventsAsAdmin(searchString, groupId, eventTypes, pageable);
        } else {
            Member requesterMember = getRequesterMember(userAccount);
            eventPage = searchEventsMember(searchString, groupId, requesterMember, eventTypes, pageable);
        }

        List<EventDto> eventDtos = eventPage.getContent().stream()
                .map(event -> eventMapper.toEventDto(event, userAccount.getId()))
                .toList();
        return new EventPageDto(eventDtos, page, size, (int) eventPage.getTotalElements(), eventPage.getTotalPages());
    }

    /**
     * Updates the participation status of a member in an event.
     *
     * @param eventId the id of the event
     * @param memberId the id of the member
     * @param requestingMember the user account of the user who is requesting the update
     * @param eventParticipationRequestDto the request containing the new participation status
     * @return the updated participation status
     * @throws ApiException if the requesting member is not an admin and tries to update another
     *                                 member's participation status
     */
    @Transactional
    public ParticipationStatusDto updateParticipationStatus(
            UUID eventId,
            UUID memberId,
            UserAccount requestingMember,
            SetEventParticipationRequestDto eventParticipationRequestDto) {
        LOGGER.info("Updating participation status for event {} and member {}", eventId, memberId);
        LOGGER.debug("Updating participation status with payload: {}", eventParticipationRequestDto);

        Member member = memberService.findEntityById(memberId);
        Event event = findEventEntityById(eventId);

        boolean isRequestingMemberAdmin = requestingMember.getRole() == Role.ADMIN;
        boolean isRequestingMemberUpdatingOwnStatus = requestingMember.getId().equals(member.getId());
        boolean isRequestingMemberOrganiser =
                requestingMember.getId().equals(event.getOrganiser().getId());
        if (!isRequestingMemberAdmin && !isRequestingMemberUpdatingOwnStatus && !isRequestingMemberOrganiser) {
            LOGGER.warn(
                    "User {} with role {} is not allowed to update participation status for member {} in event {}",
                    requestingMember.getId(),
                    requestingMember.getRole(),
                    memberId,
                    eventId);
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }

        EventParticipationStatus eventParticipationStatus =
                eventMapper.toEventParticipationStatus(eventParticipationRequestDto.getStatus());

        if (event.getRegistrationDeadline() != null
                && event.getRegistrationDeadline().isBefore(LocalDate.now())
                && !isRequestingMemberAdmin) {
            LOGGER.warn("Event {} registration is already over", eventId);
            throw new ApiException(ErrorCode.EVENT_REGISTRATION_DEADLINE_PASSED);
        }

        event.setParticipationStatus(member, eventParticipationStatus);

        Event savedEvent = eventRepository.save(event);
        return eventMapper.toMyParticipation(savedEvent, member.getId());
    }

    /**
     * Search events for admin users (no access restrictions).
     *
     * @param searchString the search string to filter events by name or location
     * @param groupId the group ID to filter events by
     * @param pageable pagination information
     * @return a page of events matching the search criteria
     */
    private Page<Event> searchEventsAsAdmin(
            String searchString, UUID groupId, List<EventType> eventTypes, Pageable pageable) {
        Specification<Event> specification = EventSpecification.searchAdminEvents(searchString, groupId, eventTypes);
        return eventRepository.findAll(specification, pageable);
    }

    /**
     * Search events for member users (with access restrictions).
     *
     * @param searchString the search string to filter events by name or location
     * @param groupId the group ID to filter events by
     * @param requesterMember the member requesting the search
     * @param pageable pagination information
     * @return a page of events matching the search criteria and accessible to the requester member
     */
    private Page<Event> searchEventsMember(
            String searchString, UUID groupId, Member requesterMember, List<EventType> eventTypes, Pageable pageable) {
        boolean hasGroup = groupId != null;
        Set<Group> requesterGroups = findRequesterGroups(requesterMember);

        if (hasGroup) {
            Group group = groupService.findEntityById(groupId);
            if (requesterGroups.contains(group)) {
                requesterGroups = Set.of(group);
            } else {
                requesterGroups = Set.of();
            }
        }

        Specification<Event> specification = EventSpecification.searchMemberEvents(
                searchString, groupId, eventTypes, requesterGroups, requesterMember.getId());

        return eventRepository.findAll(specification, pageable);
    }

    /**
     * Loads participation statistics for a single event for the authenticated requester.
     *
     * @param eventId the identifier of the requested event
     * @param requesterUserAccount the authenticated user account from the JWT
     * @return the aggregated event statistics DTO
     */
    public EventStatisticsDto getEventStatistics(UUID eventId, UserAccount requesterUserAccount) {
        Event event = findEventEntityById(eventId);
        if (!hasStatisticsAccess(event, requesterUserAccount)) {
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }
        return eventMapper.toEventStatisticsDto(event.getEventEntries());
    }

    /**
     * Uses the organiser from the request when provided, otherwise falls back to the requester.
     *
     * @param eventWriteDto event payload
     * @param requesterUserAccountId authenticated requester user account id
     * @return organiser member id to resolve
     */
    private static UUID getOrganiserId(EventWriteDto eventWriteDto, UUID requesterUserAccountId) {
        if (eventWriteDto.getOrganiserId() == null) {
            return requesterUserAccountId;
        }
        return eventWriteDto.getOrganiserId();
    }

    /**
     * Checks if the requester has access to the event.
     * @param event event to check access for
     * @param requesterMember requester member
     * @param requesterRole requester role
     *
     * @return true if the requester has access to the event, false otherwise
     */
    private static boolean hasAccessToEvent(Event event, Member requesterMember, Role requesterRole) {
        if (requesterRole == Role.ADMIN) {
            return true;
        }

        if (isEventOrganiser(event, requesterMember)) {
            return true;
        }

        boolean isAllowedToAccess = false;
        for (EventEntry eventEntry : event.getEventEntries()) {
            if (eventEntry.getMember().getId().equals(requesterMember.getId())) {
                isAllowedToAccess = true;
                break;
            }
        }

        return isAllowedToAccess;
    }

    /**
     * Returns whether the requester may view event statistics.
     *
     * @param event requested event
     * @param requesterUserAccount authenticated user account
     * @return {@code true} when the requester may access the statistics
     */
    private boolean hasStatisticsAccess(Event event, UserAccount requesterUserAccount) {
        if (requesterUserAccount.getRole() == Role.ADMIN) {
            return true;
        }

        Member requesterMember = getRequesterMember(requesterUserAccount);
        return isEventOrganiser(event, requesterMember);
    }

    private Member getRequesterMember(UserAccount requesterUserAccount) {
        return memberRepository
                .findByUserAccount(requesterUserAccount)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND));
    }

    private static boolean isEventOrganiser(Event event, Member requesterMember) {
        Member organiser = event.getOrganiser();
        return organiser != null && organiser.getId().equals(requesterMember.getId());
    }

    private void assertUpdateAccess(Event event, UserAccount requesterUserAccount) {
        if (requesterUserAccount.getRole() == Role.ADMIN) {
            return;
        }

        Member requesterMember = memberService.findEntityById(requesterUserAccount.getId());
        if (!isEventOrganiser(event, requesterMember)) {
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }
    }

    private Member resolveUpdatedOrganiser(Event event, EventWriteDto eventWriteDto) {
        if (eventWriteDto.getOrganiserId() == null) {
            return event.getOrganiser();
        }
        return memberService.findEntityById(eventWriteDto.getOrganiserId());
    }

    private Set<Group> resolveInvitedGroups(EventWriteDto eventWriteDto) {
        List<UUID> invitedGroupIds =
                eventWriteDto.getInvitedGroupIds() == null ? List.of() : eventWriteDto.getInvitedGroupIds();
        return invitedGroupIds.stream().map(groupService::findEntityById).collect(Collectors.toSet());
    }

    private Set<Member> resolveInvitedMembers(EventWriteDto eventWriteDto) {
        List<UUID> invitedMemberIds =
                eventWriteDto.getInvitedMemberIds() == null ? List.of() : eventWriteDto.getInvitedMemberIds();
        return invitedMemberIds.stream().map(memberService::findEntityById).collect(Collectors.toSet());
    }

    /**
     * Finds the event entity for the requested identifier.
     *
     * @param eventId the event identifier
     * @return the matching event entity
     */
    private Event findEventEntityById(UUID eventId) {
        return eventRepository.findById(eventId).orElseThrow(() -> new ApiException(ErrorCode.EVENT_NOT_FOUND));
    }

    /**
     * Finds the groups the requester is part of.
     * @param requesterMember a member
     * @return set of all groups the requester is part of
     */
    private static Set<Group> findRequesterGroups(Member requesterMember) {
        return requesterMember.getGroupMemberships().stream()
                .map(GroupMember::getGroup)
                .collect(Collectors.toSet());
    }

    /**
     * Checks if the page number and page size are valid
     * (page number must be >=1, page size must be greater than zero).
     * @param page page number
     * @param size page size
     */
    private static void validatePage(int page, int size) {
        if (page < 1) {
            LOGGER.warn("Invalid page index: {}", page);
            throw new ApiException(ErrorCode.PAGE_NUMBER_NOT_POSITIVE);
        }
        if (size <= 0) {
            LOGGER.warn("Invalid page size: {}", size);
            throw new ApiException(ErrorCode.PAGE_SIZE_NOT_POSITIVE);
        }
    }

    /**
     * Validates event data for correctness.
     *
     * @param eventWriteDto the event data to validate
     */
    private static void validateEventDates(EventWriteDto eventWriteDto) {
        validateEventDate(eventWriteDto);
        validateEventStartAndEndTime(eventWriteDto);
        validateEventAssemblyTime(eventWriteDto);
        validateEventRegistrationDeadline(eventWriteDto);
    }

    /**
     * Validates the registration deadline.
     *
     * @param eventWriteDto the event data to validate
     */
    private static void validateEventRegistrationDeadline(EventWriteDto eventWriteDto) {
        if (eventWriteDto.getRegistrationDeadline() != null) {
            try {
                LocalDate.parse(eventWriteDto.getRegistrationDeadline().toString(), DATE_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new ApiException(ErrorCode.EVENT_DATE_FORMATTING);
            }
        }
    }

    /**
     * Validates the assembly time.
     *
     * @param eventWriteDto the event data to validate
     */
    private static void validateEventAssemblyTime(EventWriteDto eventWriteDto) {
        if (eventWriteDto.getAssemblyTime() != null
                && !eventWriteDto.getAssemblyTime().isEmpty()) {
            try {
                LocalTime.parse(eventWriteDto.getAssemblyTime(), TIME_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new ApiException(ErrorCode.EVENT_TIME_FORMATTING);
            }
        }
    }

    /**
     * Validates start and end times.
     *
     * @param eventWriteDto the event data to validate
     */
    private static void validateEventStartAndEndTime(EventWriteDto eventWriteDto) {
        if (eventWriteDto.getStartTime().isBlank()) {
            throw new ApiException(ErrorCode.EVENT_TIME_NULL);
        }

        LocalTime startTime;
        try {
            startTime = LocalTime.parse(eventWriteDto.getStartTime(), TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new ApiException(ErrorCode.EVENT_TIME_FORMATTING);
        }

        if (eventWriteDto.getEndTime() != null && !eventWriteDto.getEndTime().isEmpty()) {
            LocalTime endTime;
            try {
                endTime = LocalTime.parse(eventWriteDto.getEndTime(), TIME_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new ApiException(ErrorCode.EVENT_TIME_FORMATTING);
            }

            if (endTime.isBefore(startTime) || endTime.equals(startTime)) {
                throw new ApiException(ErrorCode.EVENT_END_BEFORE_START);
            }
        }
    }

    /**
     * Validates the event date.
     *
     * @param eventWriteDto the event data to validate
     */
    private static void validateEventDate(EventWriteDto eventWriteDto) {
        LocalDate eventDate;
        try {
            eventDate = LocalDate.parse(eventWriteDto.getDate().toString(), DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new ApiException(ErrorCode.EVENT_DATE_FORMATTING);
        }

        LocalDate today = LocalDate.now();
        if (eventDate.isBefore(today)) {
            throw new ApiException(ErrorCode.EVENT_DATE_PAST);
        }
    }
}
