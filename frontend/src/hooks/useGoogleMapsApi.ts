import {useEffect, useState} from "react";

let googleMapsScriptPromise: Promise<void> | null = null;

const loadGoogleMapsScript = (apiKey: string): Promise<void> => {
    if (typeof globalThis === "undefined") {
        return Promise.resolve();
    }

    if ((globalThis as typeof globalThis & { google?: { maps?: unknown } }).google?.maps) {
        return Promise.resolve();
    }

    if (googleMapsScriptPromise) {
        return googleMapsScriptPromise;
    }

    googleMapsScriptPromise = new Promise<void>((resolve, reject) => {
        const existingScript = document.querySelector<HTMLScriptElement>("script[data-google-maps='true']");
        if (existingScript) {
            existingScript.addEventListener("load", () => resolve(), {once: true});
            existingScript.addEventListener("error", () => reject(new Error("Google Maps script failed to load")), {once: true});
            return;
        }

        const script = document.createElement("script");
        script.src = `https://maps.googleapis.com/maps/api/js?key=${encodeURIComponent(apiKey)}&libraries=places`;
        script.async = true;
        script.defer = true;
        script.dataset.googleMaps = "true";
        script.onload = () => resolve();
        script.onerror = () => reject(new Error("Google Maps script failed to load"));

        document.head.appendChild(script);
    });

    return googleMapsScriptPromise;
};

/**
 * Hook to load the Google Maps API and manage its loading state.
 * @returns An object containing the loading state and any error messages.
 */
export function useGoogleMapsApi() {
    const apiKey = import.meta.env.VITE_GOOGLE_MAPS_API_KEY?.trim();
    const [isLoaded, setIsLoaded] = useState(false);
    const [error, setError] = useState<string | null>(null);

    useEffect(() => {
        if (!apiKey) {
            setIsLoaded(false);
            setError(null);
            return undefined;
        }

        let isActive = true;

        loadGoogleMapsScript(apiKey)
            .then(() => {
                if (isActive) {
                    setIsLoaded(true);
                    setError(null);
                }
            })
            .catch((loadError: unknown) => {
                if (isActive) {
                    setIsLoaded(false);
                    setError(loadError instanceof Error ? loadError.message : "Google Maps konnte nicht geladen werden");
                }
            });

        return () => {
            isActive = false;
        };
    }, [apiKey]);

    return {
        isConfigured: Boolean(apiKey),
        isLoaded,
        error,
    };
}