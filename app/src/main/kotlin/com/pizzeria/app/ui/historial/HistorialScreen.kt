package com.pizzeria.app.ui.historial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.BarraBusqueda
import com.pizzeria.app.ui.componentes.EstadoVacio
import com.pizzeria.app.ui.componentes.FiltrosChips
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.datos.logica.PeriodoActividad
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.CategoriaActividad
import com.pizzeria.utilidades.Formato

/** Registro detallado de todo lo que ocurre en la app: pedidos, entregas, clientes, sesiones y promociones. */
@Composable
fun HistorialScreen(
    onAtras: () -> Unit,
    onAbrir: (Actividad) -> Unit,
    viewModel: HistorialViewModel = viewModel()
) {
    val actividades by viewModel.actividades.collectAsState()
    val filtro by viewModel.filtro.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    PantallaBase(titulo = "Historial de actividades", onAtras = onAtras, snackbarHostState = snackbarHostState) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BarraBusqueda(
                    texto = filtro.texto,
                    onCambio = { viewModel.cambiarFiltro(filtro.copy(texto = it)) },
                    sugerencia = "Buscar en el historial"
                )
                FiltrosChips(
                    opciones = CategoriaActividad.entries,
                    seleccionado = filtro.categoria,
                    etiqueta = { it.etiqueta },
                    onSeleccion = { viewModel.cambiarFiltro(filtro.copy(categoria = it)) }
                )
                FiltrosChips(
                    opciones = PeriodoActividad.entries,
                    seleccionado = filtro.periodo,
                    etiqueta = { it.etiqueta },
                    onSeleccion = { periodo -> periodo?.let { viewModel.cambiarFiltro(filtro.copy(periodo = it)) } },
                    textoTodos = null
                )
                Text(
                    "${actividades.size} registros",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
                if (actividades.isEmpty()) {
                    EstadoVacio(Icons.Default.DateRange, "No hay actividades con estos filtros.")
                } else {
                    LazyColumn(
                        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(actividades, key = { it.id }) { actividad ->
                            FilaActividad(actividad, onAbrir = { onAbrir(actividad) }, modifier = Modifier.animateItem())
                        }
                    }
                }
            }
        }
    }
}

private fun iconoDe(categoria: CategoriaActividad): ImageVector = when (categoria) {
    CategoriaActividad.PEDIDOS -> Icons.Default.ShoppingCart
    CategoriaActividad.ENTREGAS -> Icons.Default.Star
    CategoriaActividad.CLIENTES -> Icons.Default.Person
    CategoriaActividad.SESIONES -> Icons.Default.Lock
    CategoriaActividad.PROMOCIONES -> Icons.Default.Favorite
}

@Composable
private fun FilaActividad(actividad: Actividad, onAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val abrible = actividad.pedidoId != null || actividad.clienteId != null
    Card(onClick = onAbrir, enabled = abrible, modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(iconoDe(actividad.tipo.categoria), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(actividad.descripcion, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    "${actividad.tipo.etiqueta} · ${actividad.autor} · ${Formato.fechaHora(actividad.fecha)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
