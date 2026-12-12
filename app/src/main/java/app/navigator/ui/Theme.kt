package app.navigator.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.navigator.R

/** Markenrot aus dem Design (#EC0016) – in hell und dunkel identisch. */
val BrandRed = Color(0xFFEC0016)

/** 1:1 die Farbtabelle `c` aus dem Design (hell / dunkel). */
@Immutable
data class AppColors(
    val bg: Color, val card: Color, val ink: Color, val muted: Color, val faint: Color,
    val line: Color, val div: Color, val seg: Color, val segOn: Color, val line2: Color,
    val map: Color, val road: Color, val forest: Color, val water: Color, val label: Color,
    val route: Color, val redBg: Color, val redInk: Color, val redLink: Color,
    val yelBg: Color, val yelInk: Color, val grnBg: Color, val grnInk: Color,
    val blueBg: Color, val blueInk: Color, val purBg: Color, val purInk: Color,
    val inv: Color, val invInk: Color, val hero: Color, val nav: Color,
    val isDark: Boolean,
)

val LightColors = AppColors(
    bg = Color(0xFFF3F4F6), card = Color(0xFFFFFFFF), ink = Color(0xFF131821),
    muted = Color(0xFF5B616B), faint = Color(0xFF8A9099), line = Color(0xFFD7DAE0),
    div = Color(0xFFECEEF1), seg = Color(0xFFE4E6EA), segOn = Color(0xFFFFFFFF),
    line2 = Color(0xFFC3C7CE), map = Color(0xFFE9ECEF), road = Color(0xFFDDE1E6),
    forest = Color(0xFFDCEBDD), water = Color(0xFFBFD6EE), label = Color(0xFF3A404B),
    route = Color(0xFFB4B9C2), redBg = Color(0xFFFDE7E9), redInk = Color(0xFFB00012),
    redLink = Color(0xFFC50014), yelBg = Color(0xFFFFF4D6), yelInk = Color(0xFF6A4600),
    grnBg = Color(0xFFE7F4EC), grnInk = Color(0xFF0A6B37), blueBg = Color(0xFFE6EEFB),
    blueInk = Color(0xFF1F4FB8), purBg = Color(0xFFF1EAFB), purInk = Color(0xFF5B2BA6),
    inv = Color(0xFF131821), invInk = Color(0xFFFFFFFF), hero = Color(0xFF131821),
    nav = Color(0xFFFFFFFF), isDark = false,
)

val DarkColors = AppColors(
    bg = Color(0xFF0E1116), card = Color(0xFF1A1F27), ink = Color(0xFFF1F3F5),
    muted = Color(0xFFA3A9B3), faint = Color(0xFF7D838D), line = Color(0xFF353C47),
    div = Color(0xFF262C35), seg = Color(0xFF262C35), segOn = Color(0xFF3A424F),
    line2 = Color(0xFF4A515C), map = Color(0xFF151A21), road = Color(0xFF202630),
    forest = Color(0xFF17261C), water = Color(0xFF1D3350), label = Color(0xFFC3C7CE),
    route = Color(0xFF4A515C), redBg = Color(0xFF3A1418), redInk = Color(0xFFFF8A8A),
    redLink = Color(0xFFFF6B74), yelBg = Color(0xFF3A2E10), yelInk = Color(0xFFF5C96A),
    grnBg = Color(0xFF12301F), grnInk = Color(0xFF6FD39A), blueBg = Color(0xFF16264A),
    blueInk = Color(0xFF8FB2FF), purBg = Color(0xFF2A1B45), purInk = Color(0xFFC6A6FF),
    inv = Color(0xFFE8EAED), invInk = Color(0xFF131821), hero = Color(0xFF232A35),
    nav = Color(0xFF151A21), isDark = true,
)

val Inter = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

val LocalColors = staticCompositionLocalOf { LightColors }

@Composable
fun NavigatorTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colors = if (dark) DarkColors else LightColors
    val scheme = if (dark) {
        darkColorScheme(primary = BrandRed, background = colors.bg, surface = colors.card)
    } else {
        lightColorScheme(primary = BrandRed, background = colors.bg, surface = colors.card)
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography.copy(
            bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = Inter),
        ),
    ) {
        CompositionLocalProvider(LocalColors provides colors, content = content)
    }
}

/** Kurzform für Textstile im Design-Raster. */
fun ts(size: Int, weight: FontWeight = FontWeight.Normal, color: Color = Color.Unspecified, letterSpacingEm: Float = 0f) =
    TextStyle(
        fontFamily = Inter,
        fontSize = androidx.compose.ui.unit.TextUnit(size.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp),
        fontWeight = weight,
        color = color,
        letterSpacing = androidx.compose.ui.unit.TextUnit(letterSpacingEm, androidx.compose.ui.unit.TextUnitType.Em),
    )
