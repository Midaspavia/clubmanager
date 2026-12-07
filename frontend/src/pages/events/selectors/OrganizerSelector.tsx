import { useSearchMembers } from '@/api/generated/mitgliederverwaltung';
import type { Member } from '@/api/model';
import type { Error as ApiError } from '@/api/model/error';
import { SearchInput } from '@/components/SearchInput';
import { Avatar, Box, Typography } from '@mui/material';
import { useState } from 'react';

interface OrganizerSelectorProps {
    value: Member | null;
    onChange: (member: Member | null, memberId: string) => void;
    onError: (error: ApiError) => void;
    error?: boolean;
    helperText?: string;
}

/**
 * Single-select Autocomplete for picking an event organizer.
 * Searches members via the /members/search endpoint with a debounce via useDebouncedSearch.
 */
export function OrganizerSelector({value, onChange, onError, error, helperText}: Readonly<OrganizerSelectorProps>) {
    const [searchString, setSearchString] = useState('');
    const [options, setOptions] = useState<Member[]>([]);

    const {mutate: searchMembers} = useSearchMembers({
        mutation: {
            onSuccess: (data) => {
                const incoming: Member[] = (data as {content?: Member[]})?.content ?? [];
                // Keep the currently selected member in the list so it stays visible
                if (value && !incoming.some(m => m.id === value.id)) {
                    setOptions([value, ...incoming]);
                } else {
                    setOptions(incoming);
                }
            },
            onError: (err) => {
                onError(err);
            }
        },
    });

    const getLabel = (member: Member) =>
        `${member.firstName ?? ''} ${member.lastName ?? ''}`.trim();

    return (
        <SearchInput
            variant="autocomplete"
            searchTerm={searchString}
            onSearch={setSearchString}
            searchFn={searchMembers}
            searchParams={{ page: 1, size: 20 }}
            options={options}
            value={value}
            onChange={(newValue) => {
                onChange(newValue as Member | null, (newValue as Member)?.id ?? '');
            }}
            getOptionLabel={getLabel}
            getOptionId={(m) => m.id ?? ''}
            isOptionEqualToValue={(opt, val) => opt.id === val.id}
            renderOption={(props, option) => {
                const {key, ...otherProps} = props;
                return (
                    <li key={key} {...otherProps}>
                        <Box sx={{display: 'flex', alignItems: 'center', width: '100%'}}>
                            <Avatar
                                sx={{width: 28, height: 28, mr: 1.5, fontSize: '0.75rem', flexShrink: 0}}
                            >
                                {(option.firstName?.[0] ?? '') + (option.lastName?.[0] ?? '')}
                            </Avatar>
                            <Box>
                                <Typography variant="body2">{getLabel(option)}</Typography>
                                {option.email && (
                                    <Typography variant="caption" color="text.secondary">
                                        {option.email}
                                    </Typography>
                                )}
                            </Box>
                        </Box>
                    </li>
                );
            }}
            label="Organisator"
            noOptionsText="Keine Mitglieder gefunden"
            loadingText="Suche läuft…"
            clearText="Auswahl aufheben"
            openText="Öffnen"
            closeText="Schliessen"
            error={error}
            helperText={helperText}
        />
    );
}
