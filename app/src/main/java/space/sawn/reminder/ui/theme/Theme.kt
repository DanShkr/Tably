package space.sawn.reminder.ui.theme

import android.graphics.Color as AndroidColor
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import space.sawn.reminder.R
import space.sawn.reminder.data.ThemePreference

private val LightColors = lightColorScheme(
    primary = Color(0xFFB3263E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF9DDE3),
    onPrimaryContainer = Color(0xFF400011),
    secondaryContainer = Color(0xFFF3E9EA),
    onSecondaryContainer = Color(0xFF2B1519),
    background = Color(0xFFFCF8F8),
    onBackground = Color(0xFF211A1B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF211A1B),
    surfaceVariant = Color(0xFFF4ECEC),
    onSurfaceVariant = Color(0xFF65575A),
    outline = Color(0xFF827377),
    outlineVariant = Color(0xFFD7C3C6),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB2BE),
    onPrimary = Color(0xFF680022),
    primaryContainer = Color(0xFF8E1733),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondaryContainer = Color(0xFF35282B),
    onSecondaryContainer = Color(0xFFF0DDE0),
    background = Color(0xFF171214),
    onBackground = Color(0xFFECE0E1),
    surface = Color(0xFF211A1C),
    onSurface = Color(0xFFECE0E1),
    surfaceVariant = Color(0xFF2B2224),
    onSurfaceVariant = Color(0xFFD4BEC2),
    outline = Color(0xFF9D898D),
    outlineVariant = Color(0xFF514144),
)

private val Montserrat = FontFamily(
    Font(R.font.montserrat_regular, FontWeight.Normal),
    Font(R.font.montserrat_medium, FontWeight.Medium),
    Font(R.font.montserrat_semibold, FontWeight.SemiBold),
    Font(R.font.montserrat_bold, FontWeight.Bold),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = Montserrat, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = Montserrat, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = Montserrat, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(
            fontFamily = Montserrat,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            letterSpacing = (-0.6).sp,
        ),
        headlineMedium = base.headlineMedium.copy(fontFamily = Montserrat, fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = Montserrat, fontWeight = FontWeight.Medium),
        bodyMedium = base.bodyMedium.copy(fontFamily = Montserrat, fontWeight = FontWeight.Medium),
        bodySmall = base.bodySmall.copy(fontFamily = Montserrat, fontWeight = FontWeight.Medium),
        labelLarge = base.labelLarge.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.copy(fontFamily = Montserrat, fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun ReminderTheme(themePreference: ThemePreference, content: @Composable () -> Unit) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val view = LocalView.current
    SideEffect {
        val activity = view.context as? ComponentActivity ?: return@SideEffect
        val scrim = AndroidColor.TRANSPARENT
        activity.enableEdgeToEdge(
            statusBarStyle = if (darkTheme) SystemBarStyle.dark(scrim) else SystemBarStyle.light(scrim, scrim),
            navigationBarStyle = if (darkTheme) SystemBarStyle.dark(scrim) else SystemBarStyle.light(scrim, scrim),
        )
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}
