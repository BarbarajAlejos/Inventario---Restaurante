package com.inventario.backend;

import com.inventario.backend.controller.RegistrosCajaController;
import com.inventario.backend.repository.RegistroCajaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestExecutionListeners;
import org.springframework.test.context.support.DependencyInjectionTestExecutionListener;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties={
    "spring.profiles.active=local", "spring.datasource.url=jdbc:h2:mem:ba_pruebas",
    "app.catalogo.local=false", "app.seed.enabled=false"
})
@TestExecutionListeners(DependencyInjectionTestExecutionListener.class)
class BackendApplicationTests {
    @Autowired RegistrosCajaController caja;
    @Autowired RegistroCajaRepository registros;

    @Test void dosSesionesCompartenElHistorialYProtegenLaVersionDelBorrador() {
        var fecha=LocalDate.of(2026,1,2);
        var sesion=new MockHttpSession();
        sesion.setAttribute("usuario","CAJA");
        var formulario=new RegistrosCajaController.Formulario(null,null,null,"",
            java.util.Collections.nCopies(9,null),List.of(),List.of(),List.of(),null,null,"");
        var inicial=new RegistrosCajaController.Guardado(null,formulario);
        var guardado=caja.guardar(fecha,inicial,sesion);
        assertNotNull(guardado.getVersion());
        assertThrows(ResponseStatusException.class,()->caja.guardar(fecha,inicial,sesion));
        var admin=new MockHttpSession();
        admin.setAttribute("usuario","ADMIN");
        assertNull(caja.dia(fecha,admin).get("borrador"));
        assertNotNull(caja.dia(fecha,sesion).get("borrador"));
        caja.descartar(fecha,guardado.getVersion(),sesion);
        assertTrue(registros.findByFechaAndBorradorUsuario(fecha,"CAJA").isEmpty());
    }
}
