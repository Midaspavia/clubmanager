import countries from "i18n-iso-countries";
import de from "i18n-iso-countries/langs/de.json";
import { prioritizeOptions } from "@/utils/prioritizeOptions";

countries.registerLocale(de);

/**
 * Get country options for a select input, with prioritized countries at the top.
 * @param prioCountries - An array of country codes (ISO 3166-1 alpha-3) to prioritize at the top of the list.
 * @returns An object containing three arrays: 'prioritized' for the prioritized countries, 'other' for the remaining countries, and 'all' for all countries.
 */
export function getCountryOptions(prioCountries = ["CHE", "DEU", "ITA", "FRA", "AUT", "LIE"]) {
    const countryObj = countries.getNames("de", { select: "official" }) ?? {};
    const countryOptions = prioritizeOptions(
        Object.entries(countryObj).map(([alpha2Code, label]) => ({
            value: countries.alpha2ToAlpha3(alpha2Code) ?? alpha2Code,
            label,
        })),
        prioCountries,
        "de",
    );

    return {
        prioritized: countryOptions.filter(({ value }) => prioCountries.includes(value)),
        other: countryOptions.filter(({ value }) => !prioCountries.includes(value)),
        all: countryOptions,
    };
}
