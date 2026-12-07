import { describe, it, expect } from 'vitest';
import { normalizeFormData, hasFormDataChanges } from '@/utils/form';

describe('form utilities', () => {
    describe('normalizeFormData', () => {
        it('should trim whitespace from all string fields', () => {
            const formData = {
                name: '  John  ',
                email: ' john@example.com ',
                message: '  Hello World  ',
            };
            const result = normalizeFormData(formData);
            expect(result.name).toBe('John');
            expect(result.email).toBe('john@example.com');
            expect(result.message).toBe('Hello World');
        });

        it('should preserve non-string fields', () => {
            const formData = {
                name: 'John',
                age: 30,
                active: true,
                tags: ['tag1', 'tag2'],
            };
            const result = normalizeFormData(formData);
            expect(result.age).toBe(30);
            expect(result.active).toBe(true);
            expect(result.tags).toEqual(['tag1', 'tag2']);
        });

        it('should handle empty strings', () => {
            const formData = {
                name: '',
                email: '  ',
            };
            const result = normalizeFormData(formData);
            expect(result.name).toBe('');
            expect(result.email).toBe('');
        });

        it('should not modify original data', () => {
            const formData = {
                name: '  John  ',
                email: ' john@example.com ',
            };
            const result = normalizeFormData(formData);
            expect(formData.name).toBe('  John  ');
            expect(result.name).toBe('John');
        });

        it('should handle empty object', () => {
            const formData = {};
            const result = normalizeFormData(formData);
            expect(result).toEqual({});
        });

        it('should trim leading and trailing whitespace only', () => {
            const formData = {
                text: '  hello world  ',
            };
            const result = normalizeFormData(formData);
            expect(result.text).toBe('hello world');
        });

        it('should handle mixed types in form data', () => {
            const formData = {
                name: '  John  ',
                age: 30,
                phone: ' +41 791234567 ',
                subscribe: false,
                metadata: { key: 'value' },
            };
            const result = normalizeFormData(formData);
            expect(result.name).toBe('John');
            expect(result.age).toBe(30);
            expect(result.phone).toBe('+41 791234567');
            expect(result.subscribe).toBe(false);
            expect(result.metadata).toEqual({ key: 'value' });
        });

        it('should handle null values', () => {
            const formData = {
                name: 'John',
                email: null,
            };
            const result = normalizeFormData(formData);
            expect(result.name).toBe('John');
            expect(result.email).toBeNull();
        });

        it('should handle undefined values', () => {
            const formData = {
                name: 'John',
                email: undefined,
            };
            const result = normalizeFormData(formData);
            expect(result.name).toBe('John');
            expect(result.email).toBeUndefined();
        });
    });

    describe('hasFormDataChanges', () => {
        it('should return false when data is identical', () => {
            const currentData = { name: 'John', email: 'john@example.com' };
            const initialData = { name: 'John', email: 'john@example.com' };
            expect(hasFormDataChanges(currentData, initialData)).toBe(false);
        });

        it('should return true when string field changed', () => {
            const currentData = { name: 'Jane', email: 'john@example.com' };
            const initialData = { name: 'John', email: 'john@example.com' };
            expect(hasFormDataChanges(currentData, initialData)).toBe(true);
        });

        it('should return true when number field changed', () => {
            const currentData = { name: 'John', age: 31 };
            const initialData = { name: 'John', age: 30 };
            expect(hasFormDataChanges(currentData, initialData)).toBe(true);
        });

        it('should ignore whitespace differences', () => {
            const currentData = { name: '  John  ' };
            const initialData = { name: 'John' };
            expect(hasFormDataChanges(currentData, initialData)).toBe(false);
        });

        it('should return true when array changed', () => {
            const currentData = { tags: ['tag1', 'tag2', 'tag3'] };
            const initialData = { tags: ['tag1', 'tag2'] };
            expect(hasFormDataChanges(currentData, initialData)).toBe(true);
        });

        it('should return true when object field changed', () => {
            const currentData = { user: { id: 1, name: 'John' } };
            const initialData = { user: { id: 1, name: 'Jane' } };
            expect(hasFormDataChanges(currentData, initialData)).toBe(true);
        });

        it('should return false when nested objects are identical', () => {
            const currentData = { user: { id: 1, name: 'John' } };
            const initialData = { user: { id: 1, name: 'John' } };
            expect(hasFormDataChanges(currentData, initialData)).toBe(false);
        });

        it('should return false for empty objects', () => {
            const currentData = {};
            const initialData = {};
            expect(hasFormDataChanges(currentData, initialData)).toBe(false);
        });

        it('should return false when boolean values are same', () => {
            const currentData = { active: true, subscribe: false };
            const initialData = { active: true, subscribe: false };
            expect(hasFormDataChanges(currentData, initialData)).toBe(false);
        });

        it('should return true when boolean values differ', () => {
            const currentData = { active: true };
            const initialData = { active: false };
            expect(hasFormDataChanges(currentData, initialData)).toBe(true);
        });

        it('should return true when array order changes', () => {
            const currentData = { tags: ['tag2', 'tag1'] };
            const initialData = { tags: ['tag1', 'tag2'] };
            expect(hasFormDataChanges(currentData, initialData)).toBe(true);
        });
    });
});
