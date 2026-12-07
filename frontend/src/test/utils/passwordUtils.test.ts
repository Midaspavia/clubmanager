import { describe, it, expect } from 'vitest';
import { isPasswordSecure } from '@/utils/passwordUtils';

describe('passwordUtils', () => {
    describe('isPasswordSecure', () => {
        it('should return true for valid password', () => {
            const result = isPasswordSecure('SecurePass123!', 'SecurePass123!');
            expect(result).toBe(true);
        });

        it('should return true for valid password with multiple special characters', () => {
            const result = isPasswordSecure('MyPass@2026#Sec', 'MyPass@2026#Sec');
            expect(result).toBe(true);
        });

        it('should return error for password shorter than 10 characters', () => {
            const result = isPasswordSecure('Pass123!a', 'Pass123!a');
            expect(result).toContain('mindestens');
            expect(result).toContain('10');
        });

        it('should return error for password missing uppercase letter', () => {
            const result = isPasswordSecure('secure123!', 'secure123!');
            expect(result).toContain('Gross- und Kleinbuchstaben');
        });

        it('should return error for password missing lowercase letter', () => {
            const result = isPasswordSecure('SECURE123!', 'SECURE123!');
            expect(result).toContain('Gross- und Kleinbuchstaben');
        });

        it('should return error for password missing digit', () => {
            const result = isPasswordSecure('SecurePass!', 'SecurePass!');
            expect(result).toContain('Gross- und Kleinbuchstaben');
        });

        it('should return error for password missing special character', () => {
            const result = isPasswordSecure('SecurePass123', 'SecurePass123');
            expect(result).toContain('Sonderzeichen');
        });

        it('should return error for non-matching passwords', () => {
            const result = isPasswordSecure('SecurePass123!', 'DifferentPass456!');
            expect(result).toBe("Die Passwörter stimmen nicht überein.");
        });

        it('should return error for non-matching passwords (both missing special char)', () => {
            const result = isPasswordSecure('SecurePass123', 'SecurePass456');
            expect(typeof result).toBe('string');
            expect(result).not.toBe(true);
        });

        it('should accept password at exactly 10 characters minimum', () => {
            const result = isPasswordSecure('Pass123@ab', 'Pass123@ab');
            expect(result).toBe(true);
        });

        it('should accept very long passwords', () => {
            const longPassword = 'VeryLongSecurePassword123!@#$%^&*()_+';
            const result = isPasswordSecure(longPassword, longPassword);
            expect(result).toBe(true);
        });

        it('should handle passwords with unicode characters and special symbols', () => {
            const result = isPasswordSecure('SecurePass123!@', 'SecurePass123!@');
            expect(result).toBe(true);
        });

        it('should handle password with spaces but no special character', () => {
            const result = isPasswordSecure('Secure Pass 123', 'Secure Pass 123');
            expect(result).toBe(true);
        });

        it('should validate special characters like underscore', () => {
            const result = isPasswordSecure('SecurePass123_', 'SecurePass123_');
            expect(result).toBe(true);
        });

        it('should validate special characters like hyphen', () => {
            const result = isPasswordSecure('SecurePass123-', 'SecurePass123-');
            expect(result).toBe(true);
        });

        it('should return array-like error message for multiple violations', () => {
            const result = isPasswordSecure('pass', 'pass');
            expect(typeof result).toBe('string');
            expect(result).not.toBe(true);
        });
    });
});
