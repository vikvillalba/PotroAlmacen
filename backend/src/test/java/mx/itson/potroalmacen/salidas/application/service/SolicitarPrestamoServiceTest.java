package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand.EquipoSolicitado;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SolicitarPrestamoServiceTest {

    private static final int ID_EMPLEADO = 1;
    private static final int ID_AUTORIZADOR = 2;
    private static final int ID_AREA = 10;
    private static final Long ID_EQUIPO = 100L;
    private static final EquipoRef EQUIPO = new EquipoRef(ID_EQUIPO, "ACT-100", "Taladro");

    private final FakePrestamoRepository prestamos = new FakePrestamoRepository();
    private final FakeInventario inventario = new FakeInventario();
    private boolean empleadoPerteneceAlArea;
    private SolicitarPrestamoService servicio;

    @BeforeEach
    void setUp() {
        prestamos.guardados.clear();
        inventario.disponibilidad = Optional.of(EQUIPO);
        inventario.consultas = 0;
        empleadoPerteneceAlArea = true;

        EmpleadoConsultaPort empleados = id -> Optional.ofNullable(Map.of(
                        ID_EMPLEADO, new EmpleadoRef(ID_EMPLEADO, "María López", "Técnica"),
                        ID_AUTORIZADOR, new EmpleadoRef(ID_AUTORIZADOR, "José Ramírez", "Coordinador"))
                .get(id));
        PertenenciaAreaPort pertenencia =
                (idEmpleado, idArea) -> empleadoPerteneceAlArea && idEmpleado == ID_EMPLEADO && idArea == ID_AREA;

        servicio = new SolicitarPrestamoService(prestamos, inventario, empleados, pertenencia);
    }

    @Test
    void solicitarCreaPrestamoConEquiposDisponiblesYLoGuarda() {
        Prestamo resultado = servicio.solicitar(comandoValido());

        assertEquals(1, prestamos.guardados.size());
        assertEquals(1L, resultado.getId());
        assertEquals("PRE-TEST-1", resultado.getFolio());
        assertEquals((long) ID_EMPLEADO, resultado.getEmpleadoId());
        assertEquals((long) ID_AUTORIZADOR, resultado.getAutorizoId());
        assertEquals((long) ID_AREA, resultado.getAreaId());
        assertEquals(EstadoPrestamo.SOLICITADO, resultado.getEstado());
        assertEquals(List.of(EQUIPO), resultado.getEquipos());
        assertEquals(1, inventario.consultas);
    }

    @Test
    void solicitarConEquipoNoDisponibleNoGuardaElPrestamo() {
        inventario.disponibilidad = Optional.empty();

        assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comandoValido()));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(1, inventario.consultas);
    }

    @Test
    void solicitarSiEmpleadoNoPerteneceAlAreaNoConsultaEquiposNiGuarda() {
        empleadoPerteneceAlArea = false;

        assertThrows(EmpleadoNoPerteneceAreaException.class, () -> servicio.solicitar(comandoValido()));

        assertEquals(0, inventario.consultas);
        assertTrue(prestamos.guardados.isEmpty());
    }

    private static SolicitudPrestamoCommand comandoValido() {
        return new SolicitudPrestamoCommand(
                (long) ID_EMPLEADO,
                (long) ID_AUTORIZADOR,
                (long) ID_AREA,
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 10),
                "Mantenimiento del aula",
                List.of(new EquipoSolicitado(ID_EQUIPO)));
    }

    private static final class FakeInventario implements InventarioPort {
        Optional<EquipoRef> disponibilidad = Optional.empty();
        int consultas;

        @Override
        public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            throw new UnsupportedOperationException("Esta prueba no registra salidas de materiales.");
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
            consultas++;
            return disponibilidad;
        }

        @Override
        public void marcarDisponible(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no libera equipos.");
        }
    }

    private static final class FakePrestamoRepository implements PrestamoRepositoryPort {
        final List<Prestamo> guardados = new ArrayList<>();

        @Override
        public Prestamo guardar(Prestamo prestamo) {
            Prestamo guardado = prestamo.conIdYFolio(guardados.size() + 1L, "PRE-TEST-1");
            guardados.add(guardado);
            return guardado;
        }

        @Override
        public Optional<Prestamo> buscarPorFolio(String folio) {
            return guardados.stream()
                    .filter(prestamo -> prestamo.getFolio().equals(folio))
                    .findFirst();
        }

        @Override
        public List<Prestamo> listarTodos() {
            return List.copyOf(guardados);
        }
    }
}
