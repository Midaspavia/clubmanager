/**
 * Sorts options based on a list of prioritized values.
 * Prioritized options are placed at the top, followed by the rest sorted alphabetically.
 * @param options - The array of options to sort, each having a 'value' and 'label' property.
 * @param prioritized - An array of values that should be prioritized.
 * @param locale - The locale to use for alphabetical sorting (default is 'de').
 * @returns A new array of options sorted according to the specified criteria.
 */
export function prioritizeOptions<T extends { value: string; label: string }>(
    options: T[],
    prioritized: string[],
    locale = "de-CH",
): T[] {
    return options.sort((a, b) => {
        const aPrio = prioritized.indexOf(a.value);
        const bPrio = prioritized.indexOf(b.value);
        if (aPrio !== -1 && bPrio !== -1) {
            return aPrio - bPrio;
        }
        if (aPrio !== -1) {
            return -1;
        }
        if (bPrio !== -1) {
            return 1;
        }
        return a.label.localeCompare(b.label, locale);
    });
}
