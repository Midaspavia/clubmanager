import type {ParsedCsv} from "./csvAnalysis";

/**
 * Copies all CSS custom properties (variables) from the source element to the target element.
 */
function copyCssCustomProperties(
    source: HTMLElement,
    target: HTMLElement,
): void {
    const computedStyles = getComputedStyle(source);

    for (let index = 0; index < computedStyles.length; index += 1) {
        const propertyName = computedStyles.item(index);
        if (propertyName.startsWith("--")) {
            const value = computedStyles.getPropertyValue(propertyName);
            target.style.setProperty(propertyName, value);
        }
    }
}

/**
 * Opens a new window to display a preview of the parsed CSV data.
 * @param parsed - The parsed CSV data, including headers and rows.
 * @param fileName - The name of the CSV file being previewed (used for display purposes).
 * @param maxPreviewRows - The maximum number of rows to display in the preview.
 * @returns An object indicating whether the window was opened successfully, and an error message if it was not.
 */
export function openCsvPreviewWindow(
    parsed: ParsedCsv,
    fileName: string,
    maxPreviewRows: number,
): { ok: boolean; error?: string } {

    /**
     * Opens a new browser window with specific features disabled (like menubar, toolbar, etc.).
     */
    const previewWindow = window.open(
        "",
        "csv-preview-window",
        "popup=no,width=1600,height=900,left=80,top=50,menubar=no,toolbar=no,location=no,status=no,resizable=yes,scrollbars=yes",
    );

    if (!previewWindow) {
        return {
            ok: false,
            error: "Das Vorschau-Fenster konnte nicht geöffnet werden. Bitte Pop-up-Blocker prüfen.",
        };
    }

    /**
     * Prepares the content of the preview window by creating a simple HTML structure.
     */
    const rowsForWindow = parsed.rows.slice(0, maxPreviewRows);
    const doc = previewWindow.document;
    const titleSuffix = fileName || "Import";
    const displayedFileName = fileName || "Unbekannt";
    const rowsInfo =
        parsed.rows.length > maxPreviewRows
            ? ` (auf ${maxPreviewRows} begrenzt)`
            : "";

    doc.documentElement.setAttribute("lang", "de");

    while (doc.head.firstChild) {
        doc.head.firstChild.remove();
    }
    while (doc.body.firstChild) {
        doc.body.firstChild.remove();
    }

    /**
     * Adds meta tags for character encoding and viewport settings.
     */
    const metaCharset = doc.createElement("meta");
    metaCharset.setAttribute("charset", "UTF-8");
    doc.head.appendChild(metaCharset);

    /**
     * Adds a meta tag to ensure the preview window is responsive and scales correctly on different devices.
     */
    const metaViewport = doc.createElement("meta");
    metaViewport.setAttribute("name", "viewport");
    metaViewport.setAttribute("content", "width=device-width, initial-scale=1.0");
    doc.head.appendChild(metaViewport);

    doc.title = `CSV Vorschau - ${titleSuffix}`;

    copyCssCustomProperties(document.documentElement, doc.documentElement);

    /**
     * Defines the CSS styles for the preview window, including colors, fonts, and table styling.
     */
    const style = doc.createElement("style");
    const currentColorScheme = document.documentElement.classList.contains("dark")
        ? "dark"
        : "light";
    style.textContent = `
      :root {
        color-scheme: ${currentColorScheme};
      }

      body {
        font-family: "Segoe UI", Tahoma, Geneva, Verdana, sans-serif;
        margin: 0;
        padding: 24px;
        background: var(--preview-window-background);
        color: var(--preview-window-foreground);
      }

      h1 {
        margin: 0 0 8px;
        font-size: 24px;
      }

      .meta {
        margin-bottom: 16px;
        color: var(--preview-window-meta);
      }

      .table-wrap {
        max-height: calc(100vh - 180px);
        overflow: auto;
        border: 1px solid var(--preview-window-border);
        border-radius: 12px;
        background: var(--preview-window-surface);
      }

      table {
        width: max-content;
        min-width: 100%;
        border-collapse: collapse;
        font-size: 14px;
      }

      thead {
        background: var(--preview-window-header);
        position: sticky;
        top: 0;
        z-index: 1;
      }

      th,
      td {
        border-bottom: 1px solid var(--preview-window-border);
        border-right: 1px solid var(--preview-window-border);
        padding: 10px 12px;
        text-align: left;
        vertical-align: top;
        white-space: nowrap;
      }

      tbody tr:nth-child(even) {
        background: var(--preview-window-row-alt);
      }
    `;
    doc.head.appendChild(style);

    /**
     * Adds a heading to the preview window.
     */
    const heading = doc.createElement("h1");
    heading.textContent = "CSV Vorschau";
    doc.body.appendChild(heading);

    /**
     * Displays meta information about the CSV file.
     */
    const metaInfo = doc.createElement("div");
    metaInfo.className = "meta";
    metaInfo.textContent = `Datei: ${displayedFileName} | Zeilen: ${rowsForWindow.length} von ${parsed.rows.length}${rowsInfo}`;
    doc.body.appendChild(metaInfo);

    /**
     * Creates a table to display the CSV data, including a header row and data rows.
     * The table is wrapped in a div to allow for scrolling if there are many rows.
     */
    const tableWrap = doc.createElement("div");
    tableWrap.className = "table-wrap";

    const table = doc.createElement("table");
    const thead = doc.createElement("thead");
    const headerRow = doc.createElement("tr");

    for (const header of parsed.headers) {
        const th = doc.createElement("th");
        th.textContent = header;
        headerRow.appendChild(th);
    }

    thead.appendChild(headerRow);
    table.appendChild(thead);

    /**
     * Populates the table body with rows of CSV data, up to the specified maximum number of preview rows.
     */
    const tbody = doc.createElement("tbody");
    for (const row of rowsForWindow) {
        const tr = doc.createElement("tr");
        for (const cell of row) {
            const td = doc.createElement("td");
            td.textContent = cell || "—";
            tr.appendChild(td);
        }
        tbody.appendChild(tr);
    }

    table.appendChild(tbody);
    tableWrap.appendChild(table);
    doc.body.appendChild(tableWrap);

    previewWindow.focus();
    return {ok: true};
}
