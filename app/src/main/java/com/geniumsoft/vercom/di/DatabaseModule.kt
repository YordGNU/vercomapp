package com.geniumsoft.vercom.di

import android.content.Context
import androidx.room.Room
import com.geniumsoft.vercom.core.constants.AppConstants
import com.geniumsoft.vercom.data.local.VercomDatabase
import com.geniumsoft.vercom.data.local.dao.*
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
object DatabaseModule {

    @Provides
    @Singleton
    fun provideVercomDatabase(
        @ApplicationContext context: Context
    ): VercomDatabase {
        return Room.databaseBuilder(
            context,
            VercomDatabase::class.java,
            AppConstants.DB_NAME
        )
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    @Singleton
    fun provideProductoDao(database: VercomDatabase): ProductoDao {
        return database.productoDao()
    }

    @Provides
    @Singleton
    fun provideOperacionDao(database: VercomDatabase): OperacionDao {
        return database.operacionDao()
    }

    @Provides
    @Singleton
    fun provideClienteDao(database: VercomDatabase): ClienteDao {
        return database.clienteDao()
    }

    @Provides
    @Singleton
    fun provideCarritoDao(database: VercomDatabase): CarritoDao {
        return database.carritoDao()
    }
}
