package com.geniumsoft.vercom.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.geniumsoft.vercom.data.local.dao.*
import com.geniumsoft.vercom.data.local.entities.*
import com.geniumsoft.vercom.core.constants.AppConstants

@Database(
    entities = [
        ProductoEntity::class,
        ClienteEntity::class,
        OperacionEntity::class,
        DetalleOperacionEntity::class,
        CarritoItemEntity::class,
        CajaEntity::class,
        UsuarioEntity::class,
        SincronizacionPendienteEntity::class
    ],
    version = AppConstants.DB_VERSION,
    exportSchema = false
)
abstract class VercomDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
    abstract fun operacionDao(): OperacionDao
    abstract fun clienteDao(): ClienteDao
    abstract fun carritoDao(): CarritoDao

    companion object {
        @Volatile
        private var instance: VercomDatabase? = null

        fun getInstance(context: Context): VercomDatabase {
            return instance ?: synchronized(this) {
                instance ?: createDatabase(context).also { instance = it }
            }
        }

        private fun createDatabase(context: Context): VercomDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                VercomDatabase::class.java,
                AppConstants.DB_NAME
            )
                .fallbackToDestructiveMigration()
                .build()
        }
    }
}
