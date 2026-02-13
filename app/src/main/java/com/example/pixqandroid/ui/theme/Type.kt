package com.example.pixqandroid.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.pixqandroid.R

private val DMSans = FontFamily(
    Font(R.font.dm_sans_regular, FontWeight.Normal, FontStyle.Normal),
    Font(R.font.dm_sans_medium, FontWeight.Medium, FontStyle.Normal),
    Font(R.font.dm_sans_semibold, FontWeight.SemiBold, FontStyle.Normal)
)

/**
 * Base text style
 * - NO italics
 * - NO font synthesis (prevents fake slanting)
 * - Single font family everywhere
 */
private val Base = TextStyle(
    fontFamily = DMSans,
    fontStyle = FontStyle.Normal,
    fontSynthesis = FontSynthesis.None
)

val Typography = Typography(

    // ===== Main content (chat text, settings, previews) =====
    bodyLarge = Base.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),

    bodyMedium = Base.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),

    bodySmall = Base.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),

    // ===== Titles (chat names, screen headers) =====
    titleLarge = Base.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 22.sp,
        lineHeight = 26.sp
    ),

    titleMedium = Base.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 22.sp
    ),

    titleSmall = Base.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),

    // ===== Labels / metadata (timestamps, badges) =====
    labelLarge = Base.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),

    labelMedium = Base.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)
