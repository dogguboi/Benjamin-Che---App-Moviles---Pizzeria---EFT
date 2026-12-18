package com.pizzeria.datos.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/** Base de datos local de la aplicación (archivo pizzeria.db en el teléfono). */
@Database(
    entities = [
        UsuarioEntity::class,
        ClienteEntity::class,
        PedidoEntity::class,
        RepartidorEntity::class,
        ActividadEntity::class,
        PromocionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PizzeriaDatabase : RoomDatabase() {
    abstract fun usuarios(): UsuarioDao
    abstract fun clientes(): ClienteDao
    abstract fun pedidos(): PedidoDao
    abstract fun repartidores(): RepartidorDao
    abstract fun actividades(): ActividadDao
    abstract fun promociones(): PromocionDao

    companion object {
        fun crear(context: Context): PizzeriaDatabase =
            Room.databaseBuilder(context.applicationContext, PizzeriaDatabase::class.java, "pizzeria.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
