import {Box, Typography} from "@mui/material";
import {buildGoogleMapsEmbedUrl, buildGoogleMapsSearchUrl} from "@/utils/googleMaps";
import type {EventLocation} from "@/api/model";

type GoogleMapsLocationPreviewProps = {
    location?: Partial<EventLocation> | null;
};

export function GoogleMapsLocationPreview({location}: GoogleMapsLocationPreviewProps) {
    const searchUrl = buildGoogleMapsSearchUrl(location);
    const embedUrl = buildGoogleMapsEmbedUrl(location);

    if (!searchUrl || !embedUrl) {
        return null;
    }

    return (
        <Box sx={{border: "1px solid", borderColor: "divider", borderRadius: 2, overflow: "hidden"}}>
            <Box sx={{position: "relative", height: 260, bgcolor: "background.paper"}}>
                <Box
                    component="iframe"
                    title="Google Maps Vorschau"
                    src={embedUrl}
                    loading="lazy"
                    sx={{width: "100%", height: "100%", border: 0, pointerEvents: "none"}}
                />

                <Box
                    component="a"
                    href={searchUrl}
                    target="_blank"
                    rel="noreferrer"
                    aria-label="Ort in Google Maps öffnen"
                    sx={{position: "absolute", inset: 0, display: "block"}}
                />
            </Box>

            <Box sx={{p: 1.5, display: "flex", justifyContent: "space-between", alignItems: "center", gap: 1}}>
                <Typography variant="body2" sx={{color: "text.secondary"}}>
                    Karte anklicken, um den Ort in Google Maps zu öffnen.
                </Typography>
            </Box>
        </Box>
    );
}