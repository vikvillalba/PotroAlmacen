package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.itson.potroalmacen.areas.domain.exceptions.AreaNoEncontradaException;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand.EquipoSolicitado;
import mx.itson.potroalmacen.salidas.application.port.out.AreaConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SolicitarPrestamoServiceTest {

    private static final Long ID_EMPLEADO = 1L;
    private static final Long ID_AUTORIZADOR = 2L;
    private static final Long ID_AREA = 10L;
    private static final Long ID_EQUIPO = 100L;
    private static final EquipoRef EQUIPO = new EquipoRef(ID_EQUIPO, "ACT-100", "Taladro");
    private static final LocalDate HOY = LocalDate.of(2026, 12, 4);

    private final FakePrestamoRepository prestamos = new FakePrestamoRepository();
    private final FakeInventario inventario = new FakeInventario();
    private final FakeAreaConsulta areas = new FakeAreaConsulta();
    private boolean empleadoPerteneceAlArea;
    private SolicitarPrestamoService servicio;

    @BeforeEach
    void setUp() {
        prestamos.existentes.clear();
        prestamos.guardados.clear();
        prestamos.equiposConPrestamoAbierto.clear();
        prestamos.equiposConsultadosPorAsignacionAbierta.clear();
        inventario.disponibilidad = Optional.of(EQUIPO);
        inventario.disponibilidadesPorId.clear();
        inventario.equiposBloqueados.clear();
        inventario.consultas = 0;
        areas.areaExiste = true;
        empleadoPerteneceAlArea = true;

        EmpleadoConsultaPort empleados = id -> {
            if (id == null) {
                return Optional.empty();
            }
            return Optional.ofNullable(Map.of(
                            ID_EMPLEADO.intValue(),
                            new EmpleadoRef(ID_EMPLEADO.intValue(), "María López", "Técnica"),
                            ID_AUTORIZADOR.intValue(),
                            new EmpleadoRef(ID_AUTORIZADOR.intValue(), "José Ramírez", "Coordinador"))
                    .get(id));
        };
        PertenenciaAreaPort pertenencia = (idEmpleado, idArea) -> empleadoPerteneceAlArea
                && idEmpleado != null
                && idArea != null
                && idEmpleado.longValue() == ID_EMPLEADO
                && idArea.longValue() == ID_AREA;

        servicio = new SolicitarPrestamoService(
                prestamos,
                inventario,
                empleados,
                pertenencia,
                areas,
                Clock.fixed(HOY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
    }

    @Test
    void solicitarCreaPrestamoConEquiposDisponiblesYLoGuarda() {
        Prestamo resultado = servicio.solicitar(comandoValido());

        assertEquals(1, prestamos.guardados.size());
        assertEquals(1L, resultado.getId());
        assertEquals("PRE-TEST-1", resultado.getFolio());
        assertEquals(ID_EMPLEADO, resultado.getEmpleadoId());
        assertEquals(ID_AUTORIZADOR, resultado.getAutorizoId());
        assertEquals(ID_AREA, resultado.getAreaId());
        assertEquals(EstadoPrestamo.SOLICITADO, resultado.getEstado());
        assertEquals("Mantenimiento del aula", resultado.getObservaciones());
        assertEquals(List.of(EQUIPO), resultado.getEquipos());
        assertFalse(resultado.tieneFirmaSolicitante());
        assertEquals(1, inventario.consultas);
        assertEquals(List.of(ID_EQUIPO), inventario.equiposBloqueados);
        assertEquals(List.of(ID_EQUIPO), prestamos.equiposConsultadosPorAsignacionAbierta);
    }

    @Test
    void solicitarConEquipoYaAsociadoAUnPrestamoAbiertoNoGuardaElPrestamo() {
        prestamos.equiposConPrestamoAbierto.add(ID_EQUIPO);

        assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comandoValido()));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(List.of(ID_EQUIPO), inventario.equiposBloqueados);
        assertEquals(List.of(ID_EQUIPO), prestamos.equiposConsultadosPorAsignacionAbierta);
    }

    @Test
    void solicitarBloqueaLosEquiposEnOrdenAscendenteDeId() {
        EquipoRef equipo100 = new EquipoRef(100L, "ACT-100", "Taladro");
        EquipoRef equipo101 = new EquipoRef(101L, "ACT-101", "Aspiradora");
        EquipoRef equipo102 = new EquipoRef(102L, "ACT-102", "Escalera");
        inventario.disponibilidadesPorId.put(100L, equipo100);
        inventario.disponibilidadesPorId.put(101L, equipo101);
        inventario.disponibilidadesPorId.put(102L, equipo102);
        SolicitudPrestamoCommand comando = new SolicitudPrestamoCommand(
                ID_EMPLEADO,
                ID_AUTORIZADOR,
                ID_AREA,
                HOY,
                HOY.plusDays(7),
                "Mantenimiento del aula",
                List.of(new EquipoSolicitado(102L), new EquipoSolicitado(100L), new EquipoSolicitado(101L)));

        Prestamo resultado = servicio.solicitar(comando);

        assertEquals(List.of(100L, 101L, 102L), inventario.equiposBloqueados);
        assertEquals(List.of(100L, 101L, 102L), prestamos.equiposConsultadosPorAsignacionAbierta);
        assertEquals(List.of(equipo100, equipo101, equipo102), resultado.getEquipos());
    }

    @Test
    void solicitarConEquipoNoDisponibleNoGuardaElPrestamo() {
        inventario.disponibilidad = Optional.empty();

        assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comandoValido()));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(1, inventario.consultas);
    }

    @Test
    void solicitarConComandoNuloLoRechaza() {
        assertThrows(NullPointerException.class, () -> servicio.solicitar(null));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConEmpleadoInexistenteSeRechazaAntesDeConsultarOtrosPuertos() {
        assertThrows(
                EmpleadoNoEncontradoException.class,
                () -> servicio.solicitar(comandoCon(99L, ID_AUTORIZADOR, ID_AREA)));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConAutorizadorInexistenteSeRechazaAntesDeConsultarArea() {
        assertThrows(
                EmpleadoNoEncontradoException.class, () -> servicio.solicitar(comandoCon(ID_EMPLEADO, 99L, ID_AREA)));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConIdDeEmpleadoFueraDelRangoDePersonalSeRechaza() {
        Long idFueraDeRango = (long) Integer.MAX_VALUE + 1;

        assertThrows(
                PrestamoInvalidoException.class,
                () -> servicio.solicitar(comandoCon(idFueraDeRango, ID_AUTORIZADOR, ID_AREA)));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConIdDeAutorizadorFueraDelRangoDePersonalSeRechaza() {
        Long idFueraDeRango = (long) Integer.MAX_VALUE + 1;

        assertThrows(
                PrestamoInvalidoException.class,
                () -> servicio.solicitar(comandoCon(ID_EMPLEADO, idFueraDeRango, ID_AREA)));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConIdDeAreaFueraDelRangoDePersonalSeRechaza() {
        Long idFueraDeRango = (long) Integer.MAX_VALUE + 1;

        assertThrows(
                PrestamoInvalidoException.class,
                () -> servicio.solicitar(comandoCon(ID_EMPLEADO, ID_AUTORIZADOR, idFueraDeRango)));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConFechaDeDevolucionAnteriorSeRechazaYNoGuarda() {
        SolicitudPrestamoCommand comando = new SolicitudPrestamoCommand(
                ID_EMPLEADO,
                ID_AUTORIZADOR,
                ID_AREA,
                HOY,
                HOY.minusDays(1),
                null,
                List.of(new EquipoSolicitado(ID_EQUIPO)));

        assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comando));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(1, inventario.consultas);
    }

    @Test
    void solicitarConFechaDePrestamoDistintaDeHoySeRechazaYNoGuarda() {
        for (LocalDate fecha : List.of(HOY.minusDays(1), HOY.plusDays(1))) {
            SolicitudPrestamoCommand comando = new SolicitudPrestamoCommand(
                    ID_EMPLEADO,
                    ID_AUTORIZADOR,
                    ID_AREA,
                    fecha,
                    fecha.plusDays(7),
                    null,
                    List.of(new EquipoSolicitado(ID_EQUIPO)));

            assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comando));
        }

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConPrestamoMayorANoventaDiasSeRechazaYNoGuarda() {
        SolicitudPrestamoCommand comando = new SolicitudPrestamoCommand(
                ID_EMPLEADO,
                ID_AUTORIZADOR,
                ID_AREA,
                HOY,
                HOY.plusDays(91),
                null,
                List.of(new EquipoSolicitado(ID_EQUIPO)));

        assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comando));

        assertTrue(prestamos.guardados.isEmpty());
        assertEquals(0, inventario.consultas);
    }

    @Test
    void solicitarConAreaInexistenteNoConsultaEquiposNiGuarda() {
        areas.areaExiste = false;

        assertThrows(AreaNoEncontradaException.class, () -> servicio.solicitar(comandoValido()));

        assertEquals(0, inventario.consultas);
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void solicitarSiEmpleadoNoPerteneceAlAreaNoConsultaEquiposNiGuarda() {
        empleadoPerteneceAlArea = false;

        assertThrows(EmpleadoNoPerteneceAreaException.class, () -> servicio.solicitar(comandoValido()));

        assertEquals(0, inventario.consultas);
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void solicitarConPrestamoEntregadoVencidoDelEmpleadoSeRechazaAntesDeConsultarEquipos() {
        prestamos.existentes.add(
                prestamoExistente(ID_EMPLEADO, EstadoPrestamo.ENTREGADO, HOY.minusDays(1), "PRE-VENCIDO"));

        assertThrows(PrestamoInvalidoException.class, () -> servicio.solicitar(comandoValido()));

        assertEquals(0, inventario.consultas);
        assertTrue(prestamos.guardados.isEmpty());
    }

    @Test
    void solicitarConPrestamoDevueltoAunqueSuFechaHayaPasadoSePermite() {
        prestamos.existentes.add(
                prestamoExistente(ID_EMPLEADO, EstadoPrestamo.DEVUELTO, HOY.minusDays(1), "PRE-DEVUELTO"));

        Prestamo resultado = servicio.solicitar(comandoValido());

        assertEquals(1, prestamos.guardados.size());
        assertEquals(EstadoPrestamo.SOLICITADO, resultado.getEstado());
    }

    @Test
    void solicitarConPrestamoEntregadoConDevolucionProyectadaParaHoySePermite() {
        prestamos.existentes.add(prestamoExistente(ID_EMPLEADO, EstadoPrestamo.ENTREGADO, HOY, "PRE-VENCE-HOY"));

        Prestamo resultado = servicio.solicitar(comandoValido());

        assertEquals(1, prestamos.guardados.size());
        assertEquals(EstadoPrestamo.SOLICITADO, resultado.getEstado());
    }

    @Test
    void solicitarNoSeBloqueaPorPrestamoVencidoDeOtroEmpleado() {
        prestamos.existentes.add(prestamoExistente(99L, EstadoPrestamo.ENTREGADO, HOY.minusDays(1), "PRE-OTRO"));

        Prestamo resultado = servicio.solicitar(comandoValido());

        assertEquals(1, prestamos.guardados.size());
        assertEquals(EstadoPrestamo.SOLICITADO, resultado.getEstado());
    }

    private static SolicitudPrestamoCommand comandoValido() {
        return new SolicitudPrestamoCommand(
                ID_EMPLEADO,
                ID_AUTORIZADOR,
                ID_AREA,
                HOY,
                HOY.plusDays(7),
                "Mantenimiento del aula",
                List.of(new EquipoSolicitado(ID_EQUIPO)));
    }

    private static SolicitudPrestamoCommand comandoCon(Long empleadoId, Long autorizoId, Long areaId) {
        return new SolicitudPrestamoCommand(
                empleadoId,
                autorizoId,
                areaId,
                HOY,
                HOY.plusDays(7),
                "Mantenimiento del aula",
                List.of(new EquipoSolicitado(ID_EQUIPO)));
    }

    private static Prestamo prestamoExistente(
            Long empleadoId, EstadoPrestamo estado, LocalDate fechaDevolucion, String folio) {
        return Prestamo.reconstruir(
                50L,
                folio,
                empleadoId,
                ID_AUTORIZADOR,
                ID_AREA,
                estado,
                fechaDevolucion.minusDays(7),
                fechaDevolucion,
                null,
                null,
                null,
                null,
                List.of(EQUIPO));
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
        Optional<EquipoRef> disponibilidad = Optional.empty();
        final Map<Long, EquipoRef> disponibilidadesPorId = new HashMap<>();
        final List<Long> equiposBloqueados = new ArrayList<>();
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
        public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
            consultas++;
            equiposBloqueados.add(idEquipo);
            EquipoRef equipo = disponibilidadesPorId.get(idEquipo);
            return equipo == null ? disponibilidad : Optional.of(equipo);
        }

        @Override
        public void marcarDisponible(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no libera equipos.");
        }

        @Override
        public void marcarPrestado(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no presta equipos.");
        }
    }

    private static final class FakePrestamoRepository implements PrestamoRepositoryPort {
        final List<Prestamo> existentes = new ArrayList<>();
        final List<Prestamo> guardados = new ArrayList<>();
        final List<Long> equiposConPrestamoAbierto = new ArrayList<>();
        final List<Long> equiposConsultadosPorAsignacionAbierta = new ArrayList<>();

        @Override
        public Prestamo guardar(Prestamo prestamo) {
            Prestamo guardado = prestamo.conIdYFolio(existentes.size() + guardados.size() + 1L, "PRE-TEST-1");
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
            List<Prestamo> resultado = new ArrayList<>(existentes);
            resultado.addAll(guardados);
            return List.copyOf(resultado);
        }

        @Override
        public List<Prestamo> buscarVencidosPorEmpleado(Long empleadoId, LocalDate hoy) {
            return listarTodos().stream()
                    .filter(prestamo -> prestamo.getEmpleadoId().equals(empleadoId)
                            && prestamo.getEstado() == EstadoPrestamo.ENTREGADO
                            && prestamo.getFechaDevolucionProyectada().isBefore(hoy))
                    .toList();
        }

        @Override
        public List<Prestamo> buscarActivosPorEmpleado(Long empleadoId) {
            return listarTodos().stream()
                    .filter(prestamo -> prestamo.getEmpleadoId().equals(empleadoId)
                            && prestamo.getEstado() == EstadoPrestamo.ENTREGADO)
                    .toList();
        }

        @Override
        public boolean existeAsignacionAbiertaPorEquipo(Long idEquipo) {
            equiposConsultadosPorAsignacionAbierta.add(idEquipo);
            return equiposConPrestamoAbierto.contains(idEquipo);
        }
    }
}
