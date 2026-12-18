package com.pizzeria.datos.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/*
 * DAOs: las consultas SQL de cada tabla. Las funciones "observar" devuelven un Flow que Room
 * vuelve a emitir automáticamente cada vez que la tabla cambia (actualización en tiempo real).
 */

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Insert
    suspend fun insertar(usuario: UsuarioEntity): Long

    @Update
    suspend fun actualizar(usuario: UsuarioEntity)

    @Query("UPDATE usuarios SET nombre = :nombre, correo = :correo WHERE clienteId = :clienteId")
    suspend fun actualizarDatosDeCliente(clienteId: Long, nombre: String, correo: String)

    @Query("DELETE FROM usuarios WHERE clienteId = :clienteId")
    suspend fun eliminarDeCliente(clienteId: Long)
}

@Dao
interface ClienteDao {
    @Query("SELECT * FROM clientes ORDER BY nombre COLLATE NOCASE")
    fun observar(): Flow<List<ClienteEntity>>

    @Query("SELECT * FROM clientes WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): ClienteEntity?

    @Query("SELECT * FROM clientes WHERE LOWER(correo) = LOWER(:correo) LIMIT 1")
    suspend fun buscarPorCorreo(correo: String): ClienteEntity?

    @Insert
    suspend fun insertar(cliente: ClienteEntity): Long

    @Update
    suspend fun actualizar(cliente: ClienteEntity)

    @Query("DELETE FROM clientes WHERE id = :id")
    suspend fun eliminar(id: Long)
}

@Dao
interface PedidoDao {
    @Query("SELECT * FROM pedidos ORDER BY creadoEn DESC")
    fun observar(): Flow<List<PedidoEntity>>

    @Query("SELECT * FROM pedidos WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): PedidoEntity?

    @Insert
    suspend fun insertar(pedido: PedidoEntity): Long

    @Update
    suspend fun actualizar(pedido: PedidoEntity)

    @Query("DELETE FROM pedidos WHERE id = :id")
    suspend fun eliminar(id: Long)

    @Query("DELETE FROM pedidos WHERE clienteId = :clienteId")
    suspend fun eliminarDeCliente(clienteId: Long)

    @Query("SELECT COUNT(*) FROM pedidos WHERE clienteId = :clienteId AND estado IN ('EN_PREPARACION', 'LISTO', 'EN_CAMINO')")
    suspend fun contarActivosDeCliente(clienteId: Long): Int

    @Query("SELECT COUNT(*) FROM pedidos WHERE clienteId = :clienteId AND estado = 'ENTREGADO'")
    suspend fun contarEntregadosDeCliente(clienteId: Long): Int
}

@Dao
interface RepartidorDao {
    @Query("SELECT * FROM repartidores ORDER BY distanciaKm")
    fun observar(): Flow<List<RepartidorEntity>>

    @Query("SELECT * FROM repartidores ORDER BY distanciaKm")
    suspend fun listar(): List<RepartidorEntity>

    @Query("SELECT * FROM repartidores WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): RepartidorEntity?

    @Insert
    suspend fun insertarTodos(repartidores: List<RepartidorEntity>)

    @Update
    suspend fun actualizar(repartidor: RepartidorEntity)
}

@Dao
interface ActividadDao {
    @Query("SELECT * FROM actividades ORDER BY fecha DESC, id DESC LIMIT 500")
    fun observar(): Flow<List<ActividadEntity>>

    @Insert
    suspend fun insertar(actividad: ActividadEntity): Long
}

@Dao
interface PromocionDao {
    @Query("SELECT * FROM promociones ORDER BY creadaEn DESC")
    fun observar(): Flow<List<PromocionEntity>>

    @Query("SELECT * FROM promociones WHERE id = :id LIMIT 1")
    suspend fun obtener(id: Long): PromocionEntity?

    @Insert
    suspend fun insertar(promocion: PromocionEntity): Long

    @Update
    suspend fun actualizar(promocion: PromocionEntity)

    @Query("DELETE FROM promociones WHERE id = :id")
    suspend fun eliminar(id: Long)
}
