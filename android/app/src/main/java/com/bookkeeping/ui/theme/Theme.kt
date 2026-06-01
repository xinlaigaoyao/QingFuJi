package com.bookkeeping.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Income = Color(0xFF00B894)
val Expense = Color(0xFF1A1A1A)
val BudgetSafe = Color(0xFF00B894)
val BudgetWarn = Color(0xFFFDCB6E)
val BudgetDanger = Color(0xFFD63031)

@Composable
fun BookkeepingTheme(content: @Composable () -> Unit) {
    val colorScheme = lightColorScheme(
        primary = Color(0xFF1A1A1A),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE8E8E8),
        secondary = Color(0xFF666666),
        background = Color(0xFFFAFBFC),
        surface = Color.White,
        surfaceVariant = Color(0xFFF5F5F5),
        error = Color(0xFFD63031),
        outline = Color(0xFFE8EAED),
        outlineVariant = Color(0xFFF0F0F0),
    )

    val typography = Typography(
        displayLarge = TextStyle(fontWeight = FontWeight.Light, fontSize = 36.sp),
        headlineMedium = TextStyle(fontWeight = FontWeight.Light, fontSize = 22.sp, letterSpacing = (-0.5).sp),
        titleLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 18.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp),
        bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp),
        bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.sp),
        labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.sp, letterSpacing = 1.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    )

    val shapes = Shapes(
        extraSmall = RoundedCornerShape(4.dp),
        small = RoundedCornerShape(6.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(12.dp),
        extraLarge = RoundedCornerShape(16.dp),
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = shapes,
        content = content,
    )
}
