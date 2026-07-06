package com.geniumsoft.vercom.core.constants

object ApiConstants {
    // BASE URLs
    const val BASE_URL_PRODUCTION = "https://api.vercom.com/api/v1/"
    const val BASE_URL_STAGING = "https://staging-api.vercom.com/api/v1/"
    const val BASE_URL_LOCAL = "http://192.168.1.100:5000/api/v1/"

    // ENDPOINTS
    const val ENDPOINT_LOGIN = "auth/login"
    const val ENDPOINT_REFRESH_TOKEN = "auth/refresh"
    const val ENDPOINT_LOGOUT = "auth/logout"

    // PRODUCTOS
    const val ENDPOINT_PRODUCTOS = "productos"
    const val ENDPOINT_PRODUCTO_DETAIL = "productos/{id}"
    const val ENDPOINT_PRODUCTOS_SYNC = "productos/sync"

    // OPERACIONES/VENTAS
    const val ENDPOINT_OPERACIONES = "operaciones"
    const val ENDPOINT_OPERACION_CREATE = "operaciones/crear"
    const val ENDPOINT_OPERACION_DETAIL = "operaciones/{id}"
    const val ENDPOINT_OPERACION_FINALIZAR = "operaciones/{id}/finalizar"

    // CLIENTES
    const val ENDPOINT_CLIENTES = "clientes"
    const val ENDPOINT_CLIENTE_CREATE = "clientes/crear"
    const val ENDPOINT_CLIENTE_DETAIL = "clientes/{id}"

    // REPORTES
    const val ENDPOINT_REPORTES_DIARIOS = "reportes/diarios"
    const val ENDPOINT_REPORTES_SEMANALES = "reportes/semanales"
    const val ENDPOINT_REPORTES_MENSUALES = "reportes/mensuales"

    // CAJA
    const val ENDPOINT_CAJA_APERTURA = "caja/apertura"
    const val ENDPOINT_CAJA_CIERRE = "caja/cierre"
    const val ENDPOINT_CAJA_MOVIMIENTOS = "caja/movimientos"

    // PUNTOS DE VENTA
    const val ENDPOINT_PUNTOS = "puntos-venta"
    const val ENDPOINT_PUNTO_DETAIL = "puntos-venta/{id}"

    // TIMEOUT
    const val CONNECT_TIMEOUT = 30L
    const val READ_TIMEOUT = 30L
    const val WRITE_TIMEOUT = 30L
}
