package mx.itson.potroalmacen.personal.domain;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class AreaRefTest {

    @Test
    void requiereIdentificadorYNombre() {
        assertThrows(IllegalArgumentException.class, () -> new AreaRef(null, "Mantenimiento"));
        assertThrows(IllegalArgumentException.class, () -> new AreaRef(1, null));
        assertThrows(IllegalArgumentException.class, () -> new AreaRef(1, " "));
    }
}
