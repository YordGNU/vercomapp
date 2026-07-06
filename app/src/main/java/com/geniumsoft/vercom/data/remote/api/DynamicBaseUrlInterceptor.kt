package com.geniumsoft.vercom.data.remote.api

import com.geniumsoft.vercom.core.utils.PreferencesHelper
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DynamicBaseUrlInterceptor @Inject constructor(
    private val prefs: PreferencesHelper
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        var request = chain.request()
        val apiUrl = prefs.apiUrl

        if (apiUrl.isNotEmpty()) {
            val newUrl = apiUrl.toHttpUrlOrNull()
            if (newUrl != null) {
                val newRequestUrl = request.url.newBuilder()
                    .scheme(newUrl.scheme)
                    .host(newUrl.host)
                    .port(newUrl.port)
                    .build()
                
                request = request.newBuilder()
                    .url(newRequestUrl)
                    .build()
            }
        }
        
        return chain.proceed(request)
    }
}
