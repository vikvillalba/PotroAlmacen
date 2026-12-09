package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.application.port.out.PublicadorEventosPort;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import mx.itson.potroalmacen.salidas.eventos.PrestamoDevuelto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DevolverPrestamoServiceTest {

    private static final String FOLIO = "PRE-TEST-1";
    private static final List<EquipoRef> EQUIPOS =
            List.of(new EquipoRef(10L, "ACT-010", "Taladro"), new EquipoRef(11L, "ACT-011", "Aspiradora"));

    private final FakePrestamoRepository prestamos = new FakePrestamoRepository();
    private final FakeInventario inventario = new FakeInventario();
    private final FakePublicadorEventos publicadorEventos = new FakePublicadorEventos();
    private DevolverPrestamoService servicio;

    @BeforeEach
    void setUp() {
        prestamos.prestamo = crearPrestamoEntregado();
        prestamos.guardados.clear();
        inventario.liberados.clear();
        publicadorEventos.eventos.clear();
        servicio = new DevolverPrestamoService(prestamos, inventario, publicadorEventos);
    }

    @Test
    void devolverCambiaEstadoLiberaTodosLosEquiposYGuardaElPrestamo() {
        LocalDate hoy = LocalDate.now();
        Prestamo resultado = servicio.devolver(new DevolverPrestamoCommand(FOLIO, CondicionEquipo.DANADO));

        assertEquals(EstadoPrestamo.DEVUELTO, resultado.getEstado());
        assertEquals(hoy, resultado.getFechaDevolucionReal());
        assertEquals(CondicionEquipo.DANADO, resultado.getCondicionDevolucion());
        assertEquals(List.of(10L, 11L), inventario.liberados);
        assertEquals(List.of(prestamos.prestamo), prestamos.guardados);
        assertEquals(1, publicadorEventos.eventos.size());
        PrestamoDevuelto evento = (PrestamoDevuelto) publicadorEventos.eventos.getFirst();
        assertEquals(resultado.getId(), evento.prestamoId());
        assertEquals(resultado.getFolio(), evento.folio());
        assertEquals(resultado.getEmpleadoId(), evento.empleadoId());
        assertEquals(evento.empleadoId(), evento.usuarioId());
        assertNotNull(evento.ocurridoEn());
    }

    @Test
    void devolverConFolioInexistenteNoLiberaEquiposNiGuarda() {
        prestamos.prestamo = null;

        assertThrows(
                PrestamoNoEncontradoException.class,
                () -> servicio.devolver(new DevolverPrestamoCommand(FOLIO, CondicionEquipo.BUENO)));

        assertTrue(inventario.liberados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(publicadorEventos.eventos.isEmpty());
    }

    @Test
    void devolverPrestamoNoEntregadoNoLiberaEquiposNiGuarda() {
        prestamos.prestamo = crearPrestamoSolicitado();

        assertThrows(
                PrestamoInvalidoException.class,
                () -> servicio.devolver(new DevolverPrestamoCommand(FOLIO, CondicionEquipo.BUENO)));

        assertTrue(inventario.liberados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(publicadorEventos.eventos.isEmpty());
        assertEquals(EstadoPrestamo.SOLICITADO, prestamos.prestamo.getEstado());
    }

    @Test
    void devolverPorSegundaVezNoVuelveALiberarEquiposNiGuardar() {
        var comando = new DevolverPrestamoCommand(FOLIO, CondicionEquipo.BUENO);
        servicio.devolver(comando);
        List<Long> liberadosEnPrimeraDevolucion = List.copyOf(inventario.liberados);

        assertThrows(PrestamoInvalidoException.class, () -> servicio.devolver(comando));

        assertEquals(liberadosEnPrimeraDevolucion, inventario.liberados);
        assertEquals(1, prestamos.guardados.size());
        assertEquals(1, publicadorEventos.eventos.size());
    }

    @Test
    void devolverSinCondicionNoLiberaEquiposNiGuardaNiPublicaEvento() {
        assertThrows(
                PrestamoInvalidoException.class, () -> servicio.devolver(new DevolverPrestamoCommand(FOLIO, null)));

        assertTrue(inventario.liberados.isEmpty());
        assertTrue(prestamos.guardados.isEmpty());
        assertTrue(publicadorEventos.eventos.isEmpty());
        assertEquals(EstadoPrestamo.ENTREGADO, prestamos.prestamo.getEstado());
    }

    private static Prestamo crearPrestamoEntregado() {
        Prestamo prestamo = crearPrestamoSolicitado();
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1, 2, 3});
        prestamo.entregar();
        return prestamo;
    }

    private static Prestamo crearPrestamoSolicitado() {
        LocalDate fechaPrestamo = LocalDate.now().minusDays(1);
        return Prestamo.crear(1L, 2L, 3L, fechaPrestamo, fechaPrestamo.plusDays(7), "Prueba de devolución", EQUIPOS)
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
        public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no consulta equipos disponibles con bloqueo.");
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

    private static final class FakePublicadorEventos implements PublicadorEventosPort {
        final List<Object> eventos = new ArrayList<>();

        @Override
        public void publicar(Object evento) {
            eventos.add(evento);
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
