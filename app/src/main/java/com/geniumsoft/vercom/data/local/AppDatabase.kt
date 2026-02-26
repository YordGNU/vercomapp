package com.geniumsoft.vercom.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.geniumsoft.vercom.data.local.converters.DateConverter
import com.geniumsoft.vercom.data.local.dao.AuditoriaDao
import com.geniumsoft.vercom.data.local.dao.CategoriaDao
import com.geniumsoft.vercom.data.local.dao.OperacionDao
import com.geniumsoft.vercom.data.local.dao.OperacionDetalleDao
import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.local.dao.SaldoProductoDao
import com.geniumsoft.vercom.data.local.dao.SaldoTurnoDao
import com.geniumsoft.vercom.data.local.dao.SesionDao
import com.geniumsoft.vercom.data.local.dao.SyncLogDao
import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.dao.UsuarioDao
import com.geniumsoft.vercom.data.local.entities.Auditoria
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SyncLog
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
import com.geniumsoft.vercom.data.local.entities.Sesion
import com.geniumsoft.vercom.data.local.entities.Turno
import com.geniumsoft.vercom.data.local.entities.Usuario

@Database(
    entities = [
        Producto::class,
        Categoria::class,
        Usuario::class,
        Sesion::class,
        Operacion::class,
        OperacionDetalle::class,
        SyncLog::class,
        Auditoria::class,
        Turno::class,
        SaldoTurno::class,
        SaldoProducto::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DateConverter::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun productoDao(): ProductoDao
    abstract fun categoriaDao(): CategoriaDao

    abstract fun usuarioDao(): UsuarioDao
    abstract fun sesionDao(): SesionDao

    abstract fun operacionDao(): OperacionDao
    abstract fun operacionDetalleDao(): OperacionDetalleDao
    abstract fun syncLogDao(): SyncLogDao
    abstract fun auditoriaDao(): AuditoriaDao
    abstract fun turnoDao(): TurnoDao
    abstract fun saldoturnoDao(): SaldoTurnoDao
    abstract fun saldoProductoDao(): SaldoProductoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "vercom_db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

}