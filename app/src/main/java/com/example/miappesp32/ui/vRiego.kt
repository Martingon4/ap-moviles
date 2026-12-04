package com.example.miappesp32.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.miappesp32.data.ActualRespuesta
import com.example.miappesp32.data.Alerta
import com.example.miappesp32.data.BombaPeticion
import com.example.miappesp32.data.CambioDispositivo
import com.example.miappesp32.data.Dispositivo
import com.example.miappesp32.data.Estadisticas
import com.example.miappesp32.data.LoginPeticion
import com.example.miappesp32.data.Medicion
import com.example.miappesp32.data.NuevoDispositivo
import com.example.miappesp32.data.RegistroPeticion
import com.example.miappesp32.data.Error
import com.example.miappesp32.data.mensajeDeError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

// Todo lo que muestra la pantalla de un dispositivo.
data class DatosDetalle(
    val dispositivo: Dispositivo,
    val actual: ActualRespuesta,
    val historial: List<Medicion>,
    val estadisticas: Estadisticas,
    val alertas: List<Alerta>
)

// Un solo ViewModel compartido por todas las pantallas: estado y llamadas al backend.
class vRiego(aplicacion: Application) : AndroidViewModel(aplicacion) {

    var sesionActiva by mutableStateOf(Error.tieneSesion())
        private set
    var cargando by mutableStateOf(false)
        private set
    var mensaje by mutableStateOf<String?>(null)
        private set
    var dispositivos by mutableStateOf<List<Dispositivo>>(emptyList())
        private set
    var alertas by mutableStateOf<List<Alerta>>(emptyList())
        private set
    var detalle by mutableStateOf<DatosDetalle?>(null)
        private set
    var comandoBomba by mutableStateOf<Boolean?>(null)
        private set
    var avisoBomba by mutableStateOf<String?>(null)
        private set
    val correoGuardado: String get() = Error.correoGuardado()

    fun limpiarMensaje() {
        mensaje = null
    }

    fun login(email: String, password: String, alEntrar: () -> Unit) = lanzar {
        val respuesta = Error.api.login(LoginPeticion(email.trim(), password))
        Error.guardarSesion(respuesta)
        sesionActiva = true
        alEntrar()
    }

    fun registro(nombre: String, email: String, password: String, alEntrar: () -> Unit) = lanzar {
        val respuesta = Error.api.registro(RegistroPeticion(nombre.trim(), email.trim(), password))
        Error.guardarSesion(respuesta)
        sesionActiva = true
        alEntrar()
    }

    fun cerrarSesion() {
        Error.cerrarSesion()
        sesionActiva = false
        dispositivos = emptyList()
        alertas = emptyList()
        detalle = null
        avisoBomba = null
    }

    fun cargarDispositivos() = lanzar {
        dispositivos = Error.api.dispositivos()
    }

    fun crearDispositivo(nombre: String, ubicacion: String, umbral: Int, riegoAuto: Boolean, alGuardar: () -> Unit) = lanzar {
        val nuevo = NuevoDispositivo(nombre.trim(), ubicacion.trim().ifEmpty { null }, umbral, riegoAuto)
        val creado = Error.api.crearDispositivo(nuevo)
        dispositivos = dispositivos.filterNot { it.id == creado.id } + creado
        alGuardar()
    }

    // silencioso = true para recargas automáticas, sin mostrar el indicador de carga.
    suspend fun cargarDetalle(id: String) {
        if (cargando || !sesionActiva) return
        ejecutar(silencioso = detalle?.dispositivo?.id == id) {
            actualizarDetalle(id)
        }
    }

    fun guardarConfig(id: String, umbral: Int, riegoAuto: Boolean) = lanzar {
        Error.api.cambiarConfig(id, CambioDispositivo(umbral, riegoAuto))
        mensaje = "Configuración guardada"
        actualizarDetalle(id)
    }

    fun limpiarAvisoBomba() {
        avisoBomba = null
    }

    fun bomba(id: String, encender: Boolean) = lanzar {
        val anterior = detalle?.takeIf { it.dispositivo.id == id } ?: return@lanzar
        comandoBomba = encender
        avisoBomba = null
        try {
            val dispositivo = Error.api.bomba(id, BombaPeticion(if (encender) "ON" else "OFF"))
            detalle = anterior.copy(dispositivo = dispositivo)
            repeat(10) {
                delay(900)
                val actual = Error.api.actual(id)
                detalle?.takeIf { it.dispositivo.id == id }?.let { detalle = it.copy(actual = actual) }
                if (!actual.online) {
                    avisoBomba = "El dispositivo perdió la conexión. Comprueba el estado de la bomba."
                    return@lanzar
                }
                val fecha = actual.medicion?.created_at
                if (fecha != null && fecha != anterior.actual.medicion?.created_at && actual.bomba_encendida == encender) {
                    avisoBomba = if (encender) "La placa confirmó el encendido" else "La placa confirmó el apagado"
                    return@lanzar
                }
            }
            avisoBomba = "La placa aún no confirma la orden. Comprueba el estado de la bomba."
        } finally {
            comandoBomba = null
        }
    }

    // Si deviceId es null, recarga la lista general de alertas; si no, el detalle del dispositivo.
    fun marcarLeida(alertaId: Long, deviceId: String?) = lanzar {
        Error.api.marcarLeida(alertaId)
        if (deviceId != null) {
            actualizarDetalle(deviceId)
        } else {
            alertas = Error.api.alertas(null, null)
        }
    }

    fun cargarAlertas() = lanzar {
        alertas = Error.api.alertas(null, null)
    }

    // Descarga el CSV de 24 h y entrega el texto. Leer el cuerpo se hace fuera del hilo principal.
    fun exportarCsv(id: String, alListo: (String) -> Unit) = lanzar {
        val cuerpo = Error.api.csv(id, 24)
        val texto = withContext(Dispatchers.IO) { cuerpo.string() }
        alListo(texto)
    }

    private suspend fun actualizarDetalle(id: String) {
        val dispositivo = Error.api.dispositivo(id)
        val actual = Error.api.actual(id)
        val anterior = detalle?.takeIf { it.dispositivo.id == id }
        val resumen = DatosDetalle(
            dispositivo = dispositivo,
            actual = actual,
            historial = anterior?.historial.orEmpty(),
            estadisticas = anterior?.estadisticas ?: Estadisticas(24, 0, null, null, null),
            alertas = anterior?.alertas.orEmpty()
        )
        detalle = resumen

        val historial = Error.api.historial(id, 100)
        val estadisticas = Error.api.estadisticas(id, 24)
        val alertas = Error.api.alertas(id, null)
        if (detalle == resumen) {
            detalle = resumen.copy(historial = historial, estadisticas = estadisticas, alertas = alertas)
        }
    }

    private fun lanzar(bloque: suspend () -> Unit) {
        viewModelScope.launch { ejecutar(silencioso = false, bloque = bloque) }
    }

    private suspend fun ejecutar(silencioso: Boolean, bloque: suspend () -> Unit) {
        if (!silencioso) cargando = true
        mensaje = null
        try {
            bloque()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            // Token vencido o inválido: se cierra la sesión y la navegación vuelve al login.
            if (e.code() == 401) {
                cerrarSesion()
            }
            mensaje = mensajeDeError(e)
        } catch (e: Exception) {
            mensaje = mensajeDeError(e)
        } finally {
            if (!silencioso) cargando = false
        }
    }
}
