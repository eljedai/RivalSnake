package com.eljedai.rivalsnake.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.R

val DisplayFont = FontFamily(
    Font(R.font.bebas_neue, FontWeight.Normal),
)

val CondensedFont = FontFamily(
    Font(R.font.barlow_condensed_medium, FontWeight.Medium),
    Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
)

val BodyFont = FontFamily(
    Font(R.font.lato_regular, FontWeight.Normal),
    Font(R.font.lato_bold, FontWeight.Bold),
)

private val RivalsColors = darkColorScheme(
    primary = Emerald,
    onPrimary = Ink,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = Ink,
    secondary = Gold,
    onSecondary = Ink,
    tertiary = Ruby,
    background = Ink,
    onBackground = Mist,
    surface = Surface,
    onSurface = Mist,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = Sage,
    outline = Color(0xFF3C5A4F),
    error = Ruby,
)

object RivalsText {
    val display = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 48.sp,
        lineHeight = 48.sp,
        letterSpacing = 1.5.sp,
        color = Mist,
    )
    val screenTitle = display.copy(fontSize = 40.sp, lineHeight = 40.sp)
    val sectionTitle = display.copy(fontSize = 28.sp, lineHeight = 29.sp, letterSpacing = 1.2.sp)
    val cardTitle = CondensedFont.let {
        TextStyle(
            fontFamily = it,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 23.sp,
            letterSpacing = 0.6.sp,
            color = Mist,
        )
    }
    val label = TextStyle(
        fontFamily = CondensedFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.4.sp,
        color = Sage,
    )
    val body = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.sp,
        color = Sage,
    )
    val bodyStrong = body.copy(fontWeight = FontWeight.Bold, color = Mist)
    val button = TextStyle(
        fontFamily = CondensedFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        letterSpacing = 1.8.sp,
        color = Ink,
    )
}

@Composable
fun RivalsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RivalsColors,
        typography = Typography(
            bodyLarge = RivalsText.body,
            bodyMedium = RivalsText.body,
            titleLarge = RivalsText.cardTitle,
        ),
        content = content,
    )
}
