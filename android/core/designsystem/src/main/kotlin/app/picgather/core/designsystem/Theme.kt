package app.picgather.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 간격 토큰. 화면 코드에서 dp 값을 직접 쓰지 않고 이 토큰을 쓴다. */
data class PgSpacing(val xs: Dp = 4.dp, val sm: Dp = 8.dp, val md: Dp = 16.dp, val lg: Dp = 24.dp, val xl: Dp = 32.dp)

private val LocalPgSpacing = staticCompositionLocalOf { PgSpacing() }

private val Brand = Color(0xFF2F6FED)
private val BrandDark = Color(0xFF9DB8FF)

private val LightColors = lightColorScheme(primary = Brand)
private val DarkColors = darkColorScheme(primary = BrandDark)

object PgTheme {
    val spacing: PgSpacing
        @Composable get() = LocalPgSpacing.current
}

@Composable
fun PicGatherTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPgSpacing provides PgSpacing()) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
