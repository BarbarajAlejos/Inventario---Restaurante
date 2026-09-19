package com.inventario.backend.service;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inventario.backend.model.ProductoVendible;
import com.inventario.backend.model.ProductoVendibleAlias;
import com.inventario.backend.repository.ProductoVendibleAliasRepository;
import com.inventario.backend.repository.ProductoVendibleRepository;

@Service
public class ProductoVendibleService {

    @Autowired
    private ProductoVendibleRepository productoVendibleRepository;

    @Autowired
    private ProductoVendibleAliasRepository aliasRepository;

    public List<ProductoVendible> listarTodos() {
        return productoVendibleRepository.findAll();
    }

    public ProductoVendible guardar(ProductoVendible productoVendible) {
        return productoVendibleRepository.save(productoVendible);
    }

    /**
     * Busca un producto vendible por su nombre exacto.
     * Si no lo encuentra, busca en la tabla de alias
     * (para manejar typos como "CHURRAASCO" -> "CHURRASCO").
     * Si no aparece en ninguna, devuelve vacío (no inventa nada).
     */
    public Optional<ProductoVendible> resolverPorNombreDelPdf(String nombreEnPdf) {
        Optional<ProductoVendible> directo = productoVendibleRepository.findByNombre(nombreEnPdf);
        if (directo.isPresent()) {
            return directo;
        }

        Optional<ProductoVendibleAlias> alias = aliasRepository.findByNombreComoApareceEnPdf(nombreEnPdf);
        return alias.map(ProductoVendibleAlias::getProductoVendible);
    }
}