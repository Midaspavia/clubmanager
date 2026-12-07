import {validateForm, getInitialFormData} from "@/pages/members/MemberDialog"
import {hasFormDataChanges} from "@/utils/form"
import type {MemberFormData} from "@/pages/members/MemberDialog";
import {describe, it, expect} from "vitest";

// Test data and helpers for validateForm
const defaultMember: MemberFormData = {
    firstName: "Markus",
    lastName: "Muster",
    birthDate: "21.09.2002",
    email: "markus.muster@gmail.com",
    street: "Musterstrasse 123",
    postcode: "1234",
    city: "Musterstadt",
    country: "CHE",
    phonePrefix: "+41",
    phone: "077 123 45 67",
    dateOfJoining: "14.09.2024",
    ahv: "756.1234.5678.90",
    gender: "Divers",
    guardian: "",
    comment: "Bla Bla Bla",
    nationality: "CHE",
    licenseNumber: "123456",
}

const createMemberFormData = (
    overrides: Partial<MemberFormData> = {}
): MemberFormData => ({
    ...getInitialFormData(),
    ...overrides,
})

describe("validateForm required fields", () => {
    it("should validate required fields", () => {
        const emptyMember = createMemberFormData()
        const result = validateForm(emptyMember)
        expect(result).toMatchInlineSnapshot(`
          {
            "email": "Email ist erforderlich",
            "firstName": "Vorname ist erforderlich",
            "lastName": "Nachname ist erforderlich",
          }
        `)
    })
})

describe("validateForm date fields", () => {
    it("should validate birthDate fields", () => {
        const futureDays = 7
        const date = new Date()
        date.setDate(date.getDate() + futureDays)
        const futureDateString = date.toISOString().split("T")[0]
        const futureBirthdate = createMemberFormData({...defaultMember, birthDate: futureDateString})

        const result = validateForm(futureBirthdate)

        expect(result).toMatchInlineSnapshot(`
          {
            "birthDate": "Geburtsdatum kann nicht in der Zukunft liegen",
          }
        `)
    })
    it("should allow dateOfJoining in the future", () => {
        const futureDays = 7
        const date = new Date()
        date.setDate(date.getDate() + futureDays)
        const futureDateString = date.toISOString().split("T")[0]
        const futureJoiningDate = createMemberFormData({...defaultMember, dateOfJoining: futureDateString})

        const result = validateForm(futureJoiningDate)

        expect(result).toMatchInlineSnapshot(`{}`)
    })
})

describe("validateForm email field", () => {
    it("should validate email field", () => {
        const wrongEmail = createMemberFormData({...defaultMember, email: "invalid-email"})

        const result = validateForm(wrongEmail)

        expect(result).toMatchInlineSnapshot(`
          {
            "email": "Ungültige Email-Adresse",
          }
        `)
    })
})

describe("validateForm phone field", () => {
    it("should validate phone field", () => {
        const tooShort = createMemberFormData({...defaultMember, phone: "12345"})
        const onlyCountryCode = createMemberFormData({...defaultMember, phone: "+41"})
        const containsLetters = createMemberFormData({...defaultMember, phone: "+41abc123456"})
        const tooShortAfterNormalization = createMemberFormData({...defaultMember, phone: "+41 (0) 123"})
        const tooLong = createMemberFormData({...defaultMember, phone: "+41 77 268 90 3112345678901234"})
        const plusDoubleZero = createMemberFormData({...defaultMember, phone: "+0041 77 268 90 31"})
        const lettersAndZero = createMemberFormData({...defaultMember, phone: "+41 (0)abc123"})
        const invalidCharAfterPlus = createMemberFormData({...defaultMember, phone: "+-41 77 268 90 31"})

        let result = validateForm(tooShort)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(onlyCountryCode)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(containsLetters)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(tooShortAfterNormalization)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(tooLong)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(plusDoubleZero)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(lettersAndZero)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
        result = validateForm(invalidCharAfterPlus)
        expect(result).toMatchInlineSnapshot(`
          {
            "phone": "Ungültige Telefon Nummer",
          }
        `)
    })
    it("should validate Phone format when provided", () => {
        const normalPhone = createMemberFormData({...defaultMember, phone: "079 123 45 67"})
        const hyphens = createMemberFormData({...defaultMember, phone: "791-23-45-67"})
        const hyphensssss = createMemberFormData({...defaultMember, phone: "--------------791-23-45-67"})

        let result = validateForm(normalPhone)
        expect(result).toMatchInlineSnapshot(`{}`)
        result = validateForm(hyphens)
        expect(result).toMatchInlineSnapshot(`{}`)
        result = validateForm(hyphensssss)
        expect(result).toMatchInlineSnapshot(`{}`)
    })
})

describe("validateForm AHV field", () => {
    it("should validate AHV format when provided", () => {
        const wrongAHV = createMemberFormData({...defaultMember, ahv: "123.4567.8901.23"})
        const result = validateForm(wrongAHV)

        expect(result).toMatchInlineSnapshot(`
          {
            "ahv": "AHV muss im Format 756.XXXX.XXXX.XX sein",
          }
        `)
    })
})

describe("validateForm city field", () => {
    const CITY_MAX_LENGTH = 100
    const CITY_OVER_MAX_LENGTH = 101
    it("should validate city names", () => {
        const validCity = createMemberFormData({...defaultMember, city: "Zürich"});
        const cityWithHyphen = createMemberFormData({...defaultMember, city: "Baden-Baden"});
        const cityWithDot = createMemberFormData({...defaultMember, city: "St. Gallen"});
        const cityWithMultipleWords = createMemberFormData({...defaultMember, city: "Frankfurt am Main"});
        const cityWithNumber = createMemberFormData({...defaultMember, city: "City123"});
        const cityWithSpecialChar = createMemberFormData({...defaultMember, city: "City@Town"});
        const tooLongCity = createMemberFormData({...defaultMember, city: "A".repeat(CITY_OVER_MAX_LENGTH)});
        const cityWithExactNumberChars = createMemberFormData({...defaultMember, city: "A".repeat(CITY_MAX_LENGTH)});
        const emptyCity = createMemberFormData({...defaultMember, city: ""});
        const whitespaceOnlyCity = createMemberFormData({...defaultMember, city: "   "});

        expect(validateForm(validCity)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(cityWithHyphen)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(cityWithDot)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(cityWithMultipleWords)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(cityWithNumber)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(cityWithSpecialChar)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(tooLongCity)).toMatchInlineSnapshot(`
          {
            "city": "Stadt darf nicht mehr als 100 Zeichen enthalten",
          }
        `);
        expect(validateForm(cityWithExactNumberChars)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(emptyCity)).toMatchInlineSnapshot(`{}`);
        expect(validateForm(whitespaceOnlyCity)).toMatchInlineSnapshot(`{}`);
    });
})

describe("validateForm postcode field", () => {
    it("should validate postcodes", () => {
        const invalidPostcode = createMemberFormData({...defaultMember, postcode: "8000A!"});
        const validPostcode = createMemberFormData({...defaultMember, postcode: "8000"});

        expect(validateForm(invalidPostcode)).toMatchInlineSnapshot(`
          {
            "postcode": "Postleitzahl darf keine Schriftzeichen enthalten",
          }
        `);
        expect(validateForm(validPostcode)).toMatchInlineSnapshot(`{}`);
    });
})

describe("validateForm valid data", () => {
    it("should return no messages with correct data", () => {
        const result = validateForm(defaultMember)
        expect(result).toMatchInlineSnapshot(`{}`)
    })
})

describe("getInitialFormData phone split", () => {
    it("should extract known dial code from stored phone", () => {
        const result = getInitialFormData({phone: "+41 79 123 45 67"})

        expect(result.phonePrefix).toBe("+41")
        expect(result.phone).toBe("791234567")
    })

    it("should extract dial code when optional trunk prefix exists", () => {
        const result = getInitialFormData({phone: "+41 (0)79 123 45 67"})

        expect(result.phonePrefix).toBe("+41")
        expect(result.phone).toBe("791234567")
    })

    it("should preserve local phone when no dial code is present", () => {
        const result = getInitialFormData({phone: "079 123 45 67"})

        expect(result.phonePrefix).toBe("")
        expect(result.phone).toBe("079 123 45 67")
    })
})

describe("hasFormDataChanges", () => {
    it("should return false when data is unchanged", () => {
        const initial = getInitialFormData({
            firstName: "Max",
            lastName: "Muster",
            email: "max@example.com"
        })

        expect(hasFormDataChanges(initial, initial)).toBe(false)
    })

    it("should return true when any value changes", () => {
        const initial = getInitialFormData({
            firstName: "Max",
            lastName: "Muster",
            email: "max@example.com"
        })

        const changed = {
            ...initial,
            lastName: "Meier"
        }

        expect(hasFormDataChanges(changed, initial)).toBe(true)
    })

    it("should ignore surrounding whitespace-only changes", () => {
        const initial = getInitialFormData({
            firstName: "Max",
            lastName: "Muster",
            email: "max@example.com"
        })

        const whitespaceOnlyChange = {
            ...initial,
            firstName: "  Max  "
        }

        expect(hasFormDataChanges(whitespaceOnlyChange, initial)).toBe(false)
    })
})
