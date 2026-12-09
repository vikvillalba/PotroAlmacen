package mx.itson.potroalmacen.salidas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import mx.itson.potroalmacen.salidas.domain.exceptions.BoletaInvalidaException;
import org.junit.jupiter.api.Test;

class BoletaTest {

    private static final EmpleadoRef SOLICITANTE = new EmpleadoRef(1, "Ana López", "Docente");
    private static final EmpleadoRef ENTREGADOR = new EmpleadoRef(2, "Luis Pérez", "Almacenista");
    private static final MaterialRef MATERIAL = new MaterialRef("MAT-1", "Pintura", 1);

    @Test
    void crearRechazaSolicitanteOEntregadorNulos() {
        assertThrows(BoletaInvalidaException.class, () -> Boleta.crear(null, ENTREGADOR, List.of(MATERIAL)));
        assertThrows(BoletaInvalidaException.class, () -> Boleta.crear(SOLICITANTE, null, List.of(MATERIAL)));
    }

    @Test
    void crearRechazaQueLaMismaPersonaSoliciteYEntregue() {
        assertThrows(BoletaInvalidaException.class, () -> Boleta.crear(SOLICITANTE, SOLICITANTE, List.of(MATERIAL)));
    }

    @Test
    void crearRequiereAlMenosUnMaterial() {
        assertThrows(BoletaInvalidaException.class, () -> Boleta.crear(SOLICITANTE, ENTREGADOR, null));
        assertThrows(BoletaInvalidaException.class, () -> Boleta.crear(SOLICITANTE, ENTREGADOR, List.of()));
    }

    @Test
    void completarEntregaNoPuedeRepetirse() {
        Boleta boleta = Boleta.crear(SOLICITANTE, ENTREGADOR, List.of(MATERIAL));

        assertThrows(BoletaInvalidaException.class, boleta::completarEntrega);
        boleta.cancelar();
        boleta.completarEntrega();

        assertEquals(EstadoBoleta.COMPLETADA, boleta.getEstado());
    }
}
