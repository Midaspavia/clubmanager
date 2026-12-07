import {Home, ArrowBack} from "@mui/icons-material";
import {useNavigate} from "react-router-dom";
import ErrorPage from "./ErrorPage";

export default function NotFound() {
    const navigate = useNavigate();

    return (
        <ErrorPage
            code="404"
            title="Seite nicht gefunden"
            description="Die angeforderte Seite existiert nicht oder wurde möglicherweise gelöscht. Bitte überprüfen Sie die URL und versuchen Sie es erneut."
            fullPage
            buttons={[
                {label: "Zur Startseite", icon: Home, variant: "contained", onClick: () => { navigate("/"); }},
                {label: "Zurück gehen", icon: ArrowBack, variant: "outlined", onClick: () => { navigate(-1); }},
            ]}
        />
    );
}
