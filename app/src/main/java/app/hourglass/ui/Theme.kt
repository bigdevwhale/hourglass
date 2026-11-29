package app.hourglass.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.hourglass.R

/**
 * A study at night under a lamp: walnut and book leather, worn brass, cream paper and the engraver's sepia ink.
 * Gains are verdigris, losses oxblood. Always dark, never pure white.
 */
object C {
    val bg = Color(0xFF15120F)
    val bg2 = Color(0xFF211A15)
    val panel = Color(0xFF2A211B)
    val line = Color(0xFF4A3B2E)
    val text = Color(0xFFF0E6D2)
    val text2 = Color(0xFFB7A68C)
    val faint = Color(0xFF7A6B58)
    val brass = Color(0xFFB8935A)
    val brassLight = Color(0xFFE6CB92)
    val brassDeep = Color(0xFF6E5230)
    val sand = Color(0xFFDDB97A)
    val sandDeep = Color(0xFFB98F4E)
    val paper = Color(0xFFEFE5D0)
    val paper2 = Color(0xFFE3D3B3)
    val ink = Color(0xFF2E2318)
    val ink2 = Color(0xFF6E5B45)
    /** Gains: verdigris on dark, a deep green on paper. */
    val sage = Color(0xFF8FB6A0)
    val sageInk = Color(0xFF3D6A55)
    /** Losses: old rose on dark, oxblood on paper. */
    val rose = Color(0xFFD9927C)
    val roseInk = Color(0xFF8E3528)
    val glass = Color(0x59FFFFFF)
}

/** Prata, a Didone, for titles and the big numbers. */
val Display = FontFamily(Font(R.font.prata, FontWeight.Normal))
/** Old Standard, the face of old Russian books, for everything printed on paper. */
val Serif = FontFamily(
    Font(R.font.oldstandard_regular, FontWeight.Normal),
    Font(R.font.oldstandard_bold, FontWeight.Bold),
    Font(R.font.oldstandard_italic, FontWeight.Normal, FontStyle.Italic),
)
/** Alegreya Sans, warm and humanist, for the interface. */
val Sans = FontFamily(
    Font(R.font.sans_regular, FontWeight.Normal),
    Font(R.font.sans_medium, FontWeight.Medium),
    Font(R.font.sans_bold, FontWeight.Bold),
)

object T {
    val huge = TextStyle(fontFamily = Display, fontSize = 70.sp, lineHeight = 74.sp, color = C.text)
    val big = TextStyle(fontFamily = Display, fontSize = 40.sp, lineHeight = 46.sp, color = C.text)
    val title = TextStyle(fontFamily = Display, fontSize = 26.sp, lineHeight = 32.sp, color = C.text)
    val h3 = TextStyle(fontFamily = Display, fontSize = 20.sp, lineHeight = 26.sp, color = C.text)
    val body = TextStyle(fontFamily = Sans, fontSize = 16.sp, lineHeight = 22.sp, color = C.text)
    val bodyM = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp, color = C.text)
    val small = TextStyle(fontFamily = Sans, fontSize = 14.sp, lineHeight = 19.sp, color = C.text2)
    val tiny = TextStyle(fontFamily = Sans, fontSize = 12.5.sp, lineHeight = 16.sp, color = C.text2)
    val caps = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, letterSpacing = 2.4.sp, color = C.text2)
    val btn = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 16.5.sp, letterSpacing = 0.4.sp)
    /** Paper cards: sepia ink on cream, set in Old Standard. */
    val paperTitle = TextStyle(fontFamily = Display, fontSize = 21.sp, lineHeight = 27.sp, color = C.ink)
    val paperBody = TextStyle(fontFamily = Serif, fontSize = 17.sp, lineHeight = 23.sp, color = C.ink)
    val paperSmall = TextStyle(fontFamily = Sans, fontSize = 13.5.sp, lineHeight = 18.sp, color = C.ink2)
    val note = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 16.sp, lineHeight = 22.sp, color = C.ink)
}

@Composable
fun HourglassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = C.brass, background = C.bg, surface = C.panel, onSurface = C.text, onBackground = C.text),
        content = content,
    )
}
