package com.geniumsoft.vercom.ui.features.cierre

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.camera.video.MediaStoreOutputOptions
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.geniumsoft.vercom.data.remote.dto.IPVDto
import com.geniumsoft.vercom.data.remote.dto.IPVProductoDto
import com.geniumsoft.vercom.data.remote.dto.IPVTotalesDto
import com.geniumsoft.vercom.data.remote.dto.MovimientoDto
import com.geniumsoft.vercom.data.remote.dto.VentaDto
import com.geniumsoft.vercom.databinding.FragmentDetalleHistorialCierreBinding
import com.geniumsoft.vercom.ui.features.cierre.adapter.MovimientosInventarioAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenPagoAdapter
import com.geniumsoft.vercom.ui.features.cierre.adapter.ResumenTOperacionAdapter
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale

@AndroidEntryPoint
class DetalleHistorialCierreFragment : Fragment() {

    private var _binding: FragmentDetalleHistorialCierreBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DetalleHistorialCierreViewModel by viewModels()

    private lateinit var operacionesAdapter: ResumenTOperacionAdapter
    private lateinit var medioPagoAdapter: ResumenPagoAdapter
    private lateinit var inventarioAdapter: MovimientosInventarioAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDetalleHistorialCierreBinding.inflate(inflater, container, false)

        // 🔹 Usar tu adapter ya creado
        operacionesAdapter = ResumenTOperacionAdapter(mutableListOf())
        medioPagoAdapter = ResumenPagoAdapter(mutableListOf())
        inventarioAdapter = MovimientosInventarioAdapter()

        binding.recyclerOperaciones.adapter = operacionesAdapter
        binding.recyclerInventario.adapter = inventarioAdapter

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 🔹 Recuperar turnoId desde el Bundle (sin navArgs)
        val turnoId = arguments?.getInt("turnoId") ?: return
        viewModel.cargarDetallesDeCierre(turnoId)

        // 🔹 Observadores
        viewModel.turno.observe(viewLifecycleOwner) { turno ->
            val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

            val inicio = turno.saldoInicialFecha?.let { formato.format(it) } ?: "-"
            val fin = turno.saldoFinalFecha?.let { formato.format(it) } ?: "-"

            binding.tvSaldoInicial.text = "S.inicial: ${turno.saldoInicial}"
            binding.tvSaldoFinal.text = "S.final: ${turno.saldoFinal}"
            binding.tvObservaciones.text = turno.observaciones ?: ""
            binding.tvFechaInicio.text = "Inicio: ${inicio}"
            binding.tvFechaFin.text = "Fin: ${fin}"
        }

        // Observa el resultado del export
        viewModel.jsonExport.observe(viewLifecycleOwner) { json ->
            binding.txtJsonExport.text = json // mostrar en pantalla
        }

        // Botón para exportar
        binding.btnExportJson.setOnClickListener {
            val cierre = construirIPVDesdeTurno()
            val archivo = guardarJsonCierre(requireContext(), cierre)

            Toast.makeText(requireContext(), "Archivo generado: ${archivo.absolutePath}", Toast.LENGTH_LONG).show()
        }

        viewModel.resumenOperaciones.observe(viewLifecycleOwner) { resumen ->
            operacionesAdapter.apply {
                items.clear()
                items.addAll(resumen)
                notifyDataSetChanged()
            }
        }

        viewModel.resumen_metodopago.observe(viewLifecycleOwner) { resumen ->
            val adapter = ResumenPagoAdapter(resumen.toMutableList())
            binding.recyclerResumenMPago.layoutManager = LinearLayoutManager(requireContext())
            binding.recyclerResumenMPago.adapter = adapter
        }

        viewModel.movimientosInventario.observe(viewLifecycleOwner) { movimientos ->
            inventarioAdapter.submitList(movimientos)
        }
    }

    fun guardarJsonCierre(context: Context, ipv: IPVDto): File {
        val json = Gson().toJson(ipv)

        // Carpeta de reportes dentro del almacenamiento de la app
        val directorio = File(context.getExternalFilesDir(null), "reportes")
        if (!directorio.exists()) directorio.mkdirs()

        // Nombre del archivo con fecha
        val nombreArchivo = "ipv_${ipv.fecha.replace(":", "-")}.json"
        val archivo = File(directorio, nombreArchivo)

        archivo.writeText(json, Charsets.UTF_8)
        return archivo
    }

    private fun construirIPVDesdeTurno(): IPVDto {
        val turnoActual = viewModel.turno.value ?: return IPVDto("", "", emptyList(), IPVTotalesDto(0.0,0.0,0.0,0.0,0.0,0.0))
        val movimientos = viewModel.movimientosInventario.value ?: emptyList()
        val resumenOps = viewModel.resumenOperaciones.value ?: emptyList()

        // Obtener Punto de Venta y Operador desde Settings
        val prefs = requireContext().getSharedPreferences("settings", Context.MODE_PRIVATE)
        val puntoVenta = prefs.getString("puntoVenta", "SIN PV") ?: "SIN PV"
        val operador = prefs.getString("operadorInicial", "SIN OPERADOR") ?: "SIN OPERADOR"

        // Mapear productos a IPVProductoDto
        val productos = movimientos.map { saldo ->
            // Ventas
            val ventasOps = resumenOps.filter { it.tipoOperacion == 2 } // ejemplo: 2 = ventas
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val devolOps = resumenOps.filter { it.tipoOperacion == 3 } // ejemplo: 3 = devoluciones
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val entradasOps = resumenOps.filter { it.tipoOperacion == 1 } // ejemplo: 1 = entradas
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            val mermasOps = resumenOps.filter { it.tipoOperacion == 4 } // ejemplo: 4 = mermas
                .flatMap { it.detalles }
                .filter { it.productoSKU == saldo.codigo }

            IPVProductoDto(
                idExterno = saldo.productoId,
                saldoInicial = MovimientoDto(saldo.cantidadInicial, saldo.saldoInicial),
                entradas = MovimientoDto(
                    entradasOps.sumOf { it.cantidad },
                    entradasOps.sumOf { it.importe }
                ),
                ventas = VentaDto(
                    cant = ventasOps.sumOf { it.cantidad },
                    precio = if (ventasOps.isNotEmpty()) ventasOps.first().importe else 0.0,
                    imp = ventasOps.sumOf { it.importe }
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

}