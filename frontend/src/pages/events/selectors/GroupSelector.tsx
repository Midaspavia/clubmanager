import {useEffect, useMemo, useState} from "react";
import {useSearchGroups, useGetGroup} from "@/api/generated/mitgliederverwaltung";
import {useDebouncedSearch} from "@/hooks/useDebouncedSearch";
import type {Group, GroupShort} from "@/api/model";
import {Autocomplete, Chip, TextField, useTheme} from "@mui/material";
import type {AutocompleteRenderValueGetItemProps} from "@mui/material/Autocomplete";
import {alpha} from "@mui/material/styles";

interface GroupSelectorProps {
    readonly value: GroupShort[];
    readonly onChange: (groups: GroupShort[], groupIds: string[]) => void;
    readonly onGroupMembersChange?: (groupId: string, memberIds: string[]) => void;
    readonly initialGroupIds?: string[];
    readonly label?: string;
    readonly placeholder?: string;
    readonly error?: boolean;
    readonly helperText?: string;
}

const GroupMemberLoader = ({groupId, onLoaded}: {
    groupId: string;
    onLoaded: (groupId: string, memberIds: string[]) => void;
}) => {
    const {data} = useGetGroup(groupId);

    useEffect(() => {
        const group = data as unknown as Group;
        if (group?.members) {
            const memberIds = (group.members ?? [])
                .map(m => m.memberId)
                .filter((id): id is string => id !== undefined);
            onLoaded(groupId, memberIds);
        }
    }, [data, groupId, onLoaded]);

    return null;
};

export function GroupSelector(
    {
        value,
        onChange,
        onGroupMembersChange,
        initialGroupIds = [],
        label = "Eingeladene Gruppen",
        placeholder = "Nach Gruppe suchen",
        error = false,
        helperText = "",
    }: GroupSelectorProps) {
    const [searchTerm, setSearchTerm] = useState("");
    const [searchResults, setSearchResults] = useState<GroupShort[]>([]);
    const [pendingGroupId, setPendingGroupId] = useState<string | null>(null);
    const [loadedGroupIds, setLoadedGroupIds] = useState(new Set());
    const theme = useTheme();

    const {mutate: searchGroups} = useSearchGroups({
        mutation: {
            onSuccess: (data) => {
                const groups = data as unknown as GroupShort[];
                setSearchResults(groups ?? []);
            },
        },
    });

    // Debounced search
    const searchParams = useMemo(() => ({
        searchString: searchTerm || undefined,
    }), [searchTerm]);

    useDebouncedSearch(
        searchGroups,
        searchParams,
        Boolean(searchTerm)
    );

    const handleGroupLoaded = (groupId: string, memberIds: string[]) => {
        setLoadedGroupIds(prev => new Set(prev).add(groupId));
        onGroupMembersChange?.(groupId, memberIds);
    };

    const groupIdsToLoad = [
        ...initialGroupIds.filter(id => !loadedGroupIds.has(id)),
        ...(pendingGroupId && !loadedGroupIds.has(pendingGroupId) ? [pendingGroupId] : []),
    ];

    // Colored chip rendering with proper MUI getItemProps handling
    const renderValue = (selected: readonly GroupShort[], getItemProps: AutocompleteRenderValueGetItemProps<true>) =>
        selected.map((group, index) => {
            const {key, ...itemProps} = getItemProps({index});
            return (
                <Chip
                    {...itemProps}
                    key={key ?? group.id}
                    label={group.name}
                    sx={{
                        backgroundColor: group.color ? alpha(group.color, 0.6) : undefined,
                        color: group.color ? theme.palette.getContrastText(group.color) : undefined,
                        "& .MuiChip-deleteIcon": {
                            color: group.color ? theme.palette.getContrastText(group.color) : undefined,
                        },
                    }}
                />
            );
        }
    );

    return (
        <>
            {groupIdsToLoad.map(id => (
                <GroupMemberLoader
                    key={id}
                    groupId={id}
                    onLoaded={handleGroupLoaded}
                />
            ))}
            <Autocomplete
                multiple
                fullWidth
                options={searchTerm.length > 0 ? searchResults : []}
                value={value}
                isOptionEqualToValue={(option, val) => option.id === val.id}
                noOptionsText="Keine Gruppen gefunden"
                onChange={(_, newValue) => {
                    const addedGroup = newValue.find(g => !value.some(v => v.id === g.id));
                    if (addedGroup?.id) {
                        setPendingGroupId(addedGroup.id);
                    }
                    onChange(
                        newValue,
                        newValue.map(g => g.id || g.name || "").filter(Boolean)
                    );
                }}
                inputValue={searchTerm}
                onInputChange={(_, newValue) => setSearchTerm(newValue)}
                getOptionLabel={(group) => group.name || ""}
                filterOptions={(options) => options}
                renderValue={renderValue}
                renderInput={(params) => (
                    <TextField
                        {...params}
                        label={label}
                        placeholder={placeholder}
                        size="small"
                        error={error}
                        helperText={helperText}
                    />
                )}
                renderOption={(props, option) => {
                    const {key, ...otherProps} = props;
                    return (
                        <li key={key} {...otherProps}>
                            {option.name}
                        </li>
                    );
                }}
            />
        </>
    );
}
