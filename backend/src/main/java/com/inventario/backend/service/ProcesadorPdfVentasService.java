package com.inventario.backend.service;

import com.inventario.backend.dto.LineaVentaExtraida;
import com.inventario.backend.model.Documento;
import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.model.VentaDetalle;
import com.inventario.backend.repository.VentaDetalleRepository;
import com.inventario.backend.util.LectorPdfVentas;
import com.inventario.backend.util.ParserVentasPdf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class ProcesadorPdfVentasService {

    @Autowired
    private LectorPdfVentas lectorPdfVentas;

    @Autowired
    private ParserVentasPdf parserVentasPdf;

    @Autowired
    private ProductoVendibleService productoVendibleService;

    @Autowired
    private DocumentoService documentoService;

    @Autowired
    private VentaDetalleRepository ventaDetalleRepository;

    public ResultadoProcesamiento procesar(MultipartFile archivo, LocalDate fecha, String turno) throws IOException {
        String texto = lectorPdfVentas.extraerTexto(archivo);
        List<LineaVentaExtraida> lineas = parserVentasPdf.parsear(texto);

        Documento documento = new Documento();
        documento.setFecha(fecha);
        documento.setTurno(turno);
        documento.setNombreArchivo(archivo.getOriginalFilename());
        documento.setFechaCarga(LocalDateTime.now());
        documento = documentoService.guardar(documento);

        List<String> noResueltos = new ArrayList<>();
        int ventasCreadas = 0;

        for (LineaVentaExtraida linea : lineas) {
            Optional<ProductoVendible> productoVendible =
                    productoVendibleService.resolverPorNombreDelPdf(linea.getDescripcion());

            if (productoVendible.isEmpty()) {
                noResueltos.add(linea.getDescripcion());
                continue;
            }

            VentaDetalle venta = new VentaDetalle();
            venta.setDocumento(documento);
            venta.setProductoVendible(productoVendible.get());
            venta.setCantidadVendida(linea.getCantidadVendida());
            ventaDetalleRepository.save(venta);
            ventasCreadas++;
        }

        return new ResultadoProcesamiento(documento.getId(), ventasCreadas, noResueltos);
    }

    public record ResultadoProcesamiento(
            Long documentoId,
            int ventasCreadas,
            List<String> productosNoResueltos
    ) {}
}