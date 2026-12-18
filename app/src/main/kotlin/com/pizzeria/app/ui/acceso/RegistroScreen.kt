package com.pizzeria.app.ui.acceso

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.CampoContrasena
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.MensajeAnimado
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.utilidades.Validaciones

/** Registro de cliente con validación en tiempo real. */
@Composable
fun RegistroScreen(
    onAtras: () -> Unit,
    onRegistrado: () -> Unit,
    viewModel: AccesoViewModel = viewModel()
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var preferencias by rememberSaveable { mutableStateOf("") }
    var contrasena by rememberSaveable { mutableStateOf("") }
    var confirmacion by rememberSaveable { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    LaunchedEffect(viewModel.usuarioIngresado) {
        if (viewModel.usuarioIngresado != null) onRegistrado()
    }

    val telefonoFormateado = Validaciones.formatearTelefono(telefono)

    PantallaBase(titulo = "Crear cuenta de cliente", onAtras = onAtras, snackbarHostState = snackbarHostState) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            Box(modifier = Modifier.fillMaxWidth().weight(1f).imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    TituloSeccion("Tus datos")
                    CampoValidado(nombre, { nombre = it }, "Nombre", Validaciones.esNombreValido(nombre),
                        "Usa solo letras (mínimo 2)", mostrarErrorSiVacio = intento, icono = Icons.Default.Person,
                        capitalizacion = KeyboardCapitalization.Words)
                    CampoValidado(telefono, { telefono = it }, "Teléfono móvil", telefonoFormateado != null,
                        "Usa un móvil chileno, ej: 9 1234 5678", mostrarErrorSiVacio = intento,
                        ayuda = telefonoFormateado?.let { "Se guardará como $it" } ?: "Ejemplo: 9 1234 5678",
                        icono = Icons.Default.Phone, tipoTeclado = KeyboardType.Phone)
                    CampoValidado(correo, { correo = it }, "Correo", Validaciones.esCorreoValido(correo),
                        "Formato inválido. Ejemplo: nombre@dominio.com", mostrarErrorSiVacio = intento,
                        icono = Icons.Default.Email, tipoTeclado = KeyboardType.Email)
                    CampoValidado(direccion, { direccion = it }, "Dirección", Validaciones.esDireccionValida(direccion),
                        "Incluye calle y número", mostrarErrorSiVacio = intento, icono = Icons.Default.LocationOn,
                        capitalizacion = KeyboardCapitalization.Sentences)
                    CampoValidado(preferencias, { preferencias = it }, "Preferencias de compra (opcional)",
                        preferencias.length <= 200, "Máximo 200 caracteres",
                        ayuda = "Ejemplo: masa delgada, sin cebolla", icono = Icons.Default.Favorite,
                        capitalizacion = KeyboardCapitalization.Sentences, lineas = 2)

                    TituloSeccion("Contraseña")
                    CampoContrasena(
                        valor = contrasena,
                        onCambio = { contrasena = it },
                        etiqueta = "Contraseña",
                        mensajeError = if ((contrasena.isNotEmpty() || intento) && !Validaciones.esContrasenaSegura(contrasena)) {
                            "Mínimo ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, con letras y números"
                        } else null,
                        ayuda = "Mínimo ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, con letras y números"
                    )
                    CampoContrasena(
                        valor = confirmacion,
                        onCambio = { confirmacion = it },
                        etiqueta = "Repite la contraseña",
                        mensajeError = if (confirmacion.isNotEmpty() && confirmacion != contrasena) "No coincide" else null
                    )
                    MensajeAnimado(viewModel.error)
                    Button(
                        onClick = {
                            intento = true
                            viewModel.registrarCuenta(
                                Cliente(
                                    nombre = nombre,
                                    telefono = telefono,
                                    correo = correo,
                                    direccion = direccion,
                                    preferencias = preferencias
                                ),
                                contrasena,
                                confirmacion
                            )
                        },
                        enabled = !viewModel.cargando,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) { Text("Crear cuenta") }
                }
            }
        }
    }
}
