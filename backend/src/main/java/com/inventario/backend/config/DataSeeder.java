package com.inventario.backend.config;

import com.inventario.backend.model.Producto;
import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.model.ProductoVendibleAlias;
import com.inventario.backend.model.RecetaDetalle;
import com.inventario.backend.repository.ProductoRepository;
import com.inventario.backend.repository.ProductoVendibleAliasRepository;
import com.inventario.backend.repository.ProductoVendibleRepository;
import com.inventario.backend.repository.RecetaDetalleRepository;
import com.inventario.backend.util.Texto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Carga el catálogo real del restaurante al arrancar: insumos, productos vendibles (nombres del POS),
 * alias de typos conocidos y recetas. Es idempotente: solo crea lo que falta.
 * Las recetas solo se siembran si la tabla receta_detalle está vacía, para no pisar tus ediciones.
 * Para desactivarlo: app.seed.enabled=false en application.properties.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final String CARNES = "Carnes y proteínas";
    private static final String BEBIDAS = "Bebidas y licores";

    /** Insumos que se controlan (hoja de inventario del negocio). {categoría, nombre} */
    private static final String[][] PRODUCTOS = {
    {"Grupo demo", "Insumo A"},
    {"Grupo demo", "Insumo B"}
};

    /** Nombres tal como salen en el POS (informes reales) y algunos de la carta. */
    private static final String[] VENDIBLES = {
    "PRODUCTO DEMO"
};

    /** Errores de tipeo conocidos del POS: {como sale en el PDF, producto vendible correcto}. */
    private static final String[][] ALIAS = {
    {"DEMO", "PRODUCTO DEMO"}
};

    /**
     * Recetas: {producto vendible, insumo, cantidad en unidades}.
     * 300g = 1 unidad y 600g = 2. Los licores por trago y lo que no se controla (arroz, papa, morcilla,
     * limonadas, sopas...) no tienen receta: no descuentan nada.
     */
    private static final Object[][] RECETAS = {
    {"PRODUCTO DEMO", "Insumo A", 1},
    {"PRODUCTO DEMO", "Insumo B", 0.5}
};

    private final boolean habilitado;
    private final ProductoRepository productos;
    private final ProductoVendibleRepository vendibles;
    private final ProductoVendibleAliasRepository alias;
    private final RecetaDetalleRepository recetas;

    public DataSeeder(@Value("${app.seed.enabled:true}") boolean habilitado,
                      ProductoRepository productos, ProductoVendibleRepository vendibles,
                      ProductoVendibleAliasRepository alias, RecetaDetalleRepository recetas) {
        this.habilitado = habilitado;
        this.productos = productos;
        this.vendibles = vendibles;
        this.alias = alias;
        this.recetas = recetas;
    }

    @Override
    public void run(String... args) {
        if (!habilitado) {
            log.info("Carga inicial de catálogo desactivada (app.seed.enabled=false).");
            return;
        }
        if (productos.count() + vendibles.count() + alias.count() + recetas.count() > 0) return;
        sembrarProductos();
        sembrarVendibles();
        sembrarAlias();
        sembrarRecetas();
    }

    private void sembrarProductos() {
        Map<String, Producto> existentes = new HashMap<>();
        for (Producto p : productos.findAll()) {
            existentes.put(Texto.clave(p.getNombre()), p);
        }
        int creados = 0;
        for (String[] fila : PRODUCTOS) {
            Producto p = existentes.get(Texto.clave(fila[1]));
            if (p == null) {
                p = new Producto();
                p.setNombre(fila[1]);
                p.setStockActual(BigDecimal.ZERO);
                p.setStockMinimo(BigDecimal.TEN);
                p.setCategoria(fila[0]);
                productos.save(p);
                creados++;
            } else if (p.getCategoria() == null) {
                p.setCategoria(fila[0]);
                productos.save(p);
            }
        }
        log.info("Insumos: {} creados, {} en total.", creados, productos.count());
    }

    private void sembrarVendibles() {
        Map<String, ProductoVendible> existentes = mapaVendibles();
        int creados = 0;
        for (String nombre : VENDIBLES) {
            if (!existentes.containsKey(Texto.clave(nombre))) {
                ProductoVendible v = new ProductoVendible();
                v.setNombre(nombre);
                vendibles.save(v);
                creados++;
            }
        }
        log.info("Productos vendibles: {} creados, {} en total.", creados, vendibles.count());
    }

    private void sembrarAlias() {
        Map<String, ProductoVendible> porClave = mapaVendibles();
        Map<String, Boolean> yaAlias = new HashMap<>();
        for (ProductoVendibleAlias a : alias.findAll()) {
            yaAlias.put(Texto.clave(a.getNombreComoApareceEnPdf()), true);
        }
        for (String[] par : ALIAS) {
            ProductoVendible destino = porClave.get(Texto.clave(par[1]));
            if (destino != null && !yaAlias.containsKey(Texto.clave(par[0]))
                    && !porClave.containsKey(Texto.clave(par[0]))) {
                ProductoVendibleAlias a = new ProductoVendibleAlias();
                a.setNombreComoApareceEnPdf(par[0]);
                a.setProductoVendible(destino);
                alias.save(a);
            }
        }
    }

    private void sembrarRecetas() {
        if (recetas.count() > 0) {
            log.info("Ya hay recetas guardadas: no se siembran las recetas iniciales.");
            return;
        }
        Map<String, ProductoVendible> vendiblesPorClave = mapaVendibles();
        Map<String, Producto> productosPorClave = new HashMap<>();
        for (Producto p : productos.findAll()) {
            productosPorClave.put(Texto.clave(p.getNombre()), p);
        }
        int lineas = 0;
        for (Object[] fila : RECETAS) {
            ProductoVendible v = vendiblesPorClave.get(Texto.clave((String) fila[0]));
            Producto p = productosPorClave.get(Texto.clave((String) fila[1]));
            if (v == null || p == null) {
                log.warn("Receta omitida: {} -> {} (no existe en la base de datos)", fila[0], fila[1]);
                continue;
            }
            RecetaDetalle r = new RecetaDetalle();
            r.setProductoVendible(v);
            r.setProducto(p);
            r.setCantidad(new BigDecimal(fila[2].toString()));
            recetas.save(r);
            lineas++;
        }
        log.info("Recetas iniciales sembradas: {} líneas.", lineas);
    }

    private Map<String, ProductoVendible> mapaVendibles() {
        Map<String, ProductoVendible> mapa = new HashMap<>();
        for (ProductoVendible v : vendibles.findAll()) {
            mapa.put(Texto.clave(v.getNombre()), v);
        }
        return mapa;
    }
}
