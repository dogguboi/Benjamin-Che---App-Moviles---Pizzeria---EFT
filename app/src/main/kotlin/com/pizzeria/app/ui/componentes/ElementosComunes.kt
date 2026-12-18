package com.pizzeria.app.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pizzeria.app.R
import com.pizzeria.datos.modelo.EstadoPedido

/** Logotipo de la pizzería (equivalente a un ImageView). */
@Composable
fun LogoPizzeria(modifier: Modifier = Modifier, tamano: Dp = 96.dp) {
    Image(
        painter = painterResource(id = R.drawable.ic_logo_pizzeria),
        contentDescription = "Logotipo de la pizzería",
        modifier = modifier.size(tamano)
    )
}

/**
 * Etiqueta de color según el estado del pedido. Cuando el estado cambia, el color se anima
 * y el texto hace un fundido (fade out del anterior, fade in del nuevo).
 */
@Composable
fun ChipEstado(estado: EstadoPedido, modifier: Modifier = Modifier) {
    val esquema = MaterialTheme.colorScheme
    val (fondoObjetivo, textoObjetivo) = when (estado) {
        EstadoPedido.EN_PREPARACION -> esquema.secondaryContainer to esquema.onSecondaryContainer
        EstadoPedido.LISTO -> esquema.primaryContainer to esquema.onPrimaryContainer
        EstadoPedido.EN_CAMINO -> esquema.tertiaryContainer to esquema.onTertiaryContainer
        EstadoPedido.ENTREGADO -> esquema.tertiary to esquema.onTertiary
        EstadoPedido.CANCELADO -> esquema.errorContainer to esquema.onErrorContainer
    }
    val fondo by animateColorAsState(fondoObjetivo, animationSpec = tween(500), label = "fondo-estado")
    val texto by animateColorAsState(textoObjetivo, animationSpec = tween(500), label = "texto-estado")
    Surface(color = fondo, contentColor = texto, shape = RoundedCornerShape(50), modifier = modifier) {
        AnimatedContent(
            targetState = estado,
            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
            label = "etiqueta-estado"
        ) { estadoActual ->
            Text(
                text = estadoActual.etiqueta,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

/** Cifra destacada con su etiqueta (por ejemplo, "2 Clientes"). */
@Composable
fun Indicador(valor: String, etiqueta: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp)
        ) {
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = etiqueta,
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Fila con un ícono pequeño y un texto. */
@Composable
fun FilaConIcono(icono: ImageVector, texto: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(
            icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = texto, style = MaterialTheme.typography.bodyMedium)
    }
}

/** Fila "etiqueta: valor" alineada, para fichas de detalle. */
@Composable
fun FilaDato(etiqueta: String, valor: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(96.dp)
        )
        Text(text = valor, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

/** Botón de navegación con ícono: relleno (principal) o tonal (secundario). */
@Composable
fun BotonConIcono(
    texto: String,
    icono: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    principal: Boolean = false,
    habilitado: Boolean = true
) {
    val contenido: @Composable () -> Unit = {
        Icon(icono, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(texto)
    }
    val tamano = modifier.fillMaxWidth().heightIn(min = 52.dp)
    if (principal) {
        Button(onClick = onClick, enabled = habilitado, modifier = tamano) { contenido() }
    } else {
        FilledTonalButton(onClick = onClick, enabled = habilitado, modifier = tamano) { contenido() }
    }
}

/** Título de sección dentro de un formulario o listado. */
@Composable
fun TituloSeccion(texto: String, modifier: Modifier = Modifier) {
    Text(
        text = texto,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 8.dp)
    )
}
