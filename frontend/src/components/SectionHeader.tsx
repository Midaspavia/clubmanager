import {Box, Stack, Typography} from "@mui/material"
import type {TypographyProps} from "@mui/material/Typography"
import type {SvgIconComponent} from "@mui/icons-material"

export function SectionHeader({
	icon,
	title,
	description,
	titleVariant = "h6",
	descriptionVariant = "body2",
}: {
	readonly icon: SvgIconComponent
	readonly title: string
	readonly description: string
	readonly titleVariant?: TypographyProps["variant"]
	readonly descriptionVariant?: TypographyProps["variant"]
}) {
	const Icon = icon

	return (
		<Stack direction="row" spacing={1.5} alignItems="center">
			<Box
				sx={{
					width: 44,
					height: 44,
					borderRadius: 2,
					display: "grid",
					placeItems: "center",
					bgcolor: "primary.50",
					color: "primary.main",
				}}
			>
				<Icon fontSize="small" />
			</Box>
			<Box>
				<Typography variant={titleVariant} fontWeight={800}>
					{title}
				</Typography>
				<Typography variant={descriptionVariant} color="text.secondary">
					{description}
				</Typography>
			</Box>
		</Stack>
	)
}
