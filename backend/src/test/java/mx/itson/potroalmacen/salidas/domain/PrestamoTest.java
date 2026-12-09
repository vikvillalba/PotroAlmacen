package mx.itson.potroalmacen.salidas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoEstadoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.junit.jupiter.api.Test;

class PrestamoTest {

    private static final LocalDate FECHA_PRESTAMO = LocalDate.of(2026, 12, 7);
    private static final EquipoRef EQUIPO = new EquipoRef(100L, "ACT-100", "Taladro");

    @Test
    void crearGeneraSolicitudConFolioYEstadoSolicitado() {
        Prestamo prestamo = crearPrestamo(FECHA_PRESTAMO.plusDays(7), "  Uso de mantenimiento  ");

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
        assertNull(prestamo.getFechaDevolucionReal());
        assertNull(prestamo.getCondicionDevolucion());
    }

    @Test
    void crearPermiteDevolucionProyectadaElMismoDiaDelPrestamo() {
        Prestamo prestamo = crearPrestamo(FECHA_PRESTAMO, null);

        assertEquals(FECHA_PRESTAMO, prestamo.getFechaDevolucionProyectada());
    }

    @Test
    void crearRechazaDevolucionProyectadaAnteriorAlPrestamo() {
        PrestamoInvalidoException error =
                assertThrows(PrestamoInvalidoException.class, () -> crearPrestamo(FECHA_PRESTAMO.minusDays(1), null));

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
    void crearRechazaFechasObligatoriasNulas() {
        assertThrows(
                NullPointerException.class,
                () -> Prestamo.crear(1L, 2L, 3L, null, FECHA_PRESTAMO, null, List.of(EQUIPO)));
        assertThrows(
                NullPointerException.class,
                () -> Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, null, null, List.of(EQUIPO)));
    }

    @Test
    void crearNormalizaObservacionesVaciasYPermiteElLimite() {
        Prestamo sinObservaciones = crearPrestamo(FECHA_PRESTAMO, "  ");
        String observacionesEnLimite = "x".repeat(Prestamo.OBSERVACIONES_MAXIMO);
        Prestamo enLimite = crearPrestamo(FECHA_PRESTAMO, observacionesEnLimite);

        assertNull(sinObservaciones.getObservaciones());
        assertEquals(Prestamo.OBSERVACIONES_MAXIMO, enLimite.getObservaciones().length());
    }

    @Test
    void crearRechazaObservacionesQueExcedenElLimite() {
        String observacionesLargas = "x".repeat(Prestamo.OBSERVACIONES_MAXIMO + 1);

        PrestamoInvalidoException error =
                assertThrows(PrestamoInvalidoException.class, () -> crearPrestamo(FECHA_PRESTAMO, observacionesLargas));

        assertEquals(
                "Las observaciones no pueden exceder " + Prestamo.OBSERVACIONES_MAXIMO + " caracteres",
                error.getMessage());
    }

    @Test
    void crearRequiereAlMenosUnEquipoYNoPermiteDuplicados() {
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO, null, List.of()));
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO, null, List.of(EQUIPO, EQUIPO)));
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO, null, null));
        assertThrows(
                PrestamoInvalidoException.class,
                () -> Prestamo.crear(
                        1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO, null, Collections.singletonList(null)));
    }

    @Test
    void registrarDevolucionGuardaFechaYCondicion() {
        Prestamo prestamo = entregado();
        LocalDate fechaReal = FECHA_PRESTAMO.plusDays(2);

        prestamo.registrarDevolucion(fechaReal, CondicionEquipo.DANADO);

        assertEquals(EstadoPrestamo.DEVUELTO, prestamo.getEstado());
        assertEquals(fechaReal, prestamo.getFechaDevolucionReal());
        assertEquals(CondicionEquipo.DANADO, prestamo.getCondicionDevolucion());
    }

    @Test
    void registrarDevolucionRechazaDatosNulosSinCambiarElPrestamo() {
        Prestamo prestamo = entregado();

        assertThrows(PrestamoInvalidoException.class, () -> prestamo.registrarDevolucion(null, CondicionEquipo.BUENO));
        assertThrows(PrestamoInvalidoException.class, () -> prestamo.registrarDevolucion(FECHA_PRESTAMO, null));

        assertEquals(EstadoPrestamo.ENTREGADO, prestamo.getEstado());
        assertNull(prestamo.getFechaDevolucionReal());
        assertNull(prestamo.getCondicionDevolucion());
    }

    @Test
    void registrarDevolucionRechazaFechaAnteriorAlPrestamo() {
        Prestamo prestamo = entregado();

        assertThrows(
                PrestamoInvalidoException.class,
                () -> prestamo.registrarDevolucion(FECHA_PRESTAMO.minusDays(1), CondicionEquipo.BUENO));

        assertEquals(EstadoPrestamo.ENTREGADO, prestamo.getEstado());
        assertNull(prestamo.getFechaDevolucionReal());
    }

    @Test
    void reconstruirAceptaPrestamoHistoricoDevueltoSinDatosDeDevolucion() {
        Prestamo prestamo = reconstruir(null, null);

        assertEquals(EstadoPrestamo.DEVUELTO, prestamo.getEstado());
        assertNull(prestamo.getFechaDevolucionReal());
        assertNull(prestamo.getCondicionDevolucion());
    }

    @Test
    void reconstruirRechazaDatosDeDevolucionIncompletosOFechaAnterior() {
        assertThrows(PrestamoInvalidoException.class, () -> reconstruir(FECHA_PRESTAMO, null));
        assertThrows(PrestamoInvalidoException.class, () -> reconstruir(null, CondicionEquipo.BUENO));
        assertThrows(
                PrestamoInvalidoException.class, () -> reconstruir(FECHA_PRESTAMO.minusDays(1), CondicionEquipo.BUENO));
    }

    @Test
    void registrarDevolucionSoloAceptaPrestamosEntregados() {
        Prestamo prestamo = crearPrestamo(FECHA_PRESTAMO.plusDays(7), null);

        assertThrows(
                PrestamoEstadoInvalidoException.class,
                () -> prestamo.registrarDevolucion(FECHA_PRESTAMO, CondicionEquipo.BUENO));
        assertEquals(EstadoPrestamo.SOLICITADO, prestamo.getEstado());
    }

    private static Prestamo entregado() {
        Prestamo prestamo = crearPrestamo(FECHA_PRESTAMO.plusDays(7), null);
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1});
        prestamo.entregar();
        return prestamo;
    }

    private static Prestamo reconstruir(LocalDate fechaDevolucionReal, CondicionEquipo condicionDevolucion) {
        return Prestamo.reconstruir(
                1L,
                "PRE-HIST-1",
                1L,
                2L,
                3L,
                EstadoPrestamo.DEVUELTO,
                FECHA_PRESTAMO,
                FECHA_PRESTAMO.plusDays(7),
                null,
                null,
                fechaDevolucionReal,
                condicionDevolucion,
                List.of(EQUIPO));
    }

    private static Prestamo crearPrestamo(LocalDate fechaDevolucion, String observaciones) {
        return Prestamo.crear(1L, 2L, 3L, PrestamoTest.FECHA_PRESTAMO, fechaDevolucion, observaciones, List.of(EQUIPO));
    }
}
