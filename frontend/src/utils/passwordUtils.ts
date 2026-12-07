const MIN_PASSWORD_LENGTH = 10;

export function isPasswordSecure(password: string, confirmPassword: string): string | true {
    if (password.length < MIN_PASSWORD_LENGTH) {
        return `Das Passwort muss mindestens ${MIN_PASSWORD_LENGTH} Zeichen lang sein.`
    }

    if (!/[A-Z]/.test(password) ||
        !/[a-z]/.test(password) ||
        !/\d/.test(password) ||
        !/[^A-Za-z0-9]/.test(password)) {
        return "Das Passwort muss Gross- und Kleinbuchstaben, eine Zahl und ein Sonderzeichen enthalten."
    }

    if (password !== confirmPassword) {
        return "Die Passwörter stimmen nicht überein."
    }

    return true
}
