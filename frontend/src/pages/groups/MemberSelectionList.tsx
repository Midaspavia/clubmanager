import {Avatar, Box, Checkbox, InputAdornment, List, ListItemAvatar, ListItemButton, ListItemText, Typography} from "@mui/material";
import {formatDate} from "@/utils/date_time.ts";
import type {GroupMember, Member} from "@/api/model";
import {useMemo, useState} from "react";
import {useFilterStateRestoration} from "@/hooks/useFilterStateRestoration";
import {PAGE_NAMES} from "@/utils/filterStorage";
import {SearchInput} from "@/components/SearchInput";
import SearchIcon from "@mui/icons-material/Search";
import { getMemberId } from "@/utils/member";
import { FilterService } from "@/utils/filter";

/**
 * Builds a display name from first and last name fields.
 */
export function getMemberName(member: Pick<Member, "firstName" | "lastName"> | Pick<GroupMember, "firstName" | "lastName">) {
    const name = `${member.firstName ?? ""} ${member.lastName ?? ""}`.trim();
    return name || "-";
}

/**
 * Derives initials from a member-like object.
 */
export function getInitials(member: Pick<Member, "firstName" | "lastName"> | Pick<GroupMember, "firstName" | "lastName">) {
    const first = member.firstName?.trim().charAt(0) ?? "";
    const last = member.lastName?.trim().charAt(0) ?? "";
    return `${first}${last}`.trim() || "?";
}

export function MemberListItem({
    member,
    checked,
    disabled,
    onToggle,
}: {
    member: Member | GroupMember;
    checked: boolean;
    disabled?: boolean;
    onToggle: () => void;
}) {
    return (
        <ListItemButton
            disabled={disabled}
            onClick={onToggle}
            disableRipple
            sx={{
                borderRadius: 1,
                mb: 0.5,
                alignItems: "center",
                px: 1,
                py: 1,
                opacity: disabled ? 0.7 : 1,
            }}
        >
            <Checkbox
                edge="start"
                checked={checked}
                tabIndex={-1}
                disableRipple
                onClick={(event) => {
                    event.stopPropagation();
                    if (!disabled) {
                        onToggle();
                    }
                }}
                disabled={disabled}
                sx={{mr: 1}}
            />
            <ListItemAvatar sx={{minWidth: 52, display: "flex", alignItems: "center"}}>
                <Avatar sx={{width: 36, height: 36}}>{getInitials(member)}</Avatar>
            </ListItemAvatar>
            <ListItemText
                primary={getMemberName(member)}
                secondary={
                    <Box sx={{display: "flex", flexDirection: "column", gap: 0.25}}>
                        <Typography variant="body2" color="text.secondary">
                            {member.email ?? "-"} | {formatDate(member.birthDate)}
                        </Typography>
                    </Box>
                }
                slotProps={{
                    primary: {variant: "body1", fontWeight: 600},
                    secondary: {component: "div"},
                }}
            />
        </ListItemButton>
    );
}

export interface MemberSelectionListProps {
    searchString?: string;
    onSearchChange?: (value: string) => void;
    members: (Member | GroupMember)[];
    selectedMemberIds: Set<string>;
    onToggle: (member: Member | GroupMember) => void;
    isLoading?: boolean;
    isSearching?: boolean;
    disabledIds?: Set<string>;
    emptyText?: string;
    height?: number;
    hideSearch?: boolean;
    pageName?: string;
    searchMutate?: (params: any) => void;
    groupId?: string;
}

export function MemberSelectionList({
    members,
    selectedMemberIds,
    onToggle,
    isLoading,
    isSearching,
    disabledIds,
    searchString: initialSearchString,
    onSearchChange: onSearchChangeCallback,
    emptyText = "Keine passenden Mitglieder gefunden.",
    height = 360,
    hideSearch = false,
    pageName = PAGE_NAMES.groups,
    searchMutate,
    groupId,
}: MemberSelectionListProps) {
    const loading = isLoading ?? isSearching ?? false;

    const [internalSearchString, setInternalSearchString] = useState(initialSearchString ?? "");

    useFilterStateRestoration(
        pageName,
        { searchString: internalSearchString },
        (updates) => {
            if (updates.searchString !== undefined) {
                setInternalSearchString(updates.searchString);
            }
        }
    );

    const searchString = internalSearchString;

    // Filter members based on search string using FilterService
    const filteredMembers = useMemo(() => {
        if (!searchString) {
            return members as GroupMember[]
        }

        return FilterService.filterGroupMembers(members as GroupMember[], searchString);
    }, [members, searchString]);

    const searchRequest = useMemo<unknown | undefined>(() => {
        if (!searchMutate) {
            return undefined;
        }

        return {
            searchString: searchString || undefined,
            groups: groupId ? [groupId] : undefined,
            size: 100,
            page: 1
        };
    }, [searchString, groupId, searchMutate]);

    return (
        <>
            {!hideSearch && (
                <SearchInput
                    variant="text"
                    searchTerm={searchString ?? ""}
                    onSearch={(value) => {
                        setInternalSearchString(value);
                        onSearchChangeCallback?.(value);
                    }}
                    searchFn={searchMutate ?? (() => {})}
                    searchParams={searchRequest}
                    enabled={Boolean(searchMutate)}
                    placeholder="Mitglieder suchen..."
                    fullWidth
                    size="small"
                    startAdornment= {
                        <InputAdornment position="start">
                            <SearchIcon fontSize="small"/>
                        </InputAdornment>
                    }
                />
            )}

            <Box sx={{height, border: 1, borderColor: "divider", borderRadius: 2, overflowY: "auto", p: 1}}>
                {loading ? (
                    <Typography variant="body2" color="text.secondary" sx={{p: 1}}>
                        Mitglieder werden geladen...
                    </Typography>
                ) : filteredMembers.length > 0 ? (
                    <List disablePadding>
                        {filteredMembers.map((member) => (
                            <MemberListItem
                                key={getMemberId(member)}
                                member={member}
                                checked={selectedMemberIds.has(getMemberId(member))}
                                disabled={disabledIds?.has(getMemberId(member))}
                                onToggle={() => onToggle(member)}
                            />
                        ))}
                    </List>
                ) : (
                    <Typography variant="body2" color="text.secondary" sx={{p: 1}}>
                        {emptyText}
                    </Typography>
                )}
            </Box>
        </>
    );
}
