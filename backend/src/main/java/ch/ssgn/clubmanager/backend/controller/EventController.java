package ch.ssgn.clubmanager.backend.controller;

import ch.ssgn.clubmanager.backend.api.EventApi;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.model.EventDetailDto;
import ch.ssgn.clubmanager.backend.model.EventDto;
import ch.ssgn.clubmanager.backend.model.EventPageDto;
import ch.ssgn.clubmanager.backend.model.EventSearchRequestDto;
import ch.ssgn.clubmanager.backend.model.EventStatisticsDto;
import ch.ssgn.clubmanager.backend.model.EventWriteDto;
import ch.ssgn.clubmanager.backend.model.ParticipationStatusDto;
import ch.ssgn.clubmanager.backend.model.SetEventParticipation200ResponseDto;
import ch.ssgn.clubmanager.backend.model.SetEventParticipationRequestDto;
import ch.ssgn.clubmanager.backend.security.AuthenticatedUserProvider;
import ch.ssgn.clubmanager.backend.service.EventService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for event endpoints implemented in the backend.
 */
@RestController
public class EventController implements EventApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(EventController.class);
    private final EventService eventService;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    /**
     * Creates a new event controller.
     *
     * @param eventService service for event-related operations
     * @param authenticatedUserProvider provider for the authenticated current user
     */
    public EventController(EventService eventService, AuthenticatedUserProvider authenticatedUserProvider) {
        this.eventService = eventService;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * Returns the event detail for the requested identifier.
     *
     * @param id the identifier of the event to fetch
     * @return the event detail DTO
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','MEMBER')")
    public ResponseEntity<EventDetailDto> getEvent(UUID id) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        LOGGER.info("GET /events/{} called by user {}", id, userAccount.getId());

        EventDetailDto eventDetail = eventService.getEvent(id, userAccount.getId(), userAccount.getRole());
        return ResponseEntity.ok(eventDetail);
    }

    /**
     * Returns the participation statistics for the requested event.
     *
     * @param id the identifier of the event to fetch statistics for
     * @return the aggregated event statistics DTO
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<EventStatisticsDto> getEventStatistics(UUID id) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        LOGGER.info("GET /events/{}/statistics called by user {}", id, userAccount.getId());

        EventStatisticsDto eventStatistics = eventService.getEventStatistics(id, userAccount);
        return ResponseEntity.ok(eventStatistics);
    }

    /**
     * Deletes an event and notifies invited participants.
     *
     * @param id id of the event to delete
     * @return HTTP 204 when the event was deleted successfully
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<Void> deleteEvent(UUID id) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        LOGGER.info("DELETE /events/{} called by user {}", id, userAccount.getId());

        eventService.deleteById(id, userAccount);
        return ResponseEntity.noContent().build();
    }

    /**
     * Creates a new event.
     *
     * @param eventWriteDto the event to create
     * @return the created event
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<EventDto> createEvent(EventWriteDto eventWriteDto) {
        LOGGER.info("POST /events called with event {}", eventWriteDto.getName());
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        EventDto createdEvent = eventService.createEvent(eventWriteDto, userAccount.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(createdEvent);
    }

    /**
     * Updates an existing event.
     * @param id ID of the event to update (required)
     * @param eventWriteDto  The updated event payload (required)
     * @return The updated event.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER')")
    public ResponseEntity<EventDto> updateEvent(UUID id, EventWriteDto eventWriteDto) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        LOGGER.info("PATCH /events/{} called by user {}", id, userAccount.getId());

        EventDto updatedEvent = eventService.updateEvent(id, eventWriteDto, userAccount);
        return ResponseEntity.ok(updatedEvent);
    }

    /**
     * List all events with pagination.
     * @param page  (optional, default to 1)
     * @param size  (optional, default to 20)
     * @return Paged result of events visible to the authenticated user.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','MEMBER')")
    public ResponseEntity<EventPageDto> listEvents(Integer page, Integer size) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();
        LOGGER.info("GET /events called with page {} and size {}", page, size);

        EventPageDto eventPage = eventService.listEvents(page, size, userAccount);
        return ResponseEntity.ok(eventPage);
    }

    /**
     * Search events matching the given criteria and that are visible to the authenticated user.
     * @param eventSearchRequestDto  The search criteria (required)
     * @return List of events matching the search criteria and that are visible to the authenticated user.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','MEMBER')")
    public ResponseEntity<EventPageDto> searchEvents(EventSearchRequestDto eventSearchRequestDto) {
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        LOGGER.info(
                "POST /events/search called with search={} group={} page={} size={}",
                eventSearchRequestDto.getSearchString(),
                eventSearchRequestDto.getGroupId(),
                eventSearchRequestDto.getPage(),
                eventSearchRequestDto.getSize());

        EventPageDto page = eventService.searchEvents(eventSearchRequestDto, userAccount);
        return ResponseEntity.ok(page);
    }

    /**
     * Sets the participation status of a member for an event.
     * @param id ID of the event (required)
     * @param memberId ID of the member (required)
     * @param setEventParticipationRequestDto  (required)
     *
     * @return The updated participation status.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN','TRAINER','MEMBER')")
    public ResponseEntity<SetEventParticipation200ResponseDto> setEventParticipation(
            UUID id, UUID memberId, SetEventParticipationRequestDto setEventParticipationRequestDto) {
        LOGGER.info(
                "POST /events/{}/participation called for member {} with status {}",
                id,
                memberId,
                setEventParticipationRequestDto.getStatus());
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        ParticipationStatusDto participationStatus =
                eventService.updateParticipationStatus(id, memberId, userAccount, setEventParticipationRequestDto);
        return ResponseEntity.ok(new SetEventParticipation200ResponseDto().status(participationStatus));
    }
}
