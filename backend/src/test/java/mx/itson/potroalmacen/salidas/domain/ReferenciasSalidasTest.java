package mx.itson.potroalmacen.salidas.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class ReferenciasSalidasTest {

    @Test
    void equipoRefRequiereIdentificadorPositivoYDatosTextuales() {
        assertThrows(IllegalArgumentException.class, () -> new EquipoRef(null, "ACT-1", "Taladro"));
        assertThrows(IllegalArgumentException.class, () -> new EquipoRef(0L, "ACT-1", "Taladro"));
        assertThrows(IllegalArgumentException.class, () -> new EquipoRef(1L, " ", "Taladro"));
        assertThrows(IllegalArgumentException.class, () -> new EquipoRef(1L, "ACT-1", " "));
    }

    @Test
    void empleadoRefRequiereIdentificadorYNombre() {
        assertThrows(IllegalArgumentException.class, () -> new EmpleadoRef(null, "Ana López", "Docente"));
        assertThrows(IllegalArgumentException.class, () -> new EmpleadoRef(1, null, "Docente"));
        assertThrows(IllegalArgumentException.class, () -> new EmpleadoRef(1, " ", "Docente"));
    }

    @Test
    void materialRefRequiereCodigoYCantidadPositiva() {
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef(null, "Pintura", 1));
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef(" ", "Pintura", 1));
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef("MAT-1", "Pintura", 0));
        assertThrows(IllegalArgumentException.class, () -> new MaterialRef("MAT-1", "Pintura", -1));
    }
}
