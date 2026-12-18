package com.pizzeria.app.ui.inicio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.AparicionGradual
import com.pizzeria.app.ui.componentes.BotonConIcono
import com.pizzeria.app.ui.componentes.FilaConIcono
import com.pizzeria.app.ui.componentes.Indicador
import com.pizzeria.app.ui.componentes.LogoPizzeria
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.ResumenPizzeria
import com.pizzeria.utilidades.Formato

/** Inicio del personal: resumen del día, actividad reciente y accesos a cada módulo. */
@Composable
fun InicioScreen(
    nombreUsuario: String,
    onNuevoPedido: () -> Unit,
    onPedidos: () -> Unit,
    onClientes: () -> Unit,
    onRepartidores: () -> Unit,
    onHistorial: () -> Unit,
    onPromociones: () -> Unit,
    onAbrirPedido: (Long) -> Unit,
    onProbarEnlace: (Long) -> Unit,
    onCerrarSesion: () -> Unit,
    viewModel: InicioViewModel = viewModel()
) {
    val resumen by viewModel.resumen.collectAsState()
    val actividades by viewModel.actividadReciente.collectAsState()
    val promocionesActivas by viewModel.promocionesActivas.collectAsState()
    val estadoRed by viewModel.estadoRed.collectAsState()
    val ultimaSincronizacion by viewModel.ultimaSincronizacion.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var menuAbierto by remember { mutableStateOf(false) }
    MostrarMensajes(viewModel, snackbarHostState)

    PantallaBase(
        titulo = "PizzeriaApp",
        onAtras = null,
        snackbarHostState = snackbarHostState,
        acciones = {
            Box {
                IconButton(onClick = { menuAbierto = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                }
                DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                    DropdownMenuItem(
                        text = { Text("Probar enlace del último pedido") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                        onClick = {
                            menuAbierto = false
                            viewModel.idUltimoPedido()?.let(onProbarEnlace)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Cerrar sesión") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null) },
                        onClick = {
                            menuAbierto = false
                            onCerrarSesion()
                        }
                    )
                }
            }
        }
    ) { padding ->
        AparicionGradual(modifier = Modifier.fillMaxSize().padding(padding)) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                if (maxWidth >= 600.dp) {
                    Row(
                        modifier = Modifier.widthIn(max = 1100.dp).fillMaxSize().padding(24.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Encabezado(nombreUsuario)
                            TarjetaResumen(resumen, promocionesActivas, estadoRed, ultimaSincronizacion)
                        }
                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            BotonesModulos(onNuevoPedido, onPedidos, onClientes, onRepartidores, onHistorial, onPromociones)
                            TarjetaActividad(actividades, onAbrirPedido, onHistorial)
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Encabezado(nombreUsuario)
                        TarjetaResumen(resumen, promocionesActivas, estadoRed, ultimaSincronizacion)
                        BotonesModulos(onNuevoPedido, onPedidos, onClientes, onRepartidores, onHistorial, onPromociones)
                        TarjetaActividad(actividades, onAbrirPedido, onHistorial)
                    }
                }
            }
        }
    }
}

@Composable
private fun Encabezado(nombreUsuario: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        LogoPizzeria(tamano = 96.dp)
        Text(
            "Pittzeria: La mejor pizza de Illapel",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            "Hola, $nombreUsuario. Este es el estado de la pizzería en tiempo real.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TarjetaResumen(
    resumen: ResumenPizzeria,
    promocionesActivas: Int,
    estadoRed: String,
    ultimaSincronizacion: String?
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Resumen", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Indicador(resumen.pedidosActivos.toString(), "Activos", Modifier.weight(1f))
                Indicador(resumen.pedidosEnCamino.toString(), "En camino", Modifier.weight(1f))
                Indicador(resumen.entregados.toString(), "Entregados", Modifier.weight(1f))
            }
            HorizontalDivider()
            FilaConIcono(Icons.Default.Person, "Clientes: ${resumen.totalClientes} · Último: ${resumen.ultimoCliente ?: "-"}")
            FilaConIcono(
                Icons.Default.LocationOn,
                "Repartidores disponibles: ${resumen.repartidoresDisponibles} de ${resumen.totalRepartidores}"
            )
            FilaConIcono(Icons.Default.Star, "Promociones activas: $promocionesActivas")
            FilaConIcono(Icons.Default.Info, "Conexión: $estadoRed")
            FilaConIcono(Icons.Default.Refresh, "Última sincronización por Wi-Fi: ${ultimaSincronizacion ?: "pendiente"}")
        }
    }
}

@Composable
private fun BotonesModulos(
    onNuevoPedido: () -> Unit,
    onPedidos: () -> Unit,
    onClientes: () -> Unit,
    onRepartidores: () -> Unit,
    onHistorial: () -> Unit,
    onPromociones: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        BotonConIcono("Nuevo pedido", Icons.Default.Add, onNuevoPedido, principal = true)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotonConIcono("Pedidos", Icons.AutoMirrored.Filled.List, onPedidos, Modifier.weight(1f))
            BotonConIcono("Clientes", Icons.Default.Person, onClientes, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotonConIcono("Repartos", Icons.Default.LocationOn, onRepartidores, Modifier.weight(1f))
            BotonConIcono("Historial", Icons.Default.DateRange, onHistorial, Modifier.weight(1f))
        }
        BotonConIcono("Promociones", Icons.Default.Star, onPromociones)
    }
}

@Composable
private fun TarjetaActividad(actividades: List<Actividad>, onAbrirPedido: (Long) -> Unit, onVerTodo: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Actividad reciente",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onVerTodo) { Text("Ver todo") }
            }
            if (actividades.isEmpty()) {
                Text("Sin actividad todavía", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            actividades.forEach { actividad ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(actividad.descripcion, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${actividad.tipo.etiqueta} · ${Formato.fechaHora(actividad.fecha)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    actividad.pedidoId?.let { id ->
                        TextButton(onClick = { onAbrirPedido(id) }) { Text("Ver") }
                    }
                }
            }
        }
    }
}
