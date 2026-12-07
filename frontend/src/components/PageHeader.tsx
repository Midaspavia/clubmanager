import {Box, Typography} from "@mui/material"

export function PageHeader({
	title,
	description,
}: {
	readonly title: string
	readonly description: string
}) {
	return (
		<Box>
			<Typography variant="h4" fontWeight="bold">
				{title}
			</Typography>
			<Typography variant="body1" color="text.secondary">
				{description}
			</Typography>
		</Box>
	)
}