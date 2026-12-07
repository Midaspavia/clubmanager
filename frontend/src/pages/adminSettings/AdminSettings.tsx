import {useMemo, useState} from "react"
import {
    Alert,
    Box,
    Button,
    Card,
    CardContent,
    FormControl,
    InputLabel,
    MenuItem,
    Select,
    Stack,
    Typography,
} from "@mui/material"
import type {SelectChangeEvent} from "@mui/material/Select"
import ManageAccounts from "@mui/icons-material/ManageAccounts"
import {PageHeader} from "@/components/PageHeader"
import {
    useListMembers,
    useRevokeAndResetPassword,
    useSearchMembers,
    useUpdateMemberRole,
} from "@/api/generated/mitgliederverwaltung"
import type {ColumnDef} from "@tanstack/react-table"
import type {Member} from "@/api/model"
import type {MemberPage} from "@/api/model/memberPage"
import type {UpdateMemberRoleRequestRole} from "@/api/model/updateMemberRoleRequestRole"
import {SectionHeader} from "../../components/SectionHeader"
import {ConfirmDialog, HighlightedText} from "@/components/ConfirmDialog"
import {TableWithPagination} from "../../components/TableWithPagination"
import {colors} from "@/theme"
import {ROLE_ADMIN, ROLE_MEMBER, ROLE_TRAINER} from "@/context/UserContext"
import {SearchInput} from "@/components/SearchInput";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";

type MemberRow = {
    readonly id: string
    readonly name: string
    readonly email: string
    readonly role: string
}

const roleOptions = ["Admin", "Trainer", "Mitglied", "Keine"] as const

const mapApiRoleToLabel = (role: string | undefined): string => {
    switch (role?.toUpperCase()) {
        case ROLE_ADMIN:
            return "Admin"
        case ROLE_TRAINER:
            return "Trainer"
        case ROLE_MEMBER:
            return "Mitglied"
        default:
            return "Keine"
    }
}

type MemberWithRole = Member & {role?: string}

function toMemberRow(src: MemberWithRole): MemberRow {
    return {
        id: src.id ?? "",
        name: `${src.firstName} ${src.lastName}`,
        email: src.email,
        role: mapApiRoleToLabel(src.role),
    }
}

interface ColumnFactoryProps {
    selectedRoles: Record<string, string>
    setPendingRole: (role: string) => void
    setRoleDialogMember: (member: MemberRow | null) => void
    setPasswordResetMember: (member: MemberRow | null) => void
}

function createColumns({selectedRoles, setPendingRole, setRoleDialogMember, setPasswordResetMember}: ColumnFactoryProps): ColumnDef<MemberWithRole>[] {
    return [
        {
            id: "firstName",
            header: "Vorname",
            cell: ({row}) => <Typography noWrap>{row.original.firstName}</Typography>,
        },
        {
            id: "lastName",
            header: "Nachname",
            cell: ({row}) => <Typography noWrap>{row.original.lastName}</Typography>,
        },
        {
            id: "email",
            header: "E-Mail",
            cell: ({row}) => (
                <Typography color="text.secondary" noWrap>{row.original.email}</Typography>
            ),
        },
        {
            id: "rolle",
            header: "Rolle",
            cell: ({row}) => {
                const id = row.original.id ?? ""
                const selectedRole = selectedRoles[id] ?? mapApiRoleToLabel(row.original.role)
                return <Typography>{selectedRole}</Typography>
            },
        },
        {
            id: "aktionen",
            header: "Aktionen",
            meta: {width: "1%"},
            cell: ({row}) => {
                const member = toMemberRow(row.original)
                const {id, name, email} = member
                const selectedRole = selectedRoles[id] ?? member.role

                return (
                    <Stack direction="row" spacing={1.5} alignItems="center" sx={{display: "inline-flex"}}>
                        <FormControl size="small">
                            <InputLabel id={`role-label-${id}`}>Rolle</InputLabel>
                            <Select
                                labelId={`role-label-${id}`}
                                label="Rolle"
                                value={selectedRole}
                                onChange={(event: SelectChangeEvent) => {
                                    const nextRole = event.target.value
                                    if (nextRole === selectedRole) {
                                        return
                                    }
                                    setPendingRole(nextRole)
                                    setRoleDialogMember({id, name, email, role: selectedRole})
                                }}
                            >
                                {roleOptions.map((role) => (
                                    <MenuItem key={role} value={role}>{role}</MenuItem>
                                ))}
                            </Select>
                        </FormControl>

                        <Button
                            variant="contained"
                            color="error"
                            size="small"
                            sx={{whiteSpace: "nowrap", flexShrink: 0}}
                            onClick={() => setPasswordResetMember({id, name, email, role: selectedRole})}
                        >
                            Passwort zurücksetzen
                        </Button>
                    </Stack>
                )
            },
        },
    ]
}

export default function AdminSettings() {
    const [selectedRoles, setSelectedRoles] = useState<Record<string, string>>({})
    const [roleDialogMember, setRoleDialogMember] = useState<MemberRow | null>(null)
    const [passwordResetMember, setPasswordResetMember] = useState<MemberRow | null>(null)
    const [page, setPage] = useState(1)
    const [pageSize, setPageSize] = useState(10)
    const [successMessage, setSuccessMessage] = useState<string | null>(null)
    const [errorMessage, setErrorMessage] = useState<string | null>(null)
    const [searchString, setSearchString] = useState("")
    const [searchMemberError, setSearchMemberError] = useState<string | null>(null);

    const {
        data: membersPage,
        refetch: refetchMembers,
        isError: isMembersError,
        error: membersErrorObj
    } = useListMembers<MemberPage>({page, size: pageSize})
    const membersError = isMembersError ? getErrorMessage(membersErrorObj) : null;

    const members = useMemo(
        () => (membersPage?.content ?? []) as MemberWithRole[],
        [membersPage?.content],
    )
    const {mutate: searchMembers, data: searchResponse, isPending: isSearchPending} = useSearchMembers({
        mutation: {
            onSuccess: () => {
                setSearchMemberError(null);
            },
            onError: (error) => {
                setSearchMemberError(getErrorMessage(error));
            }
        }
    })
    const {mutateAsync: triggerReset, isPending: isResetting} = useRevokeAndResetPassword()
    const [isSavingRole, setIsSavingRole] = useState(false)
    const [pendingRole, setPendingRole] = useState<string | null>(null)
    const updateMemberRole = useUpdateMemberRole()

    /**
     * Filters members based on the search string.
     * Uses debounced backend search when search is active.
     */
    const isFiltering = Boolean(searchString)
    const filteredMembers = useMemo(() => {
        if (!isFiltering) {
            return members
        }
        const pageSearch = searchResponse as MemberPage | null | undefined
        return (pageSearch?.content ?? []) as MemberWithRole[]
    }, [isFiltering, members, searchResponse])

    /**
     * Gets the correct total element count depending on whether filtering is active.
     * When filtering: use totalElements from search response
     * When not filtering: use totalElements from members page
     */
    const effectiveCount = useMemo(() => {
        if (isFiltering) {
            const pageSearch = searchResponse as MemberPage | null | undefined
            return pageSearch?.totalElements ?? 0
        }
        return membersPage?.totalElements ?? 0
    }, [isFiltering, searchResponse, membersPage])

    const saveMemberRole = async (memberId: string, role: string) => {
        const mapRoleToApiRole = (r: string): UpdateMemberRoleRequestRole => {
            switch (r) {
                case "Admin":
                    return "ADMIN"
                case "Trainer":
                    return "TRAINER"
                case "Mitglied":
                    return "MEMBER"
                default:
                    return "NONE"
            }
        }

        const apiRole = mapRoleToApiRole(role)
        return updateMemberRole.mutateAsync({id: memberId, data: {role: apiRole}})
    }

    const handleConfirmChangeRole = async () => {
        if (!roleDialogMember || !pendingRole) {
            return
        }

        setIsSavingRole(true)
        try {
            await saveMemberRole(roleDialogMember.id, pendingRole)
            setSelectedRoles((current) => ({...current, [roleDialogMember.id]: pendingRole}))
            await refetchMembers()
            setSuccessMessage(`Rolle von ${roleDialogMember.name} erfolgreich auf ${pendingRole} geändert.`)
        } catch (error) {
            setErrorMessage(getErrorMessage(error))
        } finally {
            setIsSavingRole(false)
            setRoleDialogMember(null)
            setPendingRole(null)
        }
    }

    const columns = useMemo(
        () => createColumns({selectedRoles, setPendingRole, setRoleDialogMember, setPasswordResetMember}),
        [selectedRoles, setPendingRole, setRoleDialogMember, setPasswordResetMember],
    )

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
            <PageHeader
                title="Einstellungen"
                description="Verwalten Sie die Berechtigungen und Zugriffsrollen Ihrer Mitglieder"
            />

            <Card variant="outlined" sx={{overflow: "hidden"}}>
                <CardContent sx={{p: {xs: 2.5, md: 3.5}}}>
                    <Stack spacing={3}>
                        <SectionHeader
                            icon={ManageAccounts}
                            title="Mitgliederverwaltung"
                            description="Rollen ändern und Passwort zurücksetzen direkt pro Mitglied."
                        />

                        {searchMemberError && (
                            <Alert severity="error" onClose={() => setSearchMemberError(null)}>
                                {searchMemberError}
                            </Alert>
                        )}

                        <SearchInput
                            variant="text"
                            searchTerm={searchString}
                            onSearch={(value) => {
                                setSearchString(value)
                                setPage(1)
                            }}
                            searchFn={searchMembers}
                            searchParams={{ page: 1, size: pageSize }}
                            enabled={isFiltering}
                            placeholder="Mitglieder suchen..."
                            fullWidth
                            size="small"
                        />

                        {membersError && (
                            <Alert severity="error">{membersError}</Alert>
                        )}

                        <TableWithPagination
                            columns={columns}
                            data={filteredMembers}
                            getRowId={(row) => row.id ?? ""}
                            count={effectiveCount}
                            page={page - 1}
                            rowsPerPage={pageSize}
                            isFetching={isFiltering && isSearchPending}
                            onPageChange={(newPage) => setPage(newPage + 1)}
                            onRowsPerPageChange={(newPageSize) => {
                                setPageSize(newPageSize)
                                setPage(1)
                            }}
                        />
                    </Stack>
                </CardContent>
            </Card>

            <ConfirmDialog
                open={roleDialogMember !== null}
                title="Rolle ändern"
                text={<>
                    Möchten Sie die Rolle von{" "}
                    <HighlightedText>{roleDialogMember?.name ?? ""}</HighlightedText>{" "}
                    von{" "}
                    <HighlightedText color={colors.primary}>{roleDialogMember?.role ?? ""}</HighlightedText>{" "}
                    zu{" "}
                    <HighlightedText color="success.main">{pendingRole ?? ""}</HighlightedText>{" "}
                    ändern?
                </>}
                isPending={isSavingRole}
                onClose={() => {
                    setRoleDialogMember(null)
                    setPendingRole(null)
                }}
                onConfirm={handleConfirmChangeRole}
            />

            <ConfirmDialog
                open={passwordResetMember !== null}
                title="Passwort zurücksetzen"
                text={<>
                    Möchten Sie für{" "}
                    <HighlightedText>{passwordResetMember?.name ?? ""}</HighlightedText>{" "}
                    eine Passwort-Reset-E-Mail an{" "}
                    <HighlightedText>{passwordResetMember?.email ?? ""}</HighlightedText>{" "}
                    senden?
                </>}
                confirmLabel="Reset-Mail senden"
                isPending={isResetting}
                onClose={() => setPasswordResetMember(null)}
                onConfirm={async () => {
                    if (!passwordResetMember?.id) {
                        return
                    }
                    try {
                        await triggerReset({id: passwordResetMember.id})
                        setSuccessMessage(`Reset-Mail erfolgreich gesendet an ${passwordResetMember.email}`)
                        setPasswordResetMember(null)
                        await refetchMembers()
                    } catch (error) {
                        setErrorMessage(getErrorMessage(error))
                    }
                }}
            />

            <ZSnackbar
                open={!!successMessage}
                message={successMessage}
                onClose={() => setSuccessMessage(null)}
            />

            <ZSnackbar
                open={!!errorMessage}
                message={errorMessage}
                onClose={() => setErrorMessage(null)}
                autoHideDuration={null}
                severity="error"
            />

        </Box>
    )
}
