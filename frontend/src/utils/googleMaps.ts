import type {EventLocation} from "@/api/model";
import countries from "i18n-iso-countries";

type GoogleAddressComponent = {
    long_name?: string;
    short_name?: string;
    types?: string[];
};

type GooglePlaceResult = {
    name?: string;
    formatted_address?: string;
    address_components?: GoogleAddressComponent[];
};

const joinAddress = (location?: Partial<EventLocation> | null): string => {
    if (!location) {
        return "";
    }

    const addressLine = [location.street, [location.postcode, location.city].filter(Boolean).join(" ")]
        .filter(Boolean)
        .join(", ");

    const countryLabel = location.country ? countryAlpha3ToLabel(location.country) : "";

    return [location.name, addressLine, countryLabel].filter(Boolean).join(", ");
};

const countryAlpha3ToLabel = (value?: string): string => {
    if (!value) {
        return "";
    }

    const alpha2Code = countries.alpha3ToAlpha2(value.toUpperCase());
    if (!alpha2Code) {
        return value;
    }

    return countries.getName(alpha2Code, "de") ?? value;
};

const countryValueToAlpha3 = (value?: string): string | undefined => {
    if (!value) {
        return undefined;
    }

    const trimmedValue = value.trim();

    /** Check if the value is already in Alpha-3 format */
    if (/^[A-Za-z]{3}$/.test(trimmedValue)) {
        return trimmedValue.toUpperCase();
    }
    /** Check if the value is in Alpha-2 format and convert it to Alpha-3 */
    if (/^[A-Za-z]{2}$/.test(trimmedValue)) {
        return countries.alpha2ToAlpha3(trimmedValue.toUpperCase()) ?? trimmedValue.toUpperCase();
    }

    return countries.getAlpha3Code(trimmedValue, "de") ?? countries.getAlpha3Code(trimmedValue, "en") ?? undefined;
};

const getComponent = (components: GoogleAddressComponent[], type: string): GoogleAddressComponent | undefined => {
    return components.find((component) => component.types?.includes(type));
};

export function formatEventLocationForSearch(location?: Partial<EventLocation> | null): string {
    return joinAddress(location);
}

export function buildGoogleMapsSearchUrl(location?: Partial<EventLocation> | null): string | null {
    const query = joinAddress(location);

    if (!query) {
        return null;
    }

    return `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(query)}`;
}

export function buildGoogleMapsEmbedUrl(location?: Partial<EventLocation> | null): string | null {
    const query = joinAddress(location);

    if (!query) {
        return null;
    }

    return `https://www.google.com/maps?q=${encodeURIComponent(query)}&output=embed`;
}

export function extractLocationFromGooglePlace(place: GooglePlaceResult): Partial<EventLocation> {
    const components = place.address_components ?? [];
    const route = getComponent(components, "route")?.long_name?.trim() ?? "";
    const streetNumber = getComponent(components, "street_number")?.long_name?.trim() ?? "";
    const city = getComponent(components, "locality")?.long_name?.trim()
        ?? getComponent(components, "postal_town")?.long_name?.trim()
        ?? getComponent(components, "administrative_area_level_2")?.long_name?.trim()
        ?? "";
    const postcode = getComponent(components, "postal_code")?.long_name?.trim() ?? "";
    const countryComponent = getComponent(components, "country");
    const country = countryValueToAlpha3(countryComponent?.short_name ?? countryComponent?.long_name);

    const street = [route, streetNumber].filter(Boolean).join(" ").trim();

    return {
        name: place.name?.trim() || place.formatted_address?.split(",")[0]?.trim() || street || city || undefined,
        street: street || undefined,
        city: city || undefined,
        postcode: postcode || undefined,
        country,
    };
}