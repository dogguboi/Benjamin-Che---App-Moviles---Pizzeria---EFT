package com.pizzeria.app.ui.pedidos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.AparicionGradual
import com.pizzeria.app.ui.componentes.ChipEstado
import com.pizzeria.app.ui.componentes.DialogoConfirmacion
import com.pizzeria.app.ui.componentes.FilaDato
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.utilidades.Formato
import kotlinx.coroutines.delay

/** Detalle de un pedido con su seguimiento en tiempo real y el historial de lo que le ha ocurrido. */
@Composable
fun PedidoDetalleScreen(
    pedidoId: Long,
    enlace: String?,
    esPersonal: Boolean,
    clientePermitido: Long?,
    onAtras: () -> Unit,
    onEditar: () -> Unit,
    onVerCliente: (Long) -> Unit,
    onCompartir: (Pedido) -> Unit,
    viewModel: PedidosViewModel = viewModel()
) {
    val pedido by remember(pedidoId) { viewModel.pedido(pedidoId) }.collectAsState(initial = null)
    val historial by remember(pedidoId) { viewModel.historialDe(pedidoId) }.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf(false) }
    // Breve espera antes de decir "no encontrado", mientras se leen los datos (por ejemplo, al abrir un enlace).
    var buscando by remember { mutableStateOf(true) }
    LaunchedEffect(pedidoId) {
        delay(1_000)
        buscando = false
    }
    MostrarMensajes(viewModel, snackbarHostState)

    LaunchedEffect(viewModel.pedidoEliminado) {
        if (viewModel.pedidoEliminado) onAtras()
    }

    val actual = pedido
    // Un cliente solo puede ver sus propios pedidos.
    val autorizado = actual != null && (esPersonal || actual.clienteId == clientePermitido)

    if (confirmarEliminar && actual != null) {
        DialogoConfirmacion(
            titulo = "Eliminar ${actual.codigo}",
            texto = "Se eliminará este pedido. Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                confirmarEliminar = false
                viewModel.eliminar(actual)
            },
            onCancelar = { confirmarEliminar = false }
        )
    }

    PantallaBase(
        titulo = actual?.let { "Pedido ${it.codigo}" } ?: "Pedido",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState,
        acciones = {
            if (actual != null && autorizado) {
                IconButton(onClick = { onCompartir(actual) }) { Icon(Icons.Default.Share, contentDescription = "Compartir") }
            }
            if (actual != null && esPersonal && actual.estado.puedeEliminarse) {
                IconButton(onClick = { confirmarEliminar = true }) { Icon(Icons.Default.Delete, contentDescription = "Eliminar") }
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    when {
                        actual == null && buscando -> Box(modifier = Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        actual == null -> SinAcceso("No encontramos este pedido. Puede que haya sido eliminado.")
                        !autorizado -> SinAcceso("No tienes acceso a este pedido.")
                        else -> AparicionGradual {
                            ContenidoDetalle(
                                pedido = actual,
                                historial = historial,
                                enlace = enlace,
                                esPersonal = esPersonal,
                                ocupado = viewModel.cargando,
                                onAvanzar = { viewModel.avanzar(actual) },
                                onCancelar = { viewModel.cancelar(actual) },
                                onEditar = onEditar,
                                onVerCliente = { onVerCliente(actual.clienteId) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContenidoDetalle(
    pedido: Pedido,
    historial: List<Actividad>,
    enlace: String?,
    esPersonal: Boolean,
    ocupado: Boolean,
    onAvanzar: () -> Unit,
    onCancelar: () -> Unit,
    onEditar: () -> Unit,
    onVerCliente: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(pedido.nombreCliente, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(pedido.descripcionEstado(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ChipEstado(pedido.estado)
        }
        ProgresoEntrega(pedido)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilaDato("Pizza", "${pedido.tipo.etiqueta} · ${pedido.tamano.etiqueta} (${pedido.tamano.diametro})")
                FilaDato("Cantidad", pedido.cantidad.toString())
                FilaDato("Ingredientes", pedido.ingredientes().joinToString())
                FilaDato("Entrega", pedido.entrega.etiqueta)
                if (pedido.entrega == PreferenciaEntrega.DOMICILIO) FilaDato("Dirección", pedido.direccion)
                pedido.notas?.let { FilaDato("Indicaciones", it) }
                pedido.repartidor?.let { FilaDato("Repartidor", "${it.nombre} (${it.vehiculo})") }
                FilaDato("Precio unitario", Formato.clp(pedido.precioUnitario))
                if (pedido.descuento > 0) FilaDato("Descuento", "-${Formato.clp(pedido.descuento)}")
                if (pedido.costoEntrega > 0) FilaDato("Despacho", Formato.clp(pedido.costoEntrega))
                FilaDato("Total", Formato.clp(pedido.total))
                FilaDato("Creado", Formato.fechaHora(pedido.creadoEn))
            }
        }

        if (esPersonal) {
            val accion = textoAccionPrincipal(pedido)
            if (accion != null) {
                Button(onClick = onAvanzar, enabled = !ocupado, modifier = Modifier.fillMaxWidth()) { Text(accion) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (pedido.estado.puedeEditarse) {
                    OutlinedButton(onClick = onEditar, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Edit, contentDescription = null)
                        Text(" Editar")
                    }
                }
                if (pedido.estado.puedeCancelarse) {
                    OutlinedButton(
                        onClick = onCancelar,
                        enabled = !ocupado,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) { Text("Cancelar pedido") }
                }
            }
            TextButton(onClick = onVerCliente) { Text("Ver ficha del cliente") }
        }

        TituloSeccion("Historial del pedido")
        if (historial.isEmpty()) {
            Text("Sin registros", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        historial.forEach { actividad ->
            Column {
                Text(actividad.descripcion, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${actividad.tipo.etiqueta} · ${actividad.autor} · ${Formato.fechaHora(actividad.fecha)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (enlace != null) {
            Text(
                "Abierto desde el enlace: $enlace",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SinAcceso(mensaje: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
    ) {
        Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(64.dp))
        Text(mensaje, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
    }
}
