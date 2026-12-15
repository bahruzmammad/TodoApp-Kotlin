package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

// GoodNotes-inspired crisp paper & accessible azure blue palette
val GoodBlue = Color(0xFF1A63DB)
val GoodBlueDark = Color(0xFF7AB2FF)
val GoodBlueContainer = Color(0xFFE3EEFF)
val GoodBlueContainerDark = Color(0xFF18325C)

val PaperBackground = Color(0xFFF7F8FB)
val PaperSurface = Color(0xFFFFFFFF)
val PaperSurfaceSubtle = Color(0xFFF0F2F7)

val InkPrimary = Color(0xFF171A21)
val InkSecondary = Color(0xFF5A6272)
val PaperOutline = Color(0xFFE3E7F0)

val NightBackground = Color(0xFF101319)
val NightSurface = Color(0xFF171C26)
val NightSurfaceSubtle = Color(0xFF202736)
val NightInkPrimary = Color(0xFFF1F4F9)
val NightInkSecondary = Color(0xFF9AA3B5)
val NightOutline = Color(0xFF2B3447)

val AccentCoral = Color(0xFFD9383E)
val AccentMint = Color(0xFF0A8575)
val AccentAmber = Color(0xFFB46900)

data class NoteCoverPalette(
    val lightBackground: Color,
    val darkBackground: Color,
    val lightAccent: Color,
    val darkAccent: Color,
    val label: String
)

val NoteCoverPalettes = listOf(
    NoteCoverPalette(
        lightBackground = Color(0xFFEAF2FF),
        darkBackground = Color(0xFF1B2B45),
        lightAccent = Color(0xFF1A63DB),
        darkAccent = Color(0xFF8BB8FF),
        label = "Sky"
    ),
    NoteCoverPalette(
        lightBackground = Color(0xFFFFF5D6),
        darkBackground = Color(0xFF3A3018),
        lightAccent = Color(0xFF9C5700),
        darkAccent = Color(0xFFFCD34D),
        label = "Amber"
    ),
    NoteCoverPalette(
        lightBackground = Color(0xFFE3F7EE),
        darkBackground = Color(0xFF17382D),
        lightAccent = Color(0xFF067652),
        darkAccent = Color(0xFF6EE7B7),
        label = "Mint"
    ),
    NoteCoverPalette(
        lightBackground = Color(0xFFF1ECFF),
        darkBackground = Color(0xFF2B2247),
        lightAccent = Color(0xFF682BD7),
        darkAccent = Color(0xFFC4B5FD),
        label = "Lavender"
    ),
    NoteCoverPalette(
        lightBackground = Color(0xFFFFECEF),
        darkBackground = Color(0xFF431E26),
        lightAccent = Color(0xFFC81E46),
        darkAccent = Color(0xFFFDA4AF),
        label = "Coral"
    )
)
