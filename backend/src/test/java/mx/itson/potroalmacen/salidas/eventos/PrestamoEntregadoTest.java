package mx.itson.potroalmacen.salidas.eventos;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import mx.itson.potroalmacen.compartido.auditoria.AccionAuditoria;
import mx.itson.potroalmacen.compartido.auditoria.EventoAuditable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PrestamoEntregadoTest {

    private static final Instant AHORA = Instant.parse("2026-12-08T18:00:00Z");

    @Test
    @DisplayName("Como evento auditable, registra a quien autorizó, la acción ENTREGAR y el folio")
    void datosDeAuditoria() {
        EventoAuditable evento = new PrestamoEntregado(1L, "PRE-1A2B3C4D", 10L, 20L, AHORA);

        assertEquals(20L, evento.usuarioId());
        assertNull(evento.campus());
        assertEquals(AccionAuditoria.ENTREGAR, evento.accion());
        assertEquals("salidas", evento.modulo());
        assertEquals("Prestamo", evento.entidad());
        assertEquals("PRE-1A2B3C4D", evento.referencia());
        assertEquals(AHORA, evento.ocurridoEn());
    }

    @Test
    @DisplayName("Rechaza datos obligatorios nulos")
    void rechazaNulos() {
        assertThrows(NullPointerException.class, () -> new PrestamoEntregado(null, "PRE-1", 10L, 20L, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoEntregado(1L, null, 10L, 20L, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoEntregado(1L, "PRE-1", null, 20L, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoEntregado(1L, "PRE-1", 10L, null, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoEntregado(1L, "PRE-1", 10L, 20L, null));
    }
}
