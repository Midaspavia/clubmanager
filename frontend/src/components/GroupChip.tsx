import {Chip, Stack, useTheme} from "@mui/material";
import {alpha} from "@mui/material/styles";
import {colors} from "@/theme";

export interface GroupChipItem {
    key: string;
    label: string;
    color?: string;
}

interface GroupChipProps {
    group: GroupChipItem;
}

export function GroupChip({group}: Readonly<GroupChipProps>) {
    const theme = useTheme();
    const baseColor = group.color ?? colors.primary;

    return (
        <Chip
            label={group.label}
            size="small"
            sx={{
                bgcolor: alpha(baseColor, 0.6),
                color: theme.palette.getContrastText(group.color ?? colors.muted),
                fontSize: "0.75rem",
                height: "20px",
            }}
        />
    );
}

interface GroupChipListProps {
    groups: GroupChipItem[];
    maxVisible?: number;
}

export function GroupChipList({groups, maxVisible}: Readonly<GroupChipListProps>) {
    const visible = groups.slice(0, maxVisible);
    const overflow = groups.length - visible.length;

    return (
        <Stack direction="row" spacing={0.75} useFlexGap flexWrap="wrap">
            {visible.map((group) => (
                <GroupChip key={group.key} group={group} />
            ))}
            {overflow > 0 && (
                <Chip
                    label={`+${overflow}`}
                    size="small"
                    variant="outlined"
                />
            )}
        </Stack>
    );
}