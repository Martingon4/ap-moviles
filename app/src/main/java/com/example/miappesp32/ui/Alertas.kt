package com.example.miappesp32.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.miappesp32.data.Alerta
import java.text.DateFormat
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

// RF08 (notificaciones): lista de alertas de todos los dispositivos.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Alertas(vm: vRiego, alVolver: () -> Unit) {
    LaunchedEffect(Unit) {
        vm.limpiarMensaje()
        vm.cargarAlertas()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Alertas", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = { TextButton(onClick = { vm.cargarAlertas() }, enabled = !vm.cargando) { Text("Actualizar") } },
                navigationIcon = { TextButton(onClick = alVolver) { Text("Atrás") } }
            )
        }
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.padding(relleno).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            vm.mensaje?.let { error -> item { AvisoRiego(error, error = true) } }
            if (vm.alertas.isEmpty() && vm.mensaje == null) {
                item {
                    if (vm.cargando) CircularProgressIndicator()
                    else PanelRiego("Sin alertas") { Text("Aquí aparecerán los avisos de tus dispositivos.") }
                }
            } else if (vm.alertas.isNotEmpty()) {
                item {
                    val pendientes = vm.alertas.count { !it.leida }
                    EtiquetaEstado(if (pendientes == 1) "1 sin leer" else "$pendientes sin leer", pendientes > 0)
                }
            }
            items(vm.alertas, key = { it.id }) { alerta ->
                TarjetaAlerta(alerta, habilitada = !vm.cargando) { vm.marcarLeida(alerta.id, null) }
            }
        }
    }
}

@Composable
internal fun TarjetaAlerta(alerta: Alerta, habilitada: Boolean, alLeer: () -> Unit) {
    PanelRiego(if (alerta.tipo == "HUMEDAD_BAJA") "Humedad baja" else "Aviso del dispositivo") {
        EtiquetaEstado(if (alerta.leida) "Leída" else "Sin leer", !alerta.leida)
        Text(alerta.mensaje)
        Text(formatoFechaRiego(alerta.created_at), style = MaterialTheme.typography.labelMedium)
        if (!alerta.leida) TextButton(onClick = alLeer, enabled = habilitada) { Text("Marcar como leída") }
    }
}

internal fun formatoFechaRiego(fecha: String): String {
    val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
    return try {
        val instante = iso.parse(fecha.take(19))
        if (instante == null) fecha else DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(instante)
    } catch (_: ParseException) {
        fecha.take(16).replace('T', ' ')
    }
}
