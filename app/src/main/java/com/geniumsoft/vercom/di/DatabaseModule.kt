package com.geniumsoft.vercom.di

import android.content.Context
import androidx.room.Room
import com.geniumsoft.vercom.data.local.AppDatabase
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
import com.geniumsoft.vercom.data.local.entities.SaldoProducto
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // DATABASE
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext appContext: Context
    ): AppDatabase =
        Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "vercom_db"
        ).build()

    // DAOs
    @Provides fun provideProductoDao(db: AppDatabase): ProductoDao = db.productoDao()

    @Provides fun provideCategoriaDao(db: AppDatabase): CategoriaDao = db.categoriaDao()

    @Provides fun provideUsuarioDao(db: AppDatabase): UsuarioDao = db.usuarioDao()

    @Provides fun provideSesionDao(db: AppDatabase): SesionDao = db.sesionDao()

    @Provides fun provideOperacionDao(db: AppDatabase): OperacionDao = db.operacionDao()
    @Provides fun provideOperacionDetalleDao(db: AppDatabase): OperacionDetalleDao = db.operacionDetalleDao()
    @Provides fun provideSyncLogDao(db: AppDatabase): SyncLogDao = db.syncLogDao()
    @Provides fun provideAuditoriaDao(db: AppDatabase): AuditoriaDao = db.auditoriaDao()
    @Provides fun provideTurnoDao(db: AppDatabase): TurnoDao = db.turnoDao()
    @Provides fun provideSaldoTurnoDao(db: AppDatabase): SaldoTurnoDao = db.saldoturnoDao()
    @Provides fun provideSaldoProductoDao(db: AppDatabase): SaldoProductoDao = db.saldoProductoDao()
}