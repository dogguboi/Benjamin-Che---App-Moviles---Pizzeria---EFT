package com.pizzeria.app.ui.clientes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.MensajeAnimado
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import com.pizzeria.utilidades.Validaciones
import kotlinx.coroutines.flow.first

/** Preferencias frecuentes que se agregan con un toque. */
private val PREFERENCIAS_SUGERIDAS = listOf(
    "Masa delgada", "Masa gruesa", "Sin cebolla", "Extra queso", "Vegetariano", "Retira en el local", "Paga con tarjeta"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClienteFormScreen(
    clienteId: Long,
    onAtras: () -> Unit,
    onGuardado: (Cliente) -> Unit,
    viewModel: ClientesViewModel = viewModel()
) {
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var preferencias by rememberSaveable { mutableStateOf("") }
    var registradoEn by rememberSaveable { mutableStateOf(0L) }
    var cargado by rememberSaveable { mutableStateOf(clienteId == 0L) }
    var intento by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    // Al editar, se cargan una sola vez los datos actuales del cliente.
    LaunchedEffect(clienteId) {
        if (!cargado) {
            viewModel.cliente(clienteId).first { it != null }?.let { cliente ->
                nombre = cliente.nombre
                telefono = cliente.telefono
                correo = cliente.correo
                direccion = cliente.direccion
                preferencias = cliente.preferencias
                registradoEn = cliente.registradoEn
            }
            cargado = true
        }
    }

    val guardado = viewModel.clienteGuardado
    LaunchedEffect(guardado) {
        if (guardado != null) {
            viewModel.guardadoAtendido()
            onGuardado(guardado)
        }
    }

    val telefonoFormateado = Validaciones.formatearTelefono(telefono)
    val maximo = RepositorioPizzeria.LARGO_MAXIMO_PREFERENCIAS

    PantallaBase(
        titulo = if (clienteId == 0L) "Nuevo cliente" else "Editar cliente",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            Box(modifier = Modifier.fillMaxWidth().weight(1f).imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    TituloSeccion("Datos de contacto")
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

                    TituloSeccion("Preferencias de compra")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        PREFERENCIAS_SUGERIDAS.forEach { sugerencia ->
                            AssistChip(
                                onClick = {
                                    if (!preferencias.contains(sugerencia, ignoreCase = true)) {
                                        preferencias = listOf(preferencias.trim(), sugerencia)
                                            .filter { it.isNotEmpty() }
                                            .joinToString(", ")
                                            .take(maximo)
                                    }
                                },
                                label = { Text(sugerencia) }
                            )
                        }
                    }
                    CampoValidado(preferencias, { preferencias = it }, "Preferencias", preferencias.length <= maximo,
                        "Máximo $maximo caracteres", ayuda = "${preferencias.length}/$maximo",
                        icono = Icons.Default.Favorite, capitalizacion = KeyboardCapitalization.Sentences, lineas = 3)

                    MensajeAnimado(viewModel.error)
                    Button(
                        onClick = {
                            intento = true
                            viewModel.guardar(
                                Cliente(
                                    id = clienteId,
                                    nombre = nombre,
                                    telefono = telefono,
                                    correo = correo,
                                    direccion = direccion,
                                    preferencias = preferencias,
                                    registradoEn = registradoEn
                                )
                            )
                        },
                        enabled = !viewModel.cargando && cargado,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (clienteId == 0L) "Registrar cliente" else "Guardar cambios")
                    }
                    Text(
                        "Los datos se validan mientras escribes. Al guardar, el teléfono queda con formato +56 9 XXXX XXXX.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
