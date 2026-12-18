package com.pizzeria.app.ui.pedidos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.MensajeAnimado
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.datos.logica.Precios
import com.pizzeria.datos.modelo.IngredientesExtra
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.modelo.Tamano
import com.pizzeria.datos.modelo.TipoPizza
import com.pizzeria.datos.repositorio.DatosPedido
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import com.pizzeria.utilidades.Formato
import com.pizzeria.utilidades.Validaciones

/**
 * Formulario de pedido: cliente, tipo de pizza, tamaño, ingredientes extra, cantidad y preferencias
 * de entrega. Valida en tiempo real y recalcula el total con cada cambio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PedidoFormScreen(
    pedidoId: Long,
    clienteInicial: Long,
    onAtras: () -> Unit,
    onNuevoCliente: () -> Unit,
    onGuardado: (Pedido) -> Unit,
    viewModel: PedidosViewModel = viewModel()
) {
    val clientes by viewModel.clientes.collectAsState()

    var clienteId by rememberSaveable { mutableStateOf(clienteInicial) }
    var tipo by rememberSaveable { mutableStateOf(TipoPizza.PEPPERONI) }
    var tamano by rememberSaveable { mutableStateOf(Tamano.MEDIANA) }
    var extras by rememberSaveable { mutableStateOf(listOf<String>()) }
    var cantidad by rememberSaveable { mutableStateOf(1) }
    var entrega by rememberSaveable { mutableStateOf(PreferenciaEntrega.DOMICILIO) }
    var direccion by rememberSaveable { mutableStateOf("") }
    var notas by rememberSaveable { mutableStateOf("") }
    var cargado by rememberSaveable { mutableStateOf(pedidoId == 0L) }
    var intento by rememberSaveable { mutableStateOf(false) }
    var menuClientes by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    // Al editar, se cargan una sola vez los datos del pedido existente.
    LaunchedEffect(pedidoId) {
        if (!cargado) {
            viewModel.cargarPedido(pedidoId)?.let { pedido ->
                clienteId = pedido.clienteId
                tipo = pedido.tipo
                tamano = pedido.tamano
                extras = pedido.extras
                cantidad = pedido.cantidad
                entrega = pedido.entrega
                direccion = pedido.direccion
                notas = pedido.notas.orEmpty()
            }
            cargado = true
        }
    }

    val guardado = viewModel.pedidoGuardado
    LaunchedEffect(guardado) {
        if (guardado != null) {
            viewModel.guardadoAtendido()
            onGuardado(guardado)
        }
    }

    val cliente = clientes.find { it.id == clienteId }
    // Al elegir un cliente, se propone su dirección habitual.
    LaunchedEffect(cliente?.id) {
        if (cliente != null && direccion.isBlank()) direccion = cliente.direccion
    }

    val direccionValida = entrega == PreferenciaEntrega.RETIRO || Validaciones.esDireccionValida(direccion)
    val total = Precios.total(tipo, tamano, extras.size, cantidad, entrega)
    val descuento = Precios.descuento(tipo, tamano, extras.size, cantidad)

    PantallaBase(
        titulo = if (pedidoId == 0L) "Nuevo pedido" else "Editar pedido",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            Box(modifier = Modifier.fillMaxWidth().weight(1f).imePadding(), contentAlignment = Alignment.TopCenter) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // ---------------- Cliente ----------------
                    TituloSeccion("Cliente")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(onClick = { menuClientes = true }, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Person, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(cliente?.nombre ?: "Seleccionar cliente")
                            }
                            DropdownMenu(expanded = menuClientes, onDismissRequest = { menuClientes = false }) {
                                clientes.forEach { opcion ->
                                    DropdownMenuItem(
                                        text = { Text("${opcion.nombre} · ${opcion.telefono}") },
                                        onClick = {
                                            if (opcion.id != clienteId) direccion = opcion.direccion
                                            clienteId = opcion.id
                                            menuClientes = false
                                        }
                                    )
                                }
                            }
                        }
                        TextButton(onClick = onNuevoCliente) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Text("Nuevo")
                        }
                    }
                    if (intento && cliente == null) {
                        Text("Selecciona un cliente", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    cliente?.preferencias?.takeIf { it.isNotBlank() }?.let { preferencias ->
                        Text(
                            "Preferencias del cliente: $preferencias",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // ---------------- Pizza ----------------
                    TituloSeccion("Tipo de pizza")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        TipoPizza.entries.forEach { opcion ->
                            FilterChip(
                                selected = tipo == opcion,
                                onClick = { tipo = opcion },
                                label = { Text("${opcion.etiqueta} ${Formato.clp(opcion.precioBase)}") }
                            )
                        }
                    }
                    Text(
                        "Incluye: ${tipo.ingredientes.joinToString()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TituloSeccion("Tamaño")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Tamano.entries.forEach { opcion ->
                            FilterChip(
                                selected = tamano == opcion,
                                onClick = { tamano = opcion },
                                label = { Text("${opcion.etiqueta} (${opcion.diametro})") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    TituloSeccion("Ingredientes extra (+${Formato.clp(Precios.PRECIO_INGREDIENTE_EXTRA)} c/u)")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                    ) {
                        IngredientesExtra.disponibles.forEach { ingrediente ->
                            val elegido = ingrediente in extras
                            FilterChip(
                                selected = elegido,
                                onClick = {
                                    extras = if (elegido) {
                                        extras - ingrediente
                                    } else if (extras.size < RepositorioPizzeria.MAXIMO_EXTRAS) {
                                        extras + ingrediente
                                    } else {
                                        extras
                                    }
                                },
                                label = { Text(ingrediente) }
                            )
                        }
                    }
                    Text(
                        "${extras.size} de ${RepositorioPizzeria.MAXIMO_EXTRAS} extras",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    TituloSeccion("Cantidad")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(onClick = { if (cantidad > 1) cantidad-- }, enabled = cantidad > 1, modifier = Modifier.size(48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("-") }
                        Text(
                            cantidad.toString(),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(56.dp)
                        )
                        OutlinedButton(onClick = { if (cantidad < Validaciones.RANGO_CANTIDAD.last) cantidad++ },
                            enabled = cantidad < Validaciones.RANGO_CANTIDAD.last, modifier = Modifier.size(48.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("+") }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "Más de ${Precios.PIZZAS_PARA_DESCUENTO} pizzas: ${Precios.PORCENTAJE_DESCUENTO}% de descuento",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // ---------------- Entrega ----------------
                    TituloSeccion("Preferencias de entrega")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        PreferenciaEntrega.entries.forEach { opcion ->
                            FilterChip(
                                selected = entrega == opcion,
                                onClick = { entrega = opcion },
                                label = {
                                    Text(if (opcion.costo > 0) "${opcion.etiqueta} (+${Formato.clp(opcion.costo)})" else opcion.etiqueta)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    // La dirección solo aparece para despacho a domicilio (con fundido).
                    AnimatedVisibility(
                        visible = entrega == PreferenciaEntrega.DOMICILIO,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        CampoValidado(
                            valor = direccion,
                            onCambio = { direccion = it },
                            etiqueta = "Dirección de entrega",
                            esValido = Validaciones.esDireccionValida(direccion),
                            mensajeError = "Incluye calle y número, ej: Los Aromos 245",
                            mostrarErrorSiVacio = intento,
                            icono = Icons.Default.LocationOn,
                            capitalizacion = KeyboardCapitalization.Sentences
                        )
                    }
                    CampoValidado(
                        valor = notas,
                        onCambio = { notas = it },
                        etiqueta = "Indicaciones (opcional)",
                        esValido = Validaciones.notasValidas(notas),
                        mensajeError = "Máximo ${Validaciones.LARGO_MAXIMO_NOTAS} caracteres",
                        ayuda = "Horario preferido, timbre, sin cebolla... (${notas.length}/${Validaciones.LARGO_MAXIMO_NOTAS})",
                        icono = Icons.Default.Edit,
                        capitalizacion = KeyboardCapitalization.Sentences,
                        lineas = 2
                    )

                    // ---------------- Total ----------------
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${cantidad} x ${tipo.etiqueta} ${tamano.etiqueta}: ${Formato.clp(Precios.subtotal(tipo, tamano, extras.size, cantidad))}")
                            if (descuento > 0) Text("Descuento: -${Formato.clp(descuento)}")
                            if (entrega.costo > 0) Text("Despacho: ${Formato.clp(entrega.costo)}")
                            Text("Total: ${Formato.clp(total)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    MensajeAnimado(viewModel.error)
                    Button(
                        onClick = {
                            intento = true
                            if (cliente != null && direccionValida && Validaciones.notasValidas(notas)) {
                                viewModel.guardar(
                                    pedidoId,
                                    DatosPedido(
                                        clienteId = cliente.id,
                                        tipo = tipo,
                                        tamano = tamano,
                                        extras = extras,
                                        cantidad = cantidad,
                                        entrega = entrega,
                                        direccion = if (entrega == PreferenciaEntrega.DOMICILIO) direccion else "",
                                        notas = notas
                                    )
                                )
                            }
                        },
                        enabled = !viewModel.cargando && cargado,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (pedidoId == 0L) "Registrar pedido" else "Guardar cambios")
                    }
                    if (intento && (cliente == null || !direccionValida)) {
                        Text(
                            "Revisa los campos marcados",
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
