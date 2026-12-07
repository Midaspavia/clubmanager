import "@testing-library/jest-dom";
import { describe, it, expect, vi, beforeEach } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import CsvImportWindow from "@/components/import/CsvImportWindow";
import type { ParsedCsv } from "@/components/import/csvAnalysis";

const { mockImportMembersAsync, mockOpenCsvPreviewWindow, parsedFixture } = vi.hoisted(() => ({
	mockImportMembersAsync: vi.fn(),
	mockOpenCsvPreviewWindow: vi.fn(),
	parsedFixture: {
		headers: ["firstName", "lastName"],
		rows: [["Max", "Muster"]],
		columns: [
			{
				name: "firstName",
				detectedType: "text",
				nonEmptyCount: 1,
				sampleValues: ["Max"],
			},
			{
				name: "lastName",
				detectedType: "text",
				nonEmptyCount: 1,
				sampleValues: ["Muster"],
			},
		],
		delimiter: ";",
	} as ParsedCsv,
}));

vi.mock("@/api/generated/mitgliederverwaltung", () => ({
	useImportMembersCsv: () => ({
		mutateAsync: mockImportMembersAsync,
		isPending: false,
	}),
}));

vi.mock("@/components/import/csvAnalysis", async () => {
	const actual = await vi.importActual<typeof import("@/components/import/csvAnalysis")>(
		"@/components/import/csvAnalysis",
	);

	return {
		...actual,
		analyzeCsv: vi.fn(() => parsedFixture),
	};
});

vi.mock("@/components/import/previewWindow.ts", () => ({
	openCsvPreviewWindow: mockOpenCsvPreviewWindow,
}));

vi.mock("@/utils/errorHandler", () => ({
	getErrorMessage: () => "Import fehlgeschlagen",
}));

describe("CsvImportWindow", () => {
	beforeEach(() => {
		vi.clearAllMocks();
		mockOpenCsvPreviewWindow.mockReturnValue({ ok: true });
	});

	// Prüft, dass die grundlegenden UI-Elemente gerendert werden
	// und die Buttons initial im erwarteten Zustand sind.
	it("renders base UI elements", () => {
		render(<CsvImportWindow />);

		expect(screen.getByText("CSV Import")).toBeInTheDocument();
		expect(screen.getByText("CSV auswählen")).toBeInTheDocument();
		expect(screen.getByRole("button", { name: "Import starten" })).toBeDisabled();
		expect(screen.getByRole("button", { name: "Vorschau öffnen" })).toBeDisabled();
	});

	// Prüft die Dateityp-Validierung: Nicht-CSV-Dateien sollen
	// eine passende Fehlermeldung anzeigen.
	it("shows validation error for non-csv files", async () => {
		const { container } = render(<CsvImportWindow />);
		const input = container.querySelector('input[type="file"]') as HTMLInputElement;
		const invalidFile = new File(["some content"], "data.txt", { type: "text/plain" });

		fireEvent.change(input, { target: { files: [invalidFile] } });

		await waitFor(() => {
			expect(screen.getByText("Bitte wählen Sie eine gültige CSV-Datei aus.")).toBeInTheDocument();
		});
	});

	// Prüft den erfolgreichen Import-Flow inklusive API-Payload,
	// Callback-Aufruf und Anzeige des Ergebnisblocks.
	it("imports a csv file and passes normalized result to callback", async () => {
		const user = userEvent.setup();
		const onImportSuccess = vi.fn();
		const { container } = render(<CsvImportWindow onImportSuccess={onImportSuccess} />);
		const input = container.querySelector('input[type="file"]') as HTMLInputElement;
		const csvFile = new File(["firstName;lastName\nMax;Muster"], "members.csv", { type: "text/csv" });
		const apiResult = {
			data: {
				processed: 1,
				created: 1,
				updated: 0,
				errors: [],
			},
		};

		mockImportMembersAsync.mockResolvedValue(apiResult);

		await user.upload(input, csvFile);

		const importButton = await screen.findByRole("button", { name: "Import starten" });
		expect(importButton).toBeEnabled();

		await user.click(importButton);

		await waitFor(() => {
			expect(mockImportMembersAsync).toHaveBeenCalledWith({
				data: {
					file: csvFile,
					delimiter: ";",
				},
			});
			expect(onImportSuccess).toHaveBeenCalledWith(apiResult.data);
		});

		expect(screen.getByText("Import abgeschlossen")).toBeInTheDocument();
		expect(screen.getByText("Verarbeitet: 1")).toBeInTheDocument();
	});

	// Prüft den Fehlerfall beim Import: API-Fehler werden über
	// den Error-Handler in der UI sichtbar gemacht.
	it("shows import error message when import request fails", async () => {
		const user = userEvent.setup();
		const { container } = render(<CsvImportWindow />);
		const input = container.querySelector('input[type="file"]') as HTMLInputElement;
		const csvFile = new File(["firstName;lastName\nMax;Muster"], "members.csv", { type: "text/csv" });

		mockImportMembersAsync.mockRejectedValue(new Error("request failed"));

		await user.upload(input, csvFile);
		await user.click(screen.getByRole("button", { name: "Import starten" }));

		expect(await screen.findByText("Import fehlgeschlagen")).toBeInTheDocument();
	});
});
