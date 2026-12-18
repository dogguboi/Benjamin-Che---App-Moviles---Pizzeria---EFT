package com.pizzeria.datos.local

import com.pizzeria.datos.modelo.Actividad
import com.pizzeria.datos.modelo.Cliente
import com.pizzeria.datos.modelo.EstadoPedido
import com.pizzeria.datos.modelo.Pedido
import com.pizzeria.datos.modelo.PreferenciaEntrega
import com.pizzeria.datos.modelo.Promocion
import com.pizzeria.datos.modelo.Repartidor
import com.pizzeria.datos.modelo.Rol
import com.pizzeria.datos.modelo.Tamano
import com.pizzeria.datos.modelo.TipoActividad
import com.pizzeria.datos.modelo.TipoPizza
import com.pizzeria.datos.modelo.Usuario
import com.pizzeria.datos.modelo.enumSeguro

/* Conversión entre las tablas de Room y los modelos que usa la aplicación. */

private const val SEPARADOR_EXTRAS = "|"

internal fun List<String>.aTextoExtras(): String = joinToString(SEPARADOR_EXTRAS)

internal fun String.aListaExtras(): List<String> =
    if (isBlank()) emptyList() else split(SEPARADOR_EXTRAS).filter { it.isNotBlank() }

internal fun UsuarioEntity.aDominio() = Usuario(
    id = id,
    nombre = nombre,
    correo = correo,
    rol = enumSeguro(rol, Rol.CLIENTE),
    clienteId = clienteId
)

internal fun ClienteEntity.aDominio() = Cliente(
    id = id,
    nombre = nombre,
    telefono = telefono,
    correo = correo,
    direccion = direccion,
    preferencias = preferencias,
    registradoEn = registradoEn
)

internal fun RepartidorEntity.aDominio() = Repartidor(
    id = id,
    nombre = nombre,
    telefono = telefono,
    vehiculo = vehiculo,
    distanciaKm = distanciaKm,
    pedidoAsignadoId = pedidoAsignadoId,
    entregasHoy = entregasHoy
)

internal fun PedidoEntity.aDominio(cliente: Cliente?, repartidor: Repartidor?) = Pedido(
    id = id,
    clienteId = clienteId,
    cliente = cliente,
    tipo = enumSeguro(tipoPizza, TipoPizza.MARGARITA),
    tamano = enumSeguro(tamano, Tamano.MEDIANA),
    extras = extras.aListaExtras(),
    cantidad = cantidad,
    entrega = enumSeguro(entrega, PreferenciaEntrega.DOMICILIO),
    direccion = direccion,
    notas = notas,
    estado = enumSeguro(estado, EstadoPedido.EN_PREPARACION),
    repartidor = repartidor,
    creadoEn = creadoEn,
    actualizadoEn = actualizadoEn,
    salidaEn = salidaEn
)

internal fun ActividadEntity.aDominio() = Actividad(
    id = id,
    fecha = fecha,
    tipo = enumSeguro(tipo, TipoActividad.SISTEMA),
    descripcion = descripcion,
    pedidoId = pedidoId,
    clienteId = clienteId,
    autor = autor
)

internal fun PromocionEntity.aDominio() = Promocion(
    id = id,
    titulo = titulo,
    descripcion = descripcion,
    descuento = descuento,
    activa = activa,
    creadaEn = creadaEn
)
