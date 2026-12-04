package com.example.miappesp32

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.miappesp32.data.Error
import com.example.miappesp32.ui.Alertas
import com.example.miappesp32.ui.Detalle
import com.example.miappesp32.ui.Dispositivos
import com.example.miappesp32.ui.Login
import com.example.miappesp32.ui.vRiego
import com.example.miappesp32.ui.TemaRiego

private const val RUTA_DETALLE = "detalle"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Error.iniciar(applicationContext)

        setContent {
            TemaRiego {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val nav = rememberNavController()
                    val vm: vRiego = viewModel()

                    // Si el token vence o se cierra sesión, se vuelve al login.
                    LaunchedEffect(vm.sesionActiva) {
                        if (!vm.sesionActiva && nav.currentDestination?.route != "login") {
                            nav.navigate("login") { popUpTo(nav.graph.id) { inclusive = true } }
                        }
                    }

                    NavHost(
                        navController = nav,
                        startDestination = if (vm.sesionActiva) "dispositivos" else "login"
                    ) {
                        composable("login") {
                            Login(vm, alEntrar = {
                                nav.navigate("dispositivos") { popUpTo("login") { inclusive = true } }
                            })
                        }
                        composable("dispositivos") {
                            Dispositivos(
                                vm = vm,
                                alAbrir = { id -> nav.navigate("$RUTA_DETALLE/$id") },
                                alVerAlertas = { nav.navigate("alertas") },
                                alSalir = {
                                    vm.cerrarSesion()
                                    nav.navigate("login") { popUpTo(nav.graph.id) { inclusive = true } }
                                }
                            )
                        }
                        composable(
                            "$RUTA_DETALLE/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entrada ->
                            Detalle(
                                vm = vm,
                                id = entrada.arguments?.getString("id").orEmpty(),
                                alVolver = { nav.popBackStack() }
                            )
                        }
                        composable("alertas") {
                            Alertas(vm, alVolver = { nav.popBackStack() })
                        }
                    }
                }
            }
        }
    }
}   
