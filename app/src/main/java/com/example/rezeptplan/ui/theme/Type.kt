package com.example.rezeptplan.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight

private val Base = Typography()

/** Etwas grössere Grundschrift für Tablets auf Armlänge. */
val RezeptplanTypography = Typography(
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = Base.bodyLarge.copy(fontSize = Base.bodyLarge.fontSize * 1.1f),
    bodyMedium = Base.bodyMedium.copy(fontSize = Base.bodyMedium.fontSize * 1.05f),
)
