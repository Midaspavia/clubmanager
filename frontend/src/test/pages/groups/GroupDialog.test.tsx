import {describe, expect, it} from "vitest";
import {getInitialFormData, validateForm} from "@/pages/groups/GroupDialog";
import type {GroupFormData} from "@/pages/groups/GroupDialog";
import "@testing-library/jest-dom";

describe("GroupDialog Logic", () => {
    describe("validateForm", () => {
        it("accepts valid shortnames with umlauts", () => {
            const formData = getInitialFormData({
                name: "Test Gruppe",
                shortName: "TÜST",
                members: [],
                leader: []
            });
            const errors = validateForm(formData as GroupFormData);
            expect(errors.shortName).toBeUndefined();
        });

        it("rejects shortnames with special characters", () => {
            const formData = getInitialFormData({
                name: "Test Gruppe",
                shortName: "T-ST",
                members: [],
                leader: []
            });
            const errors = validateForm(formData as GroupFormData);
            expect(errors.shortName).toBe("Kurzname darf nur Buchstaben und Zahlen enthalten");
        });

        it("validates minimum length for name", () => {
             const formData = getInitialFormData({
                name: "Abc",
                shortName: "TST",
                members: [],
                leader: []
            });
            const errors = validateForm(formData as GroupFormData);
            expect(errors.name).toBe("Gruppenname muss mindestens 5 Zeichen lang sein");
        });

        it("validates maximum length for shortName", () => {
             const formData = getInitialFormData({
                name: "Lange Gruppe",
                shortName: "TOOLONG",
                members: [],
                leader: []
            });
            const errors = validateForm(formData as GroupFormData);
            expect(errors.shortName).toBe("Kurzname darf maximal 5 Zeichen lang sein");
        });
    });
});
