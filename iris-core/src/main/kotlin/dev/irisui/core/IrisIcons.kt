package dev.irisui.core

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

private class SolarPath(val data: String, val evenOdd: Boolean = false)

private fun solarDuotone(
    name: String,
    primary: List<SolarPath>,
    secondary: List<SolarPath> = emptyList(),
    secondaryAlpha: Float = 0.45f,
): ImageVector {
    val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    secondary.forEach { p ->
        builder.addPath(
            pathData = PathParser().parsePathString(p.data).toNodes(),
            pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.Black),
            fillAlpha = secondaryAlpha,
        )
    }
    primary.forEach { p ->
        builder.addPath(
            pathData = PathParser().parsePathString(p.data).toNodes(),
            pathFillType = if (p.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
        )
    }
    return builder.build()
}

/**
 * Solar Icons (Bold Duotone) subset used internally by Iris UI components.
 * Source: https://github.com/480-Design/Solar-Icon-Set (CC BY 4.0)
 */
object IrisIcons {
    /** solar:arrow-left-bold-duotone */
    val Back: ImageVector by lazy {
        solarDuotone(
            name = "Back",
            primary = listOf(
                SolarPath("M10.75 18C10.75 18.3034 10.5673 18.5768 10.287 18.6929C10.0068 18.809 9.68417 18.7449 9.46967 18.5304L3.46967 12.5304C3.32902 12.3897 3.25 12.1989 3.25 12C3.25 11.8011 3.32902 11.6103 3.46967 11.4697L9.46967 5.46969C9.68417 5.25519 10.0068 5.19103 10.287 5.30711C10.5673 5.4232 10.75 5.69668 10.75 6.00002V18Z"),
            ),
            secondary = listOf(
                SolarPath("M20.75 12C20.75 11.5858 20.4142 11.25 20 11.25H10.75V12.75H20C20.4142 12.75 20.75 12.4142 20.75 12Z", evenOdd = true),
            ),
        )
    }

    /** solar:alt-arrow-right-bold-duotone */
    val ChevronRight: ImageVector by lazy {
        solarDuotone(
            name = "ChevronRight",
            primary = listOf(
                SolarPath("M12.4044 8.30273L15.8351 11.6296C16.0549 11.8428 16.0549 12.1573 15.8351 12.3704L9.20467 18.8001C8.79094 19.2013 8 18.9581 8 18.4297V12.7071L12.4044 8.30273Z"),
            ),
            secondary = listOf(
                SolarPath("M8.00012 11.2929L8.00012 5.5703C8.00012 5.04189 8.79106 4.79869 9.20479 5.1999L11.6865 7.60648L8.00012 11.2929Z"),
            ),
        )
    }

    /** solar:add-bold-duotone (bare plus matching project_8/project_9) */
    val Plus: ImageVector by lazy {
        solarDuotone(
            name = "Plus",
            primary = listOf(
                SolarPath("M12 4.25C12.4142 4.25 12.75 4.58579 12.75 5V11.25H19C19.4142 11.25 19.75 11.5858 19.75 12C19.75 12.4142 19.4142 12.75 19 12.75H12.75V19C12.75 19.4142 12.4142 19.75 12 19.75C11.5858 19.75 11.25 19.4142 11.25 19V12.75H5C4.58579 12.75 4.25 12.4142 4.25 12C4.25 11.5858 4.58579 11.25 5 11.25H11.25V5C11.25 4.58579 11.5858 4.25 12 4.25Z"),
            ),
        )
    }

    /** solar:close-circle-bold-duotone */
    val Close: ImageVector by lazy {
        solarDuotone(
            name = "Close",
            primary = listOf(
                SolarPath("M8.96967 8.96967C9.26256 8.67678 9.73744 8.67678 10.0303 8.96967L12 10.9394L13.9697 8.96969C14.2626 8.6768 14.7374 8.6768 15.0303 8.96969C15.3232 9.26258 15.3232 9.73746 15.0303 10.0304L13.0607 12L15.0303 13.9696C15.3232 14.2625 15.3232 14.7374 15.0303 15.0303C14.7374 15.3232 14.2625 15.3232 13.9696 15.0303L12 13.0607L10.0304 15.0303C9.73746 15.3232 9.26258 15.3232 8.96969 15.0303C8.6768 14.7374 8.6768 14.2626 8.96969 13.9697L10.9394 12L8.96967 10.0303C8.67678 9.73744 8.67678 9.26256 8.96967 8.96967Z"),
            ),
            secondary = listOf(
                SolarPath("M22 12C22 17.5228 17.5228 22 12 22C6.47715 22 2 17.5228 2 12C2 6.47715 6.47715 2 12 2C17.5228 2 22 6.47715 22 12Z"),
            ),
        )
    }

    /** solar:check-circle-bold-duotone */
    val Check: ImageVector by lazy {
        solarDuotone(
            name = "Check",
            primary = listOf(
                SolarPath("M16.0303 8.96967C16.3232 9.26256 16.3232 9.73744 16.0303 10.0303L11.0303 15.0303C10.7374 15.3232 10.2626 15.3232 9.96967 15.0303L7.96967 13.0303C7.67678 12.7374 7.67678 12.2626 7.96967 11.9697C8.26256 11.6768 8.73744 11.6768 9.03033 11.9697L10.5 13.4393L12.7348 11.2045L14.9697 8.96967C15.2626 8.67678 15.7374 8.67678 16.0303 8.96967Z"),
            ),
            secondary = listOf(
                SolarPath("M22 12C22 17.5228 17.5228 22 12 22C6.47715 22 2 17.5228 2 12C2 6.47715 6.47715 2 12 2C17.5228 2 22 6.47715 22 12Z"),
            ),
        )
    }

    /** solar:magnifer-bold-duotone */
    val Search: ImageVector by lazy {
        solarDuotone(
            name = "Search",
            primary = listOf(
                SolarPath("m17.1 18.122l3.666 3.666a.723.723 0 0 0 1.023-1.022L18.122 17.1a9 9 0 0 1-1.022 1.022"),
            ),
            secondary = listOf(
                SolarPath("M20.313 11.157a9.157 9.157 0 1 1-18.313 0a9.157 9.157 0 0 1 18.313 0"),
            ),
        )
    }

    /** solar:menu-dots-bold-duotone */
    val More: ImageVector by lazy {
        solarDuotone(
            name = "More",
            primary = listOf(
                SolarPath("M7 12C7 13.1046 6.10457 14 5 14C3.89543 14 3 13.1046 3 12C3 10.8954 3.89543 10 5 10C6.10457 10 7 10.8954 7 12Z"),
                SolarPath("M14 12C14 13.1046 13.1046 14 12 14C10.8954 14 10 13.1046 10 12C10 10.8954 10.8954 10 12 10C13.1046 10 14 10.8954 14 12Z"),
                SolarPath("M21 12C21 13.1046 20.1046 14 19 14C17.8954 14 17 13.1046 17 12C17 10.8954 17.8954 10 19 10C20.1046 10 21 10.8954 21 12Z"),
            ),
        )
    }
}
