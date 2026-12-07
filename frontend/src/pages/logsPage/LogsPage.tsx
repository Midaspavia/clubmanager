import {useMemo, useState} from "react";
import ErrorOutlineIcon from "@mui/icons-material/ErrorOutline";
import InfoOutlinedIcon from "@mui/icons-material/InfoOutlined";
import RefreshIcon from "@mui/icons-material/Refresh";
import WarningAmberIcon from "@mui/icons-material/WarningAmber";
import {
    Box,
    Chip,
    Divider,
    IconButton,
    MenuItem,
    Select,
    Stack,
    Tooltip,
    Typography,
} from "@mui/material";
import {SearchInput} from "@/components/SearchInput";
import {alpha} from "@mui/material/styles";
import {colors} from "@/theme";
import {LocalizationProvider} from "@mui/x-date-pickers/LocalizationProvider";
import {DateTimePicker} from "@mui/x-date-pickers/DateTimePicker";
import {AdapterDayjs} from "@mui/x-date-pickers/AdapterDayjs";
import type {Dayjs} from "dayjs";
import {TableWithPagination} from "@/components/TableWithPagination.tsx";
import {PageHeader} from "@/components/PageHeader";
import type {ColumnDef} from "@tanstack/react-table";
import type {LogEntry, LogPage, LogType} from "@/api/model";
import {useSearchLogs} from "@/api/generated/mitgliederverwaltung.ts";
import {formatDateTime} from "@/utils/date_time.ts";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";

const TYPE_META: Record<LogType, {label: string; icon: React.ReactNode; color: string}> = {
    error:   {label: "Error",   icon: <ErrorOutlineIcon sx={{fontSize: 14}} />,  color: colors.destructive},
    warn:    {label: "Warning", icon: <WarningAmberIcon sx={{fontSize: 14}} />,  color: colors.warning },
    info:    {label: "Info",    icon: <InfoOutlinedIcon sx={{fontSize: 14}} />,  color: colors.primary},
};

function TypeChip({type}: Readonly<{type: LogType}>) {
    const meta = TYPE_META[type];
    return (
        <Chip
            icon={<Box sx={{color: `${meta.color} !important`, display: "flex"}}>{meta.icon}</Box>}
            label={meta.label}
            size="small"
            sx={{
                bgcolor: alpha(meta.color, 0.12),
                color: meta.color,
                fontWeight: 600,
                fontSize: "0.7rem",
                height: 22,
                borderRadius: 1,
            }}
        />
    );
}

const columns: ColumnDef<LogEntry>[] = [
    {
        accessorKey: "type",
        header: "Typ",
        cell: ({row}) => <TypeChip type={row.original.type} />,
        meta: {width: 90},
    },
    {
        accessorKey: "timestamp",
        header: "Zeitstempel",
        cell: ({row}) => (
            <Typography variant="body2" sx={{fontFamily: "monospace", color: colors.mutedForeground, fontSize: "0.75rem"}}>
                {formatDateTime(row.original.timestamp)}
            </Typography>
        ),
        meta: {width: 170},
    },
    {
        accessorKey: "message",
        header: "Nachricht",
        cell: ({row}) => (
            <Typography
                variant="body2"
                sx={{
                    color: row.original.type === "error" ? colors.destructive : "text.primary",
                    fontWeight: row.original.type === "error" ? 500 : 400,
                    whiteSpace: "normal",
                    wordBreak: "break-word",
                    overflowWrap: "break-word",
                }}
            >
                {row.original.message}
            </Typography>
        ),
    },
    {
        accessorKey: "source",
        header: "Quelle",
        cell: ({row}) => (
            <Chip label={row.original.source} size="small" variant="outlined" sx={{fontSize: "0.7rem", height: 20}} />
        ),
        meta: {width: 150},
    },
];

export default function LogsPage() {
    const DEFAULT_PAGE_SIZE = 20;
    const [typeFilter, setTypeFilter] = useState<LogType | "all">("all");
    const [fromDate, setFromDate] = useState<Dayjs | null>(null);
    const [toDate, setToDate] = useState<Dayjs | null>(null);
    const [page, setPage] = useState(0);
    const [rowsPerPage, setRowsPerPage] = useState(DEFAULT_PAGE_SIZE);
    
    const [search, setSearch] = useState("");
    const [searchLogsError, setSearchLogsError] = useState<string | null>(null);

    const {mutate: searchLogs, data: searchResult, isPending: isFetching} = useSearchLogs({
        mutation: {
            onSuccess: () => {
                setSearchLogsError(null);
            },
            onError: (error) => {
                setSearchLogsError(getErrorMessage(error));
            }
        }
    });

    const logPage = searchResult as LogPage | null | undefined;
    const logs = logPage?.content ?? [];

    // Search parameters for debounced search
    const searchParams = useMemo(() => ({
        searchString: search || undefined,
        type: (typeFilter === "all" ? undefined : typeFilter),
        from: fromDate?.toISOString() ?? undefined,
        to: toDate?.toISOString() ?? undefined,
        page: page + 1, // API is 1-based
        size: rowsPerPage,
    }), [search, typeFilter, fromDate, toDate, page, rowsPerPage]);


    const handleFilterChange = (changes: {
        search?: string;
        type?: LogType | "all";
        from?: Dayjs | null;
        to?: Dayjs | null;
    }) => {
        if (changes.search !== undefined) {
            setSearch(changes.search);
        }
        if (changes.type   !== undefined) {
            setTypeFilter(changes.type);
        }
        if (changes.from   !== undefined) {
            setFromDate(changes.from);
        }
        if (changes.to     !== undefined) {
            setToDate(changes.to);
        }
        setPage(0);
    };

    const typeCounts = {
        error: logPage?.totalErrors ?? 0,
        warn:  logPage?.totalWarnings ?? 0,
        info:  logPage?.totalInfos ?? 0,
    };

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3}}>

            {/* ── Header ── */}
            <PageHeader
                title="System-Logs"
                description="Überwachen Sie Systemereignisse, Fehler und Aktivitäten."
            />

            {/* ── Summary chips ── */}
            <Stack direction="row" spacing={1.5} flexWrap="wrap">
                {(["error", "warn", "info"] as LogType[]).map((type) => {
                    const meta = TYPE_META[type];
                    const active = typeFilter === type;
                    const count = active ? (logPage?.totalElements ?? typeCounts[type]) : typeCounts[type];
                    return (
                        <Box
                            key={type}
                            onClick={() => handleFilterChange({type: active ? "all" : type})}
                            sx={{
                                display: "flex",
                                alignItems: "center",
                                gap: 1,
                                px: 2,
                                py: 1,
                                border: `1px solid ${active ? meta.color : colors.border}`,
                                borderRadius: 1.5,
                                bgcolor: active ? alpha(meta.color, 0.08) : "background.paper",
                                cursor: "pointer",
                                transition: "all 0.15s",
                                "&:hover": {borderColor: meta.color, bgcolor: alpha(meta.color, 0.06)},
                            }}
                        >
                            <Box sx={{color: meta.color, display: "flex"}}>{meta.icon}</Box>
                            <Typography variant="body2" sx={{fontWeight: 700, color: meta.color}}>{count}</Typography>
                            <Typography variant="body2" sx={{color: colors.mutedForeground}}>{meta.label}</Typography>
                        </Box>
                    );
                })}
            </Stack>

            {/* ── Filter bar ── */}
            <Box
                sx={{
                    display: "flex",
                    alignItems: "center",
                    gap: 2,
                    flexWrap: "wrap",
                    py: 2,
                    borderBottom: `1px solid ${colors.border}`,
                    borderTop: `1px solid ${colors.border}`,
                }}
            >
                <SearchInput
                    variant="text"
                    searchTerm={search}
                    onSearch={(value) => {
                        setSearch(value);
                        setPage(0);
                    }}
                    searchFn={searchLogs}
                    searchParams={searchParams}
                    sx={{width: 256}}
                    placeholder="Suchen"
                    size="small"
                    enabled={true}
                />
                <Select
                    size="small"
                    value={typeFilter}
                    onChange={(e) => handleFilterChange({type: e.target.value as LogType | "all"})}
                    sx={{minWidth: 150}}
                >
                    <MenuItem value="all">Alle Typen</MenuItem>
                    <Divider />
                    {(["error", "warn", "info"] as LogType[]).map((t) => (
                        <MenuItem key={t} value={t}>
                            <Stack direction="row" alignItems="center" spacing={0.75}>
                                <Box sx={{color: TYPE_META[t].color, display: "flex"}}>{TYPE_META[t].icon}</Box>
                                <span>{TYPE_META[t].label}</span>
                            </Stack>
                        </MenuItem>
                    ))}
                </Select>
                <LocalizationProvider dateAdapter={AdapterDayjs}
                                      adapterLocale="de"
                                      localeText={{
                                          cancelButtonLabel: "Abbrechen",
                                          okButtonLabel: "OK",
                                      }}
                                     >
                    <DateTimePicker
                        ampm={false}
                        label="Von"
                        value={fromDate}
                        onChange={(val) => handleFilterChange({from: val})}
                        maxDateTime={toDate ?? undefined}
                        slotProps={{textField: {size: "small", sx: {width: 220}}}}
                        format="DD/MM/YYYY HH:mm"
                    />
                    <DateTimePicker
                        label="Bis"
                        value={toDate}
                        onChange={(val) => handleFilterChange({to: val})}
                        minDateTime={fromDate ?? undefined}
                        slotProps={{textField: {size: "small", sx: {width: 220}}}}
                        format="DD/MM/YYYY HH:mm"
                    />
                </LocalizationProvider>
                <Tooltip title="Aktualisieren">
                    <IconButton
                        onClick={() => searchLogs({
                            data: searchParams,
                        })}
                        disabled={isFetching}
                    >
                        <RefreshIcon />
                    </IconButton>
                </Tooltip>
            </Box>

            <ZSnackbar
                open={!!searchLogsError}
                message={searchLogsError}
                onClose={() => setSearchLogsError(null)}
                autoHideDuration={null}
                severity="error"
            />

            {/* ── Table ── */}
            <TableWithPagination
                columns={columns}
                data={logs}
                getRowId={(row) => row.id}
                isFetching={isFetching}
                emptyMessage="Keine Log-Einträge vorhanden"
                count={logPage?.totalElements ?? 0}
                page={page}
                rowsPerPage={rowsPerPage}
                onPageChange={setPage}
                onRowsPerPageChange={(rpp) => {setRowsPerPage(rpp); setPage(0);}}
            />
        </Box>
    );
}
