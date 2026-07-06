package com.geniumsoft.vercom.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

// ==================== PRODUCTO ====================
@Entity(tableName = "productos")
data class ProductoEntity(
    @PrimaryKey val id: Int,
    val codigo: String,
    val nombre: String,
    val descripcion: String?,
    val precio: Double,
    val precioCosto: Double,
    val stock: Int,
    val stockMinimo: Int,
    val categoriaId: Int,
    val categoriaNombre: String,
    val unidadMedida: String,
    val activo: Boolean,
    val imagenUrl: String?,
    val fechaCreacion: String,
    val fechaActualizacion: String,
    val sincronizado: Boolean = true,
    val localId: Long = 0
)

// ==================== CLIENTE ====================
@Entity(tableName = "clientes")
data class ClienteEntity(
    @PrimaryKey val id: Int,
    val nombre: String,
    val apellido: String,
    val email: String?,
    val telefono: String?,
    val cedula: String?,
    val direccion: String?,
    val tipoCliente: String,
    val creditoDisponible: Double,
    val creditoLimite: Double,
    val activo: Boolean,
    val fechaCreacion: String,
    val sincronizado: Boolean = true
)

// ==================== OPERACIÓN ====================
@Entity(tableName = "operaciones")
data class OperacionEntity(
    @PrimaryKey val id: Int,
    val numero: String,
    val puntoVentaId: Int,
    val clienteId: Int?,
    val usuarioId: Int,
    val tipoOperacion: String,
    val estado: String,
    val subtotal: Double,
    val descuento: Double,
    val impuesto: Double,
    val total: Double,
    val medioPago: String,
    val fechaCreacion: String,
    val sincronizado: Boolean = false,
    val localId: Long = 0
)

// ==================== DETALLE OPERACIÓN ====================
@Entity(tableName = "detalles_operacion")
data class DetalleOperacionEntity(
    @PrimaryKey val id: Int,
    val operacionId: Int,
    val productoId: Int,
    val productoNombre: String,
    val cantidad: Int,
    val precioUnitario: Double,
    val descuento: Double,
    val subtotal: Double,
    val sincronizado: Boolean = false
)

// ==================== CARRITO ====================
@Entity(tableName = "carrito_items")
data class CarritoItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productoId: Int,
    val productoNombre: String,
    val precioUnitario: Double,
    val cantidad: Int,
    val descuento: Double = 0.0,
    val subtotal: Double
)

// ==================== CAJA ====================
@Entity(tableName = "caja")
data class CajaEntity(
    @PrimaryKey val id: Int,
    val puntoVentaId: Int,
    val usuarioId: Int,
    val montoInicial: Double,
    val montoCierre: Double?,
    val estado: String,
    val fechaApertura: String,
    val fechaCierre: String?,
    val sincronizado: Boolean = false
)

// ==================== USUARIO ====================
@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val id: Int,
    val nombreUsuario: String,
    val nombre: String,
    val email: String,
    val puntoVentaId: Int,
    val puntoVentaNombre: String,
    val roles: String, // JSON serializado
    val token: String,
    val expiraEn: String,
    val fechaLogin: String
)

// ==================== SINCRONIZACIÓN ====================
@Entity(tableName = "sync_pendiente")
data class SincronizacionPendienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tipo: String, // OPERACION, CLIENTE, PRODUCTO
    val idLocal: Long,
    val idServidor: Int?,
    val datos: String, // JSON serializado
    val estado: String, // PENDIENTE, ENVIANDO, FALLIDO
    val intentos: Int = 0,
    val fechaCreacion: String,
    val fechaIntento: String?
)
