/**
 * Unwraps API responses that expose the payload under a `data` property.
 * @param value The API response or already unwrapped value.
 * @returns The unwrapped payload if present, otherwise the original value.
 */
export function unwrapData<T>(value: unknown): T | undefined {
    if (value && typeof value === "object" && "data" in (value as Record<string, unknown>)) {
        return (value as {data: T}).data;
    }

    return value as T | undefined;
}
