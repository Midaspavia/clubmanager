import { EventType } from "@/api/model";

export const eventTypeTranslations: Record<string, string> = {
    [EventType.COMPETITION]: "Wettbewerb",
    [EventType.TRAINING]: "Training",
    [EventType.MATCH]: "Spiel",
    [EventType.TOURNAMENT]: "Turnier",
    [EventType.CAMP]: "Lager",
    [EventType.REHEARSAL]: "Probe",
    [EventType.CONCERT]: "Konzert",
    [EventType.MEETING]: "Treffen",
    [EventType.ASSEMBLY]: "Versammlung",
    [EventType.WORKSHOP]: "Workshop",
    [EventType.COURSE]: "Kurs",
    [EventType.SEMINAR]: "Seminar",
    [EventType.SOCIAL]: "Soziales Ereignis",
    [EventType.TEAM_BUILDING]: "Teambuilding",
    [EventType.NETWORKING]: "Netzwerken",
    [EventType.CELEBRATION]: "Feier",
    [EventType.REGISTRATION]: "Anmeldung",
    [EventType.INFORMATION]: "Information",
    [EventType.BOARD_MEETING]: "Vorstandsitzung",
    [EventType.GENERAL_ASSEMBLY]: "Generalversammlung",
    [EventType.FUNDRAISER]: "Spendensammlung",
    [EventType.PUBLIC_EVENT]: "Öffentliche Veranstaltung",
    [EventType.OPEN_DAY]: "Tag der offenen Tür",
    [EventType.TRAVEL]: "Reise",
    [EventType.ACCOMMODATION]: "Unterkunft",
    [EventType.OTHER]: "Sonstiges",
};

export function getEventTypeTranslation(type: string): string {
    return eventTypeTranslations[type] || type;
}
