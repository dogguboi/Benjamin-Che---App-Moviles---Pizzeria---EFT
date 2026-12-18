package com.pizzeria.datos.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/*
 * Tablas de la base de datos Room. Los enums se guardan como texto (su nombre) para que
 * la base de datos sea fácil de leer y no dependa del orden de los valores.
 */

/** Usuarios que pueden iniciar sesión. La contraseña se guarda como hash + sal, nunca en texto plano. */
@Entity(tableName = "usuarios", indices = [Index(value = ["correo"], unique = true)])
data class UsuarioEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val correo: String,
    val hashContrasena: String,
    val sal: String,
    val rol: String,
    val clienteId: Long? = null,
    val intentosFallidos: Int = 0,
    val bloqueadoHasta: Long = 0,
    val hashCodigo: String? = null,
    val codigoExpiraEn: Long = 0,
    val intentosCodigo: Int = 0
)

@Entity(tableName = "clientes", indices = [Index(value = ["correo"])])
data class ClienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val telefono: String,
    val correo: String,
    val direccion: String,
    val preferencias: String,
    val registradoEn: Long
)

@Entity(tableName = "pedidos", indices = [Index(value = ["clienteId"]), Index(value = ["estado"])])
data class PedidoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val clienteId: Long,
    val tipoPizza: String,
    val tamano: String,
    val extras: String,
    val cantidad: Int,
    val entrega: String,
    val direccion: String,
    val notas: String?,
    val estado: String,
    val repartidorId: Long? = null,
    val creadoEn: Long,
    val actualizadoEn: Long,
    val salidaEn: Long? = null
)

@Entity(tableName = "repartidores")
data class RepartidorEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val telefono: String,
    val vehiculo: String,
    val distanciaKm: Double,
    val pedidoAsignadoId: Long? = null,
    val entregasHoy: Int = 0
)

/** Historial de actividades (registro de interacciones y transacciones). */
@Entity(
    tableName = "actividades",
    indices = [Index(value = ["fecha"]), Index(value = ["pedidoId"]), Index(value = ["clienteId"])]
)
data class ActividadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fecha: Long,
    val tipo: String,
    val descripcion: String,
    val pedidoId: Long? = null,
    val clienteId: Long? = null,
    val autor: String
)

@Entity(tableName = "promociones")
data class PromocionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titulo: String,
    val descripcion: String,
    val descuento: Int,
    val activa: Boolean,
    val creadaEn: Long
)
