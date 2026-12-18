package com.pizzeria.app.ui.portal

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.EstadoVacio
import com.pizzeria.app.ui.componentes.FilaDato
import com.pizzeria.app.ui.componentes.Indicador
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.app.ui.componentes.TituloSeccion
import com.pizzeria.app.ui.pedidos.TarjetaPedido
import com.pizzeria.datos.logica.Tiempos
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.Promocion
import com.pizzeria.datos.repositorio.RepositorioPizzeria
import com.pizzeria.utilidades.Formato
import com.pizzeria.utilidades.Validaciones

private enum class Pestana(val titulo: String, val icono: ImageVector) {
    PEDIDOS("Mis pedidos", Icons.Default.ShoppingCart),
    HISTORIAL("Historial", Icons.Default.DateRange),
    PROMOCIONES("Promociones", Icons.Default.Star),
    PERFIL("Mi perfil", Icons.Default.Person)
}

@Composable
fun PortalClienteScreen(
    clienteId: Long,
    nombre: String,
    onAbrirPedido: (Pedido) -> Unit,
    onCerrarSesion: () -> Unit,
    viewModel: PortalViewModel = viewModel()
) {
    LaunchedEffect(clienteId) { viewModel.iniciar(clienteId) }
    val datos by viewModel.datos.collectAsState()
    val promociones by viewModel.promociones.collectAsState()
    var pestana by rememberSaveable { mutableStateOf(Pestana.PEDIDOS) }
    val snackbarHostState = remember { SnackbarHostState() }
    MostrarMensajes(viewModel, snackbarHostState)

    PantallaBase(
        titulo = "Hola, ${nombre.substringBefore(' ')}",
        onAtras = null,
        snackbarHostState = snackbarHostState,
        acciones = {
            IconButton(onClick = onCerrarSesion) {
                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            // Cambio de pestaña con fundido cruzado (fade out de la anterior + fade in de la nueva).
            Crossfade(
                targetState = pestana,
                animationSpec = tween(400),
                label = "pestanas-portal",
                modifier = Modifier.weight(1f)
            ) { actual ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    when (actual) {
                        Pestana.PEDIDOS -> ListaPedidos(
                            pedidos = datos.enCurso,
                            vacio = "No tienes pedidos en curso.",
                            encabezado = "Sigue aquí tus pedidos en tiempo real.",
                            onAbrir = onAbrirPedido
                        )
                        Pestana.HISTORIAL -> ListaPedidos(
                            pedidos = datos.historial,
                            vacio = "Aún no tienes pedidos finalizados.",
                            encabezado = null,
                            onAbrir = onAbrirPedido,
                            cabecera = { ResumenFidelidad(datos) }
                        )
                        Pestana.PROMOCIONES -> ListaPromociones(promociones)
                        Pestana.PERFIL -> datos.cliente?.let { cliente ->
                            Perfil(cliente, guardando = viewModel.cargando, onGuardar = viewModel::actualizarPerfil)
                        }
                    }
                }
            }
            NavigationBar {
                Pestana.entries.forEach { opcion ->
                    NavigationBarItem(
                        selected = pestana == opcion,
                        onClick = { pestana = opcion },
                        icon = { Icon(opcion.icono, contentDescription = null) },
                        label = { Text(opcion.titulo) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ListaPedidos(
    pedidos: List<Pedido>,
    vacio: String,
    encabezado: String?,
    onAbrir: (Pedido) -> Unit,
    cabecera: (@Composable () -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (cabecera != null) item { cabecera() }
        if (encabezado != null) {
            item { Text(encabezado, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (pedidos.isEmpty()) {
            item { EstadoVacio(Icons.AutoMirrored.Filled.List, vacio) }
        }
        items(pedidos, key = { it.id }) { pedido ->
            TarjetaPedido(pedido = pedido, onAbrir = { onAbrir(pedido) }, modifier = Modifier.animateItem())
        }
    }
}

@Composable
private fun ResumenFidelidad(datos: DatosPortal) {
    val meta = Tiempos.ENTREGAS_PARA_BENEFICIO
    val avance = datos.entregados % meta
    val faltan = meta - avance
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Indicador(datos.entregados.toString(), "Entregados", Modifier.weight(1f))
            Indicador(Formato.clp(datos.totalGastado), "Total comprado", Modifier.weight(1.4f))
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Programa de fidelidad", fontWeight = FontWeight.Bold)
                Text(
                    if (faltan == meta && datos.entregados > 0) "¡Ganaste un beneficio! Lo verás en tus notificaciones."
                    else "Te faltan $faltan entregas para tu próximo beneficio."
                )
                LinearProgressIndicator(progress = { avance / meta.toFloat() }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun ListaPromociones(promociones: List<Promocion>) {
    LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (promociones.isEmpty()) {
            item { EstadoVacio(Icons.Default.Star, "No hay promociones vigentes en este momento.") }
        }
        items(promociones, key = { it.id }) { promocion ->
            Card(
                modifier = Modifier.fillMaxWidth().animateItem(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(promocion.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${promocion.descuento}% de descuento", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    if (promocion.descripcion.isNotBlank()) Text(promocion.descripcion)
                }
            }
        }
    }
}

@Composable
private fun Perfil(cliente: Cliente, guardando: Boolean, onGuardar: (Cliente) -> Unit) {
    var telefono by rememberSaveable(cliente.id) { mutableStateOf(cliente.telefono) }
    var direccion by rememberSaveable(cliente.id) { mutableStateOf(cliente.direccion) }
    var preferencias by rememberSaveable(cliente.id) { mutableStateOf(cliente.preferencias) }
    val maximo = RepositorioPizzeria.LARGO_MAXIMO_PREFERENCIAS
    val telefonoValido = Validaciones.formatearTelefono(telefono) != null
    val direccionValida = Validaciones.esDireccionValida(direccion)

    LazyColumn(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilaDato("Nombre", cliente.nombre)
                    FilaDato("Correo", cliente.correo)
                    FilaDato("Cliente desde", Formato.fechaHora(cliente.registradoEn))
                }
            }
        }
        item { TituloSeccion("Actualizar mis datos") }
        item {
            CampoValidado(telefono, { telefono = it }, "Teléfono móvil", telefonoValido,
                "Usa un móvil chileno, ej: 9 1234 5678", icono = Icons.Default.Phone, tipoTeclado = KeyboardType.Phone)
        }
        item {
            CampoValidado(direccion, { direccion = it }, "Dirección", direccionValida, "Incluye calle y número",
                icono = Icons.Default.LocationOn, capitalizacion = KeyboardCapitalization.Sentences)
        }
        item {
            CampoValidado(preferencias, { preferencias = it }, "Preferencias de compra", preferencias.length <= maximo,
                "Máximo $maximo caracteres", ayuda = "Ej: masa delgada, sin cebolla (${preferencias.length}/$maximo)",
                icono = Icons.Default.Favorite, capitalizacion = KeyboardCapitalization.Sentences, lineas = 3)
        }
        item {
            Button(
                onClick = {
                    onGuardar(cliente.copy(telefono = telefono, direccion = direccion, preferencias = preferencias))
                },
                enabled = !guardando && telefonoValido && direccionValida && preferencias.length <= maximo,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar cambios") }
        }
    }
}
