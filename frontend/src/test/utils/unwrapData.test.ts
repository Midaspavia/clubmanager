import { describe, it, expect } from 'vitest';
import { unwrapData } from '@/utils/unwrapData';

describe('unwrapData', () => {
    describe('unwrapData', () => {
        it('should unwrap data from object with data property', () => {
            const value = { data: { id: 1, name: 'Test' } };
            const result = unwrapData<{ id: number; name: string }>(value);
            expect(result).toEqual({ id: 1, name: 'Test' });
        });

        it('should return undefined for undefined input', () => {
            const result = unwrapData(undefined);
            expect(result).toBeUndefined();
        });

        it('should return the value itself when there is no data property', () => {
            const value = { id: 1, name: 'Test' };
            const result = unwrapData(value);
            expect(result).toEqual(value);
        });

        it('should handle null input', () => {
            const result = unwrapData(null);
            expect(result).toBeNull();
        });

        it('should handle string input', () => {
            const value = 'test string';
            const result = unwrapData(value);
            expect(result).toBe('test string');
        });

        it('should handle number input', () => {
            const value = 42;
            const result = unwrapData(value);
            expect(result).toBe(42);
        });

        it('should handle array input', () => {
            const value = [1, 2, 3];
            const result = unwrapData(value);
            expect(result).toEqual([1, 2, 3]);
        });

        it('should unwrap nested objects correctly', () => {
            const value = {
                data: {
                    user: {
                        id: 1,
                        profile: {
                            name: 'John',
                        },
                    },
                },
            };
            const result = unwrapData<{ user: { id: number; profile: { name: string } } }>(value);
            expect(result).toEqual({
                user: {
                    id: 1,
                    profile: {
                        name: 'John',
                    },
                },
            });
        });

        it('should handle data property with null value', () => {
            const value = { data: null };
            const result = unwrapData(value);
            expect(result).toBeNull();
        });

        it('should handle data property with array value', () => {
            const value = { data: [1, 2, 3] };
            const result = unwrapData<number[]>(value);
            expect(result).toEqual([1, 2, 3]);
        });

        it('should handle data property with string value', () => {
            const value = { data: 'unwrapped string' };
            const result = unwrapData<string>(value);
            expect(result).toBe('unwrapped string');
        });

        it('should handle data property with number value', () => {
            const value = { data: 42 };
            const result = unwrapData<number>(value);
            expect(result).toBe(42);
        });

        it('should handle data property with boolean value', () => {
            const value = { data: true };
            const result = unwrapData<boolean>(value);
            expect(result).toBe(true);
        });

        it('should unwrap even when object has other properties', () => {
            const value = {
                data: { id: 1 },
                status: 200,
                message: 'success',
            };
            const result = unwrapData<{ id: number }>(value);
            expect(result).toEqual({ id: 1 });
        });

        it('should not unwrap if data is not a direct property', () => {
            const value = {
                nested: {
                    data: { id: 1 },
                },
            };
            const result = unwrapData(value);
            expect(result).toEqual(value);
        });

        it('should handle empty object', () => {
            const value = {};
            const result = unwrapData(value);
            expect(result).toEqual({});
        });

        it('should handle empty data object', () => {
            const value = { data: {} };
            const result = unwrapData(value);
            expect(result).toEqual({});
        });

        it('should preserve type information for wrapped data', () => {
            interface User {
                id: string;
                name: string;
                age: number;
            }
            const userData: User = {
                id: '123',
                name: 'Alice',
                age: 30,
            };
            const wrappedData = { data: userData };
            const result = unwrapData<User>(wrappedData);
            expect(result).toEqual(userData);
            expect(result?.id).toBe('123');
            expect(result?.name).toBe('Alice');
            expect(result?.age).toBe(30);
        });
    });
});
