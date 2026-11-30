package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val Excel2016ColorScheme = lightColorScheme(
    primary = ExcelGreen,
    onPrimary = PureWhite,
    primaryContainer = ExcelGreenTint,
    onPrimaryContainer = PureBlack,
    secondary = ExcelGreenDark,
    onSecondary = PureWhite,
    secondaryContainer = ExcelGreenTint,
    onSecondaryContainer = PureBlack,
    tertiary = ExcelGreen,
    onTertiary = PureWhite,
    tertiaryContainer = ExcelGreenTint,
    onTertiaryContainer = PureBlack,
    background = PureWhite,
    onBackground = PureBlack,
    surface = PureWhite,
    onSurface = PureBlack,
    surfaceVariant = ExcelHeaderGray,
    onSurfaceVariant = PureBlack,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = PureWhite,
    surfaceContainer = PureWhite,
    surfaceContainerHigh = PureWhite,
    surfaceContainerHighest = ExcelHeaderGray,
    outline = ExcelOutline,
    outlineVariant = ExcelGridBorder,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

val AppShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
)

@Composable
fun TablaFormTheme(
    darkTheme: Boolean = false,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = Excel2016ColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
