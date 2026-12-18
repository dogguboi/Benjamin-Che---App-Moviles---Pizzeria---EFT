package com.pizzeria.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Fade In al mostrarse (animación de la semana 6, con AnimatedVisibility).
 * Está en su propia función para que siempre se use la versión general de AnimatedVisibility.
 */
@Composable
fun AparicionGradual(
    modifier: Modifier = Modifier,
    duracionMs: Int = 700,
    contenido: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = duracionMs))
    ) {
        contenido()
    }
}
