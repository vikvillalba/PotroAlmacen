package mx.itson.potroalmacen.materiales.eventos;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class MaterialRegistradoTest {

    private static final Instant AHORA = Instant.parse("2026-12-07T10:00:00Z");

    @Test
    void requiereIdentificadorCodigoNombreCampusYFecha() {
        assertThrows(
                NullPointerException.class,
                () -> new MaterialRegistrado(null, "MAT-1", "Pintura", "GUAYMAS", 0, AHORA));
        assertThrows(NullPointerException.class, () -> new MaterialRegistrado(1, null, "Pintura", "GUAYMAS", 0, AHORA));
        assertThrows(NullPointerException.class, () -> new MaterialRegistrado(1, "MAT-1", null, "GUAYMAS", 0, AHORA));
        assertThrows(NullPointerException.class, () -> new MaterialRegistrado(1, "MAT-1", "Pintura", null, 0, AHORA));
        assertThrows(
                NullPointerException.class, () -> new MaterialRegistrado(1, "MAT-1", "Pintura", "GUAYMAS", 0, null));
    }
}
