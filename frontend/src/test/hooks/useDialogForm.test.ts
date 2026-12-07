import { describe, it, expect, vi, beforeEach } from 'vitest';
import { renderHook, act } from '@testing-library/react';
import { useDialogForm } from '@/hooks/useDialogForm';

/* eslint-disable  @typescript-eslint/no-explicit-any */
describe('useDialogForm', () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    describe('initial state', () => {
        it('should initialize with provided form data', () => {
            const initialData = { username: 'john', email: 'john@example.com' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            expect(result.current.formData).toEqual(initialData);
            expect(result.current.formErrors).toEqual({});
            expect(result.current.backendErrors).toEqual([]);
        });

        it('should initialize with empty form errors and backend errors', () => {
            const initialData = { name: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            expect(result.current.formErrors).toEqual({});
            expect(result.current.backendErrors).toEqual([]);
        });
    });

    describe('handleInputChange', () => {
        it('should update form data on input change', () => {
            const initialData = { username: 'john', email: 'john@example.com' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.handleInputChange({
                    target: { name: 'username', value: 'jane' },
                } as any);
            });

            expect(result.current.formData.username).toBe('jane');
            expect(result.current.formData.email).toBe('john@example.com');
        });

        it('should clear form error for the input field when changed', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormErrors({ username: 'Username is required' });
            });

            expect(result.current.formErrors.username).toBe('Username is required');

            act(() => {
                result.current.handleInputChange({
                    target: { name: 'username', value: 'newuser' },
                } as any);
            });

            expect(result.current.formErrors.username).toBeUndefined();
            expect(result.current.formData.username).toBe('newuser');
        });

        it('should clear backend errors when any input changes', () => {
            const initialData = { username: '', password: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setBackendErrors(['Authentication failed', 'Server error']);
            });

            expect(result.current.backendErrors).toHaveLength(2);

            act(() => {
                result.current.handleInputChange({
                    target: { name: 'username', value: 'user' },
                } as any);
            });

            expect(result.current.backendErrors).toEqual([]);
        });

        it('should handle select change events', () => {
            const initialData = { role: 'member' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.handleInputChange({
                    target: { name: 'role', value: 'admin' },
                } as any);
            });

            expect(result.current.formData.role).toBe('admin');
        });

        it('should handle various value types', () => {
            const initialData = {
                name: 'John',
                age: 30,
                active: true,
            };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.handleInputChange({
                    target: { name: 'age', value: 25 },
                } as any);
            });

            expect(result.current.formData.age).toBe(25);
        });

        it('should not affect other errors when clearing one field error', () => {
            const initialData = { username: '', password: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormErrors({
                    username: 'Username is required',
                    password: 'Password is required',
                });
            });

            act(() => {
                result.current.handleInputChange({
                    target: { name: 'username', value: 'user' },
                } as any);
            });

            expect(result.current.formErrors.username).toBeUndefined();
            expect(result.current.formErrors.password).toBe('Password is required');
        });
    });

    describe('resetForm', () => {
        it('should reset form data to new initial data', () => {
            const initialData = { username: 'john' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormData({ username: 'jane' });
            });

            expect(result.current.formData.username).toBe('jane');

            const newInitialData = { username: 'bob' };
            act(() => {
                result.current.resetForm(newInitialData);
            });

            expect(result.current.formData).toEqual(newInitialData);
        });

        it('should clear all form errors on reset', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormErrors({
                    username: 'Username is required',
                    email: 'Invalid email',
                });
            });

            act(() => {
                result.current.resetForm({ username: '' });
            });

            expect(result.current.formErrors).toEqual({});
        });

        it('should clear all backend errors on reset', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setBackendErrors(['Error 1', 'Error 2']);
            });

            act(() => {
                result.current.resetForm({ username: '' });
            });

            expect(result.current.backendErrors).toEqual([]);
        });

        it('should reset everything together', () => {
            const resetMutation = vi.fn();
            const initialData = { username: 'john', email: 'john@example.com' };

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormData({ username: 'jane', email: 'jane@example.com' });
                result.current.setFormErrors({ username: 'Error' });
                result.current.setBackendErrors(['Backend error']);
            });

            const newData = { username: 'bob', email: 'bob@example.com' };
            act(() => {
                result.current.resetForm(newData);
            });

            expect(result.current.formData).toEqual(newData);
            expect(result.current.formErrors).toEqual({});
            expect(result.current.backendErrors).toEqual([]);
            expect(resetMutation).toHaveBeenCalledOnce();
        });
    });

    describe('displayError', () => {
        it('should display backend errors when present', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setBackendErrors(['Error 1', 'Error 2']);
                result.current.setFormErrors({ username: 'Form error' });
            });

            expect(result.current.displayError).toBe('Error 1, Error 2');
        });

        it('should display form error when no backend errors', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormErrors({
                    username: 'Username is required',
                    email: 'Invalid email',
                });
            });

            expect(result.current.displayError).toBe('Username is required');
        });

        it('should return null when no errors', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            expect(result.current.displayError).toBeNull();
        });

        it('should join multiple backend errors with comma', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setBackendErrors(['Error 1', 'Error 2', 'Error 3']);
            });

            expect(result.current.displayError).toBe('Error 1, Error 2, Error 3');
        });
    });

    describe('updating initial form data', () => {
        it('should clear errors when initialFormData changes', () => {
            const resetMutation = vi.fn();
            const { result, rerender } = renderHook(
                ({ initialData }) => useDialogForm(initialData, resetMutation),
                { initialProps: { initialData: { username: 'john' } } }
            );

            act(() => {
                result.current.setFormErrors({ username: 'Error' });
                result.current.setBackendErrors(['Backend error']);
            });

            act(() => {
                rerender({ initialData: { username: 'jane' } });
            });

            expect(result.current.formErrors).toEqual({});
            expect(result.current.backendErrors).toEqual([]);
        });

        it('should sync formData with new initialFormData', () => {
            const { result, rerender } = renderHook(
                ({ initialData }) => useDialogForm(initialData, vi.fn()),
                { initialProps: { initialData: { username: 'john', email: 'john@example.com' } } }
            );

            const newData = { username: 'jane', email: 'jane@example.com' };
            act(() => {
                rerender({ initialData: newData });
            });

            expect(result.current.formData).toEqual(newData);
        });
    });

    describe('setFormData and setFormErrors', () => {
        it('should allow manual form data updates', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormData({ username: 'newuser'});
            });

            expect(result.current.formData).toEqual({
                username: 'newuser',
            });
        });

        it('should allow manual error updates', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setFormErrors({ username: 'Custom error', password: 'Another error' });
            });

            expect(result.current.formErrors).toEqual({
                username: 'Custom error',
                password: 'Another error',
            });
        });

        it('should allow manual backend error updates', () => {
            const initialData = { username: '' };
            const resetMutation = vi.fn();

            const { result } = renderHook(() => useDialogForm(initialData, resetMutation));

            act(() => {
                result.current.setBackendErrors(['Error 1', 'Error 2']);
            });

            expect(result.current.backendErrors).toEqual(['Error 1', 'Error 2']);
        });
    });
});
