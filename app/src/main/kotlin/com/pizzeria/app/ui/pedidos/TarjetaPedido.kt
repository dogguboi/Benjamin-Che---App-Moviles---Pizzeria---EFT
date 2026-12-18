package com.pizzeria.app.ui.pedidos

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pizzeria.app.ui.componentes.ChipEstado
import com.pizzeria.app.ui.componentes.FilaConIcono
import com.pizzeria.app.ui.componentes.ProgresoEntrega
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.utilidades.Formato

/** Acciones que el personal puede hacer sobre un pedido (el portal del cliente no las recibe). */
class AccionesPedido(
    val onAvanzar: () -> Unit,
    val onCancelar: () -> Unit,
    val onEditar: () -> Unit,
    val onEliminar: () -> Unit,
    val onCompartir: () -> Unit,
    val onCorreo: () -> Unit,
    val onEnlace: () -> Unit,
    val ocupado: Boolean
)

/** Texto del botón principal según el estado y la preferencia de entrega (null = sin acción). */
fun textoAccionPrincipal(pedido: Pedido): String? = when {
    pedido.estado == EstadoPedido.EN_PREPARACION -> "Marcar como listo"
    pedido.estado == EstadoPedido.LISTO && pedido.entrega == PreferenciaEntrega.DOMICILIO -> "Enviar a reparto"
    pedido.estado == EstadoPedido.LISTO -> "Entregar en el local"
    else -> null
}

/** Tarjeta de pedido reutilizable: listado del personal, ficha del cliente y portal del cliente. */
@Composable
fun TarjetaPedido(
    pedido: Pedido,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
    resaltado: Boolean = false,
    acciones: AccionesPedido? = null
) {
    var menuAbierto by remember { mutableStateOf(false) }
    Card(
        onClick = onAbrir,
        modifier = modifier.fillMaxWidth(),
        border = if (resaltado) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(pedido.nombreCliente, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        pedido.descripcionEstado(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ChipEstado(pedido.estado)
                if (acciones != null) {
                    Box {
                        IconButton(onClick = { menuAbierto = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "Más opciones de ${pedido.codigo}")
                        }
                        DropdownMenu(expanded = menuAbierto, onDismissRequest = { menuAbierto = false }) {
                            if (pedido.estado.puedeEditarse) {
                                DropdownMenuItem(
                                    text = { Text("Editar") },
                                    leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                    onClick = { menuAbierto = false; acciones.onEditar() }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Compartir") },
                                leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                onClick = { menuAbierto = false; acciones.onCompartir() }
                            )
                            DropdownMenuItem(
                                text = { Text("Enviar por correo") },
                                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                                onClick = { menuAbierto = false; acciones.onCorreo() }
                            )
                            DropdownMenuItem(
                                text = { Text("Abrir enlace del pedido") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null) },
                                onClick = { menuAbierto = false; acciones.onEnlace() }
                            )
                            if (pedido.estado.puedeEliminarse) {
                                DropdownMenuItem(
                                    text = { Text("Eliminar", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuAbierto = false; acciones.onEliminar() }
                                )
                            }
                        }
                    }
                }
            }

            Text(
                "${pedido.codigo} · ${Formato.fechaHora(pedido.creadoEn)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilaConIcono(Icons.Default.ShoppingCart, pedido.descripcion())
            if (pedido.entrega == PreferenciaEntrega.DOMICILIO) {
                FilaConIcono(Icons.Default.LocationOn, pedido.direccion)
            } else {
                FilaConIcono(Icons.Default.Home, pedido.entrega.etiqueta)
            }
            Text(
                "Total: ${Formato.clp(pedido.total)}" +
                    if (pedido.descuento > 0) "  (descuento -${Formato.clp(pedido.descuento)})" else "",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            // Seguimiento en tiempo real del reparto.
            ProgresoEntrega(pedido)

            val accionPrincipal = textoAccionPrincipal(pedido)
            if (acciones != null && (accionPrincipal != null || pedido.estado.puedeCancelarse)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (accionPrincipal != null) {
                        Button(onClick = acciones.onAvanzar, enabled = !acciones.ocupado, modifier = Modifier.weight(1f)) {
                            Text(accionPrincipal)
                        }
                    }
                    if (pedido.estado.puedeCancelarse) {
                        OutlinedButton(
                            onClick = acciones.onCancelar,
                            enabled = !acciones.ocupado,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) { Text("Cancelar") }
                    }
                }
            }
        }
    }
}
