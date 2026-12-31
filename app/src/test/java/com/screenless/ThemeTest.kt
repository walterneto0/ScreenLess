package com.screenless

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** Todo texto precisa de contraste mínimo de 4,5:1, no claro e no escuro. */
class ThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun check(c: ColorScheme) = listOf(
        c.onPrimary to c.primary, c.onSecondary to c.secondary, c.onTertiary to c.tertiary, c.onError to c.error,
        c.onPrimaryContainer to c.primaryContainer, c.onSecondaryContainer to c.secondaryContainer,
        c.onTertiaryContainer to c.tertiaryContainer, c.onErrorContainer to c.errorContainer,
        c.onSurface to c.surface, c.onSurfaceVariant to c.surface, c.onSurface to c.surfaceContainerHigh,
        c.secondary to c.surface, c.secondary to c.surfaceContainerHigh, c.tertiary to c.surface, c.error to c.surface
    ).forEachIndexed { i, (text, back) -> assertTrue("par $i", contrast(text, back) >= 4.5f) }

    @Test fun claro() = check(LightColors)
    @Test fun escuro() = check(DarkColors)
}
