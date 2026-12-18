package com.pizzeria.app.componentes

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.pizzeria.app.R
import com.pizzeria.app.navegacion.Navegacion
import com.pizzeria.app.ui.acceso.LoginActivity
import com.pizzeria.app.ui.repartidores.RepartidoresActivity
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.Promocion
import com.pizzeria.utilidades.Formato

/**
 * Notificaciones de la aplicación. Cada tipo de aviso usa su propio canal, para que el usuario
 * pueda configurar en Android cuáles quiere recibir.
 */
object Notificaciones {

    const val CANAL_PEDIDOS = "pedidos"
    const val CANAL_SEGUIMIENTO = "seguimiento"
    const val CANAL_RECORDATORIOS = "recordatorios"
    const val CANAL_PROMOCIONES = "promociones"
    const val CANAL_CUENTA = "cuenta"
    const val CANAL_RED = "red"

    /** Id de la notificación fija del servicio en primer plano. */
    const val ID_SEGUIMIENTO = 1
    private const val ID_RED = 2
    private const val ID_CODIGO = 3
    private const val BASE_PEDIDOS = 1_000
    private const val BASE_RECORDATORIOS = 100_000
    private const val BASE_PROMOCIONES = 200_000
    private const val BASE_BENEFICIOS = 300_000

    private val BANDERAS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    fun crearCanales(context: Context) {
        fun canal(id: String, importancia: Int, nombre: String, descripcion: String) =
            NotificationChannelCompat.Builder(id, importancia).setName(nombre).setDescription(descripcion).build()

        NotificationManagerCompat.from(context).createNotificationChannelsCompat(
            listOf(
                canal(CANAL_PEDIDOS, NotificationManagerCompat.IMPORTANCE_HIGH, "Estado de los pedidos",
                    "En camino, por llegar, entregado y listo para retirar"),
                canal(CANAL_SEGUIMIENTO, NotificationManagerCompat.IMPORTANCE_LOW, "Seguimiento en segundo plano",
                    "Notificación fija mientras hay repartos en curso"),
                canal(CANAL_RECORDATORIOS, NotificationManagerCompat.IMPORTANCE_HIGH, "Recordatorios del personal",
                    "Pedidos atrasados o pendientes de despacho"),
                canal(CANAL_PROMOCIONES, NotificationManagerCompat.IMPORTANCE_DEFAULT, "Promociones",
                    "Ofertas especiales y beneficios por fidelidad"),
                canal(CANAL_CUENTA, NotificationManagerCompat.IMPORTANCE_HIGH, "Cuenta",
                    "Códigos de recuperación de contraseña"),
                canal(CANAL_RED, NotificationManagerCompat.IMPORTANCE_DEFAULT, "Sincronización",
                    "Avisos al conectarse a una red Wi-Fi")
            )
        )
    }

    fun puedeNotificar(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    // ------------------------------------------------------------------
    // Pedidos (para el cliente)
    // ------------------------------------------------------------------

    fun pedidoEnCamino(context: Context, pedido: Pedido) = notificarPedido(
        context, pedido,
        "Tu pedido ${pedido.codigo} va en camino",
        "${pedido.repartidor?.nombre ?: "Un repartidor"} lleva tu ${pedido.tipo.etiqueta} a ${pedido.direccion}."
    )

    fun pedidoPorLlegar(context: Context, pedido: Pedido, segundos: Long) = notificarPedido(
        context, pedido,
        "¡Tu pedido ${pedido.codigo} está por llegar!",
        "Llega en aproximadamente ${Formato.duracion(segundos)}. Ten todo listo para recibirlo."
    )

    fun pedidoEntregado(context: Context, pedido: Pedido) = notificarPedido(
        context, pedido,
        "¡Tu pedido ${pedido.codigo} fue entregado!",
        "Gracias por preferirnos, ${pedido.nombreCliente}. ¡Buen provecho!"
    )

    fun pedidoListoParaRetirar(context: Context, pedido: Pedido) = notificarPedido(
        context, pedido,
        "Tu pedido ${pedido.codigo} está listo",
        "Ya puedes retirarlo en el local. Total: ${Formato.clp(pedido.total)}."
    )

    // ------------------------------------------------------------------
    // Recordatorios (para el personal)
    // ------------------------------------------------------------------

    fun recordatorio(context: Context, pedido: Pedido, mensaje: String) {
        val notificacion = NotificationCompat.Builder(context, CANAL_RECORDATORIOS)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Recordatorio: ${pedido.codigo}")
            .setContentText(mensaje)
            .setStyle(NotificationCompat.BigTextStyle().bigText("${pedido.nombreCliente} · ${pedido.descripcion()}\n$mensaje"))
            .setContentIntent(abrirPedido(context, pedido.id))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        mostrar(context, BASE_RECORDATORIOS + pedido.id.toInt(), notificacion)
    }

    // ------------------------------------------------------------------
    // Promociones y fidelización
    // ------------------------------------------------------------------

    fun promocion(context: Context, promocion: Promocion) {
        val notificacion = NotificationCompat.Builder(context, CANAL_PROMOCIONES)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Promoción: ${promocion.titulo} (${promocion.descuento}% dcto.)")
            .setContentText(promocion.descripcion)
            .setStyle(NotificationCompat.BigTextStyle().bigText(promocion.descripcion))
            .setContentIntent(abrirApp(context))
            .setAutoCancel(true)
            .build()
        mostrar(context, BASE_PROMOCIONES + promocion.id.toInt(), notificacion)
    }

    fun beneficioFidelidad(context: Context, pedido: Pedido, entregas: Int) {
        val texto = "${pedido.nombreCliente}, ya llevas $entregas pedidos entregados: tu próxima compra tiene 10% de descuento."
        val notificacion = NotificationCompat.Builder(context, CANAL_PROMOCIONES)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("¡Ganaste un beneficio!")
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrirApp(context))
            .setAutoCancel(true)
            .build()
        mostrar(context, BASE_BENEFICIOS + pedido.clienteId.toInt(), notificacion)
    }

    // ------------------------------------------------------------------
    // Cuenta, servicio y red
    // ------------------------------------------------------------------

    /** Simula el correo de recuperación: el código llega como notificación. */
    fun codigoRecuperacion(context: Context, correo: String, codigo: String) {
        val notificacion = NotificationCompat.Builder(context, CANAL_CUENTA)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Código de recuperación: $codigo")
            .setContentText("Úsalo para restablecer la contraseña de $correo. Vence en 5 minutos.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        mostrar(context, ID_CODIGO, notificacion)
    }

    fun seguimientoActivo(context: Context, pedidosEnCamino: Int): Notification {
        val abrirRepartidores = PendingIntent.getActivity(
            context, ID_SEGUIMIENTO, Intent(context, RepartidoresActivity::class.java), BANDERAS
        )
        val texto = if (pedidosEnCamino == 1) "1 pedido en camino" else "$pedidosEnCamino pedidos en camino"
        return NotificationCompat.Builder(context, CANAL_SEGUIMIENTO)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Seguimiento de repartos activo")
            .setContentText(texto)
            .setContentIntent(abrirRepartidores)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun wifiConectado(context: Context, pedidosSincronizados: Int) {
        val notificacion = NotificationCompat.Builder(context, CANAL_RED)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle("Conectado a Wi-Fi")
            .setContentText("Se sincronizaron $pedidosSincronizados pedidos activos.")
            .setContentIntent(abrirApp(context))
            .setAutoCancel(true)
            .build()
        mostrar(context, ID_RED, notificacion)
    }

    // ------------------------------------------------------------------

    /** Las notificaciones de un pedido usan el mismo id: cada aviso nuevo reemplaza al anterior. */
    private fun notificarPedido(context: Context, pedido: Pedido, titulo: String, texto: String) {
        val notificacion = NotificationCompat.Builder(context, CANAL_PEDIDOS)
            .setSmallIcon(R.drawable.ic_notificacion_pizza)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setContentIntent(abrirPedido(context, pedido.id))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .build()
        mostrar(context, BASE_PEDIDOS + pedido.id.toInt(), notificacion)
    }

    private fun abrirPedido(context: Context, pedidoId: Long): PendingIntent =
        PendingIntent.getActivity(context, pedidoId.toInt(), Navegacion.intentDetallePedido(context, pedidoId), BANDERAS)

    private fun abrirApp(context: Context): PendingIntent =
        PendingIntent.getActivity(context, 0, Intent(context, LoginActivity::class.java), BANDERAS)

    @SuppressLint("MissingPermission") // El permiso se comprueba en puedeNotificar().
    private fun mostrar(context: Context, id: Int, notificacion: Notification) {
        if (puedeNotificar(context)) {
            NotificationManagerCompat.from(context).notify(id, notificacion)
        }
    }
}
