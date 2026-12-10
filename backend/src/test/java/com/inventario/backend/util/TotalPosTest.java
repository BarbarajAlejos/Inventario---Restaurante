package com.inventario.backend.util;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TotalPosTest {
    @Test void leeImporteFiscalSinExigirCoincidenciaConSubtotal() {
        assertEquals(new BigDecimal("12312500"), TotalPos.extraer("SUBTOTAL\r\nTOTAL \r\nVENTA\r\n4,966,000\r\n12,312,500\r\nDESCUENTOS 0"));
        assertEquals(new BigDecimal("26310300"), TotalPos.extraer("SUBTOTAL\nTOTAL\nVENTA\n12,831,000\n26,310,300\nDESCUENTOS 15,000"));
    }
    @Test void admiteFormatosDeEtiquetaPartida() {
        for (String texto : new String[]{"TOTAL VENTA 6,000", "TOTAL 6000 VENTA", "TOTAL 6,000\nVENTA", "TOTAL\nVENTA\n6.000"})
            assertEquals(new BigDecimal("6000"), TotalPos.extraer(texto));
    }
    @Test void admiteCeroExplicito() {
        assertEquals(BigDecimal.ZERO, TotalPos.extraer("SUBTOTAL\n TOTAL \nVENTA\n\n 120\n 0 \nDESCUENTOS 120"));
    }
    @Test void rechazaImportesAmbiguosOIncompletos() {
        for (String texto : new String[]{"TOTAL 6000", "TOTAL VENTA 100\nTOTAL VENTA 200", "SUBTOTAL\nTOTAL\nVENTA\n4,000,500\nDESCUENTOS 0", "SUBTOTAL 3,000\nDESCUENTOS 0", "SUBTOTAL\nTOTAL\nVENTA\n100\n3,75"})
            assertNull(TotalPos.extraer(texto));
    }
}
