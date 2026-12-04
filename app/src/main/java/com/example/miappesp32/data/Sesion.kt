package com.example.miappesp32.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

// Guarda el token JWT cifrado en el teléfono (API de security-crypto 1.0.0).
class Sesion(contexto: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        "sesion_segura",
        MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC),
        contexto,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var token: String?
        get() = prefs.getString("token", null)
        set(valor) { prefs.edit().putString("token", valor).apply() }

    val correo: String
        get() = prefs.getString("correo", "").orEmpty()

    fun guardar(token: String, correo: String) {
        prefs.edit().putString("token", token).putString("correo", correo).apply()
    }
}
