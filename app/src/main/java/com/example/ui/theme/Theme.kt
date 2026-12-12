package com.example.ui.theme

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
data class SpreadsheetColors(
    val ribbonBg: Color,
    val ribbonSurface: Color,
    val sheetCanvas: Color,
    val headerBg: Color,
    val headerActiveBg: Color,
    val gridLine: Color,
    val selectionBorder: Color,
    val selectionFill: Color,
    val sheetTabsBarBg: Color,
    val statusBarBg: Color,
    val statusBarText: Color,
    val isDark: Boolean
)

val LocalSpreadsheetColors = staticCompositionLocalOf {
    SpreadsheetColors(
        ribbonBg = RibbonSurfaceLight,
        ribbonSurface = RibbonElevatedLight,
        sheetCanvas = SheetCanvasLight,
        headerBg = HeaderCellBgLight,
        headerActiveBg = HeaderCellActiveBgLight,
        gridLine = GridLineLight,
        selectionBorder = ExcelEmerald,
        selectionFill = ExcelEmeraldTint,
        sheetTabsBarBg = SheetTabsBarLight,
        statusBarBg = StatusBarBgLight,
        statusBarText = Color(0xFF2A2F2C),
        isDark = false
    )
}

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF4ADE80),
    onPrimary = Color(0xFF032D17),
    primaryContainer = Color(0xFF0E5330),
    onPrimaryContainer = Color(0xFFC8F7DC),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF123B59),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFFFBBF24),
    background = SheetCanvasDark,
    onBackground = Color(0xFFE6ECE8),
    surface = RibbonSurfaceDark,
    onSurface = Color(0xFFE6ECE8),
    surfaceVariant = RibbonElevatedDark,
    onSurfaceVariant = Color(0xFFA9B7AF),
    outline = GridLineDark,
    error = Color(0xFFF87171)
)

private val LightColorScheme = lightColorScheme(
    primary = ExcelEmerald,
    onPrimary = Color.White,
    primaryContainer = ExcelEmeraldSoft,
    onPrimaryContainer = ExcelEmeraldDeep,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFFD97706),
    background = SheetCanvasLight,
    onBackground = Color(0xFF111915),
    surface = RibbonSurfaceLight,
    onSurface = Color(0xFF111915),
    surfaceVariant = RibbonElevatedLight,
    onSurfaceVariant = Color(0xFF4C5952),
    outline = GridLineLight,
    error = ErrorRed
)

enum class AppThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Composable
fun GridProTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val spreadsheetColors = if (darkTheme) {
        SpreadsheetColors(
            ribbonBg = RibbonSurfaceDark,
            ribbonSurface = RibbonElevatedDark,
            sheetCanvas = SheetCanvasDark,
            headerBg = HeaderCellBgDark,
            headerActiveBg = HeaderCellActiveBgDark,
            gridLine = GridLineDark,
            selectionBorder = Color(0xFF4ADE80),
            selectionFill = Color(0xFF123422),
            sheetTabsBarBg = SheetTabsBarDark,
            statusBarBg = StatusBarBgDark,
            statusBarText = Color(0xFFD6E0DA),
            isDark = true
        )
    } else {
        SpreadsheetColors(
            ribbonBg = RibbonSurfaceLight,
            ribbonSurface = RibbonElevatedLight,
            sheetCanvas = SheetCanvasLight,
            headerBg = HeaderCellBgLight,
            headerActiveBg = HeaderCellActiveBgLight,
            gridLine = GridLineLight,
            selectionBorder = ExcelEmerald,
            selectionFill = ExcelEmeraldTint,
            sheetTabsBarBg = SheetTabsBarLight,
            statusBarBg = StatusBarBgLight,
            statusBarText = Color(0xFF2A2F2C),
            isDark = false
        )
    }

    CompositionLocalProvider(LocalSpreadsheetColors provides spreadsheetColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
