package mx.itson.potroalmacen.salidas.domain;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Regla de entrega: solo un préstamo VALIDADO y con firma del solicitante puede pasar a ENTREGADO. */
class PrestamoEntregaTest {

    /** Bytes de una imagen cualquiera; el dominio no interpreta su formato. */
    private static final byte[] FIRMA = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};

    @Test
    @DisplayName("Un préstamo validado y firmado pasa a ENTREGADO")
    void entregar_validadoYFirmado() {
        Prestamo prestamo = solicitado();
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(FIRMA);

        prestamo.entregar();

        assertEquals(EstadoPrestamo.ENTREGADO, prestamo.getEstado());
    }

    @Test
    @DisplayName("Un préstamo validado sin firma no se puede entregar")
    void entregar_sinFirma() {
        Prestamo prestamo = solicitado();
        prestamo.validar();

        assertThrows(PrestamoInvalidoException.class, prestamo::entregar);
        assertEquals(EstadoPrestamo.VALIDADO, prestamo.getEstado());
    }

    @Test
    @DisplayName("Un préstamo firmado pero no validado no se puede entregar")
    void entregar_firmadoSinValidar() {
        Prestamo prestamo = solicitado();
        prestamo.registrarFirmaSolicitante(FIRMA);

        assertThrows(PrestamoInvalidoException.class, prestamo::entregar);
        assertEquals(EstadoPrestamo.SOLICITADO, prestamo.getEstado());
    }

    @Test
    @DisplayName("Un préstamo ya entregado no se vuelve a entregar")
    void entregar_yaEntregado() {
        Prestamo prestamo = entregado();

        assertThrows(PrestamoInvalidoException.class, prestamo::entregar);
        assertEquals(EstadoPrestamo.ENTREGADO, prestamo.getEstado());
    }

    @Test
    @DisplayName("Un préstamo reconstruido validado y con firma se puede entregar")
    void entregar_reconstruidoConFirma() {
        Prestamo prestamo = reconstruido(EstadoPrestamo.VALIDADO, FIRMA);

        prestamo.entregar();

        assertEquals(EstadoPrestamo.ENTREGADO, prestamo.getEstado());
    }

    @Test
    @DisplayName("Un préstamo reconstruido con firma vacía cuenta como sin firma")
    void entregar_reconstruidoConFirmaVacia() {
        Prestamo prestamo = reconstruido(EstadoPrestamo.VALIDADO, new byte[0]);

        assertFalse(prestamo.tieneFirmaSolicitante());
        assertThrows(PrestamoInvalidoException.class, prestamo::entregar);
    }

    @Test
    @DisplayName("Un préstamo nuevo nace sin firma")
    void crear_sinFirma() {
        Prestamo prestamo = solicitado();

        assertFalse(prestamo.tieneFirmaSolicitante());
        assertNull(prestamo.getFirmaSolicitante());
    }

    @Test
    @DisplayName("La firma se guarda con los mismos bytes de la imagen")
    void registrarFirma_guardaLaImagen() {
        Prestamo prestamo = solicitado();

        prestamo.registrarFirmaSolicitante(FIRMA);

        assertTrue(prestamo.tieneFirmaSolicitante());
        assertArrayEquals(FIRMA, prestamo.getFirmaSolicitante());
    }

    @Test
    @DisplayName("Cambiar el arreglo después no altera la firma guardada")
    void registrarFirma_noSeAlteraDesdeFuera() {
        Prestamo prestamo = solicitado();
        byte[] original = FIRMA.clone();
        prestamo.registrarFirmaSolicitante(original);

        original[0] = 0;
        prestamo.getFirmaSolicitante()[1] = 0;

        assertArrayEquals(FIRMA, prestamo.getFirmaSolicitante());
    }

    @Test
    @DisplayName("No se acepta una firma nula o vacía")
    void registrarFirma_nulaOVacia() {
        Prestamo prestamo = solicitado();

        assertThrows(PrestamoInvalidoException.class, () -> prestamo.registrarFirmaSolicitante(null));
        assertThrows(PrestamoInvalidoException.class, () -> prestamo.registrarFirmaSolicitante(new byte[0]));
        assertFalse(prestamo.tieneFirmaSolicitante());
    }

    @Test
    @DisplayName("No se puede firmar un préstamo ya entregado")
    void registrarFirma_despuesDeEntregar() {
        Prestamo prestamo = entregado();

        assertThrows(PrestamoInvalidoException.class, () -> prestamo.registrarFirmaSolicitante(new byte[] {9}));
        assertArrayEquals(FIRMA, prestamo.getFirmaSolicitante());
    }

    private static Prestamo solicitado() {
        return Prestamo.crear(
                1L,
                2L,
                3L,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 12),
                null,
                List.of(new EquipoRef(10L, "ACT-010", "Taladro")));
    }

    private static Prestamo entregado() {
        Prestamo prestamo = solicitado();
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(FIRMA);
        prestamo.entregar();
        return prestamo;
    }

    private static Prestamo reconstruido(EstadoPrestamo estado, byte[] firma) {
        return Prestamo.reconstruir(
                1L,
                "PRE-TEST-1",
                1L,
                2L,
                3L,
                estado,
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 12),
                null,
                firma,
                List.of(new EquipoRef(10L, "ACT-010", "Taladro")));
    }
}
