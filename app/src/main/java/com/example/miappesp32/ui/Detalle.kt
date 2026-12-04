package com.example.miappesp32.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

// RF05, RF06, RF07, RF08, RF09 y RF10 en una sola pantalla.
// Se recarga cada 5 segundos mientras la pantalla está abierta.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Detalle(vm: vRiego, id: String, alVolver: () -> Unit) {
    val contexto = LocalContext.current
    val det = vm.detalle?.takeIf { it.dispositivo.id == id }

    val configuracion = det?.dispositivo
    var umbralTexto by remember(id, configuracion?.umbral_humedad) {
        mutableStateOf(configuracion?.umbral_humedad?.toString().orEmpty())
    }
    var riegoAuto by remember(id, configuracion?.riego_auto) { mutableStateOf(configuracion?.riego_auto ?: false) }

    LaunchedEffect(id) {
        vm.limpiarMensaje()
        vm.limpiarAvisoBomba()
        while (true) {
            vm.cargarDetalle(id)
            delay(5_000)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(det?.dispositivo?.nombre ?: "Dispositivo", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { TextButton(onClick = alVolver) { Text("Atrás") } }
            )
        }
    ) { relleno ->
        if (det == null) {
            Box(Modifier.padding(relleno).fillMaxSize(), contentAlignment = Alignment.Center) {
                val error = vm.mensaje
                if (error != null) Box(Modifier.padding(16.dp)) { AvisoRiego(error, error = true) }
                else CircularProgressIndicator()
            }
            return@Scaffold
        }

        val dispositivo = det.dispositivo
        val estadisticas = det.estadisticas

        LazyColumn(
            modifier = Modifier.padding(relleno).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            vm.mensaje?.let { error ->
                item { AvisoRiego(error, error = error != "Configuración guardada") }
            }

            // Estado actual: RF10
            item {
                val lectura = det.actual.medicion
                Surface(
                    modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Humedad actual", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                            EtiquetaEstado(if (det.actual.online) "En línea" else "Desconectado", det.actual.online)
                        }
                        Text(
                            lectura?.let { "%.1f %%".format(it.humedad) } ?: "Sin lecturas",
                            style = if (lectura != null) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (lectura != null) {
                            LinearProgressIndicator(progress = { (lectura.humedad / 100).toFloat().coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            Text("Última lectura · ${formatoFechaRiego(lectura.created_at)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Control manual: RF09
            item {
                PanelRiego("Control de la bomba") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EtiquetaEstado(if (det.actual.bomba_encendida) "Encendida" else "Apagada", det.actual.bomba_encendida)
                        EtiquetaEstado(if (dispositivo.riego_auto) "Modo automático" else "Modo manual", dispositivo.riego_auto)
                    }
                    if (dispositivo.riego_auto) Text("Apagar también pausa el riego automático.", style = MaterialTheme.typography.bodyMedium)
                    if (!det.actual.online) Text("Los controles se habilitan cuando la ESP32 está en línea.", style = MaterialTheme.typography.bodyMedium)
                    vm.comandoBomba?.let { AvisoRiego(if (it) "Esperando confirmación de encendido…" else "Esperando confirmación de apagado…") }
                    vm.avisoBomba?.let { AvisoRiego(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { vm.bomba(id, true) },
                            enabled = det.actual.online && !vm.cargando && !det.actual.bomba_encendida,
                            modifier = Modifier.weight(1f)
                        ) { Text("Encender") }
                        OutlinedButton(
                            onClick = { vm.bomba(id, false) },
                            enabled = det.actual.online && !vm.cargando,
                            modifier = Modifier.weight(1f)
                        ) { Text("Apagar") }
                    }
                }
            }

            // Gráfica: RF06
            item {
                PanelRiego("Historial de humedad") {
                    if (det.historial.size < 2) Text("La gráfica aparecerá cuando se guarden al menos dos lecturas.")
                    else Grafic(det.historial.map { it.humedad }.reversed())
                }
            }

            // Estadísticas: RF06
            item {
                PanelRiego("Últimas 24 horas") {
                    if (estadisticas.total == 0) {
                        Text("Sin lecturas en este periodo")
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IndicadorHumedad("Mínima", estadisticas.minima, Modifier.weight(1f))
                            IndicadorHumedad("Promedio", estadisticas.promedio, Modifier.weight(1f))
                            IndicadorHumedad("Máxima", estadisticas.maxima, Modifier.weight(1f))
                        }
                        Text("${estadisticas.total} lecturas registradas", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // Configuración: RF07
            item {
                PanelRiego("Configuración de riego") {
                        val umbral = umbralTexto.toIntOrNull()?.takeIf { it in 0..100 }
                        OutlinedTextField(
                            value = umbralTexto,
                            onValueChange = { umbralTexto = it },
                            label = { Text("Umbral de humedad (%)") },
                            isError = umbral == null,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Riego automático", modifier = Modifier.weight(1f))
                            Switch(checked = riegoAuto, onCheckedChange = { riegoAuto = it })
                        }
                        Button(
                            onClick = { umbral?.let { vm.guardarConfig(id, it, riegoAuto) } },
                            enabled = !vm.cargando && umbral != null && (umbral != dispositivo.umbral_humedad || riegoAuto != dispositivo.riego_auto),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Guardar configuración") }
                }
            }

            item {
                PanelRiego("Identificador de la ESP32") {
                    SelectionContainer { Text(dispositivo.id, style = MaterialTheme.typography.bodySmall) }
                }
            }

            // Alertas: RF08
            item { Text("Alertas", style = MaterialTheme.typography.titleMedium) }
            if (det.alertas.isEmpty()) {
                item { Text("Sin alertas para este dispositivo") }
            }
            items(det.alertas, key = { it.id }) { alerta ->
                TarjetaAlerta(alerta, habilitada = !vm.cargando) { vm.marcarLeida(alerta.id, id) }
            }

            // Funcionalidad adicional: reporte CSV
            item {
                OutlinedButton(
                    onClick = { vm.exportarCsv(id) { texto -> compartirCsv(contexto, dispositivo.nombre, texto) } },
                    enabled = !vm.cargando,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Exportar CSV (24 h)") }
            }
        }
    }
}

@Composable
private fun IndicadorHumedad(nombre: String, valor: Double?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(nombre, style = MaterialTheme.typography.labelMedium)
        Text(valor?.let { "%.0f %%".format(it) } ?: "—", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}

// Abre el selector de apps para enviar el CSV como texto (correo, Drive, etc.).
private fun compartirCsv(contexto: Context, nombre: String, texto: String) {
    val intento = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_SUBJECT, "Reporte de humedad: $nombre")
        putExtra(Intent.EXTRA_TEXT, texto)
    }
    contexto.startActivity(Intent.createChooser(intento, "Exportar reporte"))
}
