package com.geniumsoft.vercom.di

import com.geniumsoft.vercom.data.local.AppDatabase
import com.geniumsoft.vercom.data.local.dao.AuditoriaDao
import com.geniumsoft.vercom.data.local.dao.CategoriaDao
import com.geniumsoft.vercom.data.local.dao.OperacionDao
import com.geniumsoft.vercom.data.local.dao.OperacionDetalleDao
import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.local.dao.SaldoProductoDao
import com.geniumsoft.vercom.data.local.dao.SesionDao
import com.geniumsoft.vercom.data.local.dao.SyncLogDao
import com.geniumsoft.vercom.data.local.dao.TurnoDao
import com.geniumsoft.vercom.data.local.dao.UnidadDao
import com.geniumsoft.vercom.data.local.dao.UsuarioDao
import com.geniumsoft.vercom.data.remote.api.OperacionApiService
import com.geniumsoft.vercom.data.remote.api.ProductoApiService
import com.geniumsoft.vercom.data.repository.interfaces.AuditoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.CategoriaRepository
import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SaldoProductoRepository
import com.geniumsoft.vercom.data.repository.interfaces.SesionRepository
import com.geniumsoft.vercom.data.repository.interfaces.SyncLogRepository
import com.geniumsoft.vercom.data.repository.interfaces.TurnoRepository
import com.geniumsoft.vercom.data.repository.interfaces.UnidadRepository
import com.geniumsoft.vercom.data.repository.interfaces.UsuarioRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {
    @Provides
    @Singleton
    fun provideProductosRepository(
        productoDao: ProductoDao,
        syncLogDao: SyncLogDao,
        apiService: ProductoApiService
    ): ProductoRepository =
        ProductoRepository(productoDao, syncLogDao, apiService)

    @Provides
    @Singleton
    fun provideCategoriaRepository(
        categoriaDao: CategoriaDao
    ): CategoriaRepository =
        CategoriaRepository(categoriaDao)

    @Provides
    @Singleton
    fun provideUnidadRepository(
        unidadDao: UnidadDao
    ): UnidadRepository =
        UnidadRepository(unidadDao)

    @Provides
    @Singleton
    fun provideUsuarioRepository(
        UsuarioDao: UsuarioDao
    ): UsuarioRepository =
        UsuarioRepository(UsuarioDao)

    @Provides
    @Singleton
    fun provideSesionRepository(
        SesionDao: SesionDao
    ): SesionRepository =
        SesionRepository(SesionDao)

    @Provides
    @Singleton
    fun provideAuditoriaRepository(
        auditoriaDao: AuditoriaDao
    ): AuditoriaRepository =
        AuditoriaRepository(auditoriaDao)

    @Provides
    @Singleton
    fun provideTurnoRepository(
        turnoDao: TurnoDao,
        saldoProductoDao: SaldoProductoDao
    ): TurnoRepository =
        TurnoRepository(turnoDao,saldoProductoDao)

    @Provides
    @Singleton
    fun provideSaldoProductoRepository(
        saldoProductoDao: SaldoProductoDao
    ): SaldoProductoRepository =
        SaldoProductoRepository(saldoProductoDao)

    @Provides
    @Singleton
    fun provideOperacionesRepository(
        db: AppDatabase,
        operacionDao: OperacionDao,
        productoDao: ProductoDao,
        turnoDao: TurnoDao,
        operacionDetalleDao: OperacionDetalleDao,
        syncLogDao: SyncLogDao,
        apiService: OperacionApiService,
        auditoriaRepository: AuditoriaRepository
    ): OperacionRepository =
        OperacionRepository(
            db,
            operacionDao,
            productoDao,
            turnoDao,
            operacionDetalleDao,
            syncLogDao,
            apiService,
            auditoriaRepository
        )

    @Provides
    @Singleton
    fun provideSyncLogRepository(
        syncLogDao: SyncLogDao
    ): SyncLogRepository =
        SyncLogRepository(syncLogDao)


}