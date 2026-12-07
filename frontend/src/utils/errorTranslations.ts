/**
 * Mapping of backend error codes to German translations.
 */
export const ERROR_CODE_TRANSLATIONS: Record<number, string> = {
    // 1xxx for User Rights
    1001: "Ungültige Anmeldedaten.",
    1002: "Ungültiger Passwort-Reset-Token. Kehre zurück zum Login und versuche es erneut.",
    1003: "Authentifizierung erforderlich.",
    1004: "Ungültiger Zugriffs-Token.",
    1005: "Benutzer ist kein Trainer dieses Mitglieds.",
    1006: "Benutzer ist kein Trainer dieser Gruppe.",
    1007: "Benutzer ist kein Organisator dieses Events.",
    1008: "Zu viele Anfragen. Bitte versuche es später erneut.",
    1009: "Unzureichende Berechtigungen für diese Aktion.",
    1010: "Mitglied ist nicht zu diesem Event eingeladen.",
    1011: "Ungültiger oder abgelaufener E-Mail-Änderungs-Link.",

    // 2xxx for Database Errors
    2001: "Benutzerkonto nicht gefunden.",
    2002: "Mitglied nicht gefunden.",
    2003: "Gruppe nicht gefunden.",
    2004: "Event nicht gefunden.",
    2005: "Mitgliedschaft nicht gefunden.",
    2006: "Teilnahmestatus am Event unbekannt.",
    2007: "Standardgruppe nicht gefunden.",

    2101: "Mitglied existiert bereits.",
    2102: "Gruppenname existiert bereits.",
    2103: "E-Mail-Adresse wird bereits verwendet.",
    2104: "Mitglied ist bereits Vormund eines anderen Mitglieds.",

    // 3xxx for Validation Errors
    3001: "Das neue Passwort entspricht nicht den Sicherheitskriterien.",

    3101: "E-Mail-Daten dürfen nicht leer sein.",
    3102: "E-Mail darf nicht leer sein.",
    3103: "E-Mail-Empfänger dürfen nicht leer sein.",
    3104: "E-Mail-Betreff darf nicht leer sein.",
    3105: "E-Mail-Inhalt darf nicht leer sein.",
    3106: "E-Mail-Antwort-Adresse darf nicht leer sein.",
    3107: "E-Mail-Dateiname des Anhangs darf nicht leer sein.",
    3108: "E-Mail-Dateityp des Anhangs darf nicht leer sein.",
    3109: "E-Mail-Ungültiger Dateityp des Anhangs.",
    3110: "E-Mail-Anhang ist zu gross.",
    3111: "E-Mail-Absender darf nicht leer sein.",
    3112: "E-Mail-Anhang darf nicht null oder leer sein",

    3201: "Gruppenname darf nicht leer sein.",
    3202: "Gruppenname ist zu lang.",
    3203: "Gruppenbeschreibung ist zu lang.",
    3204: "Kurzname der Gruppe darf nicht leer sein.",
    3205: "Kurzname der Gruppe ist zu lang oder enthält ungültige Zeichen.",
    3206: "Gruppenfarbe ist ungültig.",
    3207: "Ursprung und Ziel dürfen nicht identisch sein.",
    3208: "Ursprungsgruppe darf nicht leer sein.",
    3209: "Gruppe darf nicht leer sein.",


    3301: "Anmeldefrist für das Event ist abgelaufen.",
    3302: "Event-Datum hat das falsche Format (JJJJ-MM-TT).",
    3303: "Event-Zeit hat das falsche Format (HH:mm).",
    3304: "Enddatum/-zeit des Events liegt vor dem Start.",
    3305: "Event-Datum liegt in der Vergangenheit.",
    3306: "Event-Name darf nicht leer sein.",
    3307: "Event-Datum darf nicht leer sein.",
    3308: "Event-Zeit darf nicht leer sein.",
    3309: "Event-ID darf nicht leer sein.",
    3310: "Event-Suchanfrage darf nicht leer sein.",
    3311: "Event darf nicht leer sein.",
    3312: "Eventteilnahme darf nicht leer sein.",

    3401: "Mitglied darf nicht leer sein.",
    3402: "UUID darf nicht leer sein.",
    3403: "Seitenzahl muss positiv sein.",
    3404: "Seitengrösse muss positiv sein.",
    3405: "Datei fehlt.",
    3406: "Trennzeichen ist zu lang.",
    3407: "Rolle hat sich nicht geändert.",
    3408: "Ländercode ist ungültig.",
    3409: "Telefonnummer hat ein ungültiges Format.",
    3410: "Mitglied kann sich nicht selbst als Vormund zuweisen.",
    3411: "Vorname darf nicht leer sein.",
    3412: "Nachname darf nicht leer sein.",
    3413: "Geburtsdatum darf nicht in der Zukunft liegen.",
    3414: "AHV-Nummer darf nicht leer sein.",
    3415: "AHV-Nummer hat ein ungültiges Format oder die Prüfsumme ist falsch.",
    3416: "E-Mail-Adresse hat ein ungültiges Format.",
    3417: "Strasse darf nicht leer sein.",
    3418: "Stadt darf nicht leer sein.",
    3419: "Postleitzahl darf nicht leer sein.",
    3420: "Lizenznummer darf nicht leer sein.",
    3421: "Rolle darf nicht leer sein",

    3501: "Ablaufdatum darf nicht leer sein.",
    3502: "Token-Hash darf nicht leer sein.",
    3503: "Benutzerkonto darf nicht leer sein.",

    3601: "Serverfehler: Die IP-Adresse des Nutzers ist null oder leer",


    // 4xxx for Service Errors
    4001: "Fehler beim Erstellen der E-Mail-Vorlage.",
    4002: "Fehler beim Erstellen der ICS-Datei.",
    4003: "Fehler beim Erstellen der CSV-Datei.",
    4004: "Fehler beim Lesen der CSV-Datei.",
    4005: "Hashing Algorithmus ist nicht verfügbar."
};

/**
 * Gets the German translation for a given error code.
 * @param code The backend error code.
 * @returns The translated message or null if no translation exists.
 */
export function getTranslationForErrorCode(code: number): string | null {
    return ERROR_CODE_TRANSLATIONS[code] || null;
}

/**
 * Extracts the error code from the backend response data.
 * The backend typically returns an object with a 'code' field.
 * @param data The response data from the backend.
 * @returns The error code as a number, or null if not found.
 */
export function extractErrorCode(data: { code: number | null; }): number | null {
    if (data && typeof data === 'object' && 'code' in data && typeof data.code === 'number') {
        return data.code;
    }
    return null;
}
