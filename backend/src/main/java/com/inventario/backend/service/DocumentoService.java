package com.inventario.backend.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inventario.backend.model.Documento;
import com.inventario.backend.repository.DocumentoRepository;

@Service
public class DocumentoService {

    @Autowired
    private DocumentoRepository documentoRepository;

    public Documento guardar(Documento documento) {
        return documentoRepository.save(documento);
    }

    public List<Documento> buscarPorFecha(LocalDate fecha) {
        return documentoRepository.findByFecha(fecha);
    }
}