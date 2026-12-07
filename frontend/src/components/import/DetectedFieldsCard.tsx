import {
    Card,
    CardContent,
    Typography,
    Box,
    Paper,
    Chip,
} from "@mui/material";
import {
    getDetectedTypeLabel,
    prettyDelimiter,
    typeBadgeVariant,
    type ParsedCsv,
} from "./csvAnalysis";

/**
 * Props for the DetectedFieldsCard component, containing the parsed CSV data and the file name.
 * - parsed: The result of the CSV analysis, including detected columns and their properties.
 * - fileName: The name of the imported CSV file, displayed in the card header.
 */
type DetectedFieldsCardProps = {
    parsed: ParsedCsv;
    fileName: string;
};

/**
 * Displays the detected fields of a CSV file, including the number of non-empty values and a preview of the values.
 * Fields are shown in a scrollable area for better readability.
 * @param parsed - The result of the CSV analysis, containing the detected columns and their properties.
 * @param fileName - The name of the imported file, displayed in the card header.
 * @returns A React component that renders the detected fields in a structured card.
 */
export function DetectedFieldsCard(
    {
        parsed,
        fileName,
    }: DetectedFieldsCardProps) {
    return (
        <Card sx={{ mb: 3, borderRadius: 2, minWidth: 0 }}>
            <Box sx={{ p: 2, borderBottom: 1, borderColor: "divider" }}>
                <Typography variant="h6" sx={{ fontSize: "1.1rem" }}>
                    Erkannte Felder
                </Typography>
                <Box sx={{ space: 1, mt: 1 }}>
                    <Typography variant="body2" sx={{ color: "text.secondary" }}>
                        <span style={{ fontWeight: 500, color: "inherit" }}>Datei:</span> {fileName}
                    </Typography>
                    <Typography variant="body2" sx={{ color: "text.secondary" }}>
                        <span style={{ fontWeight: 500, color: "inherit" }}>Trennzeichen:</span> {prettyDelimiter(parsed.delimiter)}
                    </Typography>
                    <Typography variant="body2" sx={{ color: "text.secondary" }}>
                        <span style={{ fontWeight: 500, color: "inherit" }}>Zeilen:</span> {parsed.rows.length}
                    </Typography>
                </Box>
            </Box>

            <CardContent>
                <Box
                    sx={{
                        maxHeight: 420,
                        overflowY: "auto",
                        display: "flex",
                        flexDirection: "column",
                        gap: 1.5,
                        pr: 2,
                    }}
                >
                    {parsed.columns.map((column) => (
                        <Paper
                            key={column.name}
                            sx={{
                                borderRadius: 2,
                                border: 1,
                                borderColor: "divider",
                                p: 2,
                            }}
                        >
                            <Box sx={{ display: "flex", alignItems: "flex-start", justifyContent: "space-between", gap: 1.5 }}>
                                <Box>
                                    <Typography variant="body2" sx={{ fontWeight: 500 }}>
                                        {column.name}
                                    </Typography>
                                    <Typography variant="caption" sx={{ color: "text.secondary", mt: 0.5, display: "block" }}>
                                        {column.nonEmptyCount} nicht-leere Werte
                                    </Typography>
                                </Box>
                                <Chip
                                    size="small"
                                    label={getDetectedTypeLabel(column.detectedType)}
                                    variant={typeBadgeVariant(column.detectedType) === "outline" ? "outlined" : "filled"}
                                />
                            </Box>

                            {column.sampleValues.length > 0 && (
                                <Box sx={{ mt: 1.5, display: "flex", flexWrap: "wrap", gap: 1 }}>
                                    {column.sampleValues.map((sample) => (
                                        <Chip
                                            key={sample}
                                            size="small"
                                            label={sample}
                                            variant="outlined"
                                            sx={{ maxWidth: "100%", overflow: "hidden", textOverflow: "ellipsis" }}
                                        />
                                    ))}
                                </Box>
                            )}
                        </Paper>
                    ))}
                </Box>
            </CardContent>
        </Card>
    );
}
