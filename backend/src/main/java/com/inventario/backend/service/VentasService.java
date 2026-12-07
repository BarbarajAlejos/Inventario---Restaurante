package com.inventario.backend.service;

import com.inventario.backend.dto.Dtos.DocumentoResumen;
import com.inventario.backend.dto.Dtos.LineaPrevia;
import com.inventario.backend.dto.Dtos.PendienteDto;
import com.inventario.backend.dto.Dtos.Previsualizacion;
import com.inventario.backend.dto.Dtos.ResultadoProcesamiento;
import com.inventario.backend.dto.LineaVentaExtraida;
import com.inventario.backend.model.Documento;
import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.model.ProductoVendibleAlias;
import com.inventario.backend.model.VentaDetalle;
import com.inventario.backend.model.VentaPendiente;
import com.inventario.backend.repository.DocumentoRepository;
import com.inventario.backend.repository.ProductoVendibleAliasRepository;
import com.inventario.backend.repository.ProductoVendibleRepository;
import com.inventario.backend.repository.VentaDetalleRepository;
import com.inventario.backend.repository.VentaPendienteRepository;
import com.inventario.backend.util.LectorPdfVentas;
import com.inventario.backend.util.ParserVentasPdf;
import com.inventario.backend.util.Texto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/** Carga de PDFs de ventas, documentos cargados y líneas pendientes de reconocer. */
@Service
public class VentasService {

    private final LectorPdfVentas lector;
    private final ParserVentasPdf parser;
    private final DocumentoRepository documentos;
    private final VentaDetalleRepository ventas;
    private final VentaPendienteRepository pendientes;
    private final ProductoVendibleRepository vendibles;
    private final ProductoVendibleAliasRepository alias;
    private final InventarioService inventario;

    public VentasService(LectorPdfVentas lector, ParserVentasPdf parser, DocumentoRepository documentos,
                         VentaDetalleRepository ventas, VentaPendienteRepository pendientes,
                         ProductoVendibleRepository vendibles, ProductoVendibleAliasRepository alias,
                         InventarioService inventario) {
        this.lector = lector;
        this.parser = parser;
        this.documentos = documentos;
        this.ventas = ventas;
        this.pendientes = pendientes;
        this.vendibles = vendibles;
        this.alias = alias;
        this.inventario = inventario;
    }

    // ------------------------------------------------------------------ PDF

    /** Muestra qué se entiende del PDF sin guardar nada. */
    @Transactional(readOnly = true)
    public Previsualizacion previsualizar(MultipartFile archivo) throws IOException {
        String texto = lector.extraerTexto(archivo);
        List<LineaVentaExtraida> lineas = parser.parsear(texto);
        Map<String, ProductoVendible> catalogo = catalogo();

        List<LineaPrevia> previas = new ArrayList<>();
        int unidades = 0;
        int noReconocidas = 0;
        for (LineaVentaExtraida l : lineas) {
            ProductoVendible pv = catalogo.get(Texto.clave(l.descripcion()));
            previas.add(new LineaPrevia(l.categoria(), l.descripcion(), l.cantidadVendida(),
                    pv != null, pv == null ? null : pv.getNombre()));
            unidades += l.cantidadVendida();
            if (pv == null) {
                noReconocidas++;
            }
        }
        return new Previsualizacion(parser.detectarFecha(texto).orElse(null),
                previas.size(), unidades, noReconocidas, previas);
    }

    /**
     * Guarda el PDF como un Documento (fecha + turno). Si ya había uno con la misma fecha y turno,
     * lo reemplaza, así volver a subir el mismo informe nunca duplica las ventas.
     */
    @Transactional
    public ResultadoProcesamiento procesar(MultipartFile archivo, LocalDate fechaParam, String turnoParam)
            throws IOException {
        String texto = lector.extraerTexto(archivo);
        List<LineaVentaExtraida> lineas = parser.parsear(texto);
        if (lineas.isEmpty()) {
            throw new IllegalArgumentException(
                    "No encontré ventas en el PDF. Verifica que sea el informe de artículos vendidos del POS.");
        }
        LocalDate fecha = fechaParam != null ? fechaParam
                : parser.detectarFecha(texto).orElseThrow(() ->
                new IllegalArgumentException("No pude detectar la fecha del PDF. Indícala manualmente."));
        String turno = Texto.limpiar(turnoParam);
        if (turno.isEmpty()) {
            throw new IllegalArgumentException("Indica el turno (por ejemplo: Turno 1).");
        }

        boolean reemplazo = false;
        for (Documento previo : documentos.findByFecha(fecha)) {
            if (Texto.clave(previo.getTurno()).equals(Texto.clave(turno))) {
                borrarDocumento(previo);
                reemplazo = true;
            }
        }

        Documento doc = new Documento();
        doc.setFecha(fecha);
        doc.setTurno(turno);
        doc.setNombreArchivo(archivo.getOriginalFilename() == null ? "ventas.pdf" : archivo.getOriginalFilename());
        doc.setFechaCarga(LocalDateTime.now());
        doc.setTotalVenta(com.inventario.backend.util.TotalPos.extraer(texto));
        doc = documentos.save(doc);

        Map<String, ProductoVendible> catalogo = catalogo();
        Map<Long, Integer> cantidadPorVendible = new LinkedHashMap<>();
        Map<Long, ProductoVendible> vendiblePorId = new HashMap<>();
        List<String> noResueltos = new ArrayList<>();
        int unidades = 0;

        for (LineaVentaExtraida l : lineas) {
            ProductoVendible pv = catalogo.get(Texto.clave(l.descripcion()));
            if (pv == null) {
                VentaPendiente p = new VentaPendiente();
                p.setDocumento(doc);
                p.setCategoria(l.categoria());
                p.setDescripcion(l.descripcion());
                p.setCantidadVendida(l.cantidadVendida());
                pendientes.save(p);
                noResueltos.add(l.descripcion());
            } else {
                cantidadPorVendible.merge(pv.getId(), l.cantidadVendida(), Integer::sum);
                vendiblePorId.put(pv.getId(), pv);
                unidades += l.cantidadVendida();
            }
        }
        for (Map.Entry<Long, Integer> e : cantidadPorVendible.entrySet()) {
            VentaDetalle v = new VentaDetalle();
            v.setDocumento(doc);
            v.setProductoVendible(vendiblePorId.get(e.getKey()));
            v.setCantidadVendida(e.getValue());
            ventas.save(v);
        }

        inventario.recalcularDesde(fecha);
        return new ResultadoProcesamiento(doc.getId(), fecha, turno, reemplazo,
                cantidadPorVendible.size(), unidades, noResueltos.size(), noResueltos);
    }

    // ------------------------------------------------------------------ documentos

    @Transactional(readOnly = true)
    public List<DocumentoResumen> listarDocumentos() {
        List<DocumentoResumen> lista = new ArrayList<>();
        for (Documento d : documentos.findAllByOrderByFechaDescIdDesc()) {
            List<VentaDetalle> vs = ventas.findByDocumentoId(d.getId());
            int unidades = vs.stream().mapToInt(VentaDetalle::getCantidadVendida).sum();
            lista.add(new DocumentoResumen(d.getId(), d.getFecha(), d.getTurno(), d.getNombreArchivo(),
                    d.getFechaCarga(), vs.size(), unidades, pendientes.findByDocumentoId(d.getId()).size()));
        }
        return lista;
    }

    @Transactional
    public void eliminarDocumento(Long id) {
        Documento d = documentos.findById(id).orElseThrow(() -> new IllegalArgumentException("Documento no encontrado."));
        LocalDate fecha = d.getFecha();
        borrarDocumento(d);
        inventario.recalcularDesde(fecha);
    }

    private void borrarDocumento(Documento d) {
        ventas.deleteByDocumentoId(d.getId());
        pendientes.deleteByDocumentoId(d.getId());
        documentos.delete(d);
        documentos.flush();
    }

    // ------------------------------------------------------------------ pendientes

    @Transactional(readOnly = true)
    public List<PendienteDto> listarPendientes() {
        List<PendienteDto> lista = new ArrayList<>();
        for (VentaPendiente p : pendientes.findAllByOrderByIdAsc()) {
            Documento d = p.getDocumento();
            lista.add(new PendienteDto(p.getId(), d.getId(), d.getFecha(), d.getTurno(),
                    p.getCategoria(), p.getDescripcion(), p.getCantidadVendida()));
        }
        return lista;
    }

    /** Asigna TODAS las líneas pendientes con ese nombre a un producto vendible y guarda el nombre como alterno. */
    @Transactional
    public int asignar(String descripcion, Long productoVendibleId) {
        ProductoVendible pv = vendibles.findById(productoVendibleId)
                .orElseThrow(() -> new IllegalArgumentException("Producto vendible no encontrado."));
        String clave = Texto.clave(descripcion);
        if (clave.isEmpty()) {
            throw new IllegalArgumentException("Falta el nombre a asignar.");
        }
        boolean yaEsAlias = alias.findAll().stream()
                .anyMatch(a -> Texto.clave(a.getNombreComoApareceEnPdf()).equals(clave));
        if (!clave.equals(Texto.clave(pv.getNombre())) && !yaEsAlias) {
            ProductoVendibleAlias a = new ProductoVendibleAlias();
            a.setNombreComoApareceEnPdf(Texto.limpiar(descripcion));
            a.setProductoVendible(pv);
            alias.save(a);
        }
        return resolverPendientes(clave, pv);
    }

    /** Crea un producto vendible nuevo (sin receta: no descuenta nada) y resuelve los pendientes con ese nombre. */
    @Transactional
    public int crearVendibleDesdePendiente(String descripcion) {
        String clave = Texto.clave(descripcion);
        if (clave.isEmpty()) {
            throw new IllegalArgumentException("Falta el nombre del producto.");
        }
        ProductoVendible pv = catalogo().get(clave);
        if (pv == null) {
            pv = new ProductoVendible();
            pv.setNombre(Texto.limpiar(descripcion));
            pv = vendibles.save(pv);
        }
        return resolverPendientes(clave, pv);
    }

    @Transactional
    public int ignorar(String descripcion) {
        String clave = Texto.clave(descripcion);
        List<VentaPendiente> coinciden = new ArrayList<>();
        for (VentaPendiente p : pendientes.findAll()) {
            if (Texto.clave(p.getDescripcion()).equals(clave)) {
                coinciden.add(p);
            }
        }
        pendientes.deleteAll(coinciden);
        return coinciden.size();
    }

    // ------------------------------------------------------------------ internos

    private int resolverPendientes(String clave, ProductoVendible pv) {
        List<VentaPendiente> coinciden = new ArrayList<>();
        for (VentaPendiente p : pendientes.findAll()) {
            if (Texto.clave(p.getDescripcion()).equals(clave)) {
                coinciden.add(p);
            }
        }
        TreeSet<LocalDate> fechas = new TreeSet<>();
        for (VentaPendiente p : coinciden) {
            Documento d = p.getDocumento();
            VentaDetalle venta = ventas.findByDocumentoId(d.getId()).stream()
                    .filter(v -> v.getProductoVendible().getId().equals(pv.getId()))
                    .findFirst()
                    .orElseGet(() -> {
                        VentaDetalle nueva = new VentaDetalle();
                        nueva.setDocumento(d);
                        nueva.setProductoVendible(pv);
                        nueva.setCantidadVendida(0);
                        return nueva;
                    });
            venta.setCantidadVendida(venta.getCantidadVendida() + p.getCantidadVendida());
            ventas.save(venta);
            pendientes.delete(p);
            fechas.add(d.getFecha());
        }
        if (!fechas.isEmpty()) {
            inventario.recalcularDesde(fechas.first());
        }
        return coinciden.size();
    }

    /** Mapa clave-normalizada -> producto vendible, incluyendo los nombres alternos. */
    private Map<String, ProductoVendible> catalogo() {
        Map<String, ProductoVendible> mapa = new HashMap<>();
        for (ProductoVendible v : vendibles.findAll()) {
            mapa.putIfAbsent(Texto.clave(v.getNombre()), v);
        }
        for (ProductoVendibleAlias a : alias.findAll()) {
            mapa.putIfAbsent(Texto.clave(a.getNombreComoApareceEnPdf()), a.getProductoVendible());
        }
        return mapa;
    }
}
