package com.geniumsoft.vercom.data.remote.api

import android.content.Context
import android.content.SharedPreferences
import com.geniumsoft.vercom.core.constants.ApiConstants
import com.geniumsoft.vercom.core.constants.AppConstants
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(private val context: Context) {

    private val sharedPreferences: SharedPreferences = context.getSharedPreferences(
        AppConstants.PREF_NAME,
        Context.MODE_PRIVATE
    )

    private inner class AuthInterceptor : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val originalRequest = chain.request()
            val token = sharedPreferences.getString(AppConstants.PREF_TOKEN, null)

            val requestBuilder = originalRequest.newBuilder()
            if (token != null) {
                requestBuilder.header("Authorization", "Bearer $token")
            }
            requestBuilder.header("Content-Type", "application/json")

            return chain.proceed(requestBuilder.build())
        }
    }

    private val okHttpClient: OkHttpClient by lazy {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor())
            .addInterceptor(logging)
            .connectTimeout(ApiConstants.CONNECT_TIMEOUT, TimeUnit.SECONDS)
            .readTimeout(ApiConstants.READ_TIMEOUT, TimeUnit.SECONDS)
            .writeTimeout(ApiConstants.WRITE_TIMEOUT, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun getRetrofit(): Retrofit {
        val baseUrl = sharedPreferences.getString(
            AppConstants.PREF_API_URL,
            ApiConstants.BASE_URL_PRODUCTION
        ) ?: ApiConstants.BASE_URL_PRODUCTION

        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun getApiService(): ApiService {
        return getRetrofit().create(ApiService::class.java)
    }
}
