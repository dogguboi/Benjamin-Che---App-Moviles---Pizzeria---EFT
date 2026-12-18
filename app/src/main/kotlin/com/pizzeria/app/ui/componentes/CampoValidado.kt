package com.pizzeria.app.ui.componentes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

/**
 * OutlinedTextField con VALIDACIÓN EN TIEMPO REAL:
 *  - mientras se escribe, si el dato es inválido se marca en rojo con [mensajeError];
 *  - si es válido, aparece un check verde;
 *  - con [mostrarErrorSiVacio] = true (al intentar confirmar), también se marca si quedó vacío.
 */
@Composable
fun CampoValidado(
    valor: String,
    onCambio: (String) -> Unit,
    etiqueta: String,
    esValido: Boolean,
    mensajeError: String,
    modifier: Modifier = Modifier,
    mostrarErrorSiVacio: Boolean = false,
    ayuda: String? = null,
    icono: ImageVector? = null,
    tipoTeclado: KeyboardType = KeyboardType.Text,
    capitalizacion: KeyboardCapitalization = KeyboardCapitalization.None,
    lineas: Int = 1
) {
    val mostrarError = !esValido && (valor.isNotEmpty() || mostrarErrorSiVacio)

    val iconoInicial: (@Composable () -> Unit)? =
        if (icono != null) {
            { Icon(icono, contentDescription = null) }
        } else {
            null
        }

    val iconoValido: (@Composable () -> Unit)? =
        if (esValido && valor.isNotBlank()) {
            { Icon(Icons.Default.CheckCircle, contentDescription = "Dato válido", tint = MaterialTheme.colorScheme.tertiary) }
        } else {
            null
        }

    val textoDeApoyo: (@Composable () -> Unit)? = when {
        mostrarError -> {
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
        leadingIcon = iconoInicial,
        trailingIcon = iconoValido,
        supportingText = textoDeApoyo,
        isError = mostrarError,
        singleLine = lineas == 1,
        minLines = 1,
        maxLines = lineas,
        keyboardOptions = KeyboardOptions(
            capitalization = capitalizacion,
            keyboardType = tipoTeclado,
            imeAction = if (lineas == 1) ImeAction.Next else ImeAction.Default
        ),
        modifier = modifier.fillMaxWidth()
    )
}
