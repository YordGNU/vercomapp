package com.geniumsoft.vercom.di

import com.geniumsoft.vercom.data.repository.interfaces.OperacionRepository
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import com.geniumsoft.vercom.domain.usecases.operacion.GetOperacionesUseCase
import com.geniumsoft.vercom.domain.usecases.producto.GetProductosUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    fun provideGetProductosUseCase(
        repo: ProductoRepository
    ): GetProductosUseCase = GetProductosUseCase(repo)

    @Provides
    fun provideGetOperacionesUseCase(
        repo: OperacionRepository
    ): GetOperacionesUseCase = GetOperacionesUseCase(repo)

    /*@Provides
    fun provideRegistrarAuditoriaUseCase(
        repo: AuditoriaRepository
    ): RegistrarAuditoriaUseCase = RegistrarAuditoriaUseCase(repo)*/
}