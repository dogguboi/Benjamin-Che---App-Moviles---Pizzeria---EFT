package com.pizzeria.app.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.AparicionGradual
import com.pizzeria.app.ui.componentes.DialogoConfirmacion
import com.pizzeria.app.ui.componentes.EstadoVacio
import com.pizzeria.app.ui.componentes.FilaDato
import com.pizzeria.app.ui.componentes.Indicador
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.ui.pedidos.TarjetaPedido
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.utilidades.Formato
import kotlinx.coroutines.delay

/** Ficha del cliente: datos, preferencias, estadísticas, historial de pedidos y de actividades. */
@Composable
fun ClienteDetalleScreen(
    clienteId: Long,
    onAtras: () -> Unit,
    onEditar: () -> Unit,
    onNuevoPedido: () -> Unit,
    onAbrirPedido: (Pedido) -> Unit,
    onLlamar: (Cliente) -> Unit,
    onCorreo: (Cliente) -> Unit,
    viewModel: ClientesViewModel = viewModel()
) {
    val cliente by remember(clienteId) { viewModel.cliente(clienteId) }.collectAsState(initial = null)
    val pedidos by remember(clienteId) { viewModel.pedidosDe(clienteId) }.collectAsState(initial = emptyList())
    val actividad by remember(clienteId) { viewModel.actividadDe(clienteId) }.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    var confirmarEliminar by remember { mutableStateOf(false) }
    var buscando by remember { mutableStateOf(true) }
    MostrarMensajes(viewModel, snackbarHostState)

    LaunchedEffect(clienteId) {
        delay(1_000)
        buscando = false
    }
    LaunchedEffect(viewModel.clienteEliminado) {
        if (viewModel.clienteEliminado) onAtras()
    }

    val actual = cliente
    if (confirmarEliminar && actual != null) {
        DialogoConfirmacion(
            titulo = "Eliminar a ${actual.nombre}",
            texto = "Se eliminarán sus datos, su cuenta y su historial de pedidos. No se puede eliminar si tiene pedidos activos.",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                confirmarEliminar = false
                viewModel.eliminar(actual)
            },
            onCancelar = { confirmarEliminar = false }
        )
    }

    PantallaBase(
        titulo = actual?.nombre ?: "Cliente",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState,
        acciones = {
            if (actual != null) {
                IconButton(onClick = onEditar) { Icon(Icons.Default.Edit, contentDescription = "Editar") }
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
                        .widthIn(max = 760.dp)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    if (actual == null) {
                        if (!buscando) EstadoVacio(Icons.Default.Person, "Este cliente ya no existe.")
                    } else {
                        AparicionGradual {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Card(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilaDato("Teléfono", actual.telefono)
                                        FilaDato("Correo", actual.correo)
                                        FilaDato("Dirección", actual.direccion)
                                        FilaDato("Preferencias", actual.preferencias.ifBlank { "Sin preferencias registradas" })
                                        FilaDato("Cliente desde", Formato.fechaHora(actual.registradoEn))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Indicador(pedidos.size.toString(), "Pedidos", Modifier.weight(1f))
                                    Indicador(pedidos.count { it.estado.activo }.toString(), "Activos", Modifier.weight(1f))
                                    Indicador(
                                        Formato.clp(pedidos.filter { it.estado == EstadoPedido.ENTREGADO }.sumOf { it.total }),
                                        "Total comprado",
                                        Modifier.weight(1.4f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Button(onClick = onNuevoPedido, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Text(" Pedido")
                                    }
                                    OutlinedButton(onClick = { onLlamar(actual) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Call, contentDescription = null)
                                        Text(" Llamar")
                                    }
                                    OutlinedButton(onClick = { onCorreo(actual) }, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.Email, contentDescription = null)
                                        Text(" Correo")
                                    }
                                }

                                TituloSeccion("Historial de pedidos")
                                if (pedidos.isEmpty()) {
                                    Text("Aún no tiene pedidos", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                pedidos.forEach { pedido ->
                                    TarjetaPedido(pedido = pedido, onAbrir = { onAbrirPedido(pedido) })
                                }

                                TituloSeccion("Actividad registrada")
                                if (actividad.isEmpty()) {
                                    Text("Sin registros", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                actividad.take(15).forEach { registro ->
                                    Column {
                                        Text(registro.descripcion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                        Text(
                                            "${registro.tipo.etiqueta} · ${registro.autor} · ${Formato.fechaHora(registro.fecha)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
