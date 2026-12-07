import {useMemo, useState} from "react";
import {Autocomplete, Box, TextField, Typography} from "@mui/material";
import type {Member, MemberPage} from "@/api/model";
import {formatDate} from "@/utils/date_time.ts";
import {useGetMember, useSearchMembers} from "@/api/generated/mitgliederverwaltung";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import {useDebouncedSearch} from "@/hooks/useDebouncedSearch";

type MemberWithId = Member & { id: string };

/**
 * Props for the GuardianDropDown component.
 */
interface GuardianDropDownProps {
    selectedGuardianId: string;
    onChange: (member: Member | null) => void;
    disabled?: boolean;
}

/**
 * Utility function to get the full name of a member.
 */
function getMemberName(member: Member): string {
    return `${member.firstName} ${member.lastName}`;
}



/**
 * Dropdown component for selecting a guardian from a list of members. It allows searching for members by name
 * and displays their birth date in the options.
 */
export function GuardianDropDown(
    {
        selectedGuardianId,
        onChange,
        disabled = false,
    }: GuardianDropDownProps) {
    
    const [searchString, setSearchString] = useState("");
    const [searchMemberError, setSearchMemberError] = useState<string | null>(null);

    const {mutate: searchMembers, data: searchMembersData, isPending: isSearchPending} = useSearchMembers({
        mutation: {
            onSuccess: () => {
                setSearchMemberError(null);
            },
            onError: (error) => {
                setSearchMemberError(getErrorMessage(error));
            }
        }
    });

    // Use debounced search hook instead of manual setTimeout
    const searchParams = useMemo(() => ({
        searchString: searchString.trim(),
        page: 1,
        size: 20,
    }), [searchString]);

    useDebouncedSearch(
        searchMembers,
        searchParams,
        searchString.trim().length > 0
    );

    // Load the selected member's data if a guardian ID is provided and it's not already in the search results.
    const {data: selectedMemberData, error: memberErrorObj, isError: isMemberError} = useGetMember(
        selectedGuardianId,
        {
            query: {
                enabled: Boolean(selectedGuardianId),
            },
        }
    );
    const memberErrorMessage = isMemberError ? getErrorMessage(memberErrorObj) : null;

    /**
     * Memoized list of members from the search results.
     */
    const searchedMembers = useMemo(
        () => (searchMembersData as MemberPage | null | undefined)?.content ?? [],
        [searchMembersData]
    );

    /**
     * Memoized list of options for the dropdown, filtering out any members without an ID.
     */
    const options = useMemo(
        () => searchedMembers.filter((member): member is MemberWithId => Boolean(member.id)),
        [searchedMembers]
    );

    /**
     * Memoized selected member, which checks if the selected guardian ID is in the current options
     * or if it needs to load the member data separately.
     */
    const selectedMember = useMemo(() => {
        if (!selectedGuardianId) {
            return null;
        }

        const memberInOptions = options.find(m => m.id === selectedGuardianId);
        if (memberInOptions) {
            return memberInOptions;
        }

        const loadedMember = selectedMemberData;
        if (loadedMember && 'id' in loadedMember && loadedMember.id) {
            return loadedMember as unknown as MemberWithId;
        }

        return null;
    }, [selectedGuardianId, options, selectedMemberData]);

    return (
        <Autocomplete
            fullWidth
            disabled={disabled}
            value={selectedMember}
            onChange={(_, value) => {
                onChange(value ?? null);
            }}
            onInputChange={(_, value, reason) => {
                if (reason === 'input') {
                    setSearchString(value);
                }
                if (reason === "clear") {
                    setSearchString("");
                }
            }}
            options={searchString.trim().length > 0 ? options : []}
            loading={isSearchPending}
            loadingText="Suchen..."
            getOptionLabel={(option) => getMemberName(option)}
            isOptionEqualToValue={(option, value) => option.id === value.id}
            noOptionsText="Keinen Vormund gefunden"
            renderInput={(params) => (
                <TextField
                    {...params}
                    label={"Vormund"}
                    placeholder={"Vormund suchen"}
                    error={!!memberErrorMessage || !!searchMemberError}
                    helperText={memberErrorMessage ?? searchMemberError}
                />)}
            renderOption={(props, option) => (
                <li {...props} key={option.id}>
                    <Box>
                        <Typography variant="body1" fontWeight={600}>
                            {getMemberName(option)}
                        </Typography>
                        <Typography variant="body2" color="text.secondary">
                            {formatDate(option.birthDate)}
                        </Typography>
                    </Box>
                </li>
            )}
        />
    );
}
