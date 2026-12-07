import type { Event } from "@/api/model";
import { formatDate, formatTime } from "@/utils/date_time.ts";
import type { EventResponse } from "./types";
import CalendarTodayOutlinedIcon from "@mui/icons-material/CalendarTodayOutlined";
import CheckCircleOutlineIcon from "@mui/icons-material/CheckCircleOutline";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";
import HighlightOffIcon from "@mui/icons-material/HighlightOff";
import PlaceOutlinedIcon from "@mui/icons-material/PlaceOutlined";
import RadioButtonUncheckedIcon from "@mui/icons-material/RadioButtonUnchecked";
import {GroupChipList} from "@/components/GroupChip";
import { Box, IconButton, Stack, ToggleButton, ToggleButtonGroup, Typography, } from "@mui/material";
import {
  MAX_VISIBLE_GROUPS,
  SECONDARY_TEXT_COLOR,
  SUCCESS_COLOR,
  ACCEPTED_TOGGLE_SX,
  DECLINED_TOGGLE_SX,
} from "./eventStyles";

type EventNameCellProps = {
    event: Event;
};

export function EventNameCell({event}: EventNameCellProps) {
    return (
        <Stack spacing={1} alignItems="flex-start">
            <Typography variant="body2" fontWeight={600}>
                {event.name ?? "-"}
            </Typography>
            <GroupChipList
                groups={(event.invitedGroups ?? []).map((g) => ({
                    key: g.id ?? g.name ?? "",
                    label: g.name ?? "",
                    color: g.color,
                }))}
                maxVisible={MAX_VISIBLE_GROUPS}
            />
        </Stack>
    );
}

type EventDateCellProps = {
    event: Event;
};

export function EventDateCell({event}: EventDateCellProps) {
    return (
        <Stack direction="row" spacing={1} alignItems="flex-start">
            <CalendarTodayOutlinedIcon sx={{fontSize: 18, color: SECONDARY_TEXT_COLOR, mt: 0.25}}/>
            <Typography variant="body2">
                {formatDate(event.date)}{" "}
                <Box component="span" sx={{color: SECONDARY_TEXT_COLOR}}>•</Box>
                {" "}{formatTime(event.startTime)}
            </Typography>
        </Stack>
    );
}

type EventLocationCellProps = {
    event: Event;
};

export function EventLocationCell({event}: EventLocationCellProps) {
    return (
        <Stack direction="row" spacing={1} alignItems="flex-start">
            <PlaceOutlinedIcon sx={{fontSize: 18, color: SECONDARY_TEXT_COLOR, mt: 0.25}}/>
            <Typography variant="body2">{event.location?.name ?? "-"}</Typography>
        </Stack>
    );
}

type EventStatisticsCellProps = {
    event: Event;
};

export function EventStatisticsCell({event}: EventStatisticsCellProps) {
    return (
        <Stack spacing={0.75}>
            <Stack direction="row" spacing={1} alignItems="center" sx={{color: SUCCESS_COLOR}}>
                <CheckCircleOutlineIcon sx={{fontSize: 18}}/>
                <Typography variant="body2">Zusage: {event.statistics?.accepted ?? "-"}</Typography>
            </Stack>
            <Stack direction="row" spacing={1} alignItems="center" sx={{color: "error.main"}}>
                <HighlightOffIcon sx={{fontSize: 18}}/>
                <Typography variant="body2">Absage: {event.statistics?.declined ?? "-"}</Typography>
            </Stack>
            <Stack direction="row" spacing={1} alignItems="center" sx={{color: SECONDARY_TEXT_COLOR}}>
                <RadioButtonUncheckedIcon sx={{fontSize: 16}}/>
                <Typography variant="body2">Offen: {event.statistics?.open ?? "-"}</Typography>
            </Stack>
        </Stack>
    );
}

type EventResponseCellProps = {
    event: Event;
    response?: EventResponse;
    onResponseChange: (eventId: string, newValue: EventResponse) => void;
    isDisabled?: boolean;
    availabilityLabel?: string;
};

export function EventResponseCell({
    event,
    response,
    onResponseChange,
    isDisabled = false,
    availabilityLabel,
}: EventResponseCellProps) {
    return (
        <Stack spacing={0.5} alignItems="flex-start">
            <ToggleButtonGroup
                size="small"
                value={response ?? null}
                exclusive
                onClick={(e) => e.stopPropagation()}
                onChange={(_, newValue: EventResponse | null) => {
                    if (isDisabled) {
                        return;
                    }
                    if (newValue) {
                        onResponseChange(event.id ?? "", newValue);
                    }
                }}
                aria-label="Rückmeldung"
            >
                <ToggleButton value="accepted" color="success" disabled={isDisabled} sx={ACCEPTED_TOGGLE_SX}>
                    Zusage
                </ToggleButton>
                <ToggleButton value="declined" color="error" disabled={isDisabled} sx={DECLINED_TOGGLE_SX}>
                    Absage
                </ToggleButton>
            </ToggleButtonGroup>
            {availabilityLabel && (
                <Typography variant="caption" color="text.secondary">
                    {availabilityLabel}
                </Typography>
            )}
        </Stack>
    );
}

type EventActionsCellProps = {
    event: Event;
    onDeleteClick: (event: Event) => void;
};

export function EventActionsCell({event, onDeleteClick}: EventActionsCellProps) {
    return (
        <Box sx={{display: "flex", justifyContent: "flex-end"}}>
            <IconButton
                aria-label="Event löschen"
                color="error"
                onClick={(e) => {
                    e.stopPropagation();
                    onDeleteClick(event);
                }}
            >
                <DeleteOutlineIcon/>
            </IconButton>
        </Box>
    );
}
