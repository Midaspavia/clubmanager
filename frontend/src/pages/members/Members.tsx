import {
    Alert,
    Box,
    Button,
    Dialog,
    DialogContent,
    DialogTitle,
    Paper,
} from "@mui/material";
import {PageHeader} from "@/components/PageHeader";
import AddIcon from "@mui/icons-material/Add";
import {MemberDialog} from "@/pages/members/MemberDialog.tsx"
import {type MemberActionEvent, MembersTable} from "@/pages/members/MemberTable.tsx"
import {MembersProvider, useMembersContext} from "@/pages/members/MemberContext";
import {useListGroups} from "@/api/generated/mitgliederverwaltung.ts";
import type {GroupShort, Member} from "@/api/model";
import {useMemo, useState} from "react";
import CsvImportWindow from "@/components/import/CsvImportWindow";
import {useUserContext} from "@/context/UserContext";
import {unwrapData} from "@/utils/unwrapData";
import {getErrorMessage} from "@/utils/errorHandler";
import ZSnackbar from "@/components/ZSnackbar.tsx";

/**
 * Members page – loads and displays the member list.
 * Handles loading, error (with retry), and empty states.
 * Data is cached for 5 minutes to reduce unnecessary API calls.
 * Search and group filtering are handled inside MembersTable via useSearchMembers.
 */
export default function Members() {
    return (
        <MembersProvider>
            <MembersContent/>
        </MembersProvider>
    );
}

/**
 * Container component for member management UI.
 *
 * Responsibilities:
 * - fetch auxiliary group data for table filters
 * - route row actions (edit/delete) coming from `MembersTable`
 * - orchestrate create/edit/import dialogs
 */
function MembersContent() {
    /**
     * State for controlling the visibility of the member form dialog and import dialog, as well as the member being edited.
     */
    const [isFormDialogOpen, setIsFormDialogOpen] = useState(false)
    const [isImportDialogOpen, setIsImportDialogOpen] = useState(false)
    const [memberToEdit, setMemberToEdit] = useState<Member | null>(null)
    // only setter is needed. The value is not used.
    const [, setHasActiveFilter] = useState(false)

    // Access the current user's role to conditionally render admin-only actions.
    const {isAdmin} = useUserContext();

    const [successMessage, setSuccessMessage] = useState<string | null>(null);
    const [errorMessage, setErrorMessage] = useState<string | null>(null);

    /**
     * Fetches available groups and normalizes response shape for table filter options.
     * Uses onError callback to capture and display errors.
     */
    const {data: groupsData, error: groupsErrorObj, isError: isGroupsError} = useListGroups();
    const groupsErrorMessage = isGroupsError ? getErrorMessage(groupsErrorObj) : null;
    const groups = useMemo(() => unwrapData<GroupShort[]>(groupsData) ?? [], [groupsData]);

    /**
     * Member context actions used by this page.
     */
    const {deleteMember, refresh, isError, error} = useMembersContext();
    const membersError = isError ? getErrorMessage(error) : null;

    /**
     * Handles member-related actions emitted by the UI.
     *
     * @param event - The action payload containing the action `type` and the target `member`.
     * @param event.type - The action to perform (`"edit"` or `"delete"`).
     * @param event.member - The member associated with the action.
     *     *
     * @returns A promise that resolves when the action has been processed.
     */
    const handleMemberAction = async ({type, member}: MemberActionEvent) => {
        if (type === "none") {
            return;
        }
        if (type === "edit") {
            setMemberToEdit(member);
            return;
        }

        if (type === "delete") {
            if (!member.id) {
                return;
            }
            try {
                await deleteMember(member.id);
                setSuccessMessage(`Mitglied erfolgreich gelöscht: ${member.firstName} ${member.lastName}`);
            } catch (err) {
                setErrorMessage(getErrorMessage(err));
            }
        }
    };

    /**
     * Closes the edit dialog and reloads member data to reflect saved changes.
     * If there's an active search term, always refresh to ensure search results are up-to-date.
     */
    const closeEditDialog = async (saved: boolean) => {
        setMemberToEdit(null);
        if (!saved) {
            return
        }

        // Refresh on save, or additionally refresh if search is active to update filtered results
        await refresh()
    };

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
            <PageHeader
                title="Mitglieder"
                description="Verwalten Sie Ihre Vereinsmitglieder."
            />

            {membersError && (
                <Alert severity="error">{membersError}</Alert>
            )}

            {groupsErrorMessage && (
                <Alert severity="error">{groupsErrorMessage}</Alert>
            )}

            {isAdmin && (
                <Box sx={{display: "flex", gap: 1, justifyContent: "flex-end"}}>
                    <Button variant="outlined" onClick={() => setIsImportDialogOpen(true)}>
                        CSV Importieren
                    </Button>


                    <Button variant="contained" startIcon={<AddIcon/>} onClick={() => setIsFormDialogOpen(true)}>
                        Mitglied Hinzufügen
                    </Button>
                </Box>
            )}

            <MemberDialog
                dialogTitle="Neues Mitglied Hinzufügen"
                isOpen={isFormDialogOpen}
                mode="create"
                onClose={() => setIsFormDialogOpen(false)}
                onSuccess={(message) => {
                    setSuccessMessage(message);
                }}
            />

            <MemberDialog
                dialogTitle="Mitglied bearbeiten"
                isOpen={Boolean(memberToEdit)}
                mode="edit"
                initialData={memberToEdit ?? undefined}
                memberId={memberToEdit?.id}
                onClose={closeEditDialog}
                onSuccess={(message) => {
                    setSuccessMessage(message);
                }}
            />

            <Dialog open={isImportDialogOpen} onClose={() => setIsImportDialogOpen(false)} maxWidth="lg" fullWidth>
                <DialogTitle sx={{pb: 1}}>Mitglieder per CSV importieren</DialogTitle>
                <DialogContent sx={{p: 0, maxHeight: "90vh"}}>
                    <CsvImportWindow onImportSuccess={async () => {
                        await refresh();
                    }}/>
                </DialogContent>
            </Dialog>

            <Paper sx={{p: 2, bgcolor: "background.paper"}}>

                <MembersTable
                    mode={isAdmin ? "edit-delete" : "none"}
                    groups={groups}
                    onMemberAction={isAdmin ? handleMemberAction : null}
                    onSearchStateChanged={setHasActiveFilter}
                />

            </Paper>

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
    );
}
