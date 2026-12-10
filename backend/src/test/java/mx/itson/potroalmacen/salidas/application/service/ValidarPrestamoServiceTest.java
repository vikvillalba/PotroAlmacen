package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import mx.itson.potroalmacen.areas.domain.exceptions.AreaNoEncontradaException;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.out.AreaConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ValidarPrestamoServiceTest {

    private static final String FOLIO = "PRE-TEST-1";
    private static final long ID_EMPLEADO = 1L;
    private static final long ID_AUTORIZO = 2L;
    private static final long ID_AREA = 10L;
    private static final LocalDate HOY = LocalDate.of(2026, 12, 4);
    private static final List<EquipoRef> EQUIPOS =
            List.of(new EquipoRef(100L, "ACT-100", "Taladro"), new EquipoRef(101L, "ACT-101", "Aspiradora"));

    private final FakePrestamoRepository prestamos = new FakePrestamoRepository();
    private final FakeInventario inventario = new FakeInventario();
    private final FakeAreaConsulta areas = new FakeAreaConsulta();
    private final Map<Integer, EmpleadoRef> empleados = new HashMap<>();
    private boolean perteneceAlArea;
    private ValidarPrestamoService servicio;

    @BeforeEach
    void setUp() {
        prestamos.porFolio = prestamo(FOLIO, EstadoPrestamo.SOLICITADO, HOY.plusDays(7));
        prestamos.otros.clear();
        prestamos.guardados.clear();
        inventario.noDisponibles.clear();
        areas.areaExiste = true;
        empleados.clear();
        empleados.put((int) ID_EMPLEADO, new EmpleadoRef((int) ID_EMPLEADO, "María López", "Técnica"));
        empleados.put((int) ID_AUTORIZO, new EmpleadoRef((int) ID_AUTORIZO, "José Ramírez", "Coordinador"));
        perteneceAlArea = true;

        servicio = new ValidarPrestamoService(
                prestamos,
                inventario,
                id -> Optional.ofNullable(empleados.get(id)),
                (idEmpleado, idArea) -> perteneceAlArea && idEmpleado == ID_EMPLEADO && idArea == ID_AREA,
                areas,
                Clock.fixed(HOY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    @Test
    void validarCambiaAValidadoYGuarda() {
        Prestamo resultado = servicio.validar(new ValidarPrestamoCommand(" " + FOLIO + " "));

        assertEquals(EstadoPrestamo.VALIDADO, resultado.getEstado());
        assertEquals(List.of(prestamos.porFolio), prestamos.guardados);
    }

    @Test
    void validarSinFolioFalla() {
        assertThrows(PrestamoInvalidoException.class, () -> servicio.validar(new ValidarPrestamoCommand(" ")));
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void validarFolioInexistenteFalla() {
        prestamos.porFolio = null;

        assertThrows(PrestamoNoEncontradoException.class, this::validar);
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void validarPrestamoQueNoEstaSolicitadoFalla() {
        prestamos.porFolio.validar();

        assertThrows(PrestamoInvalidoException.class, this::validar);
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void validarConSolicitanteInexistenteFalla() {
        empleados.remove((int) ID_EMPLEADO);

        assertNoCambia(EmpleadoNoEncontradoException.class);
    }

    @Test
    void validarConAutorizadorInexistenteFalla() {
        empleados.remove((int) ID_AUTORIZO);

        assertNoCambia(EmpleadoNoEncontradoException.class);
    }

    @Test
    void validarConAreaInexistenteFalla() {
        areas.areaExiste = false;

        assertNoCambia(AreaNoEncontradaException.class);
    }

    @Test
    void validarConSolicitanteFueraDelAreaFalla() {
        perteneceAlArea = false;

        assertNoCambia(EmpleadoNoPerteneceAreaException.class);
    }

    @Test
    void validarConPrestamoVencidoDelSolicitanteFalla() {
        Prestamo vencido = prestamo("PRE-VENCIDO", EstadoPrestamo.ENTREGADO, HOY.minusDays(1));
        prestamos.otros.add(vencido);

        assertNoCambia(PrestamoInvalidoException.class);
    }

    @Test
    void validarConPrestamoEntregadoQueNoHaVencidoPasa() {
        prestamos.otros.add(prestamo("PRE-AL-DIA", EstadoPrestamo.ENTREGADO, HOY));

        assertEquals(EstadoPrestamo.VALIDADO, validar().getEstado());
    }

    @Test
    void validarConEquipoQueYaNoEstaDisponibleFalla() {
        inventario.noDisponibles.add(101L);

        assertNoCambia(PrestamoInvalidoException.class);
    }

    private Prestamo validar() {
        return servicio.validar(new ValidarPrestamoCommand(FOLIO));
    }

    private void assertNoCambia(Class<? extends RuntimeException> error) {
        assertThrows(error, this::validar);
        assertEquals(EstadoPrestamo.SOLICITADO, prestamos.porFolio.getEstado());
        assertTrue(prestamos.guardados.isEmpty());
    }

    private static Prestamo prestamo(String folio, EstadoPrestamo estado, LocalDate fechaDevolucion) {
        return Prestamo.reconstruir(
                (long) folio.hashCode() & 0xFFFF | 1L,
                folio,
                ID_EMPLEADO,
                ID_AUTORIZO,
                ID_AREA,
                estado,
                fechaDevolucion.minusDays(7),
                fechaDevolucion,
                null,
                null,
                null,
                null,
                EQUIPOS);
    }

    private static final class FakeAreaConsulta implements AreaConsultaPort {
        boolean areaExiste = true;

        @Override
        public void validarMaterialPermitido(Integer idArea, String codigoMaterial, int cantidad) {}

        @Override
        public void validarAreaExiste(Integer idArea) {
            if (!areaExiste) {
                throw new AreaNoEncontradaException(idArea);
            }
        }
    }

    private static final class FakeInventario implements InventarioPort {
        final Set<Long> noDisponibles = new HashSet<>();

        @Override
        public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            throw new UnsupportedOperationException("Esta prueba no registra salidas de materiales.");
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
            if (noDisponibles.contains(idEquipo)) {
                return Optional.empty();
            }
            return EQUIPOS.stream().filter(e -> e.idEquipo().equals(idEquipo)).findFirst();
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
            return buscarEquipoDisponible(idEquipo);
        }

        @Override
        public void marcarDisponible(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no libera equipos.");
        }

        @Override
        public void marcarPrestado(Long idEquipo) {
            throw new UnsupportedOperationException("Validar no marca equipos como prestados.");
        }
    }

    private static final class FakePrestamoRepository implements PrestamoRepositoryPort {
        final List<Prestamo> otros = new ArrayList<>();
        final List<Prestamo> guardados = new ArrayList<>();
        Prestamo porFolio;

        @Override
        public Prestamo guardar(Prestamo prestamo) {
            guardados.add(prestamo);
            return prestamo;
        }

        @Override
        public Optional<Prestamo> buscarPorFolio(String folio) {
            return Optional.ofNullable(porFolio).filter(p -> p.getFolio().equals(folio));
        }

        @Override
        public List<Prestamo> listarTodos() {
            List<Prestamo> todos = new ArrayList<>(otros);
            if (porFolio != null) {
                todos.add(porFolio);
            }
            return todos;
        }

        @Override
        public List<Prestamo> buscarVencidosPorEmpleado(Long empleadoId, LocalDate hoy) {
            return listarTodos().stream()
                    .filter(p -> p.getEmpleadoId().equals(empleadoId)
                            && p.getEstado() == EstadoPrestamo.ENTREGADO
                            && p.getFechaDevolucionProyectada().isBefore(hoy))
                    .toList();
        }

        @Override
        public List<Prestamo> buscarActivosPorEmpleado(Long empleadoId) {
            throw new UnsupportedOperationException("Esta prueba no consulta préstamos activos.");
        }

        @Override
        public boolean existeAsignacionAbiertaPorEquipo(Long idEquipo) {
            return false;
        }
    }
}
