package com.example.evaluacion2.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Material Design 3: esquema de colores propio para modo claro y oscuro
private val LightColorScheme = lightColorScheme(
    primary = AzulMarino,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = AzulMarino,
    secondary = VerdeAzulado,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDEFEA),
    onSecondaryContainer = Color(0xFF00382F),
    tertiary = Ambar,
    onTertiary = Color(0xFF3A1F00),
    background = FondoClaro,
    surface = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = AzulMarinoClaro,
    onPrimary = Color(0xFF00213F),
    primaryContainer = AzulMarino,
    onPrimaryContainer = Color(0xFFD3E4FF),
    secondary = VerdeAzuladoClaro,
    onSecondary = Color(0xFF00382F),
    secondaryContainer = Color(0xFF00504A),
    onSecondaryContainer = Color(0xFFCDEFEA),
    tertiary = AmbarClaro,
    onTertiary = Color(0xFF3A1F00),
    background = FondoOscuro,
    surface = SuperficieOscura
)

@Composable
fun Evaluacion2Theme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Sin "dynamic color": la app siempre usa los colores de la marca, no los del fondo de pantalla
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}
