package com.example.miappesp32.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

// RF02 y RF10: lista de dispositivos con su estado de conexión.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Dispositivos(
    vm: vRiego,
    alAbrir: (String) -> Unit,
    alVerAlertas: () -> Unit,
    alSalir: () -> Unit
) {
    var mostrarNuevo by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        vm.limpiarMensaje()
        vm.cargarDispositivos()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Riego ESP32", fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                actions = {
                    TextButton(onClick = alVerAlertas) { Text("Alertas") }
                    TextButton(onClick = alSalir) { Text("Salir") }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { mostrarNuevo = true }) { Text("+") }
        }
    ) { relleno ->
        LazyColumn(
            modifier = Modifier.padding(relleno).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                val total = vm.dispositivos.size
                val conectados = vm.dispositivos.count { it.online }
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Mis dispositivos", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (vm.cargando && total == 0) "Buscando dispositivos…"
                            else "$conectados de $total en línea",
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
                TextButton(onClick = { vm.cargarDispositivos() }, enabled = !vm.cargando) { Text("Actualizar lista") }
            }
            vm.mensaje?.let { error -> item { AvisoRiego(error, error = true) } }
            if (!vm.cargando && vm.mensaje == null && vm.dispositivos.isEmpty()) {
                item { PanelRiego("Aún no hay dispositivos") { Text("Pulsa + para registrar tu ESP32.") } }
            }
            items(vm.dispositivos, key = { it.id }) { dispositivo ->
                Card(onClick = { alAbrir(dispositivo.id) }, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(dispositivo.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                                dispositivo.ubicacion?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                            }
                            EtiquetaEstado(if (dispositivo.online) "En línea" else "Desconectado", dispositivo.online)
                        }
                        Text(if (dispositivo.bomba_encendida) "Bomba encendida" else "Bomba apagada", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (mostrarNuevo) {
        NuevoDispositivoDialogo(
            guardando = vm.cargando,
            mensaje = vm.mensaje,
            alCerrar = { mostrarNuevo = false; vm.limpiarMensaje() },
            alGuardar = { nombre, ubicacion, umbral, riegoAuto ->
                vm.crearDispositivo(nombre, ubicacion, umbral, riegoAuto) { mostrarNuevo = false }
            }
        )
    }
}

@Composable
private fun NuevoDispositivoDialogo(
    guardando: Boolean,
    mensaje: String?,
    alCerrar: () -> Unit,
    alGuardar: (String, String, Int, Boolean) -> Unit
) {
    var nombre by remember { mutableStateOf("") }
    var ubicacion by remember { mutableStateOf("") }
    var umbral by remember { mutableStateOf("30") }
    var riegoAuto by remember { mutableStateOf(false) }
    val umbralValido = umbral.toIntOrNull()?.let { it in 0..100 } == true

    AlertDialog(
        onDismissRequest = alCerrar,
        title = { Text("Nuevo dispositivo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                mensaje?.let { AvisoRiego(it, error = true) }
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ubicacion,
                    onValueChange = { ubicacion = it },
                    label = { Text("Ubicación (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = umbral,
                    onValueChange = { umbral = it },
                    label = { Text("Umbral de humedad (%)") },
                    isError = !umbralValido,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Riego automático", modifier = Modifier.weight(1f))
                    Switch(checked = riegoAuto, onCheckedChange = { riegoAuto = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { alGuardar(nombre, ubicacion, umbral.toIntOrNull() ?: -1, riegoAuto) },
                // Desactivado mientras se guarda, para no crear duplicados con varios toques.
                enabled = nombre.trim().length in 2..60 && umbralValido && !guardando
            ) { Text(if (guardando) "Guardando..." else "Guardar") }
        },
        dismissButton = { TextButton(onClick = alCerrar) { Text("Cancelar") } }
    )
}
