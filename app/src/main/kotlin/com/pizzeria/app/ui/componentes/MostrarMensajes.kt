package com.pizzeria.app.ui.componentes

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.pizzeria.app.ui.BaseViewModel

/** Muestra en un Snackbar cada aviso que publique el ViewModel. */
@Composable
fun MostrarMensajes(viewModel: BaseViewModel, snackbarHostState: SnackbarHostState) {
    val mensaje = viewModel.mensajeUsuario
    LaunchedEffect(mensaje) {
        if (mensaje != null) {
            snackbarHostState.showSnackbar(mensaje)
            viewModel.mensajeMostrado()
        }
    }
}
