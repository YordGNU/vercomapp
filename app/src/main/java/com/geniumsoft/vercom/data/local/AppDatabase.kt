package com.geniumsoft.vercom.data.local

import androidx.room.Database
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
import com.geniumsoft.vercom.data.local.dao.SyncLogDao
import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.entities.Auditoria
import com.geniumsoft.vercom.data.local.entities.Categoria
import com.geniumsoft.vercom.data.local.entities.Operacion
import com.geniumsoft.vercom.data.local.entities.OperacionDetalle
import com.geniumsoft.vercom.data.local.entities.Producto
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import com.geniumsoft.vercom.data.local.entities.SyncLog
import com.geniumsoft.vercom.data.local.entities.SaldoTurno
import com.geniumsoft.vercom.data.local.entities.Turno

@Database(
    entities = [
        Producto::class,
        Categoria::class,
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
    abstract fun operacionDao(): OperacionDao
    abstract fun operacionDetalleDao(): OperacionDetalleDao
    abstract fun syncLogDao(): SyncLogDao
    abstract fun auditoriaDao(): AuditoriaDao
    abstract fun turnoDao(): TurnoDao
    abstract fun saldoturnoDao(): SaldoTurnoDao
    abstract fun saldoProductoDao(): SaldoProductoDao
}