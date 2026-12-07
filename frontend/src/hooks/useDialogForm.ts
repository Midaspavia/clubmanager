import React, { useState } from "react";
import type { SelectChangeEvent } from "@mui/material";

/**
 * Hook for managing common dialog form logic.
 */
export function useDialogForm<T extends Record<string, unknown>>(initialFormData: T, resetMutation: () => void) {
    /**
     * State for form errors, backend errors, and form data. Form errors are keyed by field name,
     * while backend errors are stored as an array of messages.
     */
    const [formErrors, setFormErrors] = useState<Record<string, string>>({});
    const [backendErrors, setBackendErrors] = useState<string[]>([]);
    const [formData, setFormData] = useState<T>(initialFormData);

    /**
     * Update state while rendering if initialFormData changes.
     * This avoids the "cascading renders" caused by useEffect syncing.
     */
    const [prevInitialData, setPrevInitialData] = useState<T>(initialFormData);

    if (JSON.stringify(initialFormData) !== JSON.stringify(prevInitialData)) {
        setFormData(initialFormData);
        setPrevInitialData(initialFormData);
        setFormErrors({});
        setBackendErrors([]);
    }

    /**
     * Handle input changes for both text fields and text areas, updating form data and clearing errors as needed.
     * @param event The change event from the input or textarea, or a custom event with name and value.
     */
    const handleInputChange = (
        event:
            | React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>
            | { target: { name: string; value: unknown } }
            | SelectChangeEvent,
    ) => {
        const { name, value } = event.target;
        setFormData((prev) => ({ ...prev, [name]: value }));

        if (formErrors[name]) {
            setFormErrors((prev) => {
                const newErrors = { ...prev };
                delete newErrors[name];
                return newErrors;
            });
        }

        if (backendErrors.length > 0) {
            setBackendErrors([]);
        }
    };

    /**
     * Reset the form to new initial data, clearing all errors and resetting any mutation state.
     * @param newInitialData The new initial data to reset the form to.
     */
    const resetForm = (newInitialData: T) => {
        setFormErrors({});
        setBackendErrors([]);
        setFormData(newInitialData);
        resetMutation();
    };

    /**
     * Determine the error message to display, prioritizing backend errors over form validation errors.
     */
    const displayError =
        backendErrors.length > 0
            ? backendErrors.join(", ")
            : Object.values(formErrors).length > 0
              ? Object.values(formErrors)[0]
              : null;

    return {
        formData,
        setFormData,
        formErrors,
        setFormErrors,
        backendErrors,
        setBackendErrors,
        handleInputChange,
        resetForm,
        displayError,
    };
}
