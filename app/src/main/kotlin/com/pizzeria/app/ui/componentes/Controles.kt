package com.pizzeria.app.ui.componentes

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pizzeria.datos.logica.Despacho
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.utilidades.Formato
import kotlinx.coroutines.delay

/** Campo de contraseña: oculta el texto y permite mostrarlo con "Ver". */
@Composable
fun CampoContrasena(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    modifier: Modifier = Modifier,
    mensajeError: String? = null,
    ayuda: String? = null
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    val apoyo: (@Composable () -> Unit)? = when {
        mensajeError != null -> {
            { Text(mensajeError) }
        }
        ayuda != null -> {
            { Text(ayuda) }
        }
        else -> null
    }
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
        trailingIcon = {
            TextButton(onClick = { visible = !visible }) { Text(if (visible) "Ocultar" else "Ver") }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        isError = mensajeError != null,
        supportingText = apoyo,
        singleLine = true,
        modifier = modifier.fillMaxWidth()
    )
}

/** Barra de búsqueda con botón para borrar. */
@Composable
fun BarraBusqueda(texto: String, onCambio: (String) -> Unit, sugerencia: String, modifier: Modifier = Modifier) {
    val borrar: (@Composable () -> Unit)? =
        if (texto.isNotEmpty()) {
            {
                IconButton(onClick = { onCambio("") }) {
                    Icon(Icons.Default.Clear, contentDescription = "Borrar búsqueda")
                }
            }
        } else {
            null
        }
    OutlinedTextField(
        value = texto,
        onValueChange = onCambio,
        placeholder = { Text(sugerencia) },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = borrar,
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.fillMaxWidth()
    )
}

/**
 * Fila deslizable de categorías (FilterChip). [seleccionado] = null significa "Todos".
 * [conteo] muestra cuántos elementos hay en cada categoría.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> FiltrosChips(
    opciones: List<T>,
    seleccionado: T?,
    etiqueta: (T) -> String,
    onSeleccion: (T?) -> Unit,
    modifier: Modifier = Modifier,
    textoTodos: String? = "Todos",
    conteo: ((T) -> Int)? = null
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
    ) {
        if (textoTodos != null) {
            FilterChip(selected = seleccionado == null, onClick = { onSeleccion(null) }, label = { Text(textoTodos) })
        }
        opciones.forEach { opcion ->
            val texto = conteo?.let { "${etiqueta(opcion)} (${it(opcion)})" } ?: etiqueta(opcion)
            FilterChip(
                selected = seleccionado == opcion,
                onClick = { onSeleccion(if (seleccionado == opcion && textoTodos != null) null else opcion) },
                label = { Text(texto) }
            )
        }
    }
}

/** Botón "Orden: ..." que abre un menú con los criterios de ordenamiento. */
@Composable
fun <T> MenuOrden(opciones: List<T>, actual: T, etiqueta: (T) -> String, onSeleccion: (T) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { abierto = true }) {
            Icon(Icons.AutoMirrored.Filled.List, contentDescription = null)
            Spacer(modifier = Modifier.width(4.dp))
            Text("Orden: ${etiqueta(actual)}")
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(etiqueta(opcion)) },
                    onClick = {
                        abierto = false
                        onSeleccion(opcion)
                    }
                )
            }
        }
    }
}

/** Diálogo para confirmar acciones que no se pueden deshacer (por ejemplo, eliminar). */
@Composable
fun DialogoConfirmacion(
    titulo: String,
    texto: String,
    textoConfirmar: String,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        icon = { Icon(Icons.Default.Warning, contentDescription = null) },
        title = { Text(titulo) },
        text = { Text(texto) },
        confirmButton = {
            TextButton(onClick = onConfirmar) {
                Text(textoConfirmar, color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } }
    )
}

/** Mensaje de error que aparece y desaparece con Fade In / Fade Out. */
@Composable
fun MensajeAnimado(mensaje: String?, modifier: Modifier = Modifier) {
    // Se recuerda el último texto para que siga visible mientras el mensaje se desvanece.
    var ultimoMensaje by remember { mutableStateOf("") }
    LaunchedEffect(mensaje) {
        if (mensaje != null) ultimoMensaje = mensaje
    }
    AnimatedVisibility(
        visible = mensaje != null,
        enter = fadeIn(tween(300)) + expandVertically(),
        exit = fadeOut(tween(300)) + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            color = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(mensaje ?: ultimoMensaje, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Mensaje centrado para listas vacías. */
@Composable
fun EstadoVacio(icono: ImageVector, texto: String, modifier: Modifier = Modifier) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(32.dp)
    ) {
        Icon(icono, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(56.dp))
        Text(texto, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Hora actual que se actualiza cada segundo (para el seguimiento en tiempo real). */
@Composable
fun rememberAhora(intervaloMs: Long = 1_000L): Long {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(intervaloMs) {
        while (true) {
            delay(intervaloMs)
            ahora = System.currentTimeMillis()
        }
    }
    return ahora
}

/** Avance de una entrega en tiempo real: barra animada y tiempo estimado de llegada. */
@Composable
fun ProgresoEntrega(pedido: Pedido, modifier: Modifier = Modifier) {
    val salida = pedido.salidaEn
    if (pedido.estado != EstadoPedido.EN_CAMINO || salida == null) return
    val ahora = rememberAhora()
    val avance by animateFloatAsState(
        targetValue = Despacho.progreso(salida, ahora),
        animationSpec = tween(durationMillis = 900),
        label = "avance-entrega"
    )
    val segundos = Despacho.segundosParaLlegar(salida, ahora)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(progress = { avance }, modifier = Modifier.fillMaxWidth())
        Text(
            text = if (segundos > 0) "Llega en ${Formato.duracion(segundos)} · ${(avance * 100).toInt()}% del trayecto"
            else "Llegando a destino...",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Pide el permiso de notificaciones (Android 13+). */
@Composable
fun PedirPermisoNotificaciones() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val context = LocalContext.current
    val lanzador = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        if (!concedido) {
            Toast.makeText(context, "Sin permiso de notificaciones no verás los avisos automáticos", Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(Unit) {
        val permiso = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(context, permiso) != PackageManager.PERMISSION_GRANTED) {
            lanzador.launch(permiso)
        }
    }
}
