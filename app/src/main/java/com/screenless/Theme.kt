package com.screenless

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Cores da marca. Os verdes claros só preenchem, com texto escuro por cima: sobre branco são ilegíveis. */
object Brand {
    val Green = Color(0xFF0EC926)
    val Lime = Color(0xFF72C90E)
    val Orange = Color(0xFFC9360E)
    val Crimson = Color(0xFFC90E40)
    val DeepGreen = Color(0xFF2F7438)
    val Ink = Color(0xFF111411)
}

/** secondary: textos clicáveis. tertiary: o que precisa de atenção. error: bloqueio e remoção. */
val LightColors = lightColorScheme(
    primary = Brand.Green, onPrimary = Brand.Ink,
    primaryContainer = Color(0xFFD9F5DC), onPrimaryContainer = Brand.Ink, inversePrimary = Brand.Lime,
    secondary = Brand.DeepGreen, onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EEE4), onSecondaryContainer = Brand.Ink,
    tertiary = Brand.Orange, onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFBE4DD), onTertiaryContainer = Brand.Ink,
    error = Brand.Crimson, onError = Color.White,
    errorContainer = Color(0xFFFADDE5), onErrorContainer = Brand.Ink,
    background = Color.White, onBackground = Brand.Ink, surface = Color.White, onSurface = Brand.Ink,
    surfaceVariant = Color(0xFFECEFEC), onSurfaceVariant = Color(0xFF5C635C), surfaceTint = Brand.Green,
    surfaceDim = Color(0xFFDDE1DD), surfaceBright = Color.White, surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF7F9F7), surfaceContainer = Color(0xFFF2F5F2),
    surfaceContainerHigh = Color(0xFFF7F9F7), surfaceContainerHighest = Color(0xFFE7EBE7),
    inverseSurface = Brand.Ink, inverseOnSurface = Color.White,
    outline = Color(0xFF7A827A), outlineVariant = Color(0xFFD5DAD5)
)

/** No escuro, laranja e carmim ficam mais claros para continuar legíveis. */
val DarkColors = darkColorScheme(
    primary = Brand.Green, onPrimary = Brand.Ink,
    primaryContainer = Brand.DeepGreen, onPrimaryContainer = Color.White, inversePrimary = Brand.DeepGreen,
    secondary = Brand.Green, onSecondary = Brand.Ink,
    secondaryContainer = Color(0xFF263528), onSecondaryContainer = Color(0xFFECEFEC),
    tertiary = Color(0xFFFF8A65), onTertiary = Brand.Ink,
    tertiaryContainer = Color(0xFF5A2415), onTertiaryContainer = Color(0xFFECEFEC),
    error = Color(0xFFFF8FA3), onError = Brand.Ink,
    errorContainer = Color(0xFF5C1428), onErrorContainer = Color(0xFFECEFEC),
    background = Brand.Ink, onBackground = Color(0xFFECEFEC), surface = Brand.Ink, onSurface = Color(0xFFECEFEC),
    surfaceVariant = Color(0xFF262B26), onSurfaceVariant = Color(0xFFA9B1A9), surfaceTint = Brand.Green,
    surfaceDim = Brand.Ink, surfaceBright = Color(0xFF353B35), surfaceContainerLowest = Color(0xFF0C0F0C),
    surfaceContainerLow = Color(0xFF171B17), surfaceContainer = Color(0xFF1B1F1B),
    surfaceContainerHigh = Color(0xFF222722), surfaceContainerHighest = Color(0xFF2B312B),
    inverseSurface = Color(0xFFECEFEC), inverseOnSurface = Brand.Ink,
    outline = Color(0xFF899189), outlineVariant = Color(0xFF3A413A)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
    }
}

/** Botão de texto na cor legível da marca; o padrão do Material usaria o verde claro. */
@Composable
fun LinkButton(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) = TextButton(
    onClick = onClick,
    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.secondary),
    content = content
)
