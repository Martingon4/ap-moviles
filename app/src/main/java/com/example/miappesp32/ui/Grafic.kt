package com.example.miappesp32.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Gráfica de línea simple de 0 a 100 %, dibujada con Canvas (sin librerías externas).
// valores: de la lectura más antigua a la más nueva.
@Composable
fun Grafic(valores: List<Double>) {
    if (valores.size < 2) return
    val colorLinea = MaterialTheme.colorScheme.primary
    val colorEje = MaterialTheme.colorScheme.outlineVariant

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.height(144.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("100 %", "50 %", "0 %").forEach { Text(it, style = MaterialTheme.typography.labelSmall) }
        }
        Canvas(Modifier.weight(1f).height(144.dp).semantics { contentDescription = "Gráfica del historial de humedad" }) {
        val paso = size.width / (valores.size - 1)
        val margen = 5.dp.toPx()
        fun y(valor: Double) = size.height - margen -
            (valor.coerceIn(0.0, 100.0) / 100.0 * (size.height - 2 * margen)).toFloat()

        // Líneas guía en 0, 50 y 100 %
        listOf(0.0, 50.0, 100.0).forEach { guia ->
            drawLine(colorEje, Offset(0f, y(guia)), Offset(size.width, y(guia)), strokeWidth = 1f)
        }

        val linea = Path().apply {
            valores.forEachIndexed { i, valor ->
                val x = i * paso
                if (i == 0) moveTo(x, y(valor)) else lineTo(x, y(valor))
            }
        }
        val area = Path().apply {
            addPath(linea)
            lineTo(size.width, size.height - margen)
            lineTo(0f, size.height - margen)
            close()
        }
        drawPath(area, Brush.verticalGradient(listOf(colorLinea.copy(alpha = .28f), colorLinea.copy(alpha = .04f))))
        drawPath(linea, colorLinea, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Lecturas anteriores", style = MaterialTheme.typography.labelSmall)
        Text("Más reciente", style = MaterialTheme.typography.labelSmall)
    }
}
