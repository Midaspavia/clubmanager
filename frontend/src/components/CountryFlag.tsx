/**
 * Component to display a country flag based on the provided country code. Uses flagcdn.com to fetch flag images.
 * @param countryCode string with the country code in ISO alpha 2 format (e.g. "CH" for Switzerland).
 * @param emoji string with the name of the flag emoji
 */
export function CountryFlag({countryCode, emoji}: Readonly<{ countryCode: string, emoji?: string | null }>) {
    return (
        <img
            loading="lazy"
            width="20"
            src={`https://flagcdn.com/w20/${countryCode.toLowerCase()}.png`}
            srcSet={`https://flagcdn.com/w40/${countryCode.toLowerCase()}.png 2x`}
            alt={emoji || "flag"}
        />
    )
}
