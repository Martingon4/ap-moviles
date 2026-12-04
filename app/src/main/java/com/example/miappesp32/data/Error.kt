package com.example.miappesp32.data

import android.content.Context
import com.example.miappesp32.BuildConfig
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object Error {
    private var sesion: Sesion? = null

    fun iniciar(contexto: Context) {
        if (sesion == null) sesion = Sesion(contexto)
    }

    fun tieneSesion(): Boolean = sesion?.token != null
    fun guardarSesion(respuesta: AuthRespuesta) {
        sesion?.guardar(respuesta.token, respuesta.usuario.email)
    }
    fun correoGuardado(): String = sesion?.correo.orEmpty()
    fun cerrarSesion() { sesion?.token = null }

    // Agrega "Authorization: Bearer <token>" a cada petición si hay sesión.
    private val cliente = OkHttpClient.Builder()
        .addInterceptor { cadena ->
            val peticion = cadena.request()
            val token = sesion?.token
            val conToken = if (token != null) {
                peticion.newBuilder().header("Authorization", "Bearer $token").build()
            } else {
                peticion
            }
            cadena.proceed(conToken)
        }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val api: RiegoApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(RiegoApi::class.java)
    }
}

// Convierte un error en un texto para la pantalla.
fun mensajeDeError(e: Throwable): String = when (e) {
    is HttpException -> {
        val cuerpo = e.response()?.errorBody()?.string().orEmpty()
        Regex("\"error\":\"([^\"]+)\"").find(cuerpo)?.groupValues?.get(1)
            ?: "Error del servidor (${e.code()})"
    }
    is IOException -> "No hay conexión con el servidor. Revisa que el backend esté encendido."
    else -> e.message ?: "Error inesperado"
}
