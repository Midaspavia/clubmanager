/**
 * Represents the detected data type of a CSV field.
 */
export type DetectedFieldType =
    | "empty"
    | "boolean"
    | "integer"
    | "number"
    | "date"
    | "email"
    | "text";

/**
 * Metadata about a single CSV column.
 */
export type ColumnInfo = {
    name: string;
    detectedType: DetectedFieldType;
    nonEmptyCount: number;
    sampleValues: string[];
};

/**
 * Result of parsing a CSV file.
 */
export type ParsedCsv = {
    headers: string[];
    rows: string[][];
    columns: ColumnInfo[];
    delimiter: string;
};

export const MAX_PREVIEW_ROWS = 100;
const MAX_DELIMITER_CHECK_LINES = 5;
const MAX_SAMPLE_VALUES = 3;

/**
 * Parses a single line of CSV text into an array of values, respecting quoted fields and the specified delimiter.
 * @param line The CSV line to parse.
 * @param delimiter The character used to separate fields.
 * @returns An array of parsed field values.
 */
function parseCsvLine(line: string, delimiter: string): string[] {
    const result: string[] = [];
    let current = "";
    let inQuotes = false;
    let skipNextChar = false;

    for (let i = 0; i < line.length; i++) {
        if (skipNextChar) {
            skipNextChar = false;
        }

        const char = line[i];
        const next = line[i + 1];

        if (char === '"') {
            if (inQuotes && next === '"') {
                current += '"';
                skipNextChar = true;
            } else {
                inQuotes = !inQuotes;
            }
        } else if (char === delimiter && !inQuotes) {
            result.push(current.trim());
            current = "";
        } else {
            current += char;
        }
    }

    result.push(current.trim());
    return result;
}

/**
 * Detects the most likely delimiter.
 * @param text The CSV text to analyze.
 * @returns The detected delimiter character.
 */
function detectDelimiter(text: string): string {
    const candidates = [",", ";", "\t", "|"];
    const lines = text
        .split(/\r?\n/)
        .map((line) => line.trim())
        .filter(Boolean)
        .slice(0, MAX_DELIMITER_CHECK_LINES);

    let best = ",";
    let bestScore = -1;

    for (const delimiter of candidates) {
        const counts = lines.map(
            (line) => parseCsvLine(line, delimiter).length,
        );
        const score = counts.length > 0 ? Math.min(...counts) : 0;
        if (score > bestScore) {
            bestScore = score;
            best = delimiter;
        }
    }

    return best;
}

/**
 * Normalizes a CSV field value by trimming whitespace and removing surrounding quotes.
 * @param value The raw field value to normalize.
 * @returns The normalized field value.
 */
function normalizeValue(value: string): string {
    return value.trim().replaceAll(/^"|"$/g, "");
}

/**
 * Heuristically checks if a string looks like an email address.
 * @param value The string to check.
 * @returns True if the string is likely an email address, false otherwise.
 */
function isLikelyEmail(value: string): boolean {
    const atIndex = value.indexOf("@");
    if (atIndex <= 0 || atIndex !== value.lastIndexOf("@")) {
        return false;
    }

    const localPart = value.slice(0, atIndex);
    const domainPart = value.slice(atIndex + 1);
    if (!localPart || !domainPart) {
        return false;
    }

    if (
        localPart.includes(" ") ||
        domainPart.includes(" ") ||
        domainPart.startsWith(".") ||
        domainPart.endsWith(".")
    ) {
        return false;
    }

    return domainPart.includes(".");
}

/**
 * Detects the most likely data type of a CSV field value.
 * @param value The field value to analyze.
 * @returns The detected data type of the field value.
 */
function detectValueType(value: string): DetectedFieldType {
    const v = normalizeValue(value);
    if (!v) {
        return "empty";
    }

    const integerPattern = /^[+-]?\d+$/;
    const numberPattern = /^[+-]?\d+(\.\d+)?([eE][+-]?\d+)?$/;

    if (/^(true|false|yes|no)$/i.test(v)) {
        return "boolean";
    }
    if (integerPattern.test(v)) {
        return "integer";
    }
    if (numberPattern.test(v)) {
        return "number";
    }
    if (isLikelyEmail(v)) {
        return "email";
    }

    const timestamp = Date.parse(v);
    if (!Number.isNaN(timestamp) && /[-/T:.]/.test(v)) {
        return "date";
    }

    return "text";
}

/**
 * Determines the most appropriate data type for a CSV column based on its values.
 * @param values The array of field values in the column.
 * @returns The detected data type for the column.
 */
function pickColumnType(values: string[]): ColumnInfo["detectedType"] {
    const nonEmpty = values.map(detectValueType).filter((t) => t !== "empty");
    if (nonEmpty.length === 0) {
        return "empty";
    }

    const unique = new Set(nonEmpty);
    if (unique.size === 1) {
        return nonEmpty[0];
    }

    if ([...unique].every((t) => t === "integer" || t === "number")) {
        return "number";
    }
    return "text";
}

/**
 * Analyzes CSV text to extract headers, rows, column metadata, and the detected delimiter.
 * @param text The raw CSV text to analyze.
 * @returns An object containing the parsed CSV data and metadata.
 */
export function analyzeCsv(text: string): ParsedCsv {
    const delimiter = detectDelimiter(text);
    const lines = text.split(/\r?\n/).filter((line) => line.trim().length > 0);

    if (lines.length === 0) {
        return {headers: [], rows: [], columns: [], delimiter};
    }

    const [headerLine, ...dataLines] = lines;
    const headers = parseCsvLine(headerLine, delimiter).map(
        (h, index) => normalizeValue(h) || `Spalte ${index + 1}`,
    );
    const rows = dataLines.map((line) => {
        const parsed = parseCsvLine(line, delimiter).map(normalizeValue);
        return headers.map((_, index) => parsed[index] ?? "");
    });

    const columns: ColumnInfo[] = headers.map((name, index) => {
        const values = rows.map((row) => row[index] ?? "");
        const nonEmptyValues = values.filter((v) => normalizeValue(v) !== "");

        return {
            name,
            detectedType: pickColumnType(values),
            nonEmptyCount: nonEmptyValues.length,
            sampleValues: [...new Set(nonEmptyValues)].slice(0, MAX_SAMPLE_VALUES),
        };
    });

    return {headers, rows, columns, delimiter};
}

/**
 * Converts a delimiter character into a human-readable name for display purposes.
 * @param delimiter The delimiter character to convert.
 * @returns A human-readable name for the delimiter.
 */
export function prettyDelimiter(delimiter: string): string {
    if (delimiter === "\t") {
        return "Tab";
    }
    if (delimiter === ";") {
        return "Semikolon";
    }
    if (delimiter === "|") {
        return "Senkrechter Strich";
    }
    return "Komma";
}

/**
 * Determines the appropriate badge variant for a detected field type, used for styling in the UI.
 * @param type The detected field type to evaluate.
 * @returns A string representing the badge variant to use for the given field type.
 */
export function typeBadgeVariant(
    type: DetectedFieldType,
): "default" | "secondary" | "outline" {
    if (type === "text") {
        return "secondary";
    }
    if (type === "empty") {
        return "outline";
    }
    return "default";
}

/**
 * Converts a detected field type into a human-readable label for display purposes.
 * @param type The detected field type to convert.
 * @returns A human-readable label for the detected field type.
 */
export function getDetectedTypeLabel(type: DetectedFieldType): string {
    switch (type) {
        case "empty":
            return "leer";
        case "boolean":
            return "boolean";
        case "integer":
            return "ganzzahl";
        case "number":
            return "zahl";
        case "date":
            return "datum";
        case "email":
            return "e-mail";
        case "text":
            return "text";
        default:
            return type;
    }
}
