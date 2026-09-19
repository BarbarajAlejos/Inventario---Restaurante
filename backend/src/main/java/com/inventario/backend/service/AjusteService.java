package com.inventario.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.inventario.backend.model.Ajuste;
import com.inventario.backend.repository.AjusteRepository;

@Service
public class AjusteService {

    @Autowired
    private AjusteRepository ajusteRepository;

    public Ajuste guardar(Ajuste ajuste) {
        return ajusteRepository.save(ajuste);
    }
}