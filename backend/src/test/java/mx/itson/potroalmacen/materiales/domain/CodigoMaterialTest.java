package mx.itson.potroalmacen.materiales.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import mx.itson.potroalmacen.materiales.domain.exceptions.MaterialInvalidoException;
import org.junit.jupiter.api.Test;

class CodigoMaterialTest {

    @Test
    void requiereCodigoNoVacioYRespetaLongitudMaxima() {
        assertThrows(MaterialInvalidoException.class, () -> new CodigoMaterial(null));
        assertThrows(MaterialInvalidoException.class, () -> new CodigoMaterial("  "));
        assertThrows(
                MaterialInvalidoException.class,
                () -> new CodigoMaterial("A".repeat(CodigoMaterial.LONGITUD_MAXIMA + 1)));
    }

    @Test
    void normalizaCodigoEnMayusculasYSinEspaciosExteriores() {
        assertEquals("MAT-1", new CodigoMaterial(" mat-1 ").valor());
    }
}
