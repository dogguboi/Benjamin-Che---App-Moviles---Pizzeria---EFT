package com.pizzeria.app.ui.repartidores

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.Indicador
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.Repartidor

@Composable
fun RepartidoresScreen(
    onAtras: () -> Unit,
    onAbrirPedido: (Pedido) -> Unit,
    onLlamar: (Repartidor) -> Unit,
    viewModel: RepartidoresViewModel = viewModel()
) {
    val repartidores by viewModel.repartidores.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    PantallaBase(titulo = "Repartidores", onAtras = onAtras, snackbarHostState = snackbarHostState) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Indicador(repartidores.count { it.repartidor.disponible }.toString(), "Disponibles", Modifier.weight(1f))
                        Indicador(repartidores.count { !it.repartidor.disponible }.toString(), "En reparto", Modifier.weight(1f))
                        Indicador(repartidores.sumOf { it.repartidor.entregasHoy }.toString(), "Entregas hoy", Modifier.weight(1f))
                    }
                }
                item {
                    Text(
                        "Al enviar un pedido a reparto se asigna automáticamente el repartidor disponible más cercano.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(repartidores, key = { it.repartidor.id }) { item ->
                    TarjetaRepartidor(item, onAbrirPedido, onLlamar, Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun TarjetaRepartidor(
    item: RepartidorConPedido,
    onAbrirPedido: (Pedido) -> Unit,
    onLlamar: (Repartidor) -> Unit,
    modifier: Modifier = Modifier
) {
    val repartidor = item.repartidor
    // El fondo de la tarjeta cambia de color con una transición suave al ocupar/liberar al repartidor.
    val fondo by animateColorAsState(
        if (repartidor.disponible) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.secondaryContainer,
        label = "fondo-repartidor"
    )
    Card(modifier = modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = fondo)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(repartidor.nombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "${repartidor.vehiculo} · a ${repartidor.distanciaKm} km · ${repartidor.entregasHoy} entregas hoy",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = { onLlamar(repartidor) }) {
                    Icon(Icons.Default.Call, contentDescription = "Llamar a ${repartidor.nombre}")
                }
            }
            // El estado cambia con fundido (fade out del anterior, fade in del nuevo).
            AnimatedContent(
                targetState = item.pedido,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "estado-repartidor"
            ) { pedido ->
                if (pedido == null) {
                    Text("Disponible", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Llevando ${pedido.codigo} a ${pedido.nombreCliente}", fontWeight = FontWeight.SemiBold)
                        Text(pedido.direccion, style = MaterialTheme.typography.bodySmall)
                        ProgresoEntrega(pedido)
                        TextButton(onClick = { onAbrirPedido(pedido) }) { Text("Ver pedido") }
                    }
                }
            }
        }
    }
}
