import React, {useState} from "react";
import {
    type ColumnDef,
    flexRender,
    getCoreRowModel,
    getSortedRowModel,
    type RowData,
    type SortingState,
    useReactTable,
} from "@tanstack/react-table";
import {
    Box,
    LinearProgress,
    Table,
    TableBody,
    TableCell,
    TableContainer,
    TableHead,
    TableRow,
    Typography,
} from "@mui/material";
import type {SxProps, Theme} from "@mui/material/styles";
import {colors} from "@/theme";
import {TablePaginationControls} from "@/components/TablePaginationControls";

declare module "@tanstack/react-table" {
    // eslint-disable-next-line @typescript-eslint/no-unused-vars
    interface ColumnMeta<TData extends RowData, TValue> {
        width?: string | number;
        align?: "left" | "center" | "right";
    }
}

interface MemberBaseTableProps<T extends object> {
    columns: ColumnDef<T>[];
    data: T[];
    getRowId?: (row: T, index: number) => string;
    onRowClick?: (row: T) => void;
    getRowSx?: (row: T) => SxProps<Theme>;
    isFetching?: boolean;
    emptyMessage?: string;
    containerSx?: SxProps<Theme>;
    tableSx?: SxProps<Theme>;
    footerLeft?: React.ReactNode;
    // Pagination – all four required together, or omit all to hide pagination
    count?: number;
    page?: number;
    rowsPerPage?: number;
    onPageChange?: (page: number) => void;
    onRowsPerPageChange?: (rowsPerPage: number) => void;
}

export function TableWithPagination<T extends object>({
    columns,
    data,
    getRowId,
    onRowClick,
    getRowSx,
    isFetching,
    emptyMessage = "Keine Mitglieder gefunden",
    containerSx,
    tableSx,
    footerLeft,
    count,
    page,
    rowsPerPage,
    onPageChange,
    onRowsPerPageChange,
}: MemberBaseTableProps<T>) {
    const [sorting, setSorting] = useState<SortingState>([]);

    const table = useReactTable({
        columns,
        data,
        getRowId,
        onSortingChange: setSorting,
        getCoreRowModel: getCoreRowModel(),
        getSortedRowModel: getSortedRowModel(),
        manualPagination: true,
        state: {sorting},
    });

    const rows = table.getRowModel().rows;
    const isClickable = Boolean(onRowClick);
    const hasPagination =
        count !== undefined &&
        page !== undefined &&
        rowsPerPage !== undefined &&
        onPageChange !== undefined &&
        onRowsPerPageChange !== undefined;

    return (
        <Box sx={{width: "100%"}}>
            <TableContainer
                sx={{
                    boxShadow: "none",
                    border: `1px solid ${colors.border}`,
                    borderRadius: 1,
                    position: "relative",
                    ...containerSx as object,
                }}
            >
                {isFetching && (
                    <LinearProgress sx={{position: "absolute", top: 0, left: 0, right: 0, zIndex: 1}}/>
                )}
                <Table size="small" sx={tableSx}>
                    <TableHead>
                        {table.getHeaderGroups().map((headerGroup) => (
                            <TableRow key={headerGroup.id}>
                                {headerGroup.headers.map((header) => (
                                    <TableCell
                                        key={header.id}
                                        align={header.column.columnDef.meta?.align}
                                        sx={{
                                            fontWeight: "bold",
                                            bgcolor: colors.border,
                                            ...(header.column.columnDef.meta?.width
                                                ? {width: header.column.columnDef.meta.width}
                                                : {}),
                                        }}
                                    >
                                        {header.isPlaceholder
                                            ? null
                                            : flexRender(header.column.columnDef.header, header.getContext())}
                                    </TableCell>
                                ))}
                            </TableRow>
                        ))}
                    </TableHead>
                    <TableBody>
                        {rows.length === 0 ? (
                            <TableRow>
                                <TableCell colSpan={columns.length} sx={{height: 96, textAlign: "center"}}>
                                    <Typography variant="body2">{emptyMessage}</Typography>
                                </TableCell>
                            </TableRow>
                        ) : (
                            rows.map((row) => (
                                <TableRow
                                    key={row.id}
                                    hover
                                    onClick={isClickable ? () => onRowClick!(row.original) : undefined}
                                    sx={{
                                        ...(isClickable ? {cursor: "pointer"} : {}),
                                        ...(getRowSx ? getRowSx(row.original) as object : {}),
                                    }}
                                >
                                    {row.getVisibleCells().map((cell) => (
                                        <TableCell
                                            key={cell.id}
                                            align={cell.column.columnDef.meta?.align}
                                            sx={cell.column.columnDef.meta?.width
                                                ? {width: cell.column.columnDef.meta.width}
                                                : undefined}
                                        >
                                            {flexRender(cell.column.columnDef.cell, cell.getContext())}
                                        </TableCell>
                                    ))}
                                </TableRow>
                            ))
                        )}
                    </TableBody>
                </Table>
            </TableContainer>

            {(hasPagination || footerLeft) && (
                <Box sx={{display: "flex", alignItems: "center", justifyContent: "space-between"}}>
                    <Box sx={{pl: 1}}>{footerLeft}</Box>
                    {hasPagination && (
                        <TablePaginationControls
                            count={count}
                            page={page}
                            rowsPerPage={rowsPerPage}
                            onPageChange={onPageChange}
                            onRowsPerPageChange={onRowsPerPageChange}
                        />
                    )}
                </Box>
            )}
        </Box>
    );
}