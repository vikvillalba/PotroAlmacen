package mx.itson.potroalmacen.salidas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.junit.jupiter.api.Test;

class PrestamoTest {

    private static final LocalDate FECHA_PRESTAMO = LocalDate.of(2026, 12, 7);
    private static final EquipoRef EQUIPO = new EquipoRef(100L, "ACT-100", "Taladro");

    @Test
    void crearGeneraSolicitudConFolioYEstadoSolicitado() {
        Prestamo prestamo = crearPrestamo(FECHA_PRESTAMO, FECHA_PRESTAMO.plusDays(7), "  Uso de mantenimiento  ");

        assertNull(prestamo.getId());
        assertTrue(prestamo.getFolio().matches("PRE-[A-F0-9]{8}"));
        assertEquals(1L, prestamo.getEmpleadoId());
        assertEquals(2L, prestamo.getAutorizoId());
        assertEquals(3L, prestamo.getAreaId());
        assertEquals(EstadoPrestamo.SOLICITADO, prestamo.getEstado());
        assertEquals(FECHA_PRESTAMO, prestamo.getFechaPrestamo());
        assertEquals(FECHA_PRESTAMO.plusDays(7), prestamo.getFechaDevolucionProyectada());
        assertEquals("Uso de mantenimiento", prestamo.getObservaciones());
        assertEquals(List.of(EQUIPO), prestamo.getEquipos());
        assertFalse(prestamo.tieneFirmaSolicitante());
    }

    @Test
    void crearPermiteDevolucionProyectadaElMismoDiaDelPrestamo() {
        Prestamo prestamo = crearPrestamo(FECHA_PRESTAMO, FECHA_PRESTAMO, null);

        assertEquals(FECHA_PRESTAMO, prestamo.getFechaDevolucionProyectada());
    }

    @Test
    void crearRechazaDevolucionProyectadaAnteriorAlPrestamo() {
        PrestamoInvalidoException error = assertThrows(
                PrestamoInvalidoException.class,
                () -> crearPrestamo(FECHA_PRESTAMO, FECHA_PRESTAMO.minusDays(1), null));

        assertEquals("La fecha proyectada de devolución no puede preceder al préstamo", error.getMessage());
    }

    @Test
    void crearRechazaIdsNoPositivos() {
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(0L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO.plusDays(1), null, List.of(EQUIPO)));
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, -2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO.plusDays(1), null, List.of(EQUIPO)));
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, 2L, null, FECHA_PRESTAMO, FECHA_PRESTAMO.plusDays(1), null, List.of(EQUIPO)));
    }

    @Test
    void crearRequiereAlMenosUnEquipoYNoPermiteDuplicados() {
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO, null, List.of()));
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO, null, List.of(EQUIPO, EQUIPO)));
    }

    private static Prestamo crearPrestamo(LocalDate fecha, LocalDate fechaDevolucion, String observaciones) {
        return Prestamo.crear(1L, 2L, 3L, fecha, fechaDevolucion, observaciones, List.of(EQUIPO));
    }
}
