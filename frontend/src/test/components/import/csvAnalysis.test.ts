import { describe, expect, it } from "vitest";
import { analyzeCsv } from "@/components/import/csvAnalysis";

describe("csvAnalysis", () => {
    it("detects scientific notation column as number", () => {
        const csv = [
            "t,y_Load1,z_Load1,y_Load2,z_Load2",
            "0,7.5,-10,6.5,8,",
            "1.999998,2.69306,-2.680719E-05,1.693104,8,",
            "2.019998,2.49686,0.09997293,1.496904,8,",
        ].join("\n");

        const parsed = analyzeCsv(csv);
        const zLoad1Column = parsed.columns.find(
            (column) => column.name === "z_Load1",
        );

        expect(zLoad1Column?.detectedType).toBe("number");
    });
});
