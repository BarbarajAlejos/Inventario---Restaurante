package com.inventario.backend.service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inventario.backend.model.Documento;
import com.inventario.backend.model.InventarioDiario;
import com.inventario.backend.model.Producto;
import com.inventario.backend.model.RecetaDetalle;
import com.inventario.backend.model.VentaDetalle;
import com.inventario.backend.repository.DocumentoRepository;
import com.inventario.backend.repository.InventarioDiarioRepository;
import com.inventario.backend.repository.ProductoRepository;
import com.inventario.backend.repository.RecetaDetalleRepository;
import com.inventario.backend.repository.VentaDetalleRepository;

@Service
public class InventarioDiarioService {

    @Autowired
    private DocumentoRepository documentoRepository;

    @Autowired
    private VentaDetalleRepository ventaDetalleRepository;

    @Autowired
    private RecetaDetalleRepository recetaDetalleRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private InventarioDiarioRepository inventarioDiarioRepository;

    /**
     * Calcula y guarda el inventario de TODOS los productos para una fecha dada.
     * Suma automáticamente todos los turnos/documentos de ese día.
     */
    public List<InventarioDiario> calcularInventarioDelDia(LocalDate fecha) {

        // 1. Cuánto se consumió de cada producto (ingrediente) ese día
        Map<Long, Integer> consumoPorProducto = calcularConsumoDelDia(fecha);

        // 2. Por cada producto que existe en el sistema, calculamos su inventario
        List<Producto> todosLosProductos = productoRepository.findAll();
        List<InventarioDiario> resultado = new java.util.ArrayList<>();

        for (Producto producto : todosLosProductos) {
            Integer stockInicial = obtenerStockDelDiaAnterior(fecha, producto.getId());
            Integer entradas = 0; // por ahora no manejamos compras/ingresos, queda en 0
            Integer salidas = consumoPorProducto.getOrDefault(producto.getId(), 0);
            Integer stockFinal = stockInicial + entradas - salidas;

            InventarioDiario registro = new InventarioDiario();
            registro.setFecha(fecha);
            registro.setProducto(producto);
            registro.setStockInicial(stockInicial);
            registro.setEntradas(entradas);
            registro.setSalidas(salidas);
            registro.setStockFinal(stockFinal);

            resultado.add(inventarioDiarioRepository.save(registro));
        }

        return resultado;
    }

    /**
     * Suma cuántas unidades de cada PRODUCTO (ingrediente base) se consumieron
     * en una fecha, revisando todos los documentos/turnos de ese día.
     */
    private Map<Long, Integer> calcularConsumoDelDia(LocalDate fecha) {
        Map<Long, Integer> consumo = new HashMap<>();

        List<Documento> documentosDelDia = documentoRepository.findByFecha(fecha);

        for (Documento documento : documentosDelDia) {
            List<VentaDetalle> ventas = ventaDetalleRepository.findByDocumentoId(documento.getId());

            for (VentaDetalle venta : ventas) {
                Long productoVendibleId = venta.getProductoVendible().getId();
                Integer cantidadVendida = venta.getCantidadVendida();

                List<RecetaDetalle> receta = recetaDetalleRepository
                        .findByProductoVendibleId(productoVendibleId);

                for (RecetaDetalle lineaReceta : receta) {
                    Long productoId = lineaReceta.getProducto().getId();
                    int cantidadConsumida = lineaReceta.getCantidad() * cantidadVendida;

                    consumo.merge(productoId, cantidadConsumida, Integer::sum);
                }
            }
        }

        return consumo;
    }

    /**
     * Busca el stock final del día anterior para un producto.
     * Si no existe registro previo (ej: es el primer día), devuelve 0.
     */
    private Integer obtenerStockDelDiaAnterior(LocalDate fecha, Long productoId) {
    LocalDate diaAnterior = fecha.minusDays(1);
    Optional<InventarioDiario> registroAnterior = inventarioDiarioRepository
            .findByFechaAndProductoId(diaAnterior, productoId);

    if (registroAnterior.isPresent()) {
        return registroAnterior.get().getStockFinal();
    }

    // Si no hay historial previo (primer día usando el sistema para
    // este producto), partimos del stockActual que registraste manualmente.
    return productoRepository.findById(productoId)
            .map(Producto::getStockActual)
            .orElse(0);
}
}
