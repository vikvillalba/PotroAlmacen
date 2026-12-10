package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import mx.itson.potroalmacen.salidas.eventos.PrestamoEntregado;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EntregarPrestamoServiceTest {

    private static final String FOLIO = "PRE-TEST-1";
    private static final List<EquipoRef> EQUIPOS =
            List.of(new EquipoRef(10L, "ACT-010", "Taladro"), new EquipoRef(11L, "ACT-011", "Aspiradora"));

    private static final Instant AHORA = Instant.parse("2026-12-08T18:00:00Z");

    private final FakePrestamoRepository prestamos = new FakePrestamoRepository();
    private final FakeInventario inventario = new FakeInventario();
    private final List<Object> eventos = new ArrayList<>();
    private EntregarPrestamoService servicio;

    @BeforeEach
    void setUp() {
        prestamos.prestamo = crearPrestamoValidado();
        prestamos.guardados.clear();
        inventario.prestados.clear();
        eventos.clear();
        servicio = new EntregarPrestamoService(prestamos, inventario, eventos::add, Clock.fixed(AHORA, ZoneOffset.UTC));
    }

    @Test
    void entregarCambiaEstadoMarcaPrestadosLosEquiposYGuardaElPrestamo() {
        Prestamo resultado = servicio.entregar(new EntregarPrestamoCommand(" " + FOLIO + " "));

        assertEquals(EstadoPrestamo.ENTREGADO, resultado.getEstado());
        assertEquals(List.of(10L, 11L), inventario.prestados);
        assertEquals(List.of(prestamos.prestamo), prestamos.guardados);
    }

    @Test
    void entregarPublicaPrestamoEntregadoParaAuditoria() {
        servicio.entregar(new EntregarPrestamoCommand(FOLIO));

        assertEquals(List.of(new PrestamoEntregado(1L, FOLIO, 1L, 2L, AHORA)), eventos);
    }

    @Test
    void entregarSinFolioNoMarcaEquiposNiGuarda() {
        assertThrows(PrestamoInvalidoException.class, () -> servicio.entregar(new EntregarPrestamoCommand(" ")));

        assertTrue(inventario.prestados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(eventos.isEmpty());
    }

    @Test
    void entregarConFolioInexistenteNoMarcaEquiposNiGuarda() {
        prestamos.prestamo = null;

        assertThrows(PrestamoNoEncontradoException.class, () -> servicio.entregar(new EntregarPrestamoCommand(FOLIO)));

        assertTrue(inventario.prestados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(eventos.isEmpty());
    }

    @Test
    void entregarPrestamoNoValidadoNoMarcaEquiposNiGuarda() {
        prestamos.prestamo = crearPrestamoSolicitado();

        assertThrows(PrestamoInvalidoException.class, () -> servicio.entregar(new EntregarPrestamoCommand(FOLIO)));

        assertTrue(inventario.prestados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(eventos.isEmpty());
        assertEquals(EstadoPrestamo.SOLICITADO, prestamos.prestamo.getEstado());
    }

    @Test
    void entregarPrestamoValidadoSinFirmaNoMarcaEquiposNiGuarda() {
        prestamos.prestamo = crearPrestamoSolicitado();
        prestamos.prestamo.validar();

        assertThrows(PrestamoInvalidoException.class, () -> servicio.entregar(new EntregarPrestamoCommand(FOLIO)));

        assertTrue(inventario.prestados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(eventos.isEmpty());
        assertEquals(EstadoPrestamo.VALIDADO, prestamos.prestamo.getEstado());
    }

    @Test
    void entregarPorSegundaVezNoVuelveAMarcarEquiposNiGuardar() {
        var comando = new EntregarPrestamoCommand(FOLIO);
        servicio.entregar(comando);
        List<Long> prestadosEnPrimeraEntrega = List.copyOf(inventario.prestados);

        assertThrows(PrestamoInvalidoException.class, () -> servicio.entregar(comando));

        assertEquals(prestadosEnPrimeraEntrega, inventario.prestados);
        assertEquals(1, prestamos.guardados.size());
    }

    @Test
    void siMaterialesNoPuedeMarcarUnEquipoNoGuardaElPrestamo() {
        inventario.idEquipoQueFalla = 11L;

        assertThrows(IllegalStateException.class, () -> servicio.entregar(new EntregarPrestamoCommand(FOLIO)));

        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(eventos.isEmpty());
    }

    private static Prestamo crearPrestamoValidado() {
        Prestamo prestamo = crearPrestamoSolicitado();
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1, 2, 3});
        return prestamo;
    }

    private static Prestamo crearPrestamoSolicitado() {
        return Prestamo.crear(
                        1L, 2L, 3L, LocalDate.of(2026, 12, 3), LocalDate.of(2026, 12, 10), "Prueba de entrega", EQUIPOS)
                .conIdYFolio(1L, FOLIO);
    }

    private static final class FakeInventario implements InventarioPort {
        final List<Long> prestados = new ArrayList<>();
        Long idEquipoQueFalla;

        @Override
        public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            throw new UnsupportedOperationException("Esta prueba no registra salidas de materiales.");
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no consulta equipos disponibles.");
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no consulta equipos disponibles con bloqueo.");
        }

        @Override
        public void marcarDisponible(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no libera equipos.");
        }

        @Override
        public void marcarPrestado(Long idEquipo) {
            if (idEquipo.equals(idEquipoQueFalla)) {
                throw new IllegalStateException("Fallo intencional al prestar el equipo");
            }
            prestados.add(idEquipo);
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

        @Override
        public boolean existeAsignacionAbiertaPorEquipo(Long idEquipo) {
            return false;
        }
    }
}
