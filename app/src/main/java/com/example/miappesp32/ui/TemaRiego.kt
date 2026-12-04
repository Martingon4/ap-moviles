package com.example.miappesp32.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private val Claro = lightColorScheme(
    primary = Color(0xFF0755A1), onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E9FF), onPrimaryContainer = Color(0xFF10345D),
    secondary = Color(0xFF174F65), secondaryContainer = Color(0xFFD7EEF6),
    onSecondaryContainer = Color(0xFF173E50),
    tertiary = Color(0xFF176241), tertiaryContainer = Color(0xFFDDF3E7),
    onTertiaryContainer = Color(0xFF164932),
    background = Color(0xFFF3F7FD), onBackground = Color(0xFF14283F),
    surface = Color.White, onSurface = Color(0xFF14283F),
    surfaceVariant = Color(0xFFE9F1FC), onSurfaceVariant = Color(0xFF425A71),
    surfaceContainerLow = Color(0xFFF5F8FD), surfaceContainer = Color(0xFFEAF2FD),
    surfaceContainerHigh = Color(0xFFE6EFFB), surfaceContainerHighest = Color(0xFFDDEAF9),
    outline = Color(0xFF607991),
    outlineVariant = Color(0xFFCEDDEB),
)

private val Oscuro = darkColorScheme(
    primary = Color(0xFFAACBFF), onPrimary = Color(0xFF092D56),
    primaryContainer = Color(0xFF173E65), onPrimaryContainer = Color(0xFFDCEAFF),
    secondary = Color(0xFFA7D3E4), secondaryContainer = Color(0xFF224454),
    onSecondaryContainer = Color(0xFFCEEAF6),
    tertiary = Color(0xFF9BD6B4), tertiaryContainer = Color(0xFF1D4936),
    onTertiaryContainer = Color(0xFFC8F0D7),
    background = Color(0xFF101C2C), onBackground = Color(0xFFE1ECF9),
    surface = Color(0xFF18273A), onSurface = Color(0xFFE1ECF9),
    surfaceVariant = Color(0xFF263B50), onSurfaceVariant = Color(0xFFB9CDE2),
    surfaceContainerLow = Color(0xFF192B40), surfaceContainer = Color(0xFF243449),
    surfaceContainerHigh = Color(0xFF263C55), surfaceContainerHighest = Color(0xFF2C4560),
    outline = Color(0xFF8DA5BE),
    outlineVariant = Color(0xFF394F65),
)

@Composable
fun TemaRiego(contenido: @Composable () -> Unit) {
    val colores = if (isSystemInDarkTheme()) Oscuro else Claro
    MaterialTheme(
        colorScheme = colores,
        shapes = Shapes(medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(20.dp)),
        content = contenido
    )
}

@Composable
internal fun PanelRiego(titulo: String, contenido: @Composable () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            contenido()
        }
    }
}

@Composable
internal fun EtiquetaEstado(texto: String, activo: Boolean) {
    val colores = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = if (activo) colores.tertiaryContainer else colores.surfaceVariant,
        contentColor = if (activo) colores.onTertiaryContainer else colores.onSurfaceVariant
    ) {
        Text(texto, Modifier.padding(horizontal = 12.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun AvisoRiego(texto: String, error: Boolean = false) {
    val colores = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = if (error) colores.errorContainer else colores.secondaryContainer,
        contentColor = if (error) colores.onErrorContainer else colores.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Text(texto, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}
