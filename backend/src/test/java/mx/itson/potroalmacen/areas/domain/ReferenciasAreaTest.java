package mx.itson.potroalmacen.areas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ReferenciasAreaTest {

    @Test
    void espacioRequiereNombreYFrecuencia() {
        assertThrows(IllegalArgumentException.class, () -> new Espacio(null, null, FrecuenciaLimpieza.DIARIA));
        assertThrows(IllegalArgumentException.class, () -> new Espacio(" ", null, FrecuenciaLimpieza.DIARIA));
        assertThrows(IllegalArgumentException.class, () -> new Espacio("Aula", null, null));
    }

    @Test
    void materialRefValidaCodigoYCantidadYNormalizaCodigo() {
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef(null, 1));
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef("  ", 1));
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef("MAT-1", 0));
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef("MAT-1", -1));

        MaterialRef material = new MaterialRef(" MAT-1 ", 2);

        assertEquals("MAT-1", material.codigoMaterial());
        assertEquals(2, material.cantidad());
    }
}
