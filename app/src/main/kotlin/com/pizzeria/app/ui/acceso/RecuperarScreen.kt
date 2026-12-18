package com.pizzeria.app.ui.acceso

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.pizzeria.app.ui.componentes.CampoContrasena
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.MensajeAnimado
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.utilidades.Validaciones

/**
 * Recuperación en tres pasos, con transición de fundido entre cada uno:
 * 1) correo -> se envía un código; 2) código + nueva contraseña; 3) confirmación.
 */
@Composable
fun RecuperarScreen(
    correoInicial: String,
    onTerminar: () -> Unit,
    viewModel: AccesoViewModel = viewModel()
) {
    var correo by rememberSaveable { mutableStateOf(correoInicial) }
    var codigo by rememberSaveable { mutableStateOf("") }
    var nueva by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    PantallaBase(titulo = "Recuperar contraseña", onAtras = onTerminar, snackbarHostState = snackbarHostState) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            Box(modifier = Modifier.fillMaxWidth().weight(1f).imePadding(), contentAlignment = Alignment.TopCenter) {
                AnimatedContent(
                    targetState = viewModel.pasoRecuperacion,
                    transitionSpec = { fadeIn(tween(400)) togetherWith fadeOut(tween(250)) },
                    label = "pasos-recuperacion"
                ) { paso ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp)
                    ) {
                        when (paso) {
                            1 -> {
                                Text("Paso 1 de 2", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text("Ingresa el correo de tu cuenta. Te enviaremos un código de 6 dígitos que vence en 5 minutos.")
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
                                MensajeAnimado(viewModel.error)
                                Button(
                                    onClick = { viewModel.solicitarCodigo(correo) },
                                    enabled = !viewModel.cargando,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                ) { Text("Enviar código") }
                            }
                            2 -> {
                                Text("Paso 2 de 2", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                Text("Escribe el código que recibiste para $correo y elige una contraseña nueva.")
                                viewModel.codigoDemostracion?.let { codigoVisible ->
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            "Las notificaciones están desactivadas. Código (modo demostración): $codigoVisible",
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                                CampoValidado(
                                    valor = codigo,
                                    onCambio = {
                                        codigo = it.filter { c -> c.isDigit() }.take(6)
                                        viewModel.limpiarError()
                                    },
                                    etiqueta = "Código de 6 dígitos",
                                    esValido = Validaciones.esCodigoRecuperacion(codigo),
                                    mensajeError = "El código tiene 6 dígitos",
                                    icono = Icons.Default.Lock,
                                    tipoTeclado = KeyboardType.Number
                                )
                                CampoContrasena(
                                    valor = nueva,
                                    onCambio = {
                                        nueva = it
                                        viewModel.limpiarError()
                                    },
                                    etiqueta = "Nueva contraseña",
                                    mensajeError = if (nueva.isNotEmpty() && !Validaciones.esContrasenaSegura(nueva)) {
                                        "Mínimo ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, con letras y números"
                                    } else null,
                                    ayuda = "Mínimo ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, con letras y números"
                                )
                                CampoContrasena(
                                    valor = confirmacion,
                                    onCambio = {
                                        confirmacion = it
                                        viewModel.limpiarError()
                                    },
                                    etiqueta = "Repite la contraseña",
                                    mensajeError = if (confirmacion.isNotEmpty() && confirmacion != nueva) "No coincide" else null
                                )
                                MensajeAnimado(viewModel.error)
                                Button(
                                    onClick = { viewModel.restablecer(correo, codigo, nueva, confirmacion) },
                                    enabled = !viewModel.cargando,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                ) { Text("Cambiar contraseña") }
                                TextButton(onClick = { viewModel.volverAPedirCodigo() }) { Text("Pedir un código nuevo") }
                            }
                            else -> {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(80.dp)
                                    )
                                    Text(
                                        "Contraseña actualizada",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("Ya puedes iniciar sesión con tu nueva contraseña.", textAlign = TextAlign.Center)
                                    Button(onClick = onTerminar, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                                        Text("Volver a iniciar sesión")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
