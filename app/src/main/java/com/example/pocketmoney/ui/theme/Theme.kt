package com.example.pocketmoney.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class FinanceColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val cardBorder: Color,
    val heroStart: Color,
    val heroEnd: Color
)

private val LightFinanceColors = FinanceColors(
    income = IncomeLight,
    incomeContainer = IncomeContainerLight,
    expense = ExpenseLight,
    expenseContainer = ExpenseContainerLight,
    warning = WarningLight,
    warningContainer = WarningContainerLight,
    cardBorder = SlateOutlineLight,
    heroStart = Color(0xFF141E30),
    heroEnd = Color(0xFF243B55)
)

private val DarkFinanceColors = FinanceColors(
    income = IncomeDark,
    incomeContainer = IncomeContainerDark,
    expense = ExpenseDark,
    expenseContainer = ExpenseContainerDark,
    warning = WarningDark,
    warningContainer = WarningContainerDark,
    cardBorder = ObsidianOutlineDark,
    heroStart = Color(0xFF161F33),
    heroEnd = Color(0xFF1F2B44)
)

val LocalFinanceColors = staticCompositionLocalOf { LightFinanceColors }

private val DarkColorScheme = darkColorScheme(
    primary = CobaltPrimaryDark,
    onPrimary = Color(0xFF0A1433),
    primaryContainer = Color(0xFF22336B),
    onPrimaryContainer = Color(0xFFDBE4FF),
    secondary = ObsidianMutedDark,
    secondaryContainer = ObsidianContainerHighDark,
    onSecondaryContainer = ObsidianTextDark,
    background = ObsidianBgDark,
    onBackground = ObsidianTextDark,
    surface = ObsidianSurfaceDark,
    onSurface = ObsidianTextDark,
    surfaceVariant = ObsidianContainerDark,
    onSurfaceVariant = ObsidianMutedDark,
    surfaceContainer = ObsidianSurfaceDark,
    surfaceContainerHigh = ObsidianContainerDark,
    surfaceContainerHighest = ObsidianContainerHighDark,
    outlineVariant = ObsidianOutlineDark,
    error = ExpenseDark
)

private val LightColorScheme = lightColorScheme(
    primary = CobaltPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = SlateMutedLight,
    secondaryContainer = SlateContainerHighLight,
    onSecondaryContainer = SlateTextLight,
    background = SlateBgLight,
    onBackground = SlateTextLight,
    surface = SlateSurfaceLight,
    onSurface = SlateTextLight,
    surfaceVariant = SlateContainerLight,
    onSurfaceVariant = SlateMutedLight,
    surfaceContainer = SlateSurfaceLight,
    surfaceContainerHigh = SlateContainerLight,
    surfaceContainerHighest = SlateContainerHighLight,
    outlineVariant = SlateOutlineLight,
    error = ExpenseLight
)

@Composable
fun PocketMoneyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val financeColors = if (darkTheme) DarkFinanceColors else LightFinanceColors

    CompositionLocalProvider(LocalFinanceColors provides financeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
