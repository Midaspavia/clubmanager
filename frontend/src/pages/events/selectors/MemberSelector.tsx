import {useState} from "react";
import {useSearchMembers} from "@/api/generated/mitgliederverwaltung";
import {SearchInput} from "@/components/SearchInput";
import type {Member, MemberPage} from "@/api/model";

interface MemberSelectorProps {
    readonly value: Member[];
    readonly onChange: (members: Member[], memberIds: string[]) => void;
    readonly label?: string;
    readonly placeholder?: string;
    readonly error?: boolean;
    readonly helperText?: string;
}

/**
 * MemberSelector - A multi-select component for searching and selecting members
 */
export function MemberSelector({
    value,
    onChange,
    label = "Hinzugefügte Mitglieder",
    placeholder = "Nach Mitglied suchen",
    error = false,
    helperText = "",
}: MemberSelectorProps) {
    const [searchTerm, setSearchTerm] = useState("");
    const [searchResults, setSearchResults] = useState<Member[]>([]);

    const {mutate: searchMembers} = useSearchMembers({
        mutation: {
            onSuccess: (data) => {
                const page = data as unknown as MemberPage;
                setSearchResults(page?.content ?? []);
            },
        },
    });

    const handleChange = (newValue: Member | Member[] | null) => {
        const members = Array.isArray(newValue) ? newValue : newValue ? [newValue] : [];
        onChange(
            members,
            members.map(m => m.id).filter((id): id is string => Boolean(id))
        );
    };

    return (
        <SearchInput
            variant="autocomplete"
            searchTerm={searchTerm}
            onSearch={setSearchTerm}
            searchFn={searchMembers}
            searchParams={{ page: 1, size: 20 }}
            options={searchResults}
            getOptionLabel={(member) => {
                const firstName = member.firstName || "";
                const lastName = member.lastName || "";
                return `${firstName} ${lastName}`.trim() || "Unbekannt";
            }}
            getOptionId={(member) => member.id || ""}
            label={label}
            placeholder={placeholder}
            noOptionsText="Keine Mitglieder gefunden"
            error={error}
            helperText={helperText}
            multiple={true}
            value={value}
            onChange={handleChange}
        />
    );
}
