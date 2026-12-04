package com.example.miappesp32.data

import okhttp3.ResponseBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

// Modelos con los mismos nombres que devuelve el backend (JSON en snake_case).
data class Usuario(val id: String, val nombre: String, val email: String)
data class AuthRespuesta(val token: String, val usuario: Usuario)
data class LoginPeticion(val email: String, val password: String)
data class RegistroPeticion(val nombre: String, val email: String, val password: String)

data class Dispositivo(
    val id: String,
    val user_id: String,
    val nombre: String,
    val ubicacion: String?,
    val umbral_humedad: Int,
    val riego_auto: Boolean,
    val online: Boolean,
    val bomba_encendida: Boolean,
    val last_seen: String?
)
data class NuevoDispositivo(val nombre: String, val ubicacion: String?, val umbral_humedad: Int, val riego_auto: Boolean)
data class CambioDispositivo(val umbral_humedad: Int?, val riego_auto: Boolean?)
data class BombaPeticion(val accion: String)

data class Medicion(val humedad: Double, val created_at: String)
data class ActualRespuesta(val medicion: Medicion?, val online: Boolean, val bomba_encendida: Boolean)
data class Estadisticas(
    val horas: Int,
    val total: Int,
    val minima: Double?,
    val maxima: Double?,
    val promedio: Double?
)
data class Alerta(
    val id: Long,
    val device_id: String,
    val tipo: String,
    val mensaje: String,
    val valor: Double?,
    val leida: Boolean,
    val created_at: String
)

// Todas las rutas van bajo BASE_URL (termina en /api/).
// Los parámetros opcionales se pasan siempre explícitos: Retrofit no aplica valores por defecto de Kotlin.
interface RiegoApi {
    @POST("auth/register")
    suspend fun registro(@Body cuerpo: RegistroPeticion): AuthRespuesta

    @POST("auth/login")
    suspend fun login(@Body cuerpo: LoginPeticion): AuthRespuesta

    @GET("devices")
    suspend fun dispositivos(): List<Dispositivo>

    @POST("devices")
    suspend fun crearDispositivo(@Body cuerpo: NuevoDispositivo): Dispositivo

    @GET("devices/{id}")
    suspend fun dispositivo(@Path("id") id: String): Dispositivo

    @PATCH("devices/{id}")
    suspend fun cambiarConfig(@Path("id") id: String, @Body cuerpo: CambioDispositivo): Dispositivo

    @POST("devices/{id}/bomba")
    suspend fun bomba(@Path("id") id: String, @Body cuerpo: BombaPeticion): Dispositivo

    @GET("mediciones/actual")
    suspend fun actual(@Query("deviceId") deviceId: String): ActualRespuesta

    @GET("mediciones")
    suspend fun historial(@Query("deviceId") deviceId: String, @Query("limit") limite: Int): List<Medicion>

    @GET("mediciones/estadisticas")
    suspend fun estadisticas(@Query("deviceId") deviceId: String, @Query("horas") horas: Int): Estadisticas

    @GET("mediciones/reporte.csv")
    suspend fun csv(@Query("deviceId") deviceId: String, @Query("horas") horas: Int): ResponseBody

    @GET("alertas")
    suspend fun alertas(@Query("deviceId") deviceId: String?, @Query("leida") leida: Boolean?): List<Alerta>

    @PATCH("alertas/{id}/leida")
    suspend fun marcarLeida(@Path("id") id: Long): Alerta
}
