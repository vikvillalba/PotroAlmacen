package mx.itson.potroalmacen.salidas.application.service;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.itson.potroalmacen.areas.domain.exceptions.CantidadExcedeAsignacionAreaException;
import mx.itson.potroalmacen.areas.domain.exceptions.MaterialNoPermitidoEnAreaException;
import mx.itson.potroalmacen.materiales.domain.exceptions.ExistenciaInsuficienteException;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudEntregaCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudEntregaCommand.MaterialSolicitado;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarEmpleadoMaterialUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.AreaConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.BoletaRepositoryPort;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaConcurrenciaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PublicadorEventosPort;
import mx.itson.potroalmacen.salidas.domain.Boleta;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoBoleta;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.exceptions.BoletaInvalidaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.LimiteEntregaExcedidoException;
import mx.itson.potroalmacen.salidas.eventos.BoletaGenerada;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class SolicitarEntregaServiceTest {

    private static final EmpleadoRef ANA = new EmpleadoRef(1, "Ana López", "Intendente");
    private static final EmpleadoRef LUIS = new EmpleadoRef(2, "Luis Pérez", "Almacenista");
    private static final int AREA = 3;

    /** Ana (1) pertenece al área 3; Luis (2) no. */
    private final PertenenciaAreaPort pertenencia = (idEmpleado, idArea) -> idEmpleado == 1 && idArea == AREA;

    /** Área 3: LIM-001 hasta 10 por solicitud y LIM-002 hasta 5. */
    private final FakeArea areas = new FakeArea(Map.of("LIM-001", 10, "LIM-002", 5));

    private FakeInventario inventario;
    private FakeBoletaRepository boletas;
    private FakePublicador publicador;
    private SolicitarEntregaService service;

    @BeforeEach
    void setUp() {
        inventario = new FakeInventario();
        inventario.existencias.put("LIM-001", 10);
        inventario.existencias.put("LIM-002", 3);
        boletas = new FakeBoletaRepository();
        publicador = new FakePublicador();
        ValidarEmpleadoMaterialUseCase validarEmpleado = solicitud -> {};
        EmpleadoConsultaConcurrenciaPort empleados =
                id -> Optional.ofNullable(Map.of(1, ANA, 2, LUIS).get(id));
        service = new SolicitarEntregaService(
                empleados, inventario, boletas, validarEmpleado, publicador, pertenencia, areas);
    }

    @Test
    @DisplayName("Registra la salida de cada material y guarda la boleta completada")
    void solicitar_valida() {
        Boleta boleta = service.solicitar(new SolicitudEntregaCommand(
                1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 4), new MaterialSolicitado(" LIM-002 ", 3))));

        assertEquals(1, boleta.getId());
        assertEquals(ANA, boleta.getSolicitante());
        assertEquals(LUIS, boleta.getEntregador());
        assertEquals(EstadoBoleta.COMPLETADA, boleta.getEstado());
        assertEquals(
                List.of(
                        new MaterialRef("LIM-001", "Material LIM-001", 4),
                        new MaterialRef("LIM-002", "Material LIM-002", 3)),
                boleta.getMateriales());
        assertEquals(6, inventario.existencias.get("LIM-001"));
        assertEquals(0, inventario.existencias.get("LIM-002"));
        assertEquals(1, boletas.guardadas.size());
    }

    @Test
    @DisplayName("Al guardar la boleta publica BoletaGenerada con su id, folio, solicitante y entregador")
    void solicitar_valida_publicaBoletaGenerada() {
        Boleta boleta = service.solicitar(
                new SolicitudEntregaCommand(1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 1))));

        assertEquals(1, publicador.publicados.size());
        BoletaGenerada evento = assertInstanceOf(BoletaGenerada.class, publicador.publicados.getFirst());
        assertEquals(boleta.getId(), evento.boletaId());
        assertEquals(boleta.getFolio(), evento.folio());
        assertEquals(1, evento.idSolicitante());
        assertEquals(2, evento.idEntregador());
    }

    @Test
    @DisplayName("Si la solicitud falla no se publica ningún evento")
    void solicitar_fallida_noPublicaEvento() {
        var comando = new SolicitudEntregaCommand(1, 2, AREA, List.of(new MaterialSolicitado("LIM-002", 5)));

        assertThrows(ExistenciaInsuficienteException.class, () -> service.solicitar(comando));
        assertTrue(publicador.publicados.isEmpty());
    }

    @Test
    @DisplayName("Un empleado inexistente lanza EmpleadoNoEncontradoException sin tocar el inventario")
    void solicitar_empleadoInexistente() {
        var comando = new SolicitudEntregaCommand(1, 99, AREA, List.of(new MaterialSolicitado("LIM-001", 1)));

        assertThrows(EmpleadoNoEncontradoException.class, () -> service.solicitar(comando));
        assertTrue(inventario.salidas.isEmpty());
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName("Un solicitante nulo lo rechaza el dominio")
    void solicitar_solicitanteNulo() {
        var comando = new SolicitudEntregaCommand(null, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 1)));

        assertThrows(BoletaInvalidaException.class, () -> service.solicitar(comando));
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName("Una línea sin código o con cantidad no positiva se rechaza antes de tocar el inventario")
    void solicitar_lineaInvalida() {
        var sinCodigo = new SolicitudEntregaCommand(
                1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 1), new MaterialSolicitado("  ", 1)));
        var cantidadCero = new SolicitudEntregaCommand(
                1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 1), new MaterialSolicitado("LIM-002", 0)));
        var cantidadNula = new SolicitudEntregaCommand(1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", null)));

        assertThrows(BoletaInvalidaException.class, () -> service.solicitar(sinCodigo));
        assertThrows(BoletaInvalidaException.class, () -> service.solicitar(cantidadCero));
        assertThrows(BoletaInvalidaException.class, () -> service.solicitar(cantidadNula));
        assertTrue(inventario.salidas.isEmpty());
    }

    @Test
    @DisplayName("La existencia insuficiente que lanza Materiales se propaga y no se guarda la boleta")
    void solicitar_existenciaInsuficiente() {
        var comando = new SolicitudEntregaCommand(1, 2, AREA, List.of(new MaterialSolicitado("LIM-002", 5)));

        assertThrows(ExistenciaInsuficienteException.class, () -> service.solicitar(comando));
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName("Sin materiales lo rechaza el dominio")
    void solicitar_sinMateriales() {
        assertThrows(
                BoletaInvalidaException.class,
                () -> service.solicitar(new SolicitudEntregaCommand(1, 2, AREA, List.of())));
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName(
            "Cuando la validación del empleado o límite falla, se propaga la excepción y no se toca el inventario ni la boleta")
    void solicitar_limiteExcedido_noTocaInventarioNiGuardaBoleta() {
        ValidarEmpleadoMaterialUseCase validadorConFalla = solicitud -> {
            throw new LimiteEntregaExcedidoException("LIM-001", 5, 7, 4, 3);
        };
        EmpleadoConsultaConcurrenciaPort empleados =
                id -> Optional.ofNullable(Map.of(1, ANA, 2, LUIS).get(id));
        var serviceConLimite = new SolicitarEntregaService(
                empleados, inventario, boletas, validadorConFalla, publicador, pertenencia, areas);

        var comando = new SolicitudEntregaCommand(1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 3)));

        assertThrows(LimiteEntregaExcedidoException.class, () -> serviceConLimite.solicitar(comando));
        assertEquals(10, inventario.existencias.get("LIM-001"));
        assertTrue(inventario.salidas.isEmpty());
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName("Valida contra el área cada material con la suma de sus cantidades")
    void solicitar_valida_validaCadaMaterialContraElArea() {
        service.solicitar(new SolicitudEntregaCommand(
                1,
                2,
                AREA,
                List.of(
                        new MaterialSolicitado("LIM-001", 2),
                        new MaterialSolicitado("LIM-001", 3),
                        new MaterialSolicitado("LIM-002", 1))));

        assertEquals(Map.of("LIM-001", 5, "LIM-002", 1), areas.validados);
    }

    @Test
    @DisplayName("Sin área se rechaza la solicitud antes de tocar el inventario")
    void solicitar_sinArea_lanzaBoletaInvalida() {
        var comando = new SolicitudEntregaCommand(1, 2, null, List.of(new MaterialSolicitado("LIM-001", 1)));

        assertThrows(BoletaInvalidaException.class, () -> service.solicitar(comando));
        assertTrue(inventario.salidas.isEmpty());
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName("Un solicitante que no pertenece al área se rechaza sin tocar el inventario")
    void solicitar_solicitanteFueraDelArea_lanzaExcepcion() {
        var comando = new SolicitudEntregaCommand(2, 1, AREA, List.of(new MaterialSolicitado("LIM-001", 1)));

        var ex = assertThrows(EmpleadoNoPerteneceAreaException.class, () -> service.solicitar(comando));
        assertEquals(2, ex.getIdEmpleado());
        assertEquals(AREA, ex.getIdArea());
        assertTrue(areas.validados.isEmpty());
        assertTrue(inventario.salidas.isEmpty());
        assertTrue(boletas.guardadas.isEmpty());
    }

    @Test
    @DisplayName("Un material no catalogado en el área se rechaza sin tocar el inventario")
    void solicitar_materialNoCatalogadoEnArea_lanzaExcepcion() {
        inventario.existencias.put("LIM-099", 10);
        var comando = new SolicitudEntregaCommand(
                1, 2, AREA, List.of(new MaterialSolicitado("LIM-001", 1), new MaterialSolicitado("LIM-099", 1)));

        assertThrows(MaterialNoPermitidoEnAreaException.class, () -> service.solicitar(comando));
        assertTrue(inventario.salidas.isEmpty());
        assertTrue(boletas.guardadas.isEmpty());
        assertTrue(publicador.publicados.isEmpty());
    }

    @Test
    @DisplayName("Si la suma de un código repetido supera lo asignado al área, se rechaza")
    void solicitar_cantidadExcedeAsignacionDelArea_lanzaExcepcion() {
        var comando = new SolicitudEntregaCommand(
                1, 2, AREA, List.of(new MaterialSolicitado("LIM-002", 3), new MaterialSolicitado("LIM-002", 3)));

        assertThrows(CantidadExcedeAsignacionAreaException.class, () -> service.solicitar(comando));
        assertEquals(3, inventario.existencias.get("LIM-002"));
        assertTrue(boletas.guardadas.isEmpty());
    }

    /** Inventario en memoria: imita a Materiales verificando y descontando la existencia. */
    private static final class FakeInventario implements InventarioPort {
        final Map<String, Integer> existencias = new HashMap<>();
        final List<String> salidas = new ArrayList<>();

        @Override
        public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            int existencia = existencias.get(codigoMaterial);
            if (cantidad > existencia) {
                throw new ExistenciaInsuficienteException(codigoMaterial, existencia, cantidad);
            }
            existencias.put(codigoMaterial, existencia - cantidad);
            salidas.add(codigoMaterial);
            return new MaterialRef(codigoMaterial, "Material " + codigoMaterial, cantidad);
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
            return Optional.empty();
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
            return Optional.empty();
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

    private static final class FakeBoletaRepository implements BoletaRepositoryPort {
        final List<Boleta> guardadas = new ArrayList<>();

        @Override
        public Boleta guardar(Boleta boleta) {
            Boleta conId = boleta.conIdYFolio(guardadas.size() + 1, boleta.getFolio());
            guardadas.add(conId);
            return conId;
        }

        @Override
        public List<Boleta> listarTodas() {
            return List.copyOf(guardadas);
        }

        @Override
        public Optional<Boleta> buscarPorId(Integer id) {
            return guardadas.stream().filter(b -> id.equals(b.getId())).findFirst();
        }

        @Override
        public int cantidadEntregada(Integer solicitanteId, String codigoMaterial, LocalDateTime desde) {
            return 0;
        }
    }

    private static final class FakePublicador implements PublicadorEventosPort {
        final List<Object> publicados = new ArrayList<>();

        @Override
        public void publicar(Object evento) {
            publicados.add(evento);
        }
    }

    /** Catálogo de un área en memoria: imita la validación del módulo Áreas. */
    private static final class FakeArea implements AreaConsultaPort {
        final Map<String, Integer> asignados;
        final Map<String, Integer> validados = new HashMap<>();

        FakeArea(Map<String, Integer> asignados) {
            this.asignados = asignados;
        }

        @Override
        public void validarMaterialPermitido(Integer idArea, String codigoMaterial, int cantidad) {
            Integer asignado = asignados.get(codigoMaterial);
            if (idArea != AREA || asignado == null) {
                throw new MaterialNoPermitidoEnAreaException(codigoMaterial);
            }
            if (cantidad > asignado) {
                throw new CantidadExcedeAsignacionAreaException(codigoMaterial, asignado, cantidad);
            }
            validados.put(codigoMaterial, cantidad);
        }

        @Override
        public void validarAreaExiste(Integer idArea) {}
    }
}
