package mx.itson.potroalmacen.salidas.eventos;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Instant;
import mx.itson.potroalmacen.compartido.auditoria.AccionAuditoria;
import mx.itson.potroalmacen.compartido.auditoria.EventoAuditable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class PrestamoDevueltoTest {

    private static final Instant AHORA = Instant.parse("2026-11-23T18:00:00Z");

    @Test
    @DisplayName("Como evento auditable, registra al titular, la acción DEVOLVER y el folio")
    void datosDeAuditoria() {
        EventoAuditable evento = new PrestamoDevuelto(1L, "PRE-1A2B3C4D", 20L, AHORA);

        assertEquals(20L, evento.usuarioId());
        assertNull(evento.campus());
        assertEquals(AccionAuditoria.DEVOLVER, evento.accion());
        assertEquals("salidas", evento.modulo());
        assertEquals("Prestamo", evento.entidad());
        assertEquals("PRE-1A2B3C4D", evento.referencia());
        assertEquals(AHORA, evento.ocurridoEn());
    }

    @Test
    @DisplayName("Rechaza datos obligatorios nulos")
    void rechazaNulos() {
        assertThrows(NullPointerException.class, () -> new PrestamoDevuelto(null, "PRE-1", 20L, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoDevuelto(1L, null, 20L, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoDevuelto(1L, "PRE-1", null, AHORA));
        assertThrows(NullPointerException.class, () -> new PrestamoDevuelto(1L, "PRE-1", 20L, null));
    }
}
