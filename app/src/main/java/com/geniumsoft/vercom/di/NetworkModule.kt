package com.geniumsoft.vercom.di

import com.geniumsoft.vercom.data.remote.api.MockInterceptor
import com.geniumsoft.vercom.data.remote.api.OperacionApiService
import com.geniumsoft.vercom.data.remote.api.ProductoApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // OKHTTP
    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor(MockInterceptor()) // si usas mock
            .build()

    // RETROFIT
    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://mock.api/") // cambiar cuando tengas API real
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    // API SERVICES
    @Provides
    @Singleton
    fun provideProductoApiService(retrofit: Retrofit): ProductoApiService =
        retrofit.create(ProductoApiService::class.java)

    @Provides
    @Singleton
    fun provideOperacionApiService(retrofit: Retrofit): OperacionApiService =
        retrofit.create(OperacionApiService::class.java)
}