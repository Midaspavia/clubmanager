/**
 * Utility function to normalize form data by trimming whitespace from all string fields.
 * @param formData The form data to normalize.
 * @returns A new object with all string fields trimmed.
 */
export const normalizeFormData = <T extends Record<string, unknown>>(formData: T): T => {
    const normalized = { ...formData } as Record<string, unknown>;
    for (const key of Object.keys(normalized)) {
        const value = normalized[key];
        if (typeof value === "string") {
            normalized[key] = value.trim();
        }
    }
    return normalized as T;
};

/**
 * Utility function to check if there are any changes between the current form data and the initial form data.
 * @param currentData The current form data.
 * @param initialData The initial form data to compare against.
 * @returns True if there are changes, false otherwise.
 */
export const hasFormDataChanges = <T extends Record<string, unknown>>(currentData: T, initialData: T): boolean => {
    const normalizedCurrentData = normalizeFormData(currentData);
    const normalizedInitialData = normalizeFormData(initialData);
    return Object.keys(normalizedCurrentData).some(
        (key) => JSON.stringify(normalizedCurrentData[key]) !== JSON.stringify(normalizedInitialData[key]),
    );
};

/**
 * Utility function to validate a single field against a regex pattern.
 * @param value The field value to validate.
 * @param regex The regex pattern to validate against.
 * @param errorMessage The error message to add if validation fails.
 * @param errors The object to add the error message to if validation fails.
 * @param fieldName The name of the field (used as the key in the errors object).
 */
export const validateField = (
    value: string,
    regex: RegExp,
    errorMessage: string,
    errors: Record<string, string>,
    fieldName: string,
) => {
    if (value && !regex.test(value)) {
        errors[fieldName] = errorMessage;
    }
};
