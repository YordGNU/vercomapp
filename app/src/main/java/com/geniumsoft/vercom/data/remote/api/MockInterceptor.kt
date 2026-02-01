package com.geniumsoft.vercom.data.remote.api

import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

class MockInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()

        // Simulamos respuesta JSON
        val json = """
            {
              "idExterno": "srv-${System.currentTimeMillis()}",
              "nombre": "Producto sincronizado",
              "precio": 99.99,
              "stock": 10
            }
        """.trimIndent()

        return Response.Builder()
            .code(200)
            .message("OK")
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .body(
                json
                    .toResponseBody("application/json".toMediaTypeOrNull())
            )
            .build()

    }
}