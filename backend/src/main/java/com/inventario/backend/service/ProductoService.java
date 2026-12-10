package com.inventario.backend.service;

import com.inventario.backend.model.Producto;
import com.inventario.backend.repository.ProductoRepository;
import com.inventario.backend.util.Texto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class ProductoService {

    private final ProductoRepository repo;
    private final InventarioService inventario;
    private final com.inventario.backend.repository.InventarioDiarioRepository filas;
    private final com.inventario.backend.repository.AjusteRepository ajustes;
    private final com.inventario.backend.repository.RecetaDetalleRepository recetas;

    public ProductoService(ProductoRepository repo, InventarioService inventario, com.inventario.backend.repository.InventarioDiarioRepository filas, com.inventario.backend.repository.AjusteRepository ajustes, com.inventario.backend.repository.RecetaDetalleRepository recetas) {
        this.repo = repo;
        this.inventario = inventario; this.filas=filas; this.ajustes=ajustes; this.recetas=recetas;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar() {
        List<Producto> lista = new ArrayList<>(repo.findAll());
        lista.sort(Comparator.comparing(Producto::getId));
        return lista;
    }

    @Transactional
    public Producto crear(Producto datos) {
        validarNombre(datos.getNombre(), null);
        Producto p = new Producto();
        copiar(datos, p);
        return repo.save(p);
    }

    @Transactional
    public List<Producto> crearVarios(List<Producto> lista) {
        List<Producto> creados = new ArrayList<>();
        for (Producto datos : lista) {
            creados.add(crear(datos));
        }
        return creados;
    }

    /** Si cambia el stock inicial se recalcula todo el historial. */
    @Transactional
    public Producto actualizar(Long id, Producto datos) {
        Producto p = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        validarNombre(datos.getNombre(), id);
        BigDecimal stockAnterior = p.getStockActual() == null ? BigDecimal.ZERO : p.getStockActual();
        copiar(datos, p);
        Producto guardado = repo.save(p);
        if (stockAnterior.compareTo(guardado.getStockActual()) != 0) {
            inventario.recalcularTodo();
        }
        return guardado;
    }


    @Transactional
    public Producto actualizarStockInicial(Long id, BigDecimal stock) {
        Producto p = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        if (stock == null || stock.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("El stock inicial debe ser cero o positivo.");
        }
        BigDecimal anterior = p.getStockActual() == null ? BigDecimal.ZERO : p.getStockActual();
        p.setStockActual(stock);
        Producto guardado = repo.save(p);
        if (anterior.compareTo(stock) != 0) inventario.recalcularTodo();
        return guardado;
    }

    @Transactional
    public void eliminar(Long id) {
        Producto p=repo.findById(id).orElseThrow();
        var registros=filas.findByProductoId(id);
        if(recetas.existsByProductoId(id)||!ajustes.historialPorProducto(id).isEmpty()||p.getStockActual().signum()!=0||registros.stream().anyMatch(r->r.isVieneEditado()||java.util.stream.Stream.of(r.getStockInicial(),r.getEntradas(),r.getSalidas(),r.getSalidasManuales(),r.getAjuste(),r.getStockFinal()).anyMatch(v->v.signum()!=0))) throw new IllegalArgumentException("Tiene movimientos, stock o recetas. Desactívalo en lugar de eliminarlo.");
        filas.deleteAll(registros); filas.flush();
        repo.deleteById(id);
        repo.flush(); // si tiene recetas o historial, falla aquí con un 409 claro
    }

    @Transactional public Producto estado(Long id, boolean activo) {
        Producto p=repo.findById(id).orElseThrow();
        if(!activo && recetas.existsByProductoId(id)) throw new IllegalArgumentException("Retira el producto de las recetas antes de desactivarlo. Cambiar recetas puede afectar recálculos históricos.");
        if(p.isActivo()!=activo){
            var hoy=java.time.LocalDate.now();
            if(activo && p.getInactivoDesde()!=null){
                var inicio=Producto.lunesSiguiente(p.getInactivoDesde());
                if(hoy.isAfter(inicio)){
                    var periodo=new Producto.PeriodoInactivo(); periodo.setDesde(inicio); periodo.setHasta(hoy);
                    p.getPeriodosInactivos().add(periodo);
                }
            }
            p.setActivo(activo);p.setInactivoDesde(activo?null:hoy);
        }
        return repo.save(p);
    }
    @Transactional
    public Producto identidad(Long id, String nombre, String categoria) {
        Producto p = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Producto no encontrado."));
        validarNombre(nombre, id);
        if (categoria == null || categoria.isBlank()) throw new IllegalArgumentException("Selecciona un grupo.");
        p.setNombre(Texto.limpiar(nombre));
        p.setCategoria(Texto.limpiar(categoria));
        return repo.save(p);
    }
    private void copiar(Producto origen, Producto destino) {
        destino.setNombre(Texto.limpiar(origen.getNombre()));
        destino.setStockActual(origen.getStockActual() == null ? BigDecimal.ZERO : origen.getStockActual().max(BigDecimal.ZERO));
        destino.setStockMinimo(origen.getStockMinimo() == null ? BigDecimal.ZERO : origen.getStockMinimo().max(BigDecimal.ZERO));
        if (origen.getCategoria() != null) {
            String cat = Texto.limpiar(origen.getCategoria());
            destino.setCategoria(cat.isEmpty() ? null : cat);
        }
    }

    private void validarNombre(String nombre, Long idActual) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio.");
        }
        String clave = Texto.clave(nombre);
        boolean repetido = repo.findAll().stream()
                .anyMatch(p -> Texto.clave(p.getNombre()).equals(clave) && !p.getId().equals(idActual));
        if (repetido) {
            throw new IllegalArgumentException("Ya existe un producto con ese nombre.");
        }
    }
}
