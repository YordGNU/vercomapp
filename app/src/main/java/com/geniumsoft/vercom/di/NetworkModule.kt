package com.geniumsoft.vercom.di

import android.content.Context
import com.geniumsoft.vercom.data.remote.api.ApiClient
import com.geniumsoft.vercom.data.remote.api.ApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideApiClient(
        @ApplicationContext context: Context
    ): ApiClient {
        return ApiClient(context)
    }

    @Provides
    @Singleton
    fun provideApiService(apiClient: ApiClient): ApiService {
        return apiClient.getApiService()
    }
}
