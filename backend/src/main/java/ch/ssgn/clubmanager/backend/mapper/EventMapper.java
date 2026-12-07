package ch.ssgn.clubmanager.backend.mapper;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.EventEntry;
import ch.ssgn.clubmanager.backend.entity.EventLocation;
import ch.ssgn.clubmanager.backend.entity.EventParticipationStatus;
import ch.ssgn.clubmanager.backend.entity.EventType;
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
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Mapper for converting event domain entities to the DTOs defined by the OpenAPI contract.
 */
@Mapper(componentModel = "spring")
public interface EventMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "eventEntries", ignore = true)
    @Mapping(target = "invitedGroups", ignore = true)
    @Mapping(target = "organiser", ignore = true) // Handled in Service
    @Mapping(
            target = "startTime",
            expression = "java(combineDateAndTime(eventWriteDto.getDate(), eventWriteDto.getStartTime()))")
    @Mapping(
            target = "endTime",
            expression = "java(combineDateAndTime(eventWriteDto.getDate(), eventWriteDto.getEndTime()))")
    @Mapping(
            target = "assemblyTime",
            expression = "java(combineDateAndTime(eventWriteDto.getDate(), eventWriteDto.getAssemblyTime()))")
    Event toEvent(EventWriteDto eventWriteDto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "eventEntries", ignore = true)
    @Mapping(target = "invitedGroups", ignore = true)
    @Mapping(target = "organiser", ignore = true) // Handled in Service
    @Mapping(target = "type", source = "type")
    @Mapping(target = "location", source = "location")
    @Mapping(target = "startTime", expression = "java(combineDateAndTime(source.getDate(), source.getStartTime()))")
    @Mapping(target = "endTime", expression = "java(combineDateAndTime(source.getDate(), source.getEndTime()))")
    @Mapping(
            target = "assemblyTime",
            expression = "java(combineDateAndTime(source.getDate(), source.getAssemblyTime()))")
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateEventFromDto(EventWriteDto source, @MappingTarget Event target);

    EventLocation toEventLocation(EventLocationDto locationDto);

    @Mapping(target = "statistics", source = "event.eventEntries")
    @Mapping(target = "type", source = "event.type")
    @Mapping(target = "date", source = "event.startTime")
    @Mapping(target = "startTime", source = "event.startTime", dateFormat = "HH:mm")
    @Mapping(target = "registrationDeadline", source = "event.registrationDeadline")
    @Mapping(target = "myParticipation", expression = "java(toMyParticipation(event, requesterMemberId))")
    EventDto toEventDto(Event event, UUID requesterMemberId);

    /**
     * Maps the domain event to the OpenAPI event detail DTO.
     *
     * @param event the source event entity
     * @param myParticipation the participation of the authenticated member
     * @return mapped event detail DTO
     */
    @Mapping(target = "date", expression = "java(extractDate(event.getStartTime()))")
    @Mapping(target = "startTime", expression = "java(extractTime(event.getStartTime()))")
    @Mapping(target = "endTime", expression = "java(extractTime(event.getEndTime()))")
    @Mapping(target = "assemblyTime", expression = "java(extractTime(event.getAssemblyTime()))")
    @Mapping(target = "responsibleContact", source = "event.organiser")
    @Mapping(target = "location.name", source = "event.location.name")
    @Mapping(target = "statistics", source = "event.eventEntries")
    @Mapping(target = "invitedGroups", source = "event.invitedGroups")
    @Mapping(target = "participants", source = "event.eventEntries")
    EventDetailDto toEventDetailDto(Event event, ParticipationStatusDto myParticipation);

    /**
     * Maps participation entries to the participant DTOs shown to admins.
     *
     * @param eventEntries the sorted participation entries
     * @return mapped participant DTOs
     */
    List<EventParticipantDto> toEventParticipantDtos(Collection<EventEntry> eventEntries);

    /**
     * Maps a participation entry to the participant DTO shown to admins.
     *
     * @param eventEntry the event participation entry
     * @return mapped participant DTO
     */
    @Mapping(target = "memberId", source = "eventEntry.member.id")
    @Mapping(target = "firstName", source = "eventEntry.member.firstName")
    @Mapping(target = "lastName", source = "eventEntry.member.lastName")
    @Mapping(target = "email", source = "eventEntry.member.email")
    @Mapping(target = "phone", source = "eventEntry.member.phone")
    @Mapping(target = "status", source = "eventEntry.status")
    EventParticipantDto toEventParticipantDto(EventEntry eventEntry);

    /**
     * Determines the authenticated member's participation state for the requested event.
     *
     * @param event the source event
     * @param requesterMemberId the member identifier linked to the authenticated user
     * @return the current participation state or {@code null} when the member is not invited
     */
    default ParticipationStatusDto toMyParticipation(Event event, UUID requesterMemberId) {
        if (requesterMemberId == null) {
            return null;
        }

        return event.getEventEntries().stream()
                .filter(eventEntry ->
                        requesterMemberId.equals(eventEntry.getMember().getId()))
                .map(EventEntry::getStatus)
                .findFirst()
                .map(this::toParticipationStatusDto)
                .orElse(null);
    }

    /**
     * Combines a date and a time string into a LocalDateTime.
     * @param date the date part
     * @param time in ISO local time format (e.g., "14:30")
     * @return the combined date and time or {@code null} when either part is missing
     */
    default LocalDateTime combineDateAndTime(LocalDate date, String time) {
        if (date == null || time == null || time.isBlank()) {
            return null;
        }

        return LocalDateTime.of(date, LocalTime.parse(time));
    }

    default EventType toEventType(EventTypeDto type) {
        if (type == null) {
            return null;
        }

        return EventType.valueOf(type.getValue());
    }

    default String extractTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }

        return dateTime.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    default LocalDate extractDate(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }

        return dateTime.toLocalDate();
    }

    /**
     * Builds an event statistics DTO from the current participation states.
     *
     * @param eventEntries all participation entries for the event
     * @return aggregated event statistics
     */
    default EventStatisticsDto toEventStatisticsDto(Collection<EventEntry> eventEntries) {
        if (eventEntries == null) {
            return null;
        }

        int accepted = 0;
        int declined = 0;
        int open = 0;

        for (EventEntry eventEntry : eventEntries) {
            switch (eventEntry.getStatus()) {
                case ACCEPTED -> accepted += 1;
                case DECLINED -> declined += 1;
                case OPEN -> open += 1;
                case null, default -> throw new ApiException(ErrorCode.EVENT_PARTICIPATION_STATUS_UNKNOWN);
            }
        }

        EventStatisticsDto statistics = new EventStatisticsDto();
        statistics.setAccepted(accepted);
        statistics.setDeclined(declined);
        statistics.setOpen(open);
        statistics.setTotalInvited(eventEntries.size());
        return statistics;
    }

    /**
     * Converts a domain participation status to the API enum.
     *
     * @param status the domain participation status
     * @return mapped API participation status
     */
    ParticipationStatusDto toParticipationStatusDto(EventParticipationStatus status);

    /**
     * Converts a participation status enum to the domain enum.
     *
     * @param status the API participation status
     * @return mapped domain participation status
     */
    EventParticipationStatus toEventParticipationStatus(ParticipationStatusDto status);
}
