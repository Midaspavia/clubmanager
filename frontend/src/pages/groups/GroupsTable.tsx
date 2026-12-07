import {useMemo} from "react";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";
import StarIcon from "@mui/icons-material/Star";
import {Box, IconButton, Tooltip, Typography} from "@mui/material";
import type {ColumnDef} from "@tanstack/react-table";
import type {GroupMember} from "@/api/model";
import {formatDate} from "@/utils/date_time.ts";
import {TableWithPagination} from "../../components/TableWithPagination";
import {colors} from "@/theme";

function formatText(value?: string) {
    return value?.trim() ? value : "-";
}

function TruncatedValue({value}: { value: string }) {
    const truncatedStyle: React.CSSProperties = {
        display: "block",
        overflow: "hidden",
        textOverflow: "ellipsis",
        whiteSpace: "nowrap",
    };

    if (value === "-") {
        return <span style={truncatedStyle}>{value}</span>;
    }

    return (
        <Tooltip title={value} placement="top">
            <span style={truncatedStyle}>
                {value}
            </span>
        </Tooltip>
    );
}

interface ColumnFactoryProps {
    isRemoving: boolean;
    removingMemberId?: string;
    onRequestRemove: (member: GroupMember) => void;
}

function createColumns({isRemoving, removingMemberId, onRequestRemove}: ColumnFactoryProps): ColumnDef<GroupMember>[] {
    return [
        {
            id: "firstName",
            header: "Vorname",
            cell: ({row}) => <TruncatedValue value={formatText(row.original.firstName)}/>,
        },
        {
            id: "lastName",
            header: "Nachname",
            cell: ({row}) => (
                <Box sx={{display: "flex", alignItems: "center", gap: 0.5, overflow: "hidden"}}>
                    <TruncatedValue value={formatText(row.original.lastName)}/>
                    {row.original.isGroupLeader && (
                        <StarIcon sx={{fontSize: 16, color: colors.organizerIcon, flexShrink: 0}}/>
                    )}
                </Box>
            ),
        },
        {
            id: "email",
            header: "Email",
            cell: ({row}) => <TruncatedValue value={formatText(row.original.email)}/>,
        },
        {
            id: "phone",
            header: "Telefon",
            cell: ({row}) => <TruncatedValue value={formatText(row.original.phone)}/>,
        },
        {
            id: "birthDate",
            header: "Geburtstag",
            cell: ({row}) => <TruncatedValue value={formatDate(row.original.birthDate)}/>,
        },
        {
            id: "action",
            header: "",
            meta: {align: "right"},
            cell: ({row}) => {
                const member = row.original;
                const memberId = member.memberId;
                return (
                    <Tooltip title="Aus Gruppe entfernen">
                        <span>
                            <IconButton
                                color="error"
                                size="small"
                                disabled={!memberId || (isRemoving && removingMemberId === memberId)}
                                onClick={() => onRequestRemove(member)}
                                aria-label="Mitglied aus Gruppe entfernen"
                            >
                                <DeleteOutlineIcon fontSize="small"/>
                            </IconButton>
                        </span>
                    </Tooltip>
                );
            },
        },
    ];
}

interface GroupsTableProps {
    rows: GroupMember[];
    onRequestRemove: (member: GroupMember) => void;
    isRemoving: boolean;
    removingMemberId?: string;
    // Pagination
    count?: number;
    page?: number;
    rowsPerPage?: number;
    onPageChange?: (page: number) => void;
    onRowsPerPageChange?: (rowsPerPage: number) => void;
}

export function GroupsTable({
    rows,
    onRequestRemove,
    isRemoving,
    removingMemberId,
    count,
    page,
    rowsPerPage,
    onPageChange,
    onRowsPerPageChange,
}: GroupsTableProps) {
    const columns = useMemo(
        () => createColumns({isRemoving, removingMemberId, onRequestRemove}),
        [isRemoving, removingMemberId, onRequestRemove],
    );

    return (
        <TableWithPagination
            columns={columns}
            data={rows}
            getRowId={(row, index) => row.memberId ?? `group-member-${index}`}
            getRowSx={(row) => row.isGroupLeader ? {bgcolor: colors.organizerHighlight} : {}}
            emptyMessage="Keine Mitglieder gefunden"
            footerLeft={
                <Box sx={{display: "flex", alignItems: "center", gap: 0.5, bgcolor: colors.organizerHighlight, px: 1, py: 0.5, borderRadius: 1}}>
                    <StarIcon sx={{fontSize: 16, color: colors.organizerIcon}}/>
                    <Typography variant="caption" color="text.secondary">Gruppenleiter/in</Typography>
                </Box>
            }
            count={count}
            page={page}
            rowsPerPage={rowsPerPage}
            onPageChange={onPageChange}
            onRowsPerPageChange={onRowsPerPageChange}
        />
    );
}
