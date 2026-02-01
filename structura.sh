#!/bin/bash

BASE="com/geniumsoft/vercom"
SRC="app/src/main/java/$BASE"

echo "Generando estructura COMPLETA del proyecto VERCOM..."

# ===========================
# CREAR CARPETAS
# ===========================

mkdir -p $SRC/core/extensions
mkdir -p $SRC/core/utils
mkdir -p $SRC/core/constants

mkdir -p $SRC/di

mkdir -p $SRC/data/local/dao
mkdir -p $SRC/data/local/entities
mkdir -p $SRC/data/local/migrations

mkdir -p $SRC/data/remote/api
mkdir -p $SRC/data/remote/dto

mkdir -p $SRC/data/repository/interfaces
mkdir -p $SRC/data/repository/impl

mkdir -p $SRC/domain/models
mkdir -p $SRC/domain/usecases
mkdir -p $SRC/domain/mappers

mkdir -p $SRC/ui/components
mkdir -p $SRC/ui/dialogs
mkdir -p $SRC/ui/adapters

mkdir -p $SRC/ui/features/login
mkdir -p $SRC/ui/features/productos
mkdir -p $SRC/ui/features/operaciones
mkdir -p $SRC/ui/features/scanner
mkdir -p $SRC/ui/features/ajustes

mkdir -p app/src/main/res/layout
mkdir -p app/src/main/res/drawable
mkdir -p app/src/main/res/values
mkdir -p app/src/main/res/xml

# ===========================
# ARCHIVOS BASE
# ===========================

# VercomApp.kt
cat <<EOF > $SRC/VercomApp.kt
package com.geniumsoft.vercom

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class VercomApp : Application()
EOF

# AndroidManifest.xml
cat <<EOF > app/src/main/AndroidManifest.xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    package="com.geniumsoft.vercom">

    <application
        android:name=".VercomApp"
        android:allowBackup="true"
        android:supportsRtl="true"
        android:theme="@style/Theme.Material3.DayNight.NoActionBar">
    </application>

</manifest>
EOF

# ===========================
# NETWORK MODULE + API
# ===========================

cat <<EOF > $SRC/di/NetworkModule.kt
package com.geniumsoft.vercom.di

import com.geniumsoft.vercom.data.remote.api.ApiService
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private const val BASE_URL = "https://tu-api.com/"

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideApi(retrofit: Retrofit): ApiService =
        retrofit.create(ApiService::class.java)
}
EOF

cat <<EOF > $SRC/data/remote/api/ApiService.kt
package com.geniumsoft.vercom.data.remote.api

import retrofit2.http.GET

interface ApiService {
    @GET("productos")
    suspend fun getProductos(): List<String>
}
EOF

# ===========================
# ROOM DATABASE
# ===========================

cat <<EOF > $SRC/data/local/VercomDatabase.kt
package com.geniumsoft.vercom.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.local.entities.ProductoEntity

@Database(
    entities = [ProductoEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VercomDatabase : RoomDatabase() {
    abstract fun productoDao(): ProductoDao
}
EOF

cat <<EOF > $SRC/data/local/entities/ProductoEntity.kt
package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nombre: String,
    val precio: Double
)
EOF

cat <<EOF > $SRC/data/local/dao/ProductoDao.kt
package com.geniumsoft.vercom.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.geniumsoft.vercom.data.local.entities.ProductoEntity

@Dao
interface ProductoDao {

    @Query("SELECT * FROM productos")
    suspend fun getAll(): List<ProductoEntity>

    @Insert
    suspend fun insert(producto: ProductoEntity)
}
EOF

# ===========================
# HILT DATABASE MODULE
# ===========================

cat <<EOF > $SRC/di/DatabaseModule.kt
package com.geniumsoft.vercom.di

import android.content.Context
import androidx.room.Room
import com.geniumsoft.vercom.data.local.VercomDatabase
import com.geniumsoft.vercom.data.local.dao.ProductoDao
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
    fun provideDatabase(@ApplicationContext context: Context): VercomDatabase =
        Room.databaseBuilder(context, VercomDatabase::class.java, "vercom.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideProductoDao(db: VercomDatabase): ProductoDao = db.productoDao()
}
EOF

# ===========================
# REPOSITORY
# ===========================

cat <<EOF > $SRC/data/repository/interfaces/ProductoRepository.kt
package com.geniumsoft.vercom.data.repository.interfaces

import com.geniumsoft.vercom.data.local.entities.ProductoEntity

interface ProductoRepository {
    suspend fun getProductos(): List<ProductoEntity>
}
EOF

cat <<EOF > $SRC/data/repository/impl/ProductoRepositoryImpl.kt
package com.geniumsoft.vercom.data.repository.impl

import com.geniumsoft.vercom.data.local.dao.ProductoDao
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import javax.inject.Inject

class ProductoRepositoryImpl @Inject constructor(
    private val dao: ProductoDao
) : ProductoRepository {

    override suspend fun getProductos() = dao.getAll()
}
EOF

cat <<EOF > $SRC/di/RepositoryModule.kt
package com.geniumsoft.vercom.di

import com.geniumsoft.vercom.data.repository.impl.ProductoRepositoryImpl
import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    fun provideProductoRepository(
        impl: ProductoRepositoryImpl
    ): ProductoRepository = impl
}
EOF

# ===========================
# USECASE
# ===========================

cat <<EOF > $SRC/domain/usecases/GetProductosUseCase.kt
package com.geniumsoft.vercom.domain.usecases

import com.geniumsoft.vercom.data.repository.interfaces.ProductoRepository
import javax.inject.Inject

class GetProductosUseCase @Inject constructor(
    private val repo: ProductoRepository
) {
    suspend operator fun invoke() = repo.getProductos()
}
EOF

# ===========================
# UI — FEATURE PRODUCTOS
# ===========================

cat <<EOF > $SRC/ui/features/productos/ProductosViewModel.kt
package com.geniumsoft.vercom.ui.features.productos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geniumsoft.vercom.domain.usecases.GetProductosUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class ProductosViewModel @Inject constructor(
    private val getProductos: GetProductosUseCase
) : ViewModel() {

    fun cargarProductos() {
        viewModelScope.launch {
            val lista = getProductos()
            println(lista)
        }
    }
}
EOF

cat <<EOF > $SRC/ui/features/productos/ProductosFragment.kt
package com.geniumsoft.vercom.ui.features.productos

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.geniumsoft.vercom.databinding.FragmentProductosBinding
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ProductosFragment : Fragment() {

    private lateinit var binding: FragmentProductosBinding
    private val viewModel: ProductosViewModel by viewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        binding = FragmentProductosBinding.inflate(inflater, container, false)
        return binding.root
    }
}
EOF

cat <<EOF > app/src/main/res/layout/fragment_productos.xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:orientation="vertical"
    android:padding="16dp"
    android:layout_width="match_parent"
    android:layout_height="match_parent">

    <TextView
        android:text="Pantalla de Productos"
        android:textSize="20sp"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"/>

</LinearLayout>
EOF

echo "Proyecto VERCOM COMPLETO generado con éxito."