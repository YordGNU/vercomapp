package com.geniumsoft.vercom.data.remote.dto

import com.google.gson.annotations.SerializedName

// ==================== LOGIN ====================
data class LoginRequest(
    @SerializedName("usuario")
    val usuario: String,
    @SerializedName("contrasena")
    val contrasena: String,
    @SerializedName("punto_venta_id")
    val puntoVentaId: Int? = null
)

data class LoginResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String,
    @SerializedName("data")
    val data: TokenData?
)

data class TokenData(
    @SerializedName("token")
    val token: String,
    @SerializedName("usuario_id")
    val usuarioId: Int,
    @SerializedName("nombre_usuario")
    val nombreUsuario: String,
    @SerializedName("email")
    val email: String,
    @SerializedName("punto_venta_id")
    val puntoVentaId: Int,
    @SerializedName("punto_venta_nombre")
    val puntoVentaNombre: String,
    @SerializedName("roles")
    val roles: List<String>,
    @SerializedName("expira_en")
    val expiraEn: String
)

// ==================== PRODUCTOS ====================
data class ProductoResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("codigo")
    val codigo: String,
    @SerializedName("nombre")
    val nombre: String,
    @SerializedName("descripcion")
    val descripcion: String?,
    @SerializedName("precio")
    val precio: Double,
    @SerializedName("precio_costo")
    val precioCosto: Double,
    @SerializedName("stock")
    val stock: Int,
    @SerializedName("stock_minimo")
    val stockMinimo: Int,
    @SerializedName("categoria_id")
    val categoriaId: Int,
    @SerializedName("categoria_nombre")
    val categoriaNombre: String,
    @SerializedName("unidad_medida")
    val unidadMedida: String,
    @SerializedName("activo")
    val activo: Boolean,
    @SerializedName("imagen_url")
    val imagenUrl: String?,
    @SerializedName("fecha_creacion")
    val fechaCreacion: String,
    @SerializedName("fecha_actualizacion")
    val fechaActualizacion: String
)

data class ProductosListResponse(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String,
    @SerializedName("data")
    val data: List<ProductoResponse>,
    @SerializedName("total")
    val total: Int,
    @SerializedName("pagina")
    val pagina: Int
)

// ==================== CLIENTES ====================
data class ClienteResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("nombre")
    val nombre: String,
    @SerializedName("apellido")
    val apellido: String,
    @SerializedName("email")
    val email: String?,
    @SerializedName("telefono")
    val telefono: String?,
    @SerializedName("cedula")
    val cedula: String?,
    @SerializedName("direccion")
    val direccion: String?,
    @SerializedName("tipo_cliente")
    val tipoCliente: String,
    @SerializedName("credito_disponible")
    val creditoDisponible: Double,
    @SerializedName("credito_limite")
    val creditoLimite: Double,
    @SerializedName("activo")
    val activo: Boolean,
    @SerializedName("fecha_creacion")
    val fechaCreacion: String
)

data class ClienteCreateRequest(
    @SerializedName("nombre")
    val nombre: String,
    @SerializedName("apellido")
    val apellido: String,
    @SerializedName("email")
    val email: String?,
    @SerializedName("telefono")
    val telefono: String?,
    @SerializedName("cedula")
    val cedula: String?,
    @SerializedName("tipo_cliente")
    val tipoCliente: String = "MINORISTA"
)

// ==================== OPERACIONES/VENTAS ====================
data class OperacionCreateRequest(
    @SerializedName("punto_venta_id")
    val puntoVentaId: Int,
    @SerializedName("cliente_id")
    val clienteId: Int?,
    @SerializedName("tipo_operacion")
    val tipoOperacion: String, // VENTA, DEVOLUCION, etc.
    @SerializedName("detalles")
    val detalles: List<DetalleOperacionRequest>,
    @SerializedName("descuento_total")
    val descuentoTotal: Double = 0.0,
    @SerializedName("impuesto")
    val impuesto: Double,
    @SerializedName("total")
    val total: Double,
    @SerializedName("medio_pago")
    val medioPago: String, // EFECTIVO, TARJETA, CREDITO
    @SerializedName("observaciones")
    val observaciones: String? = null
)

data class DetalleOperacionRequest(
    @SerializedName("producto_id")
    val productoId: Int,
    @SerializedName("cantidad")
    val cantidad: Int,
    @SerializedName("precio_unitario")
    val precioUnitario: Double,
    @SerializedName("descuento_linea")
    val descuentoLinea: Double = 0.0,
    @SerializedName("subtotal")
    val subtotal: Double
)

data class OperacionResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("numero")
    val numero: String,
    @SerializedName("punto_venta_id")
    val puntoVentaId: Int,
    @SerializedName("cliente_id")
    val clienteId: Int?,
    @SerializedName("usuario_id")
    val usuarioId: Int,
    @SerializedName("tipo_operacion")
    val tipoOperacion: String,
    @SerializedName("estado")
    val estado: String,
    @SerializedName("subtotal")
    val subtotal: Double,
    @SerializedName("descuento")
    val descuento: Double,
    @SerializedName("impuesto")
    val impuesto: Double,
    @SerializedName("total")
    val total: Double,
    @SerializedName("medio_pago")
    val medioPago: String,
    @SerializedName("fecha_creacion")
    val fechaCreacion: String,
    @SerializedName("detalles")
    val detalles: List<DetalleOperacionResponse>
)

data class DetalleOperacionResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("operacion_id")
    val operacionId: Int,
    @SerializedName("producto_id")
    val productoId: Int,
    @SerializedName("producto_nombre")
    val productoNombre: String,
    @SerializedName("cantidad")
    val cantidad: Int,
    @SerializedName("precio_unitario")
    val precioUnitario: Double,
    @SerializedName("descuento")
    val descuento: Double,
    @SerializedName("subtotal")
    val subtotal: Double
)

// ==================== CAJA ====================
data class CajaAperturaRequest(
    @SerializedName("punto_venta_id")
    val puntoVentaId: Int,
    @SerializedName("monto_inicial")
    val montoInicial: Double
)

data class CajaCierreRequest(
    @SerializedName("caja_id")
    val cajaId: Int,
    @SerializedName("monto_cierre")
    val montoCierre: Double,
    @SerializedName("diferencia")
    val diferencia: Double
)

data class CajaResponse(
    @SerializedName("id")
    val id: Int,
    @SerializedName("punto_venta_id")
    val puntoVentaId: Int,
    @SerializedName("usuario_id")
    val usuarioId: Int,
    @SerializedName("monto_inicial")
    val montoInicial: Double,
    @SerializedName("monto_cierre")
    val montoCierre: Double?,
    @SerializedName("estado")
    val estado: String, // ABIERTA, CERRADA
    @SerializedName("fecha_apertura")
    val fechaApertura: String,
    @SerializedName("fecha_cierre")
    val fechaCierre: String?
)

// ==================== REPORTES ====================
data class ReporteResponse(
    @SerializedName("total_ventas")
    val totalVentas: Double,
    @SerializedName("total_operaciones")
    val totalOperaciones: Int,
    @SerializedName("total_clientes")
    val totalClientes: Int,
    @SerializedName("productos_vendidos")
    val productosVendidos: Int,
    @SerializedName("medio_pago_distribucion")
    val medioPagoDistribucion: Map<String, Double>,
    @SerializedName("top_productos")
    val topProductos: List<ProductoTopResponse>,
    @SerializedName("fecha_inicio")
    val fechaInicio: String,
    @SerializedName("fecha_fin")
    val fechaFin: String
)

data class ProductoTopResponse(
    @SerializedName("producto_id")
    val productoId: Int,
    @SerializedName("nombre")
    val nombre: String,
    @SerializedName("cantidad_vendida")
    val cantidadVendida: Int,
    @SerializedName("ingresos_totales")
    val ingresosTotales: Double
)

// ==================== RESPUESTA GENÉRICA ====================
data class GenericResponse<T>(
    @SerializedName("success")
    val success: Boolean,
    @SerializedName("message")
    val message: String,
    @SerializedName("data")
    val data: T?,
    @SerializedName("error")
    val error: String? = null
)
