package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DevolverPrestamoServiceTest {

    private static final String FOLIO = "PRE-TEST-1";
    private static final List<EquipoRef> EQUIPOS =
            List.of(new EquipoRef(10L, "ACT-010", "Taladro"), new EquipoRef(11L, "ACT-011", "Aspiradora"));

    private final FakePrestamoRepository prestamos = new FakePrestamoRepository();
    private final FakeInventario inventario = new FakeInventario();
    private DevolverPrestamoService servicio;

    @BeforeEach
    void setUp() {
        prestamos.prestamo = crearPrestamoEntregado();
        prestamos.guardados.clear();
        inventario.liberados.clear();
        servicio = new DevolverPrestamoService(prestamos, inventario);
    }

    @Test
    void devolverCambiaEstadoLiberaTodosLosEquiposYGuardaElPrestamo() {
        Prestamo resultado = servicio.devolver(new DevolverPrestamoCommand(FOLIO));

        assertEquals(EstadoPrestamo.DEVUELTO, resultado.getEstado());
        assertEquals(List.of(10L, 11L), inventario.liberados);
        assertEquals(List.of(prestamos.prestamo), prestamos.guardados);
    }

    @Test
    void devolverConFolioInexistenteNoLiberaEquiposNiGuarda() {
        prestamos.prestamo = null;

        assertThrows(PrestamoNoEncontradoException.class, () -> servicio.devolver(new DevolverPrestamoCommand(FOLIO)));

        assertTrue(inventario.liberados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void devolverPrestamoNoEntregadoNoLiberaEquiposNiGuarda() {
        prestamos.prestamo = crearPrestamoSolicitado();

        assertThrows(PrestamoInvalidoException.class, () -> servicio.devolver(new DevolverPrestamoCommand(FOLIO)));

        assertTrue(inventario.liberados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(EstadoPrestamo.SOLICITADO, prestamos.prestamo.getEstado());
    }

    @Test
    void devolverPorSegundaVezNoVuelveALiberarEquiposNiGuardar() {
        var comando = new DevolverPrestamoCommand(FOLIO);
        servicio.devolver(comando);
        List<Long> liberadosEnPrimeraDevolucion = List.copyOf(inventario.liberados);

        assertThrows(PrestamoInvalidoException.class, () -> servicio.devolver(comando));

        assertEquals(liberadosEnPrimeraDevolucion, inventario.liberados);
        assertEquals(1, prestamos.guardados.size());
    }

    private static Prestamo crearPrestamoEntregado() {
        Prestamo prestamo = crearPrestamoSolicitado();
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1, 2, 3});
        prestamo.entregar();
        return prestamo;
    }

    private static Prestamo crearPrestamoSolicitado() {
        return Prestamo.crear(
                        1L,
                        2L,
                        3L,
                        LocalDate.of(2026, 12, 3),
                        LocalDate.of(2026, 12, 10),
                        "Prueba de devolución",
                        EQUIPOS)
                .conIdYFolio(1L, FOLIO);
    }

    private static final class FakeInventario implements InventarioPort {
        final List<Long> liberados = new ArrayList<>();

        @Override
        public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            throw new UnsupportedOperationException("Esta prueba no registra salidas de materiales.");
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no consulta equipos disponibles.");
        }

        @Override
        public void marcarDisponible(Long idEquipo) {
            liberados.add(idEquipo);
        }

        @Override
        public void marcarPrestado(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no presta equipos.");
        }
    }

    private static final class FakePrestamoRepository implements PrestamoRepositoryPort {
        final List<Prestamo> guardados = new ArrayList<>();
        Prestamo prestamo;

        @Override
        public Prestamo guardar(Prestamo prestamo) {
            guardados.add(prestamo);
            return prestamo;
        }

        @Override
        public Optional<Prestamo> buscarPorFolio(String folio) {
            return Optional.ofNullable(prestamo)
                    .filter(value -> value.getFolio().equals(folio));
        }

        @Override
        public List<Prestamo> listarTodos() {
            return List.copyOf(guardados);
        }

        @Override
        public List<Prestamo> buscarVencidosPorEmpleado(Long empleadoId, LocalDate hoy) {
            return List.of();
        }

        @Override
        public List<Prestamo> buscarActivosPorEmpleado(Long empleadoId) {
            return List.of();
        }
    }
}
