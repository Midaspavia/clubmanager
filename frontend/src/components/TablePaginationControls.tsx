import {TablePagination} from "@mui/material"

const SMALL = 10
const MEDIUM = 20
const LARGE = 50

type RowsPerPageOption = number | {label: string; value: number}

type TablePaginationControlsProps = {
    count: number
    page: number
    rowsPerPage: number
    rowsPerPageOptions?: RowsPerPageOption[]
    onPageChange: (newPage: number) => void
    onRowsPerPageChange: (rowsPerPage: number) => void
    labelRowsPerPage?: string
    labelDisplayedRows?: (args: {from: number; to: number; count: number}) => string
}

export function TablePaginationControls({
    count,
    page,
    rowsPerPage,
    rowsPerPageOptions = [SMALL, MEDIUM, LARGE, {label: "Alle", value: 99999}],
    onPageChange,
    onRowsPerPageChange,
    labelRowsPerPage = "Pro Seite:",
    labelDisplayedRows = ({from, to, count}) => `${from}–${to} von ${count}`,
}: TablePaginationControlsProps) {
    return (
        <TablePagination
            component="div"
            count={count}
            page={page}
            rowsPerPage={rowsPerPage}
            rowsPerPageOptions={rowsPerPageOptions}
            onPageChange={(_, newPage) => onPageChange(newPage)}
            onRowsPerPageChange={(event) => onRowsPerPageChange(Number(event.target.value))}
            labelRowsPerPage={labelRowsPerPage}
            labelDisplayedRows={labelDisplayedRows}
        />
    )
}