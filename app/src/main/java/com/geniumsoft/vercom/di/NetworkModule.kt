package com.geniumsoft.vercom.di

import android.content.Context
import com.geniumsoft.vercom.core.utils.PreferencesHelper
import com.geniumsoft.vercom.data.remote.api.ApiService
import com.geniumsoft.vercom.data.remote.api.DynamicBaseUrlInterceptor
import com.geniumsoft.vercom.data.remote.api.OperacionApiService
import com.geniumsoft.vercom.data.remote.api.ProductoApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.inject.Singleton
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun providePreferencesHelper(@ApplicationContext context: Context): PreferencesHelper =
        PreferencesHelper(context)

    @Provides
    @Singleton
    fun provideOkHttpClient(
        dynamicBaseUrlInterceptor: DynamicBaseUrlInterceptor
    ): OkHttpClient {
        // Implementación que acepta todos los certificados (similar a RetrofitClient)
        // Útil para desarrollo con APIs locales. 
        val trustAllCerts = arrayOf<TrustManager>(
            object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) {}
                override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            }
        )

        val sslContext = SSLContext.getInstance("SSL")
        sslContext.init(null, trustAllCerts, SecureRandom())

        return OkHttpClient.Builder()
            .sslSocketFactory(sslContext.socketFactory, trustAllCerts[0] as X509TrustManager)
            .hostnameVerifier { _, _ -> true }
            .addInterceptor(dynamicBaseUrlInterceptor)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, prefs: PreferencesHelper): Retrofit {
        // URL base inicial (se sobreescribe con el interceptor dinámico)
        val initialUrl = if (prefs.apiUrl.isNotEmpty()) {
            if (prefs.apiUrl.endsWith("/")) prefs.apiUrl else "${prefs.apiUrl}/"
        } else {
            "https://fallback.api/" 
        }

        return Retrofit.Builder()
            .baseUrl(initialUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideApiService(retrofit: Retrofit): ApiService =
        retrofit.create(ApiService::class.java)

    @Provides
    @Singleton
    fun provideProductoApiService(retrofit: Retrofit): ProductoApiService =
        retrofit.create(ProductoApiService::class.java)

    @Provides
    @Singleton
    fun provideOperacionApiService(retrofit: Retrofit): OperacionApiService =
        retrofit.create(OperacionApiService::class.java)
}
