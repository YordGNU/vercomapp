package com.geniumsoft.vercom.core.constants

object AppConstants {
    const val APP_VERSION = "1.0.0"
    const val MIN_SDK_VERSION = 24
    const val TARGET_SDK_VERSION = 36

    // SHARED PREFERENCES
    const val PREF_NAME = "vercom_prefs"
    const val PREF_TOKEN = "auth_token"
    const val PREF_USER_ID = "user_id"
    const val PREF_USER_NAME = "user_name"
    const val PREF_USER_EMAIL = "user_email"
    const val PREF_PUNTO_VENTA_ID = "punto_venta_id"
    const val PREF_LAST_SYNC = "last_sync"
    const val PREF_OFFLINE_MODE = "offline_mode"
    const val PREF_API_URL = "api_url"
    const val PREF_APP_SETTINGS = "app_settings"

    // DATABASE
    const val DB_NAME = "vercom.db"
    const val DB_VERSION = 1

    // NETWORK
    const val DEFAULT_TIMEOUT = 30L
    const val MAX_RETRIES = 3

    // PAGINATION
    const val PAGE_SIZE = 20
    const val INITIAL_PAGE = 1

    // TIME
    const val SYNC_INTERVAL_MINUTES = 5
    const val TOKEN_REFRESH_MINUTES = 50

    // CAJA
    const val DEFAULT_CAJA_APERTURA = 0.0

    // CARRITO
    const val MAX_ITEMS_CARRITO = 999
    const val MIN_CANTIDAD = 1

    // CÓDIGOS DE RESPUESTA
    const val SUCCESS = 200
    const val CREATED = 201
    const val BAD_REQUEST = 400
    const val UNAUTHORIZED = 401
    const val FORBIDDEN = 403
    const val NOT_FOUND = 404
    const val CONFLICT = 409
    const val INTERNAL_ERROR = 500
}
