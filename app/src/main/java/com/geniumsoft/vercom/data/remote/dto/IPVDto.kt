package com.geniumsoft.vercom.data.remote.dto

data class IPVDto(
    val puntoVenta: String,
    val fecha: String,
    val productos: List<IPVProductoDto>,
    val totales: IPVTotalesDto
)

data class IPVProductoDto(
    val idExterno: Int,
    val nombre: String,
    val codigo: String,
    val unidad: String,
    val categoria: String,   // 🔑 Nuevo campo
    val saldoInicial: MovimientoDto,
    val entradas: MovimientoDto,
    val ventas: VentaDto,
    val devoluciones: MovimientoDto,
    val mermas: MovimientoDto,
    val saldoFinal: MovimientoDto
)

data class MovimientoDto(
    val cant: Double,
    val imp: Double
)

data class VentaDto(
    val cant: Double,
    val precio: Double,
    val imp: Double,
    val tipoPagoId: Int? = null
)

data class IPVTotalesDto(
    val saldoInicialImp: Double,
    val entradasImp: Double,
    val ventasImp: Double,
    val devolucionesImp: Double,
    val mermasImp: Double,
    val saldoFinalImp: Double
)

data class IPVJsonDto(
    val puntoVenta: Int,                     // 🔑 ID del punto de venta
    val fecha: String,                       // fecha del cierre
    val productos: List<IPVJsonProductoDto>, // lista de productos
    val totales: IPVTotalesDto               // totales globales
)


data class IPVJsonProductoDto(
    val idExterno: Int,
    val codigo: String,
    val unidadId: Int?,
    val categoriaId: Int?,
    val saldoInicial: MovimientoDto,
    val entradas: MovimientoDto,
    val ventas: List<VentaDto>,   // 🔑 ahora es lista
    val devoluciones: MovimientoDto,
    val mermas: MovimientoDto,
    val saldoFinal: MovimientoDto
)




