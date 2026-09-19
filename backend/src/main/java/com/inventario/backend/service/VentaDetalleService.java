package com.inventario.backend.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inventario.backend.model.VentaDetalle;
import com.inventario.backend.repository.VentaDetalleRepository;

@Service
public class VentaDetalleService {

    @Autowired
    private VentaDetalleRepository ventaDetalleRepository;

    public VentaDetalle guardar(VentaDetalle ventaDetalle) {
        return ventaDetalleRepository.save(ventaDetalle);
    }

    public List<VentaDetalle> buscarPorDocumento(Long documentoId) {
        return ventaDetalleRepository.findByDocumentoId(documentoId);
    }
}