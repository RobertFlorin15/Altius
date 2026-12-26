package io.github.robertflorin15.altius.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.robertflorin15.altius.R

/** Monochrome palette from the mockups. Amber is only for limits and alerts. */
object AltiusColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111111)
    val SurfaceSelected = Color(0xFF2E2E2C)
    val Outline = Color(0xFF2C2C2A)
    val Ink = Color(0xFFF4F4F2)
    val Muted = Color(0xFF8A8A86)
    val Alert = Color(0xFFFFB020)
}

@OptIn(ExperimentalTextApi::class)
private fun inter(weight: FontWeight) = Font(
    resId = R.font.inter_variable,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Inter = FontFamily(inter(FontWeight.Normal), inter(FontWeight.SemiBold))

object AltiusType {
    val Body = TextStyle(fontFamily = Inter, fontSize = 15.sp)
    val Label = TextStyle(fontFamily = Inter, fontSize = 12.sp, letterSpacing = 0.14.em)
    val Wordmark = TextStyle(fontFamily = Inter, fontSize = 14.sp, letterSpacing = 0.42.em)
    val Title = TextStyle(fontFamily = Inter, fontSize = 19.sp)
    val Heading = TextStyle(fontFamily = Inter, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
    val Display = TextStyle(
        fontFamily = Inter,
        fontSize = 54.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.03).em,
        fontFeatureSettings = "tnum",
    )
}

@Composable
fun AltiusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = AltiusColors.Ink,
            onPrimary = AltiusColors.Background,
            background = AltiusColors.Background,
            onBackground = AltiusColors.Ink,
            surface = AltiusColors.Background,
            onSurface = AltiusColors.Ink,
            surfaceVariant = AltiusColors.Surface,
            onSurfaceVariant = AltiusColors.Muted,
            outline = AltiusColors.Outline,
            error = AltiusColors.Alert,
        ),
        // bodyLarge is the default style of every Text.
        typography = Typography(bodyLarge = AltiusType.Body),
        content = content,
    )
}
