import { beforeEach, describe, expect, it, vi } from "vitest"
import { render, screen } from "@testing-library/react"
import NotFound from "@/pages/error/NotFound"
import "@testing-library/jest-dom"

const { mockUseNavigate } = vi.hoisted(() => ({
	mockUseNavigate: vi.fn(),
}))

vi.mock("react-router-dom", async () => {
	const actual = await vi.importActual("react-router-dom")
	return {
		...actual,
		useNavigate: () => mockUseNavigate(),
	}
})

describe("NotFound (404 Page)", () => {
	beforeEach(() => {
		vi.clearAllMocks()
		mockUseNavigate.mockReturnValue(vi.fn())
	})

	it("renders the 404 error page", () => {
		render(<NotFound />)

		expect(screen.getByText("404")).toBeInTheDocument()
		expect(screen.getByText("Seite nicht gefunden")).toBeInTheDocument()
	})
})
