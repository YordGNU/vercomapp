package com.geniumsoft.vercom.ui.features.turno

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.core.utils.MapperUtil
import com.geniumsoft.vercom.core.utils.Utils.Companion.FormatoFechaDigit
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaHoraString
import com.geniumsoft.vercom.core.utils.Utils.Companion.toFechaString
import com.geniumsoft.vercom.data.remote.dto.IPVDto
import com.geniumsoft.vercom.data.remote.dto.IPVJsonDto
import com.geniumsoft.vercom.data.remote.dto.IPVJsonProductoDto
import com.geniumsoft.vercom.data.remote.dto.IPVProductoDto
import com.geniumsoft.vercom.data.remote.dto.IPVTotalesDto
import com.geniumsoft.vercom.data.remote.dto.MovimientoDto
import com.geniumsoft.vercom.data.remote.dto.VentaDto
import com.geniumsoft.vercom.databinding.FragmentDetalleHistorialCierreBinding
import com.geniumsoft.vercom.domain.models.ResumenPago
import com.geniumsoft.vercom.ui.features.productos.ProductosViewModel
import com.geniumsoft.vercom.ui.features.turno.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.turno.adapter.ResumenTOperacionAdapter
import com.google.gson.GsonBuilder
import dagger.hilt.android.AndroidEntryPoint
import jxl.Workbook
import jxl.format.Alignment
import jxl.format.Border
import jxl.format.BorderLineStyle
import jxl.format.Colour
import jxl.format.VerticalAlignment
import jxl.write.Label
import jxl.write.Number
import jxl.write.NumberFormats
import jxl.write.WritableCellFormat
import jxl.write.WritableFont
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@AndroidEntryPoint
class DetalleHistorialTurnoFragment : Fragment() {

    private var _binding: FragmentDetalleHistorialCierreBinding? = null
    private val binding get() = _binding!!
    private val viewModel: DetalleHistorialTurnoViewModel by activityViewModels()
    private val productoviewModel: ProductosViewModel by activityViewModels()
    private var archivoGenerado: File? = null

    private lateinit var inventarioAdapter: MovimientosInventarioAdapter
    private lateinit var resumenTOperacionAdapter: ResumenTOperacionAdapter
    private lateinit var resumenMPagoAdapter: ResumenPagoAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetalleHistorialCierreBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 🔹 Recuperar turnoId desde el Bundle (sin navArgs)
        val turnoId = arguments?.getInt("turnoId") ?: return
        viewModel.cargarDetallesDeCierre(turnoId)

        configurarRecyclerViews()
        configurarObservers()

        binding.btnExpJson.setOnClickListener {
            val ipvJson = generarIPVJson()   // 🔥 IPV JSON solo con IDs
            val file = exportarIPVJson(requireContext(), ipvJson)
            exportarYCompartirJson(requireContext(), file)

            Toast.makeText(
                requireContext(),
                "JSON generado y listo para compartir: ${file.name}",
                Toast.LENGTH_LONG
            ).show()
        }

        binding.btnExpExcel.setOnClickListener {
            val ipv = construirIPVDesdeTurno()
            val file = exportarIPVExcel(requireContext(), ipv, viewModel.resumen_metodopago.value)
            exportarYCompartirExcel(requireContext(), file)
        }
    }

    private fun exportarYCompartirJson(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(intent, "Compartir archivo JSON")
        )
    }

    private fun exportarYCompartirExcel(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.provider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(
            Intent.createChooser(intent, "Compartir archivo Excel")
        )
    }

    private fun configurarRecyclerViews() {
        // 🔹 Inicializa los adapters sin pasar listas
        resumenTOperacionAdapter = ResumenTOperacionAdapter()
        resumenMPagoAdapter = ResumenPagoAdapter()
        inventarioAdapter = MovimientosInventarioAdapter()

        binding.recyclerOperaciones.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = resumenTOperacionAdapter
        }

        binding.recyclerResumenMPago.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = resumenMPagoAdapter
        }

        binding.recyclerInventario.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = inventarioAdapter
        }
    }

    private fun configurarObservers() {
        viewModel.turno.observe(viewLifecycleOwner) { turno ->
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            val inicio = formato.format(turno.saldoInicialFecha)
            val fin = turno.saldoFinalFecha?.let { formato.format(it) } ?: "-"

            binding.tvSaldoInicial.text = "S.INICIAL: ${turno.saldoInicial}"
            binding.tvSaldoFinal.text = "S.FINAL: ${turno.saldoFinal ?: "-"}"
            binding.tvObservaciones.text = turno.observaciones ?: "-"
            binding.tvFechaInicio.text = "INICIO: $inicio"
            binding.tvFechaFin.text = "FIN: $fin"
        }

        viewModel.resumenOperaciones.observe(viewLifecycleOwner) { lista ->
            resumenTOperacionAdapter.setData(lista)
        }

        viewModel.resumen_metodopago.observe(viewLifecycleOwner) { lista ->
            resumenMPagoAdapter.setData(lista)
        }

        viewModel.movimientosInventario.observe(viewLifecycleOwner) { lista ->
            inventarioAdapter.submitList(lista)
        }

    }

    fun exportarIPVJson(context: Context, ipv: IPVJsonDto): File {
        val gson = GsonBuilder().setPrettyPrinting().create()
        val json = gson.toJson(ipv)

        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val punto = prefs.getString("puntoVentaNombre", "")
        val turnoActual = viewModel.turno.value
        val turnoID = turnoActual?.id
        val fecha = turnoActual?.saldoFinalFecha?.FormatoFechaDigit()

        val directorio =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!directorio.exists()) directorio.mkdirs()


        val nombreArchivo = "IPV_${punto}_TRN${turnoID}F${fecha}.json"
        val archivo = File(directorio, nombreArchivo)

        archivo.writeText(json, Charsets.UTF_8)
        return archivo
    }

    fun exportarIPVExcel(
        context: Context,
        ipv: IPVDto,
        resumenPagos: List<ResumenPago>? = null
    ): File {

        val downloads =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloads.exists()) downloads.mkdirs()

        val file = File(downloads, "IPV_${ipv.fecha.replace(":", "-")}.xls")

        val workbook = Workbook.createWorkbook(file)
        val sheet = workbook.createSheet("IPV", 0)

        // ============================
        // ESTILOS
        // ============================

        // Encabezado gris claro
        val headerFormat = WritableCellFormat().apply {
            setBackground(Colour.GRAY_25)
            setBorder(Border.ALL, BorderLineStyle.THIN)
            setAlignment(Alignment.CENTRE)
            setVerticalAlignment(VerticalAlignment.CENTRE)
            setWrap(true)
            setFont(WritableFont(WritableFont.ARIAL, 10, WritableFont.BOLD))
        }

        // Totales gris oscuro
        val totalFormat = WritableCellFormat().apply {
            setBackground(Colour.GRAY_50)
            setBorder(Border.ALL, BorderLineStyle.THIN)
            setAlignment(Alignment.CENTRE)
            setVerticalAlignment(VerticalAlignment.CENTRE)
            setFont(WritableFont(WritableFont.ARIAL, 10, WritableFont.BOLD))
        }

        // Subtotales pagos (azul suave)
        val subtotalPagoFormat = WritableCellFormat().apply {
            setBackground(Colour.ICE_BLUE)
            setBorder(Border.ALL, BorderLineStyle.THIN)
            setAlignment(Alignment.CENTRE)
            setVerticalAlignment(VerticalAlignment.CENTRE)
            setFont(WritableFont(WritableFont.ARIAL, 10, WritableFont.BOLD))
        }

        // Celdas normales
        val cellFormat = WritableCellFormat().apply {
            setBorder(Border.ALL, BorderLineStyle.THIN)
            setAlignment(Alignment.CENTRE)
            setVerticalAlignment(VerticalAlignment.CENTRE)
        }

        // Formato contable
        val moneyFormat = WritableCellFormat(NumberFormats.FLOAT).apply {
            setBorder(Border.ALL, BorderLineStyle.THIN)
            setAlignment(Alignment.CENTRE)
            setVerticalAlignment(VerticalAlignment.CENTRE)
        }

        var row = 0

        // ============================
        // ENCABEZADO GENERAL
        // ============================

        sheet.addCell(Label(0, row++, "IPV PUNTO DE VENTA: ${ipv.puntoVenta}"))
        sheet.addCell(Label(0, row++, "Fecha: ${ipv.fecha}"))
        row++

        // ============================
        // ENCABEZADOS DE TABLA
        // ============================

        val headers = listOf(
            "CÓDIGO", "NOMBRE", "U/M",
            "SI CANT", "SI IMP",
            "ENT CANT", "ENT IMP",
            "VEN CANT", "PRECIO", "VEN IMP",
            "DEV CANT", "DEV IMP",
            "MER CANT", "SF CANT", "SF IMP"
        )

        headers.forEachIndexed { col, title ->
            sheet.addCell(Label(col, row, title, headerFormat))
        }
        row++

        // ============================
        // FILAS DE PRODUCTOS
        // ============================

        ipv.productos.forEach { p ->
            val values = listOf(
                p.codigo,
                p.nombre ?: "",
                p.unidad,
                p.saldoInicial.cant,
                p.saldoInicial.imp,
                p.entradas.cant,
                p.entradas.imp,
                p.ventas.cant,
                p.ventas.precio,
                p.ventas.imp,
                p.devoluciones.cant,
                p.devoluciones.imp,
                p.mermas.cant,
                p.saldoFinal.cant,
                p.saldoFinal.imp
            )

            values.forEachIndexed { col, v ->
                when (v) {
                    is Int, is Double, is Float, is Long -> sheet.addCell(
                        Number(
                            col,
                            row,
                            v.toString().toDouble(),
                            moneyFormat
                        )
                    )

                    else -> sheet.addCell(Label(col, row, v.toString(), cellFormat))
                }
            }
            row++
        }

        // ============================
        // TOTALES
        // ============================

        val t = ipv.totales
        val totals = listOf(
            "TOTALES", "", "",
            "", t.saldoInicialImp,
            "", t.entradasImp,
            "", "", t.ventasImp,
            "", t.devolucionesImp,
            "",
            "", t.saldoFinalImp
        )

        totals.forEachIndexed { col, v ->
            if (v is Int || v is Double) {
                sheet.addCell(Number(col, row, v.toString().toDouble(), totalFormat))
            } else {
                sheet.addCell(Label(col, row, v.toString(), totalFormat))
            }
        }

        // ============================
        // AUTOAJUSTE REAL AL CONTENIDO
        // ============================

        val maxColumnsIPV = headers.size   // 16 columnas
        val maxWidthIPV = IntArray(maxColumnsIPV) { 0 }

        // 1) Medir contenido más largo por columna
        for (r in 0 until sheet.rows) {

            val rowCells = sheet.getRow(r)   // Array<Cell>

            for (c in 0 until maxColumnsIPV) {

                // PROTECCIÓN ANTI-CRASH
                if (c >= rowCells.size) continue

                val cell = rowCells[c]
                val text = cell.contents ?: ""

                if (text.length > maxWidthIPV[c]) {
                    maxWidthIPV[c] = text.length
                }
            }
        }

        // 2) Aplicar factor de escala y límite
        for (c in 0 until maxColumnsIPV) {
            val scaled = (maxWidthIPV[c] * 1.2).toInt()   // factor de escala
            val limited = minOf(scaled, 40)               // límite máximo
            sheet.setColumnView(c, limited)
        }


        // ============================
        // HOJA 2: PAGOS
        // ============================

        if (!resumenPagos.isNullOrEmpty()) {
            val sheetPagos = workbook.createSheet("Pagos", 1)
            var r = 0

            sheetPagos.addCell(Label(0, r++, "Desglose por tipo de pago (Ventas)"))

            val headersPagos = listOf("TIPO PAGO", "PRODUCTO", "CANT", "PRECIO", "IMPORTE")
            headersPagos.forEachIndexed { col, title ->
                sheetPagos.addCell(Label(col, r, title, headerFormat))
            }
            r++

            resumenPagos.forEach { pago ->
                pago.detalles.forEach { d ->
                    val values = listOf(
                        pago.metodo_pago,
                        d.productoNombre,
                        d.cantidad,
                        d.precio,
                        d.importe
                    )

                    values.forEachIndexed { col, v ->
                        when (v) {
                            is Int, is Double -> sheetPagos.addCell(
                                Number(
                                    col,
                                    r,
                                    v.toString().toDouble(),
                                    moneyFormat
                                )
                            )

                            else -> sheetPagos.addCell(Label(col, r, v.toString(), cellFormat))
                        }
                    }
                    r++
                }

                // Subtotal por tipo de pago
                sheetPagos.addCell(Label(0, r, "Subtotal ${pago.metodo_pago}", subtotalPagoFormat))
                sheetPagos.addCell(Number(4, r, pago.totalImporte, subtotalPagoFormat))
                r++
            }


            val maxColumnsPagos = 5   // TIPO PAGO, PRODUCTO, CANT, PRECIO, IMPORTE
            val maxWidthPagos = IntArray(maxColumnsPagos) { 0 }

            // 1) Medir contenido más largo por columna
            for (r in 0 until sheetPagos.rows) {

                val rowCells = sheetPagos.getRow(r)   // <-- ESTO devuelve Array<Cell>

                for (c in 0 until maxColumnsPagos) {

                    // PROTECCIÓN ANTI-CRASH
                    if (c >= rowCells.size) continue

                    val cell = rowCells[c]
                    val text = cell.contents ?: ""

                    if (text.length > maxWidthPagos[c]) {
                        maxWidthPagos[c] = text.length
                    }
                }
            }

            // 2) Aplicar factor de escala y límite
            for (c in 0 until maxColumnsPagos) {
                val scaled = (maxWidthPagos[c] * 1.2).toInt()
                val limited = minOf(scaled, 40)
                sheetPagos.setColumnView(c, limited)
            }

        }

        // ============================
        // HOJAS POR CATEGORÍA
        // ============================

        val productosPorCategoria = ipv.productos.groupBy { it.categoria }

        productosPorCategoria.forEach { (categoria, listaProductos) ->
            val sheetCat = workbook.createSheet("Cat_${categoria}", workbook.numberOfSheets)
            var r = 0

            // Encabezado
            sheetCat.addCell(Label(0, r++, "Categoría: $categoria"))

            val headersCat = listOf(
                "CÓDIGO", "NOMBRE", "U/M",
                "SI CANT", "SI IMP",
                "ENT CANT", "ENT IMP",
                "VEN CANT", "PRECIO", "VEN IMP",
                "DEV CANT", "DEV IMP",
                "MER CANT", "SF CANT", "SF IMP"
            )

            headersCat.forEachIndexed { col, title ->
                sheetCat.addCell(Label(col, r, title, headerFormat))
            }
            r++

            // Filas de productos de esa categoría
            listaProductos.forEach { p ->
                val values = listOf(
                    p.codigo,
                    p.nombre ?: "",
                    p.unidad,
                    p.saldoInicial.cant,
                    p.saldoInicial.imp,
                    p.entradas.cant,
                    p.entradas.imp,
                    p.ventas.cant,
                    p.ventas.precio,
                    p.ventas.imp,
                    p.devoluciones.cant,
                    p.devoluciones.imp,
                    p.mermas.cant,
                    p.saldoFinal.cant,
                    p.saldoFinal.imp
                )

                values.forEachIndexed { col, v ->
                    when (v) {
                        is Int, is Double, is Float, is Long -> sheetCat.addCell(
                            Number(col, r, v.toString().toDouble(), moneyFormat)
                        )

                        else -> sheetCat.addCell(Label(col, r, v.toString(), cellFormat))
                    }
                }
                r++
            }

            // Subtotal por categoría
            val totalImp = listaProductos.sumOf { it.saldoFinal.imp }
            sheetCat.addCell(Label(0, r, "Subtotal $categoria", subtotalPagoFormat))
            sheetCat.addCell(Number(14, r, totalImp, subtotalPagoFormat))
        }


        workbook.write()
        workbook.close()

        return file
    }

    private fun construirIPVDesdeTurno(): IPVDto {
        val turnoActual = viewModel.turno.value ?: return IPVDto(
            "",
            "",
            emptyList(),
            IPVTotalesDto(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        )
        val movimientos = viewModel.movimientosInventario.value ?: emptyList()
        val resumenOps = viewModel.resumenOperaciones.value ?: emptyList()

        // Obtener Punto de Venta y Operador desde Settings
        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val puntoVenta = prefs.getString("puntoVenta", "SIN PV") ?: "SIN PV"
        val operador = prefs.getString("operadorInicial", "SIN OPERADOR") ?: "SIN OPERADOR"

        // Mapear productos a IPVProductoDto
        val productos = movimientos.map { saldo ->

            val ventasOps = resumenOps.filter { it.tipoOperacion == 2 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val devolOps = resumenOps.filter { it.tipoOperacion == 3 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val entradasOps = resumenOps.filter { it.tipoOperacion == 1 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val mermasOps = resumenOps.filter { it.tipoOperacion == 4 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val unidad = MapperUtil.obtenerNombreUnidad(
                saldo.unidad,
                viewModel.unidadesLocal.value
            )

            val categoria = MapperUtil.obtenerNombreCategoria(
                saldo.categoria,
                viewModel.categoriasLocal.value
            )

            IPVProductoDto(
                idExterno = saldo.productoId,
                nombre = saldo.nombre,
                codigo = saldo.codigo,
                unidad = unidad,
                categoria = categoria,
                saldoInicial = MovimientoDto(saldo.cantidadInicial, saldo.saldoInicial),
                entradas = MovimientoDto(
                    entradasOps.sumOf { it.cantidad },
                    entradasOps.sumOf { it.importe }
                ),
                ventas = VentaDto(
                    cant = ventasOps.sumOf { it.cantidad },
                    precio = saldo.precio,
                    imp = ventasOps.sumOf { it.importe },
                    tipoPagoId = null,
                ),
                devoluciones = MovimientoDto(
                    devolOps.sumOf { it.cantidad },
                    devolOps.sumOf { it.importe }
                ),
                mermas = MovimientoDto(
                    mermasOps.sumOf { it.cantidad },
                    mermasOps.sumOf { it.importe }
                ),
                saldoFinal = MovimientoDto(saldo.cantidadFinal, saldo.saldoFinal)
            )
        }

        // Calcular totales globales
        val totales = IPVTotalesDto(
            saldoInicialImp = movimientos.sumOf { it.saldoInicial },
            entradasImp = resumenOps.filter { it.tipoOperacion == 1 }.sumOf { it.totalImporte },
            ventasImp = resumenOps.filter { it.tipoOperacion == 2 }.sumOf { it.totalImporte },
            devolucionesImp = resumenOps.filter { it.tipoOperacion == 3 }.sumOf { it.totalImporte },
            mermasImp = resumenOps.filter { it.tipoOperacion == 4 }.sumOf { it.totalImporte },
            saldoFinalImp = movimientos.sumOf { it.saldoFinal }
        )

        return IPVDto(
            puntoVenta = puntoVenta,
            fecha = turnoActual.saldoFinalFecha.toString(),
            productos = productos,
            totales = totales
        )
    }

    private fun generarIPVJson(): IPVJsonDto {
        val turnoActual = viewModel.turno.value ?: return IPVJsonDto(
            puntoVenta = 0,
            fecha = "",
            productos = emptyList(),
            totales = IPVTotalesDto(0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        )

        val movimientos = viewModel.movimientosInventario.value ?: emptyList()
        val resumenOps = viewModel.resumenOperaciones.value ?: emptyList()

        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val puntoVentaId = prefs.getInt("puntoVentaId", -1)

        val productos = movimientos.map { saldo ->

            val entradasOps = resumenOps.filter { it.tipoOperacion == 1 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val ventasOps = resumenOps.filter { it.tipoOperacion == 2 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val devolOps = resumenOps.filter { it.tipoOperacion == 3 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val mermasOps = resumenOps.filter { it.tipoOperacion == 4 }
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            // 🔑 Agrupar ventas por tipoPagoId
            val ventasList = ventasOps.groupBy { it.tipoPagoId }.map { (tipoPagoId, ops) ->
                VentaDto(
                    cant = ops.sumOf { it.cantidad },
                    precio = saldo.precio,
                    imp = ops.sumOf { it.importe },
                    tipoPagoId = tipoPagoId ?: 1 // fallback a efectivo si viene null
                )
            }

            IPVJsonProductoDto(
                idExterno = saldo.productoId,
                codigo = saldo.codigo,
                unidadId = saldo.unidad,
                categoriaId = saldo.categoria,
                saldoInicial = MovimientoDto(saldo.cantidadInicial, saldo.saldoInicial),
                entradas = MovimientoDto(
                    entradasOps.sumOf { it.cantidad },
                    entradasOps.sumOf { it.importe }
                ),
                ventas = ventasList, // 🔑 lista de ventas por tipoPagoId
                devoluciones = MovimientoDto(
                    devolOps.sumOf { it.cantidad },
                    devolOps.sumOf { it.importe }
                ),
                mermas = MovimientoDto(
                    mermasOps.sumOf { it.cantidad },
                    mermasOps.sumOf { it.importe }
                ),
                saldoFinal = MovimientoDto(saldo.cantidadFinal, saldo.saldoFinal)
            )
        }

        val totales = IPVTotalesDto(
            saldoInicialImp = movimientos.sumOf { it.saldoInicial },
            entradasImp = resumenOps.filter { it.tipoOperacion == 1 }.sumOf { it.totalImporte },
            ventasImp = resumenOps.filter { it.tipoOperacion == 2 }.sumOf { it.totalImporte },
            devolucionesImp = resumenOps.filter { it.tipoOperacion == 3 }.sumOf { it.totalImporte },
            mermasImp = resumenOps.filter { it.tipoOperacion == 4 }.sumOf { it.totalImporte },
            saldoFinalImp = movimientos.sumOf { it.saldoFinal }
        )

        return IPVJsonDto(
            puntoVenta = puntoVentaId,
            fecha = turnoActual.saldoFinalFecha?.toFechaString() ?: "",
            productos = productos,
            totales = totales
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}