package com.pizzeria.app.ui.pedidos

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.componentes.ExportadorPedidos
import com.pizzeria.app.ui.componentes.BarraBusqueda
import com.pizzeria.app.ui.componentes.DialogoConfirmacion
import com.pizzeria.app.ui.componentes.EstadoVacio
import com.pizzeria.app.ui.componentes.FiltrosChips
import com.pizzeria.app.ui.componentes.MenuOrden
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.datos.logica.OrdenPedidos
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import kotlinx.coroutines.launch

/**
 * Listado de pedidos con búsqueda, categorías por estado (con conteo), filtro por tipo de entrega
 * y ordenamiento. Los cambios de estado, altas y bajas se animan con fundidos.
 */
@Composable
fun PedidosScreen(
    pedidoResaltado: Long,
    onAtras: () -> Unit,
    onNuevoPedido: () -> Unit,
    onAbrir: (Pedido) -> Unit,
    onEditar: (Pedido) -> Unit,
    onCompartir: (Pedido) -> Unit,
    onCorreo: (Pedido) -> Unit,
    onEnlace: (Pedido) -> Unit,
    onExportar: (ExportadorPedidos.Exportacion) -> Unit,
    viewModel: PedidosViewModel = viewModel()
) {
    val pedidos by viewModel.pedidosFiltrados.collectAsState()
    val filtro by viewModel.filtro.collectAsState()
    val conteo by viewModel.conteoPorEstado.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val alcance = rememberCoroutineScope()
    var mostrarFiltros by rememberSaveable { mutableStateOf(false) }
    var pedidoAEliminar by remember { mutableStateOf<Pedido?>(null) }
    MostrarMensajes(viewModel, snackbarHostState)

    pedidoAEliminar?.let { pedido ->
        DialogoConfirmacion(
            titulo = "Eliminar ${pedido.codigo}",
            texto = "Se eliminará el pedido de ${pedido.nombreCliente}. Esta acción no se puede deshacer.",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                viewModel.eliminar(pedido)
                pedidoAEliminar = null
            },
            onCancelar = { pedidoAEliminar = null }
        )
    }

    PantallaBase(
        titulo = "Pedidos",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState,
        acciones = {
            IconButton(onClick = { mostrarFiltros = !mostrarFiltros }) {
                Icon(Icons.Default.Search, contentDescription = "Buscar y filtrar")
            }
            IconButton(onClick = { alcance.launch { onExportar(viewModel.exportar()) } }) {
                Icon(Icons.Default.Share, contentDescription = "Exportar pedidos")
            }
        },
        botonFlotante = {
            ExtendedFloatingActionButton(
                onClick = onNuevoPedido,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Nuevo pedido") }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)

            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Panel de búsqueda: aparece y desaparece con un fundido.
                AnimatedVisibility(
                    visible = mostrarFiltros,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BarraBusqueda(
                            texto = filtro.texto,
                            onCambio = { viewModel.cambiarFiltro(filtro.copy(texto = it)) },
                            sugerencia = "Buscar por cliente, código o pizza"
                        )
                        FiltrosChips(
                            opciones = PreferenciaEntrega.entries,
                            seleccionado = filtro.entrega,
                            etiqueta = { it.etiqueta },
                            onSeleccion = { viewModel.cambiarFiltro(filtro.copy(entrega = it)) },
                            textoTodos = "Cualquier entrega"
                        )
                    }
                }
                // Categorías por estado, con la cantidad de pedidos de cada una.
                FiltrosChips(
                    opciones = EstadoPedido.entries,
                    seleccionado = filtro.estado,
                    etiqueta = { it.etiqueta },
                    onSeleccion = { viewModel.cambiarFiltro(filtro.copy(estado = it)) },
                    conteo = { conteo[it] ?: 0 }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (pedidos.size == 1) "1 pedido" else "${pedidos.size} pedidos",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    MenuOrden(
                        opciones = OrdenPedidos.entries,
                        actual = filtro.orden,
                        etiqueta = { it.etiqueta },
                        onSeleccion = { viewModel.cambiarFiltro(filtro.copy(orden = it)) }
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
                if (pedidos.isEmpty()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EstadoVacio(Icons.Default.ShoppingCart, "No hay pedidos que coincidan con los filtros.")
                        TextButton(onClick = { viewModel.cambiarFiltro(com.pizzeria.datos.logica.FiltroPedidos()) }) {
                            Text("Quitar filtros")
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(pedidos, key = { it.id }) { pedido ->
                            TarjetaPedido(
                                pedido = pedido,
                                onAbrir = { onAbrir(pedido) },
                                resaltado = pedido.id == pedidoResaltado,
                                // animateItem: los pedidos aparecen, desaparecen y se reordenan con fundidos.
                                modifier = Modifier.animateItem(),
                                acciones = AccionesPedido(
                                    onAvanzar = { viewModel.avanzar(pedido) },
                                    onCancelar = { viewModel.cancelar(pedido) },
                                    onEditar = { onEditar(pedido) },
                                    onEliminar = { pedidoAEliminar = pedido },
                                    onCompartir = { onCompartir(pedido) },
                                    onCorreo = { onCorreo(pedido) },
                                    onEnlace = { onEnlace(pedido) },
                                    ocupado = viewModel.cargando
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
