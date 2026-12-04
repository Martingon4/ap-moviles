package com.example.miappesp32.ui

import android.util.Patterns
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

private val caracteresPassword = Regex("[\\p{L}\\p{N}\\p{P}\\p{S}]+")
private val mayuscula = Regex("\\p{Lu}")
private val numero = Regex("\\p{Nd}")
private val simbolo = Regex("[\\p{P}\\p{S}]")

// RF01: registro e inicio de sesión.
@Composable
fun Login(vm: vRiego, alEntrar: () -> Unit) {
    var registrando by rememberSaveable { mutableStateOf(false) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf(vm.correoGuardado) }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    var mostrarErrores by rememberSaveable { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var mostrarPassword by remember { mutableStateOf(false) }
    val foco = LocalFocusManager.current
    val focoNombre = remember { FocusRequester() }
    val focoCorreo = remember { FocusRequester() }
    val focoConfirmacion = remember { FocusRequester() }
    val focoPassword = remember { FocusRequester() }

    LaunchedEffect(Unit) { vm.limpiarMensaje() }

    val emailValido = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()
    val confirmacionValida = email.trim().equals(confirmacion.trim(), ignoreCase = true)
    val longitud = Character.codePointCount(password, 0, password.length)
    val nombreValido = nombre.trim().length in 2..60
    val tieneMayuscula = mayuscula.containsMatchIn(password)
    val tieneNumero = numero.containsMatchIn(password)
    val tieneSimbolo = simbolo.containsMatchIn(password)
    val caracteresValidos = caracteresPassword.matches(password)
    val dentroDelLimite = password.toByteArray(Charsets.UTF_8).size <= 72
    val passwordValido = longitud >= 6 && dentroDelLimite && tieneMayuscula && tieneNumero && tieneSimbolo && caracteresValidos
    val errorNombre = mostrarErrores && !nombreValido
    val errorCorreo = mostrarErrores && !emailValido
    val errorConfirmacion = mostrarErrores && !confirmacionValida
    val errorPassword = mostrarErrores && if (registrando) !passwordValido else password.isEmpty()

    fun enviar() {
        if (vm.cargando) return
        mostrarErrores = true
        vm.limpiarMensaje()
        when {
            registrando && !nombreValido -> focoNombre.requestFocus()
            !emailValido -> focoCorreo.requestFocus()
            registrando && !confirmacionValida -> focoConfirmacion.requestFocus()
            password.isEmpty() || (registrando && !passwordValido) -> focoPassword.requestFocus()
            else -> {
                foco.clearFocus()
                if (registrando) vm.registro(nombre, email, password, alEntrar)
                else vm.login(email, password, alEntrar)
            }
        }
    }

    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 460.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val colorGota = MaterialTheme.colorScheme.onPrimary
                    Canvas(Modifier.size(32.dp)) {
                        val gota = Path().apply {
                            moveTo(size.width * .5f, 0f)
                            cubicTo(size.width * .63f, size.height * .20f, size.width * .91f, size.height * .48f, size.width * .91f, size.height * .65f)
                            cubicTo(size.width * .91f, size.height, size.width * .09f, size.height * 1.16f, size.width * .09f, size.height * .65f)
                            cubicTo(size.width * .09f, size.height * .48f, size.width * .37f, size.height * .20f, size.width * .5f, 0f)
                            close()
                        }
                        drawPath(gota, colorGota)
                    }
                    Text("Riego ESP32", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                    Text("Monitorea la humedad y controla el riego", style = MaterialTheme.typography.bodyLarge)
                }
            }

            PanelRiego(if (registrando) "Crea tu cuenta" else "Inicia sesión") {
                if (registrando) {
                    OutlinedTextField(
                        value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") },
                        singleLine = true, isError = errorNombre, modifier = Modifier.fillMaxWidth().focusRequester(focoNombre),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focoCorreo.requestFocus() }),
                        supportingText = if (errorNombre) ({ Text("Escribe de 2 a 60 caracteres") }) else null
                    )
                }
                OutlinedTextField(
                    value = email, onValueChange = { email = it }, label = { Text("Correo electrónico") },
                    singleLine = true, isError = errorCorreo, modifier = Modifier.fillMaxWidth().focusRequester(focoCorreo),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = {
                        if (registrando) focoConfirmacion.requestFocus() else focoPassword.requestFocus()
                    }),
                    supportingText = if (errorCorreo) ({ Text("Escribe un correo válido") }) else null
                )
                if (registrando) {
                    OutlinedTextField(
                        value = confirmacion, onValueChange = { confirmacion = it }, label = { Text("Confirma el correo") },
                        singleLine = true, isError = errorConfirmacion, modifier = Modifier.fillMaxWidth().focusRequester(focoConfirmacion),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                        keyboardActions = KeyboardActions(onNext = { focoPassword.requestFocus() }),
                        supportingText = if (errorConfirmacion) ({ Text("Los correos deben coincidir") }) else null
                    )
                }
                OutlinedTextField(
                    value = password, onValueChange = { password = it }, label = { Text("Contraseña") },
                    singleLine = true, isError = errorPassword, modifier = Modifier.fillMaxWidth().focusRequester(focoPassword),
                    visualTransformation = if (mostrarPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { enviar() }),
                    trailingIcon = {
                        BotonVisibilidadPassword(mostrarPassword) { mostrarPassword = !mostrarPassword }
                    },
                    supportingText = if (registrando || errorPassword) ({
                        Text(if (registrando) "$longitud caracteres · mínimo 6" else "Escribe tu contraseña")
                    }) else null
                )
                if (registrando) {
                    ValidezPassword("Al menos 6 caracteres", longitud >= 6)
                    ValidezPassword("Una mayúscula", tieneMayuscula)
                    ValidezPassword("Un número", tieneNumero)
                    ValidezPassword("Un símbolo, como ! o @", tieneSimbolo)
                    if (password.isNotEmpty() && !caracteresValidos) {
                        AvisoRiego("Quita los espacios o caracteres invisibles de la contraseña.", error = true)
                    }
                    if (!dentroDelLimite) {
                        AvisoRiego("La contraseña es demasiado larga (máximo 72 bytes).", error = true)
                    }
                }
                vm.mensaje?.let { AvisoRiego(it, error = true) }
                Button(
                    onClick = { enviar() },
                    enabled = !vm.cargando,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(when {
                        vm.cargando -> "Un momento…"
                        registrando -> "Crear cuenta"
                        else -> "Iniciar sesión"
                    })
                }
                TextButton(
                    onClick = {
                        registrando = !registrando
                        mostrarErrores = false
                        password = ""
                        mostrarPassword = false
                        vm.limpiarMensaje()
                    },
                    enabled = !vm.cargando,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) { Text(if (registrando) "Ya tengo cuenta" else "Crear cuenta nueva") }
            }
        }
    }
}

@Composable
private fun ValidezPassword(requisito: String, cumplido: Boolean) {
    Text(
        text = if (cumplido) "✓ $requisito" else "○ $requisito",
        style = MaterialTheme.typography.bodySmall,
        color = if (cumplido) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BotonVisibilidadPassword(visible: Boolean, alTocar: () -> Unit) {
    val descripcion = if (visible) "Ocultar contraseña" else "Mostrar contraseña"
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    IconButton(onClick = alTocar, modifier = Modifier.semantics { contentDescription = descripcion }) {
        Canvas(Modifier.size(24.dp)) {
            val x = size.width
            val y = size.height
            val grosor = 1.8.dp.toPx()
            val ojo = Path().apply {
                moveTo(x * .08f, y * .5f)
                quadraticTo(x * .5f, y * .03f, x * .92f, y * .5f)
                quadraticTo(x * .5f, y * .97f, x * .08f, y * .5f)
                close()
            }
            drawPath(ojo, color, style = Stroke(width = grosor))
            drawCircle(color, radius = x * .12f, style = Stroke(width = grosor))
            if (visible) drawLine(color, Offset(x * .15f, y * .15f), Offset(x * .85f, y * .85f), grosor, StrokeCap.Round)
        }
    }
}
