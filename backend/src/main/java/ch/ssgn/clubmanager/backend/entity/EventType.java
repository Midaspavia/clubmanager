package ch.ssgn.clubmanager.backend.entity;

/**
 * Classification of the event.
 */
public enum EventType {

    // Sport
    COMPETITION,
    TRAINING,
    MATCH,
    TOURNAMENT,
    CAMP,

    // Culture
    REHEARSAL,
    CONCERT,

    // Organization
    MEETING,
    ASSEMBLY,
    WORKSHOP,
    COURSE,
    SEMINAR,

    // Social
    SOCIAL,
    TEAM_BUILDING,
    NETWORKING,
    CELEBRATION,

    // Administrative
    REGISTRATION,
    INFORMATION,
    BOARD_MEETING,
    GENERAL_ASSEMBLY,

    // External
    FUNDRAISER,
    PUBLIC_EVENT,
    OPEN_DAY,

    // Logistics
    TRAVEL,
    ACCOMMODATION,
    OTHER
}
