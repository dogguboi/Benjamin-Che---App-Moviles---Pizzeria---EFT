package com.pizzeria.app.ui.promociones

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pizzeria.app.ui.componentes.CampoValidado
import com.pizzeria.app.ui.componentes.DialogoConfirmacion
import com.pizzeria.app.ui.componentes.EstadoVacio
import com.pizzeria.app.ui.componentes.MensajeAnimado
import com.pizzeria.app.ui.componentes.MostrarMensajes
import com.pizzeria.app.ui.componentes.PantallaBase
import com.pizzeria.app.ui.componentes.ProgresoCarga
import com.pizzeria.datos.modelo.Promocion
import com.pizzeria.utilidades.Formato

@Composable
fun PromocionesScreen(onAtras: () -> Unit, viewModel: PromocionesViewModel = viewModel()) {
    val promociones by viewModel.promociones.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var formularioVisible by rememberSaveable { mutableStateOf(false) }
    var aEliminar by remember { mutableStateOf<Promocion?>(null) }
    MostrarMensajes(viewModel, snackbarHostState)

    aEliminar?.let { promocion ->
        DialogoConfirmacion(
            titulo = "Eliminar promoción",
            texto = "Se eliminará \"${promocion.titulo}\" y dejará de mostrarse a los clientes.",
            textoConfirmar = "Eliminar",
            onConfirmar = {
                viewModel.eliminar(promocion)
                aEliminar = null
            },
            onCancelar = { aEliminar = null }
        )
    }

    PantallaBase(
        titulo = "Promociones",
        onAtras = onAtras,
        snackbarHostState = snackbarHostState,
        botonFlotante = {
            if (!formularioVisible) {
                ExtendedFloatingActionButton(
                    onClick = { formularioVisible = true },
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Nueva promoción") }
                )
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).imePadding()) {
            ProgresoCarga(visible = viewModel.cargando, mensaje = viewModel.mensajeCarga)
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.TopCenter) {
                LazyColumn(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        FormularioAnimado(
                            visible = formularioVisible,
                            viewModel = viewModel,
                            onCerrar = { formularioVisible = false }
                        )
                    }
                    if (promociones.isEmpty()) {
                        item { EstadoVacio(Icons.Default.Star, "No hay promociones. Crea la primera con el botón +.") }
                    }
                    items(promociones, key = { it.id }) { promocion ->
                        TarjetaPromocion(
                            promocion = promocion,
                            onCambiarEstado = { viewModel.cambiarEstado(promocion, it) },
                            onNotificar = { viewModel.notificar(promocion) },
                            onEliminar = { aEliminar = promocion },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }
}

/**
 * El formulario aparece y desaparece con fundido. Va en su propia función para que se use
 * AnimatedVisibility "normal" y no la versión exclusiva de Column (que no funciona dentro de un item de LazyColumn).
 */
@Composable
private fun FormularioAnimado(visible: Boolean, viewModel: PromocionesViewModel, onCerrar: () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        FormularioPromocion(viewModel, onCerrar)
    }
}

@Composable
private fun FormularioPromocion(viewModel: PromocionesViewModel, onCerrar: () -> Unit) {
    var titulo by rememberSaveable { mutableStateOf("") }
    var descripcion by rememberSaveable { mutableStateOf("") }
    var descuento by rememberSaveable { mutableStateOf("") }
    var intento by rememberSaveable { mutableStateOf(false) }

    // Cuando se crea una promoción, el formulario se limpia y se cierra.
    LaunchedEffect(viewModel.creadas) {
        if (viewModel.creadas > 0) {
            titulo = ""
            descripcion = ""
            descuento = ""
            intento = false
            onCerrar()
        }
    }

    val porcentaje = descuento.toIntOrNull()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Nueva promoción", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            CampoValidado(titulo, { titulo = it }, "Título", titulo.trim().length in 3..60,
                "Entre 3 y 60 caracteres", mostrarErrorSiVacio = intento, icono = Icons.Default.Star,
                capitalizacion = KeyboardCapitalization.Sentences)
            CampoValidado(descripcion, { descripcion = it }, "Descripción", descripcion.length <= 160,
                "Máximo 160 caracteres", ayuda = "${descripcion.length}/160", icono = Icons.Default.Edit,
                capitalizacion = KeyboardCapitalization.Sentences, lineas = 2)
            CampoValidado(descuento, { descuento = it.filter(Char::isDigit).take(2) }, "Descuento (%)",
                porcentaje != null && porcentaje in 1..90, "Entre 1 y 90", mostrarErrorSiVacio = intento,
                icono = Icons.Default.Favorite, tipoTeclado = KeyboardType.Number)
            MensajeAnimado(viewModel.error)
            Text(
                "Al crearla se envía automáticamente una notificación de promoción.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onCerrar, modifier = Modifier.weight(1f)) { Text("Cancelar") }
                Button(
                    onClick = {
                        intento = true
                        viewModel.crear(titulo, descripcion, porcentaje)
                    },
                    enabled = !viewModel.cargando,
                    modifier = Modifier.weight(1f)
                ) { Text("Crear y notificar") }
            }
        }
    }
}

@Composable
private fun TarjetaPromocion(
    promocion: Promocion,
    onCambiarEstado: (Boolean) -> Unit,
    onNotificar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(promocion.titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${promocion.descuento}% de descuento", color = MaterialTheme.colorScheme.primary)
                }
                Switch(checked = promocion.activa, onCheckedChange = onCambiarEstado)
            }
            if (promocion.descripcion.isNotBlank()) Text(promocion.descripcion, style = MaterialTheme.typography.bodyMedium)
            Text(
                (if (promocion.activa) "Activa" else "Pausada") + " · creada ${Formato.fechaHora(promocion.creadaEn)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row {
                TextButton(onClick = onNotificar, enabled = promocion.activa) {
                    Icon(Icons.Default.Notifications, contentDescription = null)
                    Text(" Notificar")
                }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Default.Delete, contentDescription = "Eliminar promoción", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}