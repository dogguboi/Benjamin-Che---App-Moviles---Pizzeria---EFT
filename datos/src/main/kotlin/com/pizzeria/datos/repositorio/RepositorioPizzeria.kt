package com.pizzeria.datos.repositorio

import android.content.Context
import android.database.SQLException
import androidx.room.withTransaction
import com.pizzeria.datos.local.ActividadEntity
import com.pizzeria.datos.local.ClienteEntity
import com.pizzeria.datos.local.PedidoEntity
import com.pizzeria.datos.local.PizzeriaDatabase
import com.pizzeria.datos.local.PromocionEntity
import com.pizzeria.datos.local.RepartidorEntity
import com.pizzeria.datos.local.UsuarioEntity
import com.pizzeria.datos.local.aDominio
import com.pizzeria.datos.local.aTextoExtras
import com.pizzeria.datos.logica.Despacho
import com.pizzeria.datos.logica.PoliticaAcceso
import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.IngredientesExtra
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.modelo.Promocion
import com.pizzeria.datos.modelo.Repartidor
import com.pizzeria.datos.modelo.Rol
import com.pizzeria.datos.modelo.Tamano
import com.pizzeria.datos.modelo.TipoActividad
import com.pizzeria.datos.modelo.TipoPizza
import com.pizzeria.datos.modelo.Usuario
import com.pizzeria.datos.modelo.codigoPedido
import com.pizzeria.datos.modelo.enumSeguro
import com.pizzeria.utilidades.Formato
import com.pizzeria.utilidades.Seguridad
import com.pizzeria.utilidades.Validaciones
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Repositorio (patrón Repository + MVVM): única puerta de entrada a los datos.
 *
 * - Lee y escribe en la base de datos Room, siempre fuera del hilo principal (Dispatchers.IO).
 * - Expone los datos como StateFlow: cuando algo cambia, todas las pantallas se actualizan solas.
 * - Cada operación devuelve un [Resultado]: los errores se convierten en mensajes claros
 *   y nunca cierran la aplicación.
 * - Cada acción importante queda registrada en el historial de actividades.
 */
class RepositorioPizzeria internal constructor(
    private val db: PizzeriaDatabase,
    private val reloj: () -> Long = { System.currentTimeMillis() }
) {
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val candadoSemilla = Mutex()

    @Volatile
    private var datosListos = false

    /** Nombre de quien realiza las acciones; se guarda en el historial. */
    @Volatile
    var autorActual: String = "Sistema"

    // ------------------------------------------------------------------
    // Datos observables (se actualizan en tiempo real)
    // ------------------------------------------------------------------

    val clientes: StateFlow<List<Cliente>> = db.clientes().observar()
        .map { lista -> lista.map { it.aDominio() } }
        .flowOn(Dispatchers.Default)
        .stateIn(alcance, SharingStarted.Eagerly, emptyList())

    val repartidores: StateFlow<List<Repartidor>> = db.repartidores().observar()
        .map { lista -> lista.map { it.aDominio() } }
        .flowOn(Dispatchers.Default)
        .stateIn(alcance, SharingStarted.Eagerly, emptyList())

    /** Pedidos con su cliente y repartidor ya resueltos (se combinan las tres tablas). */
    val pedidos: StateFlow<List<Pedido>> = combine(
        db.pedidos().observar(),
        db.clientes().observar(),
        db.repartidores().observar()
    ) { pedidos, clientes, repartidores ->
        val clientesPorId: Map<Long, Cliente> = clientes.associate { it.id to it.aDominio() }
        val repartidoresPorId: Map<Long, Repartidor> = repartidores.associate { it.id to it.aDominio() }
        pedidos.map { pedido ->
            pedido.aDominio(clientesPorId[pedido.clienteId], pedido.repartidorId?.let { repartidoresPorId[it] })
        }
    }.flowOn(Dispatchers.Default).stateIn(alcance, SharingStarted.Eagerly, emptyList())

    val actividades: StateFlow<List<Actividad>> = db.actividades().observar()
        .map { lista -> lista.map { it.aDominio() } }
        .flowOn(Dispatchers.Default)
        .stateIn(alcance, SharingStarted.Eagerly, emptyList())

    val promociones: StateFlow<List<Promocion>> = db.promociones().observar()
        .map { lista -> lista.map { it.aDominio() } }
        .flowOn(Dispatchers.Default)
        .stateIn(alcance, SharingStarted.Eagerly, emptyList())

    private val _estadoRed = MutableStateFlow("Detectando conexión...")
    val estadoRed: StateFlow<String> = _estadoRed.asStateFlow()

    private val _ultimaSincronizacion = MutableStateFlow<String?>(null)
    val ultimaSincronizacion: StateFlow<String?> = _ultimaSincronizacion.asStateFlow()

    fun buscarPedido(id: Long): Pedido? = pedidos.value.find { it.id == id }

    /** Lee un pedido directamente desde la base de datos (siempre actualizado). */
    suspend fun obtenerPedido(id: Long): Pedido? = withContext(Dispatchers.IO) {
        prepararDatosIniciales()
        pedidoDominio(id)
    }

    // ------------------------------------------------------------------
    // Manejo de errores común a todas las operaciones
    // ------------------------------------------------------------------

    /**
     * Ejecuta [bloque] en un hilo de entrada/salida y convierte las excepciones en un Resultado.Error:
     *  - IllegalArgumentException (require): datos inválidos.
     *  - IllegalStateException (check): la operación no está permitida en el estado actual.
     *  - SQLException: problema con la base de datos.
     */
    private suspend fun <T> operacion(bloque: suspend () -> T): Resultado<T> = withContext(Dispatchers.IO) {
        try {
            prepararDatosIniciales()
            Resultado.Exito(bloque())
        } catch (e: CancellationException) {
            throw e // La cancelación de corrutinas no es un error: se deja pasar.
        } catch (e: IllegalArgumentException) {
            Resultado.Error(e.message ?: "Los datos ingresados no son válidos")
        } catch (e: IllegalStateException) {
            Resultado.Error(e.message ?: "La operación no está permitida")
        } catch (e: SQLException) {
            Resultado.Error("No se pudo acceder a los datos. Intenta nuevamente.")
        }
    }

    private suspend fun registrar(
        tipo: TipoActividad,
        descripcion: String,
        pedidoId: Long? = null,
        clienteId: Long? = null
    ) {
        db.actividades().insertar(
            ActividadEntity(
                fecha = reloj(),
                tipo = tipo.name,
                descripcion = descripcion,
                pedidoId = pedidoId,
                clienteId = clienteId,
                autor = autorActual
            )
        )
    }

    // ------------------------------------------------------------------
    // Autenticación
    // ------------------------------------------------------------------

    /** Valida las credenciales. Tras 3 intentos fallidos la cuenta queda bloqueada 30 segundos. */
    suspend fun iniciarSesion(correo: String, contrasena: String): Resultado<Usuario> = operacion {
        require(correo.isNotBlank() && contrasena.isNotEmpty()) { "Ingresa tu correo y tu contraseña" }
        val usuario = db.usuarios().buscarPorCorreo(correo.trim().lowercase())
            ?: throw IllegalArgumentException("Correo o contraseña incorrectos")
        val ahora = reloj()

        check(!PoliticaAcceso.estaBloqueado(usuario.bloqueadoHasta, ahora)) {
            "Cuenta bloqueada por intentos fallidos. Intenta en " +
                "${PoliticaAcceso.segundosRestantes(usuario.bloqueadoHasta, ahora)} segundos."
        }

        if (!Seguridad.verificar(contrasena, usuario.sal, usuario.hashContrasena)) {
            val (intentos, bloqueadoHasta) = PoliticaAcceso.registrarFallo(usuario.intentosFallidos, ahora)
            db.usuarios().actualizar(usuario.copy(intentosFallidos = intentos, bloqueadoHasta = bloqueadoHasta))
            registrar(TipoActividad.SESION_FALLIDA, "Contraseña incorrecta para ${usuario.correo}")
            val restantes = PoliticaAcceso.MAX_INTENTOS - intentos
            throw IllegalArgumentException(
                if (bloqueadoHasta > 0) {
                    "Demasiados intentos fallidos. Cuenta bloqueada por ${PoliticaAcceso.BLOQUEO_MS / 1000} segundos."
                } else {
                    "Correo o contraseña incorrectos. Te quedan $restantes intentos."
                }
            )
        }

        db.usuarios().actualizar(usuario.copy(intentosFallidos = 0, bloqueadoHasta = 0))
        autorActual = usuario.nombre
        registrar(TipoActividad.SESION_INICIADA, "${usuario.nombre} inició sesión (${enumSeguro(usuario.rol, Rol.CLIENTE).etiqueta})")
        usuario.aDominio()
    }

    /** Genera un código de 6 dígitos válido por 5 minutos. Devuelve el código para enviarlo por notificación. */
    suspend fun solicitarCodigoRecuperacion(correo: String): Resultado<String> = operacion {
        require(Validaciones.esCorreoValido(correo)) { "Ingresa un correo válido" }
        val usuario = db.usuarios().buscarPorCorreo(correo.trim().lowercase())
            ?: throw IllegalArgumentException("No existe una cuenta con ese correo")
        val codigo = Seguridad.generarCodigo()
        db.usuarios().actualizar(
            usuario.copy(
                hashCodigo = Seguridad.hash(codigo, usuario.sal),
                codigoExpiraEn = reloj() + PoliticaAcceso.VIGENCIA_CODIGO_MS,
                intentosCodigo = 0
            )
        )
        registrar(TipoActividad.CONTRASENA_RECUPERACION, "Se envió un código de recuperación a ${usuario.correo}")
        codigo
    }

    /** Cambia la contraseña si el código es correcto y no ha expirado (máximo 3 intentos por código). */
    suspend fun restablecerContrasena(correo: String, codigo: String, nuevaContrasena: String): Resultado<Unit> =
        operacion {
            require(Validaciones.esCodigoRecuperacion(codigo)) { "El código debe tener 6 dígitos" }
            require(Validaciones.esContrasenaSegura(nuevaContrasena)) {
                "La contraseña debe tener al menos ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, con letras y números"
            }
            val usuario = db.usuarios().buscarPorCorreo(correo.trim().lowercase())
                ?: throw IllegalArgumentException("No existe una cuenta con ese correo")
            val hashCodigo = usuario.hashCodigo ?: throw IllegalStateException("Primero solicita un código de recuperación")
            check(reloj() <= usuario.codigoExpiraEn) { "El código expiró. Solicita uno nuevo." }
            check(usuario.intentosCodigo < PoliticaAcceso.MAX_INTENTOS_CODIGO) {
                "Demasiados intentos con este código. Solicita uno nuevo."
            }
            if (!Seguridad.verificar(codigo.trim(), usuario.sal, hashCodigo)) {
                db.usuarios().actualizar(usuario.copy(intentosCodigo = usuario.intentosCodigo + 1))
                throw IllegalArgumentException("Código incorrecto")
            }
            val nuevaSal = Seguridad.generarSal()
            db.usuarios().actualizar(
                usuario.copy(
                    sal = nuevaSal,
                    hashContrasena = Seguridad.hash(nuevaContrasena, nuevaSal),
                    hashCodigo = null,
                    codigoExpiraEn = 0,
                    intentosCodigo = 0,
                    intentosFallidos = 0,
                    bloqueadoHasta = 0
                )
            )
            registrar(TipoActividad.CONTRASENA_RESTABLECIDA, "${usuario.correo} restableció su contraseña")
        }

    /** Crea una cuenta de cliente (y su ficha de cliente si aún no existe). */
    suspend fun registrarCuentaCliente(cliente: Cliente, contrasena: String): Resultado<Usuario> = operacion {
        require(Validaciones.esContrasenaSegura(contrasena)) {
            "La contraseña debe tener al menos ${Validaciones.LARGO_MINIMO_CONTRASENA} caracteres, con letras y números"
        }
        val datos = validarCliente(cliente)
        val correoCuenta = datos.correo.lowercase()
        require(db.usuarios().buscarPorCorreo(correoCuenta) == null) { "Ya existe una cuenta con ese correo" }

        val usuario = db.withTransaction {
            val existente = db.clientes().buscarPorCorreo(datos.correo)
            val clienteId = existente?.id ?: db.clientes().insertar(
                ClienteEntity(
                    nombre = datos.nombre,
                    telefono = datos.telefono,
                    correo = datos.correo,
                    direccion = datos.direccion,
                    preferencias = datos.preferencias,
                    registradoEn = reloj()
                )
            )
            val sal = Seguridad.generarSal()
            val entidad = UsuarioEntity(
                nombre = datos.nombre,
                correo = correoCuenta,
                hashContrasena = Seguridad.hash(contrasena, sal),
                sal = sal,
                rol = Rol.CLIENTE.name,
                clienteId = clienteId
            )
            entidad.copy(id = db.usuarios().insertar(entidad))
        }
        autorActual = usuario.nombre
        registrar(TipoActividad.CLIENTE_CREADO, "${usuario.nombre} creó su cuenta de cliente", clienteId = usuario.clienteId)
        usuario.aDominio()
    }

    // ------------------------------------------------------------------
    // Clientes (CRUD)
    // ------------------------------------------------------------------

    private fun validarCliente(cliente: Cliente): Cliente {
        val nombre = cliente.nombre.trim()
        require(Validaciones.esNombreValido(nombre)) { "El nombre solo puede tener letras (mínimo 2)" }
        val telefono = Validaciones.formatearTelefono(cliente.telefono)
            ?: throw IllegalArgumentException("El teléfono debe ser un móvil chileno, por ejemplo 9 1234 5678")
        val correo = cliente.correo.trim()
        require(Validaciones.esCorreoValido(correo)) { "El correo no tiene un formato válido" }
        val direccion = cliente.direccion.trim()
        require(Validaciones.esDireccionValida(direccion)) { "La dirección debe incluir calle y número" }
        val preferencias = cliente.preferencias.trim()
        require(preferencias.length <= LARGO_MAXIMO_PREFERENCIAS) {
            "Las preferencias pueden tener hasta $LARGO_MAXIMO_PREFERENCIAS caracteres"
        }
        return cliente.copy(
            nombre = nombre,
            telefono = telefono,
            correo = correo,
            direccion = direccion,
            preferencias = preferencias
        )
    }

    /** Crea (id = 0) o actualiza un cliente. */
    suspend fun guardarCliente(cliente: Cliente): Resultado<Cliente> = operacion {
        val datos = validarCliente(cliente)
        val mismoCorreo = db.clientes().buscarPorCorreo(datos.correo)
        require(mismoCorreo == null || mismoCorreo.id == datos.id) { "Ya existe un cliente con el correo ${datos.correo}" }

        if (datos.id == 0L) {
            val nuevo = ClienteEntity(
                nombre = datos.nombre,
                telefono = datos.telefono,
                correo = datos.correo,
                direccion = datos.direccion,
                preferencias = datos.preferencias,
                registradoEn = reloj()
            )
            val id = db.clientes().insertar(nuevo)
            registrar(TipoActividad.CLIENTE_CREADO, "Se registró al cliente ${datos.nombre}", clienteId = id)
            nuevo.copy(id = id).aDominio()
        } else {
            val actual = db.clientes().obtener(datos.id) ?: throw IllegalArgumentException("El cliente ya no existe")
            val cuentaConCorreo = db.usuarios().buscarPorCorreo(datos.correo.lowercase())
            require(cuentaConCorreo == null || cuentaConCorreo.clienteId == datos.id) {
                "Ese correo ya lo usa otra cuenta"
            }
            val actualizado = actual.copy(
                nombre = datos.nombre,
                telefono = datos.telefono,
                correo = datos.correo,
                direccion = datos.direccion,
                preferencias = datos.preferencias
            )
            db.withTransaction {
                db.clientes().actualizar(actualizado)
                db.usuarios().actualizarDatosDeCliente(datos.id, datos.nombre, datos.correo.lowercase())
            }
            registrar(TipoActividad.CLIENTE_EDITADO, "Se actualizaron los datos de ${datos.nombre}", clienteId = datos.id)
            actualizado.aDominio()
        }
    }

    /** Elimina un cliente, su cuenta y sus pedidos finalizados. No se permite si tiene pedidos activos. */
    suspend fun eliminarCliente(id: Long): Resultado<Unit> = operacion {
        val cliente = db.clientes().obtener(id) ?: throw IllegalArgumentException("El cliente ya no existe")
        check(db.pedidos().contarActivosDeCliente(id) == 0) {
            "No se puede eliminar a ${cliente.nombre}: tiene pedidos activos"
        }
        db.withTransaction {
            db.pedidos().eliminarDeCliente(id)
            db.usuarios().eliminarDeCliente(id)
            db.clientes().eliminar(id)
        }
        registrar(TipoActividad.CLIENTE_ELIMINADO, "Se eliminó al cliente ${cliente.nombre}", clienteId = id)
    }

    // ------------------------------------------------------------------
    // Pedidos (CRUD y estados)
    // ------------------------------------------------------------------

    private suspend fun pedidoDominio(id: Long): Pedido? {
        val entidad = db.pedidos().obtener(id) ?: return null
        val cliente = db.clientes().obtener(entidad.clienteId)?.aDominio()
        val repartidor = entidad.repartidorId?.let { db.repartidores().obtener(it) }?.aDominio()
        return entidad.aDominio(cliente, repartidor)
    }

    private suspend fun obtenerPedidoEntidad(id: Long): PedidoEntity =
        db.pedidos().obtener(id) ?: throw IllegalArgumentException("El pedido ${codigoPedido(id)} ya no existe")

    private fun PedidoEntity.estadoActual(): EstadoPedido = enumSeguro(estado, EstadoPedido.EN_PREPARACION)

    /** Crea (id = 0) o edita un pedido. Solo se editan pedidos en preparación. */
    suspend fun guardarPedido(id: Long, datos: DatosPedido): Resultado<Pedido> = operacion {
        val cliente = db.clientes().obtener(datos.clienteId) ?: throw IllegalArgumentException("Selecciona un cliente")
        require(Validaciones.cantidadValida(datos.cantidad)) {
            "La cantidad debe estar entre ${Validaciones.RANGO_CANTIDAD.first} y ${Validaciones.RANGO_CANTIDAD.last}"
        }
        require(datos.extras.all { it in IngredientesExtra.disponibles }) { "Hay un ingrediente extra no válido" }
        require(datos.extras.size <= MAXIMO_EXTRAS) { "Puedes agregar hasta $MAXIMO_EXTRAS ingredientes extra" }
        val direccion = datos.direccion.trim()
        if (datos.entrega == PreferenciaEntrega.DOMICILIO) {
            require(Validaciones.esDireccionValida(direccion)) { "Para el despacho, ingresa calle y número" }
        }
        require(Validaciones.notasValidas(datos.notas)) {
            "Las notas pueden tener hasta ${Validaciones.LARGO_MAXIMO_NOTAS} caracteres"
        }
        val notas = datos.notas.trim().ifEmpty { null }
        val ahora = reloj()

        val idPedido = if (id == 0L) {
            val nuevoId = db.pedidos().insertar(
                PedidoEntity(
                    clienteId = cliente.id,
                    tipoPizza = datos.tipo.name,
                    tamano = datos.tamano.name,
                    extras = datos.extras.aTextoExtras(),
                    cantidad = datos.cantidad,
                    entrega = datos.entrega.name,
                    direccion = direccion,
                    notas = notas,
                    estado = EstadoPedido.EN_PREPARACION.name,
                    creadoEn = ahora,
                    actualizadoEn = ahora
                )
            )
            registrar(
                TipoActividad.PEDIDO_CREADO,
                "${codigoPedido(nuevoId)} para ${cliente.nombre}: ${datos.cantidad} x ${datos.tipo.etiqueta} ${datos.tamano.etiqueta}",
                nuevoId, cliente.id
            )
            nuevoId
        } else {
            val actual = obtenerPedidoEntidad(id)
            check(actual.estadoActual().puedeEditarse) { "Solo se pueden editar pedidos en preparación" }
            db.pedidos().actualizar(
                actual.copy(
                    clienteId = cliente.id,
                    tipoPizza = datos.tipo.name,
                    tamano = datos.tamano.name,
                    extras = datos.extras.aTextoExtras(),
                    cantidad = datos.cantidad,
                    entrega = datos.entrega.name,
                    direccion = direccion,
                    notas = notas,
                    actualizadoEn = ahora
                )
            )
            registrar(TipoActividad.PEDIDO_EDITADO, "${codigoPedido(id)} fue modificado", id, cliente.id)
            id
        }
        pedidoDominio(idPedido) ?: error("No se pudo leer el pedido guardado")
    }

    /** En preparación -> Listo. */
    suspend fun marcarListo(id: Long): Resultado<Pedido> = operacion {
        val actual = obtenerPedidoEntidad(id)
        check(actual.estadoActual() == EstadoPedido.EN_PREPARACION) { "El pedido no está en preparación" }
        db.pedidos().actualizar(actual.copy(estado = EstadoPedido.LISTO.name, actualizadoEn = reloj()))
        registrar(TipoActividad.PEDIDO_ESTADO, "${codigoPedido(id)}: En preparación → Listo", id, actual.clienteId)
        pedidoDominio(id) ?: error("No se pudo leer el pedido")
    }

    /** Listo -> Entregado, para pedidos que el cliente retira en el local. */
    suspend fun entregarEnLocal(id: Long): Resultado<Pedido> = operacion {
        val actual = obtenerPedidoEntidad(id)
        check(actual.estadoActual() == EstadoPedido.LISTO) { "El pedido aún no está listo" }
        check(actual.entrega == PreferenciaEntrega.RETIRO.name) { "Este pedido es para despacho a domicilio" }
        db.pedidos().actualizar(actual.copy(estado = EstadoPedido.ENTREGADO.name, actualizadoEn = reloj()))
        registrar(TipoActividad.ENTREGA_COMPLETADA, "${codigoPedido(id)} fue retirado en el local", id, actual.clienteId)
        pedidoDominio(id) ?: error("No se pudo leer el pedido")
    }

    /**
     * Listo -> En camino: asigna el repartidor disponible más cercano y registra la hora de salida
     * (con ella se calcula el avance de la entrega en tiempo real).
     */
    suspend fun despacharPedido(id: Long): Resultado<Pedido> = operacion {
        val actual = obtenerPedidoEntidad(id)
        check(actual.estadoActual() == EstadoPedido.LISTO) { "El pedido debe estar listo para despacharse" }
        check(actual.entrega == PreferenciaEntrega.DOMICILIO.name) { "Este pedido se retira en el local" }
        val repartidor = Despacho.elegirRepartidor(db.repartidores().listar().map { it.aDominio() })
            ?: throw IllegalStateException("No hay repartidores disponibles. Intenta cuando termine una entrega.")
        val ahora = reloj()
        db.withTransaction {
            db.pedidos().actualizar(
                actual.copy(
                    estado = EstadoPedido.EN_CAMINO.name,
                    repartidorId = repartidor.id,
                    salidaEn = ahora,
                    actualizadoEn = ahora
                )
            )
            val entidadRepartidor = db.repartidores().obtener(repartidor.id) ?: error("Repartidor no encontrado")
            db.repartidores().actualizar(entidadRepartidor.copy(pedidoAsignadoId = id))
        }
        registrar(
            TipoActividad.ENTREGA_INICIADA,
            "${codigoPedido(id)} salió a reparto con ${repartidor.nombre}",
            id, actual.clienteId
        )
        pedidoDominio(id) ?: error("No se pudo leer el pedido")
    }

    /** En camino -> Entregado y libera al repartidor. Lo llama el servicio de seguimiento. */
    suspend fun completarEntrega(id: Long): Resultado<Pedido> = operacion {
        val actual = obtenerPedidoEntidad(id)
        check(actual.estadoActual() == EstadoPedido.EN_CAMINO) { "El pedido no está en camino" }
        db.withTransaction {
            db.pedidos().actualizar(actual.copy(estado = EstadoPedido.ENTREGADO.name, actualizadoEn = reloj()))
            actual.repartidorId?.let { idRepartidor ->
                db.repartidores().obtener(idRepartidor)?.let { repartidor ->
                    db.repartidores().actualizar(
                        repartidor.copy(pedidoAsignadoId = null, entregasHoy = repartidor.entregasHoy + 1)
                    )
                }
            }
        }
        registrar(TipoActividad.ENTREGA_COMPLETADA, "${codigoPedido(id)} fue entregado", id, actual.clienteId)
        pedidoDominio(id) ?: error("No se pudo leer el pedido")
    }

    suspend fun cancelarPedido(id: Long): Resultado<Pedido> = operacion {
        val actual = obtenerPedidoEntidad(id)
        check(actual.estadoActual().puedeCancelarse) { "Solo se cancelan pedidos que no han salido del local" }
        db.pedidos().actualizar(actual.copy(estado = EstadoPedido.CANCELADO.name, actualizadoEn = reloj()))
        registrar(TipoActividad.PEDIDO_CANCELADO, "${codigoPedido(id)} fue cancelado", id, actual.clienteId)
        pedidoDominio(id) ?: error("No se pudo leer el pedido")
    }

    /** Elimina un pedido. No se permite mientras va en camino. */
    suspend fun eliminarPedido(id: Long): Resultado<Unit> = operacion {
        val actual = obtenerPedidoEntidad(id)
        check(actual.estadoActual().puedeEliminarse) { "No se puede eliminar un pedido que va en camino" }
        db.pedidos().eliminar(id)
        registrar(TipoActividad.PEDIDO_ELIMINADO, "${codigoPedido(id)} fue eliminado", id, actual.clienteId)
    }

    suspend fun contarEntregasDeCliente(clienteId: Long): Int =
        withContext(Dispatchers.IO) { db.pedidos().contarEntregadosDeCliente(clienteId) }

    // ------------------------------------------------------------------
    // Promociones
    // ------------------------------------------------------------------

    suspend fun crearPromocion(titulo: String, descripcion: String, descuento: Int): Resultado<Promocion> = operacion {
        val tituloLimpio = titulo.trim()
        require(tituloLimpio.length in 3..60) { "El título debe tener entre 3 y 60 caracteres" }
        require(descripcion.trim().length <= 160) { "La descripción puede tener hasta 160 caracteres" }
        require(descuento in 1..90) { "El descuento debe estar entre 1% y 90%" }
        val nueva = PromocionEntity(
            titulo = tituloLimpio,
            descripcion = descripcion.trim(),
            descuento = descuento,
            activa = true,
            creadaEn = reloj()
        )
        val id = db.promociones().insertar(nueva)
        registrar(TipoActividad.PROMOCION_CREADA, "Promoción \"$tituloLimpio\" ($descuento%)")
        nueva.copy(id = id).aDominio()
    }

    suspend fun cambiarEstadoPromocion(id: Long, activa: Boolean): Resultado<Promocion> = operacion {
        val actual = db.promociones().obtener(id) ?: throw IllegalArgumentException("La promoción ya no existe")
        val actualizada = actual.copy(activa = activa)
        db.promociones().actualizar(actualizada)
        registrar(
            TipoActividad.PROMOCION_ACTUALIZADA,
            "Promoción \"${actual.titulo}\" ${if (activa) "activada" else "pausada"}"
        )
        actualizada.aDominio()
    }

    suspend fun eliminarPromocion(id: Long): Resultado<Unit> = operacion {
        val actual = db.promociones().obtener(id) ?: throw IllegalArgumentException("La promoción ya no existe")
        db.promociones().eliminar(id)
        registrar(TipoActividad.PROMOCION_ELIMINADA, "Promoción \"${actual.titulo}\" eliminada")
    }

    // ------------------------------------------------------------------
    // Red y sincronización (los informa el Broadcast Receiver)
    // ------------------------------------------------------------------

    fun registrarEstadoRed(descripcion: String) {
        _estadoRed.value = descripcion
    }

    /** Registra una sincronización y devuelve cuántos pedidos activos se sincronizaron. */
    fun registrarSincronizacion(): Int {
        _ultimaSincronizacion.value = Formato.hora(reloj())
        return pedidos.value.count { it.estado.activo }
    }

    // ------------------------------------------------------------------
    // Datos iniciales
    // ------------------------------------------------------------------

    /** Carga los datos de ejemplo la primera vez que se abre la aplicación (solo si la base está vacía). */
    suspend fun prepararDatosIniciales() {
        if (datosListos) return
        candadoSemilla.withLock {
            if (datosListos) return
            withContext(Dispatchers.IO) {
                if (db.usuarios().contar() == 0) sembrar()
            }
            datosListos = true
        }
    }

    private suspend fun sembrar() {
        val ahora = reloj()
        val dia = 24 * 60 * 60 * 1000L
        val minuto = 60_000L
        db.withTransaction {
            val idJuanito = db.clientes().insertar(
                ClienteEntity(
                    nombre = "Juanito Pérez", telefono = "+56 9 1234 5678", correo = "juan.perez@yahoo.com",
                    direccion = "Los Aromos 245, Illapel", preferencias = "Masa delgada, sin cebolla",
                    registradoEn = ahora - 2 * dia
                )
            )
            val idEnrique = db.clientes().insertar(
                ClienteEntity(
                    nombre = "Enrique Fuentealba", telefono = "+56 9 8765 4321", correo = "kike@gmail.cl",
                    direccion = "Pasaje El Molle 1180, Illapel", preferencias = "Pide familiar los viernes",
                    registradoEn = ahora - dia
                )
            )

            val salAdmin = Seguridad.generarSal()
            db.usuarios().insertar(
                UsuarioEntity(
                    nombre = "Administrador", correo = "admin@pizzeria.cl",
                    hashContrasena = Seguridad.hash(CONTRASENA_DEMO_PERSONAL, salAdmin), sal = salAdmin,
                    rol = Rol.PERSONAL.name
                )
            )
            val salJuanito = Seguridad.generarSal()
            db.usuarios().insertar(
                UsuarioEntity(
                    nombre = "Juanito Pérez", correo = "juan.perez@yahoo.com",
                    hashContrasena = Seguridad.hash(CONTRASENA_DEMO_CLIENTE, salJuanito), sal = salJuanito,
                    rol = Rol.CLIENTE.name, clienteId = idJuanito
                )
            )

            db.repartidores().insertarTodos(
                listOf(
                    RepartidorEntity(nombre = "Carlos Rojas", telefono = "+56 9 4455 6677", vehiculo = "Moto", distanciaKm = 1.2),
                    RepartidorEntity(nombre = "Valentina Soto", telefono = "+56 9 3322 1100", vehiculo = "Bicicleta", distanciaKm = 0.8),
                    RepartidorEntity(nombre = "Matías Herrera", telefono = "+56 9 7788 9900", vehiculo = "Auto", distanciaKm = 2.5)
                )
            )

            db.pedidos().insertar(
                PedidoEntity(
                    clienteId = idJuanito, tipoPizza = TipoPizza.MARGARITA.name, tamano = Tamano.PERSONAL.name,
                    extras = "", cantidad = 1, entrega = PreferenciaEntrega.RETIRO.name, direccion = "",
                    notas = null, estado = EstadoPedido.ENTREGADO.name,
                    creadoEn = ahora - dia, actualizadoEn = ahora - dia
                )
            )
            db.pedidos().insertar(
                PedidoEntity(
                    clienteId = idJuanito, tipoPizza = TipoPizza.CUATRO_QUESOS.name, tamano = Tamano.FAMILIAR.name,
                    extras = listOf("Queso extra").aTextoExtras(), cantidad = 1,
                    entrega = PreferenciaEntrega.DOMICILIO.name, direccion = "Los Aromos 245, Illapel",
                    notas = "Tocar el timbre dos veces", estado = EstadoPedido.EN_PREPARACION.name,
                    creadoEn = ahora - 5 * minuto, actualizadoEn = ahora - 5 * minuto
                )
            )
            db.pedidos().insertar(
                PedidoEntity(
                    clienteId = idEnrique, tipoPizza = TipoPizza.PEPPERONI.name, tamano = Tamano.MEDIANA.name,
                    extras = "", cantidad = 2, entrega = PreferenciaEntrega.DOMICILIO.name,
                    direccion = "Pasaje El Molle 1180, Illapel", notas = null, estado = EstadoPedido.LISTO.name,
                    creadoEn = ahora - 3 * minuto, actualizadoEn = ahora - 3 * minuto
                )
            )

            db.promociones().insertar(
                PromocionEntity(
                    titulo = "Martes 2x1 en pizzas medianas",
                    descripcion = "Todos los martes, lleva dos pizzas medianas al precio de una.",
                    descuento = 50, activa = true, creadaEn = ahora - dia
                )
            )
            db.promociones().insertar(
                PromocionEntity(
                    titulo = "10% en tu tercera compra",
                    descripcion = "Cada tres pedidos entregados recibes un 10% de descuento.",
                    descuento = 10, activa = true, creadaEn = ahora - dia
                )
            )

            db.actividades().insertar(
                ActividadEntity(
                    fecha = ahora, tipo = TipoActividad.SISTEMA.name,
                    descripcion = "Se cargaron los datos iniciales de la pizzería", autor = "Sistema"
                )
            )
        }
    }

    companion object {
        const val LARGO_MAXIMO_PREFERENCIAS = 200
        const val MAXIMO_EXTRAS = 5

        /** Cuentas de demostración (se documentan en el README). */
        const val CONTRASENA_DEMO_PERSONAL = "Pizza2026"
        const val CONTRASENA_DEMO_CLIENTE = "Cliente2026"

        @Volatile
        private var instancia: RepositorioPizzeria? = null

        /** Instancia única, compartida por pantallas, servicio, Content Provider y Broadcast Receiver. */
        fun obtener(context: Context): RepositorioPizzeria =
            instancia ?: synchronized(this) {
                instancia ?: RepositorioPizzeria(PizzeriaDatabase.crear(context)).also { instancia = it }
            }
    }
}
