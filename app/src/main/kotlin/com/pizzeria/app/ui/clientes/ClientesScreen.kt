package com.pizzeria.app.ui.clientes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.BarraBusqueda
import com.pizzeria.app.ui.componentes.EstadoVacio
import com.pizzeria.app.ui.componentes.MenuOrden
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.datos.logica.OrdenClientes
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.Pedido

/** Listado de clientes con búsqueda (nombre, correo o teléfono), filtro y orden. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientesScreen(
    onAtras: () -> Unit,
    onNuevo: () -> Unit,
    onAbrir: (Cliente) -> Unit,
    onLlamar: (Cliente) -> Unit,
    viewModel: ClientesViewModel = viewModel()
) {
    val clientes by viewModel.clientesFiltrados.collectAsState()
    val pedidos by viewModel.pedidos.collectAsState()
    val filtro by viewModel.filtro.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    PantallaBase(
        titulo = "Clientes",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState,
        botonFlotante = {
            ExtendedFloatingActionButton(
                onClick = onNuevo,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nuevo cliente") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BarraBusqueda(
                    texto = filtro.texto,
                    onCambio = { viewModel.cambiarFiltro(filtro.copy(texto = it)) },
                    sugerencia = "Buscar por nombre, correo o teléfono"
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FilterChip(
                        selected = filtro.soloConPedidosActivos,
                        onClick = { viewModel.cambiarFiltro(filtro.copy(soloConPedidosActivos = !filtro.soloConPedidosActivos)) },
                        label = { Text("Con pedidos activos") }
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    MenuOrden(
                        opciones = OrdenClientes.entries,
                        actual = filtro.orden,
                        etiqueta = { it.etiqueta },
                        onSeleccion = { viewModel.cambiarFiltro(filtro.copy(orden = it)) }
                    )
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
                if (clientes.isEmpty()) {
                    EstadoVacio(Icons.Default.Person, "No hay clientes que coincidan con la búsqueda.")
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(clientes, key = { it.id }) { cliente ->
                            TarjetaCliente(
                                cliente = cliente,
                                pedidos = pedidos.filter { it.clienteId == cliente.id },
                                onAbrir = { onAbrir(cliente) },
                                onLlamar = { onLlamar(cliente) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarjetaCliente(
    cliente: Cliente,
    pedidos: List<Pedido>,
    onAbrir: () -> Unit,
    onLlamar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activos = pedidos.count { it.estado.activo }
    Card(onClick = onAbrir, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(cliente.nombre.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(cliente.nombre, fontWeight = FontWeight.Bold)
                Text(cliente.telefono, style = MaterialTheme.typography.bodyMedium)
                Text(cliente.direccion, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${pedidos.size} pedidos" + if (activos > 0) " · $activos activos" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (activos > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onLlamar) {
                Icon(Icons.Default.Call, contentDescription = "Llamar a ${cliente.nombre}")
            }
        }
    }
}
