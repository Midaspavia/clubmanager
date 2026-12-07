import ErrorOutlineIcon from "@mui/icons-material/ErrorOutline";
import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import {colors} from "@/theme";
import ErrorPage from "@/pages/error/ErrorPage";

type EventErrorPageProps = {
    onBack: () => void;
};

export default function EventErrorPage({onBack}: Readonly<EventErrorPageProps>) {
    return (
        <ErrorPage
            icon={<ErrorOutlineIcon sx={{fontSize: 64, color: colors.destructive, opacity: 0.8}}/>}
            title="Event nicht gefunden"
            description="Das angeforderte Event existiert nicht oder wurde möglicherweise gelöscht."
            buttons={[
                {label: "Zurück zu Events", icon: ArrowBackRoundedIcon, variant: "contained", onClick: onBack},
            ]}
        />
    );
}
