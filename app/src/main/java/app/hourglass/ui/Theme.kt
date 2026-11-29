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

/** A desk at night under a lamp: dark walnut, warm brass, sand and cream paper. Always dark, never pure white. */
object C {
    val bg = Color(0xFF16181E)
    val bg2 = Color(0xFF1E2129)
    val lamp = Color(0xFF3A3128)
    val panel = Color(0xFF23262F)
    val line = Color(0xFF3A3D47)
    val text = Color(0xFFECE4D4)
    val text2 = Color(0xFFA9A193)
    val faint = Color(0xFF6F6A62)
    val brass = Color(0xFFB8935A)
    val brassLight = Color(0xFFE2C891)
    val brassDeep = Color(0xFF7E6136)
    val sand = Color(0xFFD8B675)
    val sandDeep = Color(0xFFB8924F)
    val paper = Color(0xFFEFE5D0)
    val paper2 = Color(0xFFE2D4B6)
    val ink = Color(0xFF2B251E)
    val ink2 = Color(0xFF6E6354)
    val sage = Color(0xFF9DB48F)
    val sageInk = Color(0xFF4F6B45)
    val rose = Color(0xFFD69A88)
    val roseInk = Color(0xFF9A4F3E)
    val glass = Color(0x59FFFFFF)
}

val Serif = FontFamily(
    Font(R.font.lora_regular, FontWeight.Normal),
    Font(R.font.lora_medium, FontWeight.Medium),
    Font(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic),
)
val Sans = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

object T {
    val huge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 68.sp, lineHeight = 70.sp, color = C.text)
    val big = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 40.sp, lineHeight = 44.sp, color = C.text)
    val title = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 27.sp, lineHeight = 33.sp, color = C.text)
    val h3 = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 21.sp, lineHeight = 26.sp, color = C.text)
    val body = TextStyle(fontFamily = Sans, fontSize = 15.sp, lineHeight = 21.sp, color = C.text)
    val bodyM = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp, color = C.text)
    val small = TextStyle(fontFamily = Sans, fontSize = 13.sp, lineHeight = 18.sp, color = C.text2)
    val tiny = TextStyle(fontFamily = Sans, fontSize = 11.5.sp, lineHeight = 15.sp, color = C.text2)
    val caps = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 2.2.sp, color = C.text2)
    val btn = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.2.sp)
    /** Paper cards: ink on cream. */
    val paperTitle = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Medium, fontSize = 21.sp, lineHeight = 26.sp, color = C.ink)
    val paperBody = TextStyle(fontFamily = Serif, fontSize = 16.sp, lineHeight = 22.sp, color = C.ink)
    val paperSmall = TextStyle(fontFamily = Sans, fontSize = 13.sp, lineHeight = 18.sp, color = C.ink2)
    val note = TextStyle(fontFamily = Serif, fontStyle = FontStyle.Italic, fontSize = 15.sp, lineHeight = 21.sp, color = C.ink)
}

@Composable
fun HourglassTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(primary = C.brass, background = C.bg, surface = C.panel, onSurface = C.text, onBackground = C.text),
        content = content,
    )
}
