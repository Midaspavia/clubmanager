import {useMemo, useRef, useState} from "react";
import FileUpload from "@mui/icons-material/FileUpload";
import OpenInNew from "@mui/icons-material/OpenInNew";
import {Paper, Box, Card, CardContent, Typography, Button, Alert} from "@mui/material";
import {useImportMembersCsv} from "@/api/generated/mitgliederverwaltung";
import type {ImportResult} from "@/api/model";
import {getErrorMessage} from "@/utils/errorHandler";
import {analyzeCsv, MAX_PREVIEW_ROWS} from "./csvAnalysis.ts";
import {openCsvPreviewWindow} from "./previewWindow.ts";
import {DetectedFieldsCard} from "./DetectedFieldsCard.tsx";
import {FileDropzone} from "../FileDropzone.tsx";

/**
 * Validates the file type based on its extension.
 * @param name The name of the file to validate.
 * @returns True if the file has an accepted extension, false otherwise.
 */
function validateFileType(name: string): boolean {
    const acceptedExtensions = [".csv"];
    const index = name.lastIndexOf(".");
    const fileExtension = name.substring(index).toLowerCase();
    return acceptedExtensions.includes(`${fileExtension}`);
}

/**
 * Extracts the ImportResult from the given data object, handling potential variations in the API response structure.
 * @param data The raw data object returned from the API.
 * @returns An ImportResult object with the relevant import details, or an empty object if the expected structure is not found.
 */
function extractImportResult(data: object): ImportResult {
    if (typeof data === "object" && data !== null && "data" in data) {
        const candidate = data as { data?: ImportResult };
        if (candidate.data && typeof candidate.data === "object") {
            return candidate.data;
        }
    }

    return (data as ImportResult) ?? {};
}

/**
 * Props for the CsvImportWindow component, allowing an optional callback to be executed upon successful import.
 */
type CsvImportWindowProps = {
    onImportSuccess?: (result: ImportResult) => void;
};

/**
 * A React component that provides a user interface for importing CSV files, including file selection,
 * drag-and-drop support, previewing detected fields, and displaying import results and errors.
 * @param onImportSuccess An optional callback function that is called with the import result when the import process completes successfully.
 * @returns A JSX element representing the CSV import window.
 */
export default function CsvImportWindow(
    {
        onImportSuccess,
    }: CsvImportWindowProps) {

    /**
     * State and refs for managing file input, raw CSV text, preview/import errors, and import results.
     */
    const fileInputRef = useRef<HTMLInputElement>(null);
    const [file, setFile] = useState<File | null>(null);
    const [rawText, setRawText] = useState<string>("");
    const [previewError, setPreviewError] = useState<string>("");
    const [importError, setImportError] = useState<string>("");
    const [importResult, setImportResult] = useState<ImportResult | null>(null);

    /**
     * Custom hook for performing the CSV import operation.
     */
    const {mutateAsync: importMembersAsync, isPending: isImportPending} =
        useImportMembersCsv();

    /**
     * Memoized value that parses the raw CSV text whenever it changes, using the analyzeCsv function.
     */
    const parsed = useMemo(() => {
        if (!rawText) {
            return null;
        }
        try {
            return analyzeCsv(rawText);
        } catch {
            return null;
        }
    }, [rawText]);

    /**
     * Validates the selected file, checking for existence and correct file type, and then applies it if valid.
     * @param file The file to validate and apply.
     * @returns A promise that resolves to true if the file is valid and applied, or false if it is invalid.
     */
    async function validateFile(file: File | undefined): Promise<boolean> {
        if (!file) {
            return false;
        }

        if (!validateFileType(file.name)) {
            setPreviewError("Bitte wählen Sie eine gültige CSV-Datei aus.");
            return false;
        }
        await applySelectedFile(file);
        return true;
    }

    /**
     * Applies the selected file by reading its content as text and updating the relevant state variables.
     * If the file cannot be read, an error message is set for the preview.
     * @param nextFile The file to apply and read.
     */
    async function applySelectedFile(nextFile: File) {
        setPreviewError("");
        setImportError("");
        setImportResult(null);
        setFile(nextFile);

        try {
            const text = await nextFile.text();
            setRawText(text);
        } catch {
            setRawText("");
            setPreviewError(
                "Die Datei konnte nicht gelesen werden. Bitte versuchen Sie eine andere CSV-Datei.",
            );
        }
    }

    /**
     * Handles the change event when a file is selected through the file input.
     * @param event The change event triggered by the file input.
     */
    async function handleFileChange(
        event: React.ChangeEvent<HTMLInputElement>,
    ) {
        const selectedFile = event.target.files?.[0];
        await validateFile(selectedFile).then(() => (event.target.value = ""));
    }

    /**
     * Handles the click event for the import button, validating that a file is selected
     * and then performing the import operation.
     */
    async function handleImportClick() {
        if (!file) {
            setImportError("Bitte zuerst eine CSV-Datei auswählen.");
            return;
        }

        setImportError("");

        try {
            const response = await importMembersAsync({
                data: {
                    file,
                    delimiter: parsed?.delimiter,
                },
            });

            const normalizedResult = extractImportResult(response);
            setImportResult(normalizedResult);
            onImportSuccess?.(normalizedResult);
        } catch (error) {
            setImportError(getErrorMessage(error));
        }
    }

    /**
     * Handles the click event for the preview button, validating that a file is selected and parsed,
     * and then attempting to open a preview window with the parsed CSV data.
     */
    function handleOpenPreviewWindow() {
        if (!parsed || !file) {
            setPreviewError(
                "Bitte zuerst eine CSV-Datei auswählen, damit eine Vorschau erzeugt werden kann.",
            );
            return;
        }

        const result = openCsvPreviewWindow(parsed, file.name, MAX_PREVIEW_ROWS);
        if (!result.ok) {
            setPreviewError(
                result.error ??
                "Das Vorschau-Fenster konnte nicht geöffnet werden.",
            );
            return;
        }

        setPreviewError("");
    }

    return (
        <Box sx={{ maxHeight: "70vh", overflowY: "auto", bgcolor: "background.default", p: { xs: 1, sm: 2 } }}>
            <Box sx={{ mx: "auto", width: "100%", maxWidth: 1536 }}>
                <Card sx={{ borderRadius: 3, boxShadow: 1 }}>
                    <Box sx={{ borderBottom: 1, borderColor: "divider", bgcolor: "background.paper", p: 3 }}>
                        <Box sx={{ display: "flex", flexDirection: { xs: "column", md: "row" }, gap: 2, alignItems: { md: "center" }, justifyContent: { md: "space-between" } }}>
                            <Box>
                                <Typography variant="h5" sx={{ fontSize: "1.5rem", fontWeight: 600 }}>
                                    CSV Import
                                </Typography>
                                <Typography variant="body2" sx={{ mt: 1, color: "text.secondary" }}>
                                    Laden Sie eine CSV-Datei hoch, um Feldtypen
                                    zu erkennen und dann gezielt zu importieren.
                                </Typography>
                            </Box>

                            <Box sx={{ display: "flex", alignItems: "center", gap: 1.5 }}>
                                <label style={{ cursor: "pointer" }}>
                                    <input
                                        ref={fileInputRef}
                                        type="file"
                                        accept=".csv,text/csv"
                                        style={{ display: "none" }}
                                        onChange={handleFileChange}
                                    />
                                    <Button
                                        component="span"
                                        variant="contained"
                                        startIcon={<FileUpload />}
                                    >
                                        CSV auswählen
                                    </Button>
                                </label>
                            </Box>
                        </Box>
                    </Box>

                    <CardContent sx={{ p: 3 }}>
                        <Paper sx={{ mb: 2, borderRadius: 2, border: 1, borderColor: "divider", bgcolor: "background.paper", p: 1.5 }}>
                            <Box sx={{ display: "flex", flexDirection: "column", alignItems: "flex-start", gap: 1.5 }}>
                                <Box sx={{ display: "flex", width: "100%", flexWrap: "wrap", alignItems: "center", gap: 1 }}>
                                    <Button
                                        variant="outlined"
                                        onClick={handleOpenPreviewWindow}
                                        disabled={!parsed}
                                        startIcon={<OpenInNew sx={{ fontSize: 16 }} />}
                                    >
                                        Vorschau öffnen
                                    </Button>

                                    <Button
                                        variant="contained"
                                        onClick={handleImportClick}
                                        disabled={!file || isImportPending}
                                    >
                                        {isImportPending
                                            ? "Import läuft..."
                                            : "Import starten"}
                                    </Button>
                                </Box>
                            </Box>
                        </Paper>

                        {previewError && (
                            <Alert severity="error" sx={{ mb: 2 }}>
                                {previewError}
                            </Alert>
                        )}

                        {importError && (
                            <Alert severity="error" sx={{ mb: 2 }}>
                                {importError}
                            </Alert>
                        )}

                        {importResult &&
                            (!importResult.errors ||
                                importResult.errors.length === 0) && (
                            <Box
                                sx={{
                                    mb: 2,
                                    p: 2,
                                    bgcolor: "success.light",
                                    borderRadius: 2,
                                    border: 1,
                                    borderColor: "success.main",
                                }}
                            >
                                <Typography variant="body1" sx={{ fontWeight: 500 }}>
                                    Import abgeschlossen
                                </Typography>
                                <Box sx={{ mt: 1, display: "flex", flexWrap: "wrap", gap: 2 }}>
                                    <Typography variant="body2">
                                        Verarbeitet: {importResult.processed ?? 0}
                                    </Typography>
                                    <Typography variant="body2">
                                        Erstellt: {importResult.created ?? 0}
                                    </Typography>
                                    <Typography variant="body2">
                                        Aktualisiert: {importResult.updated ?? 0}
                                    </Typography>
                                </Box>
                            </Box>
                        )}

                        {(importResult?.errors ?? []).length > 0 && (
                            <Box
                                sx={{
                                    mb: 2,
                                    p: 2,
                                    bgcolor: "error.light",
                                    borderRadius: 2,
                                    border: 1,
                                    borderColor: "error.main",
                                }}
                            >
                                <Typography variant="body2" sx={{ fontWeight: 500 }}>
                                    Fehler
                                </Typography>
                                <ul style={{ marginTop: 8, paddingLeft: 20 }}>
                                    {(importResult?.errors ?? [])
                                        .slice(0, 10)
                                        .map((entry, index) => (
                                            <li
                                                key={`${entry.line ?? "unknown"}-${index}`}
                                                style={{ fontSize: "0.875rem" }}
                                            >
                                                Zeile {entry.line ?? "?"}: {entry.message ?? "Unbekannter Fehler"}
                                            </li>
                                        ))}
                                </ul>
                            </Box>
                        )}

                        {parsed && file && (
                            <DetectedFieldsCard
                                parsed={parsed}
                                fileName={file.name}
                            />
                        )}

                        <FileDropzone
                            fileInputRef={fileInputRef}
                            onFileDrop={validateFile}
                            maintext={"CSV-Datei hierher ziehen und ablegen"}
                            subtext={"Alternativ oben auf \"CSV auswählen\" klicken"}
                        />
                    </CardContent>
                </Card>
            </Box>
        </Box>
    );
}
