import {alpha} from "@mui/material/styles";
import {colors} from "@/theme";

export const MAX_VISIBLE_GROUPS = 5;
export const SUCCESS_COLOR = "success.main";
export const SPACE_BETWEEN = "space-between";
export const BG_COLOR = "background.paper";
export const SECONDARY_TEXT_COLOR = "text.secondary";

const DISABLED_TOGGLE_SX = {
    "&.Mui-disabled": {
        bgcolor: "action.disabledBackground",
        color: "text.disabled",
        borderColor: "divider",
    },
};

export const ACCEPTED_TOGGLE_SX = {
    ...DISABLED_TOGGLE_SX,
    "&.Mui-selected": {
        bgcolor: alpha("#2e7d32", 0.2),
        color: SUCCESS_COLOR,
        borderColor: SUCCESS_COLOR,
    },
    "&.Mui-selected:hover": {
        bgcolor: alpha("#2e7d32", 0.28),
    },
    "&.Mui-selected.Mui-disabled": {
        bgcolor: alpha("#2e7d32", 0.12),
        color: SUCCESS_COLOR,
        borderColor: SUCCESS_COLOR,
    },
};

export const DECLINED_TOGGLE_SX = {
    ...DISABLED_TOGGLE_SX,
    "&.Mui-selected": {
        bgcolor: alpha(colors.destructive, 0.18),
        color: colors.destructive,
        borderColor: "error.main",
    },
    "&.Mui-selected:hover": {
        bgcolor: alpha(colors.destructive, 0.26),
    },
    "&.Mui-selected.Mui-disabled": {
        bgcolor: alpha(colors.destructive, 0.12),
        color: colors.destructive,
        borderColor: "error.main",
    },
};
