import { useSearchEvents, useSearchGroups, useSearchMembers } from "@/api/generated/mitgliederverwaltung";
import type { Event, GroupShort, Member, MemberPage } from "@/api/model";
import { SearchInput } from "@/components/SearchInput";
import { useDebouncedSearch } from "@/hooks/useDebouncedSearch";
import { getErrorMessage } from "@/utils/errorHandler.ts";
import SearchIcon from "@mui/icons-material/Search";
import { Alert, Box, Chip, TextField, Typography, useTheme } from "@mui/material";
import type { AutocompleteRenderInputParams } from "@mui/material/Autocomplete";
import { alpha } from "@mui/material/styles";
import { useCallback, useMemo, useState } from "react";

// We define a unified type for both members and groups to simplify handling in the component.
export type Receiver =
    | { type: "member"; data: Member }
    | { type: "group"; data: GroupShort }
    | { type: "event"; data: Event };

interface ReceiverSelectorProps {
    readonly onChange: (receivers: Receiver[]) => void;
    readonly value?: Receiver[];
}

/**
 * ReceiverSelector allows users to search for and select email recipients,
 * which can be either individual members or groups.
 */
export default function ReceiverSelector(
    {
        onChange,
        value = [],
    }: ReceiverSelectorProps) {
    // State for the search term, selected receivers, and search results for members and groups.
    const [searchTerm, setSearchTerm] = useState("");
    const theme = useTheme();
    const [memberResults, setMemberResults] = useState<Member[]>([]);
    const [groupResults, setGroupResults] = useState<GroupShort[]>([]);
    const [eventResults, setEventResults] = useState<Event[]>([]);
    const [memberError, setMemberError] = useState<string | null>(null);
    const [groupError, setGroupError] = useState<string | null>(null);
    const [eventError, setEventError] = useState<string | null>(null);

    // Hooks for searching members and groups, with success and error handlers to update the respective results state.
    const {mutate: searchMembers} = useSearchMembers({
        mutation: {
            onSuccess: (data) => {
                const page = data as unknown as MemberPage;
                setMemberResults(page?.content ?? []);
                setMemberError(null);
            },
            onError: (error) => {
                setMemberError(getErrorMessage(error));
                setMemberResults([]);
            },
        },
    });

    // The searchGroups hook is used to search for groups based on the search term, and updates the groupResults state on success.
    const {mutate: searchGroups} = useSearchGroups({
        mutation: {
            onSuccess: (data) => {
                const groups = data as unknown as GroupShort[];
                setGroupResults(groups ?? []);
                setGroupError(null);
            },
            onError: (error) => {
                setGroupError(getErrorMessage(error));
                setGroupResults([]);
            },
        },
    });

    const {mutate: searchEvents} = useSearchEvents({
        mutation: {
            onSuccess: (data) => {
                const page = data as unknown as MemberPage;
                setEventResults(page?.content ?? []);
                setEventError(null);
            },
            onError: (error) => {
                setEventError(getErrorMessage(error));
                setEventResults([]);
            },
        },
    });

    // Wrapper function that calls all three searches with debounce
    const performAllSearches = useCallback(
        ({data}: {data: {searchString?: string}}) => {
            const searchString = data.searchString;
            if (searchString) {
                searchMembers({data: {searchString, page: 1, size: 20}});
                searchGroups({data: {searchString}});
                searchEvents({data: {searchString, page: 1, size: 20}});
            }
        },
        [searchMembers, searchGroups, searchEvents]
    );

    // Single debounced search for all three
    useDebouncedSearch(
        performAllSearches,
        {searchString: searchTerm.trim() || undefined},
        searchTerm.length > 0
    );

    /**
     * Combines member, group, and event search results into a single list of options for the Autocomplete component.
     */
    const allOptions = useMemo(() => {
        if (!searchTerm.trim()) {
            return [];
        }

        const memberOptions: Receiver[] = memberResults.map((m) => ({
            type: "member",
            data: m,
        }));

        const groupOptions: Receiver[] = groupResults.map((g) => ({
            type: "group",
            data: g,
        }));

        const eventOptions: Receiver[] = eventResults.map((e) => ({
            type: "event",
            data: e,
        }));

        return [...memberOptions, ...groupOptions, ...eventOptions];
    }, [memberResults, groupResults, eventResults, searchTerm]);

    /**
     * Handles changes in the selected receivers.
     * @param newReceivers The new list of selected receivers, which can include both members and groups.
     */
    const handleChange = (newReceivers: Receiver | Receiver[] | null) => {
        if (Array.isArray(newReceivers)) {
            onChange(newReceivers);
        } else if (newReceivers === null) {
            onChange([]);
        } else {
            onChange([newReceivers]);
        }
    };

    const getReceiverLabel = (receiver: Receiver) => {
        if (receiver.type === "member") {
            return `${receiver.data.firstName || ""} ${receiver.data.lastName || ""}`.trim() || "Unbekannt";
        }
        return receiver.data.name || "Unbekannt";
    };

    const getReceiverColor = (receiver: Receiver) => {
        if (receiver.type === "group") {
            return receiver.data.color ?? theme.palette.primary.main;
        }
        if (receiver.type === "member") {
            return theme.palette.primary.main;
        }
        return theme.palette.primary.main;
    };

    const renderValue = (selected: readonly Receiver[], getItemProps: any) =>
        selected.map((receiver, index) => {
            const {key, ...itemProps} = getItemProps({index});
            const color = getReceiverColor(receiver);

            return (
                <Chip
                    {...itemProps}
                    key={key}
                    label={getReceiverLabel(receiver)}
                    sx={{
                        backgroundColor: alpha(color, 0.6),
                        color: theme.palette.getContrastText(color),
                        "& .MuiChip-deleteIcon": {
                            color: theme.palette.getContrastText(color),
                        },
                    }}
                />
            );
        });

    const groupByType = (option: Receiver) => {
        if (option.type === "member") {
            return "Mitglieder";
        }
        if (option.type === "group") {
            return "Gruppen";
        }
        return "Events";
    };

    const renderInputWithIcon = (params: AutocompleteRenderInputParams) => {
        const { InputProps } = params;
        return (
            <TextField
                {...params}
                size="small"
                label="Empfänger"
                placeholder="Nach Mitglied, Gruppe oder Event suchen und auswählen"
                slotProps={{
                    input: {
                        ...InputProps,
                        startAdornment: (
                            <>
                                <SearchIcon fontSize="small" sx={{mr: 1, color: "text.secondary"}}/>
                                {InputProps.startAdornment}
                            </>
                        ),
                    },
                }}
            />
        );
    };

    const renderOptionItem = (props: React.HTMLAttributes<HTMLLIElement> & { key: React.Key }, option: Receiver) => {
        const {key, ...otherProps} = props;
        return (
            <li key={key} {...otherProps}>
                <Box>
                    <Typography variant="body2">
                        {option.type === "member"
                            ? `${option.data.firstName || ""} ${option.data.lastName || ""}`.trim()
                            : option.data.name
                        }
                    </Typography>
                </Box>
            </li>
        );
    };

    // Combine all errors into a single message
    const combinedError = memberError || groupError || eventError;

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 2}}>
            {combinedError && (
                <Alert severity="error" onClose={() => {
                    setMemberError(null);
                    setGroupError(null);
                    setEventError(null);
                }}>
                    {combinedError}
                </Alert>
            )}
            <SearchInput
                variant="autocomplete"
                searchFn={performAllSearches}
                searchTerm={searchTerm}
                onSearch={setSearchTerm}
                options={allOptions}
                getOptionLabel={getReceiverLabel}
                getOptionId={(option) => `${option.type}-${option.data.id}`}
                isOptionEqualToValue={(option, receiver) => {
                    if (option.type !== receiver.type) {
                        return false;
                    }
                    return option.data.id === receiver.data.id;
                }}
                value={value}
                onChange={handleChange}
                multiple={true}
                groupBy={groupByType}
                renderValue={renderValue}
                renderInput={renderInputWithIcon}
                renderOption={renderOptionItem}
                noOptionsText="Keine Empfänger gefunden"
                sx={{}}
            />
        </Box>
    );
}
