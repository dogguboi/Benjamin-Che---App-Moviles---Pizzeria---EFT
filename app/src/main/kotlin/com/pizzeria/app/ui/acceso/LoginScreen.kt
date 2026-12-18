package com.pizzeria.app.ui.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.AparicionGradual
import com.pizzeria.app.ui.componentes.CampoContrasena
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.LogoPizzeria
import com.pizzeria.app.ui.componentes.MensajeAnimado
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.datos.modelo.Usuario
import com.pizzeria.utilidades.Validaciones

/** Inicio de sesión del personal autorizado y de los clientes. */
@Composable
fun LoginScreen(
    onIngreso: (Usuario) -> Unit,
    onRecuperar: (String) -> Unit,
    onRegistrarse: () -> Unit,
    viewModel: AccesoViewModel = viewModel()
) {
    var correo by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    val usuario = viewModel.usuarioIngresado
    LaunchedEffect(usuario) {
        if (usuario != null) onIngreso(usuario)
    }

    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).imePadding(),
            contentAlignment = Alignment.Center
        ) {
            AparicionGradual(duracionMs = 900) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(24.dp)
                ) {
                    LogoPizzeria(tamano = 112.dp)
                    Text(
                        "Pittzeria: La mejor pizza de Illapel",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        "Ingresa con tu cuenta de personal autorizado o de cliente",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CampoValidado(
                                valor = correo,
                                onCambio = {
                                    correo = it
                                    viewModel.limpiarError()
                                },
                                etiqueta = "Correo",
                                esValido = Validaciones.esCorreoValido(correo),
                                mensajeError = "Formato inválido. Ejemplo: nombre@dominio.com",
                                icono = Icons.Default.Email,
                                tipoTeclado = KeyboardType.Email
                            )
                            CampoContrasena(
                                valor = contrasena,
                                onCambio = {
                                    contrasena = it
                                    viewModel.limpiarError()
                                },
                                etiqueta = "Contraseña"
                            )
                            // Error de credenciales: aparece y desaparece con un fundido.
                            MensajeAnimado(viewModel.error)
                            Button(
                                onClick = { viewModel.iniciarSesion(correo, contrasena) },
                                enabled = !viewModel.cargando,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                            ) {
                                if (viewModel.cargando) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text("Iniciar sesión")
                                }
                            }
                            TextButton(onClick = { onRecuperar(correo) }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                                Text("¿Olvidaste tu contraseña?")
                            }
                        }
                    }

                    HorizontalDivider()
                    Text("¿Eres cliente y no tienes cuenta?", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(onClick = onRegistrarse, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text("Crear cuenta de cliente")
                    }
                }
            }
        }
    }
}
