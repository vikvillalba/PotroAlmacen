package mx.itson.potroalmacen.salidas.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.IntFunction;
import mx.itson.potroalmacen.TestcontainersConfiguration;
import mx.itson.potroalmacen.materiales.adapter.out.persistence.EquipoEntity;
import mx.itson.potroalmacen.materiales.adapter.out.persistence.SpringDataEquipoRepository;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoModificadoConcurrentementeException;
import mx.itson.potroalmacen.salidas.adapter.out.materiales.InventarioAdapter;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand.EquipoSolicitado;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Pruebas de concurrencia de los casos de uso de solicitud y devolución de préstamos con MySQL real. */
@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, SolicitarDevolverPrestamoConcurrenciaTest.ConfiguracionInventario.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class SolicitarDevolverPrestamoConcurrenciaTest {

    private static final int NUMERO_DE_LLAMADAS = 2;

    @Autowired
    private SolicitarPrestamoUseCase solicitarPrestamo;

    @Autowired
    private DevolverPrestamoUseCase devolverPrestamo;

    @Autowired
    private PrestamoRepositoryPort prestamos;

    @Autowired
    private SpringDataEquipoRepository equipos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InventarioSincronizado inventario;

    private final List<String> foliosPrestamo = new ArrayList<>();
    private final List<Long> idsEquipos = new ArrayList<>();
    private Long empleadoId;
    private Long areaId;

    @BeforeEach
    void preparar() {
        foliosPrestamo.clear();
        idsEquipos.clear();
        empleadoId = jdbcTemplate.queryForObject("SELECT MIN(id) FROM per_empleado WHERE activo = TRUE", Long.class);
        areaId = jdbcTemplate.queryForObject(
                "SELECT MIN(area_id) FROM per_empleado_area WHERE empleado_id = ?", Long.class, empleadoId);
        inventario.desactivarSincronizacion();
    }

    @AfterEach
    void limpiar() {
        inventario.desactivarSincronizacion();
        for (String folio : foliosPrestamo) {
            jdbcTemplate.update("DELETE FROM aud_registro_auditoria WHERE referencia = ?", folio);
            jdbcTemplate.update(
                    "DELETE FROM pre_prestamo_equipo WHERE prestamo_id = "
                            + "(SELECT id FROM pre_prestamo WHERE folio = ?)",
                    folio);
            jdbcTemplate.update("DELETE FROM pre_prestamo WHERE folio = ?", folio);
        }
        idsEquipos.forEach(id -> jdbcTemplate.update("DELETE FROM mat_equipo WHERE id = ?", id));
    }

    @Test
    @DisplayName("Solicitudes simultáneas del mismo equipo no deben duplicar la asignación")
    void solicitar_dosLlamadasSimultaneasPorElMismoEquipo_aceptaSoloUna() throws Exception {
        EquipoEntity equipo = crearEquipo(EstadoEquipo.DISPONIBLE);
        SolicitudPrestamoCommand comando = new SolicitudPrestamoCommand(
                empleadoId,
                empleadoId,
                areaId,
                LocalDate.now(),
                LocalDate.now().plusDays(7),
                "Prueba concurrente de solicitud",
                List.of(new EquipoSolicitado(equipo.getId())));
        BarreraConcurrencia barrera = inventario.sincronizarBloqueoEquipo();

        List<Resultado> resultados = ejecutarConcurrentemente(ignored -> solicitarPrestamo.solicitar(comando), barrera);
        foliosPrestamo.addAll(resultados.stream()
                .filter(resultado -> resultado.error() == null)
                .map(resultado -> resultado.prestamo().getFolio())
                .toList());

        assertThat(resultados.stream().filter(resultado -> resultado.error() == null))
                .as("Solo una solicitud debe poder asociar el equipo disponible")
                .hasSize(1);
        assertThat(resultados.stream().filter(resultado -> resultado.error() != null))
                .as("La otra solicitud concurrente debe ser rechazada")
                .hasSize(1);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM pre_prestamo_equipo WHERE equipo_id = ?", Integer.class, equipo.getId()))
                .isEqualTo(1);
        assertThat(equipos.findById(equipo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoEquipo.DISPONIBLE);
    }

    @Test
    @DisplayName("Devoluciones simultáneas del mismo préstamo solo liberan el equipo una vez")
    void devolver_dosLlamadasSimultaneasAlMismoPrestamo_confirmaUnaSolaDevolucion() throws Exception {
        EquipoEntity equipo = crearEquipo(EstadoEquipo.PRESTADO);
        Prestamo entregado = crearPrestamoEntregado(equipo);
        BarreraConcurrencia barrera = inventario.sincronizarLiberacion();

        List<Resultado> resultados = ejecutarConcurrentemente(
                ignored -> devolverPrestamo.devolver(
                        new DevolverPrestamoCommand(entregado.getFolio(), CondicionEquipo.BUENO)),
                barrera);

        assertThat(resultados.stream().filter(resultado -> resultado.error() == null))
                .as("Solo una devolución concurrente debe completar")
                .hasSize(1);
        List<RuntimeException> errores = resultados.stream()
                .map(Resultado::error)
                .filter(Objects::nonNull)
                .toList();
        assertThat(errores).hasSize(1);
        assertThat(errores.getFirst())
                .isInstanceOfAny(EquipoModificadoConcurrentementeException.class, EquipoInvalidoException.class);

        Prestamo persistido = prestamos.buscarPorFolio(entregado.getFolio()).orElseThrow();
        assertThat(persistido.getEstado()).isEqualTo(EstadoPrestamo.DEVUELTO);
        assertThat(persistido.getFechaDevolucionReal()).isEqualTo(LocalDate.now());
        assertThat(persistido.getCondicionDevolucion()).isEqualTo(CondicionEquipo.BUENO);
        assertThat(equipos.findById(equipo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoEquipo.DISPONIBLE);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM aud_registro_auditoria WHERE referencia = ?",
                        Integer.class,
                        entregado.getFolio()))
                .isEqualTo(1);
    }

    private List<Resultado> ejecutarConcurrentemente(IntFunction<Prestamo> operacion, BarreraConcurrencia barrera)
            throws Exception {
        try (ExecutorService executor = Executors.newFixedThreadPool(NUMERO_DE_LLAMADAS)) {
            CountDownLatch inicio = new CountDownLatch(1);
            CountDownLatch preparados = new CountDownLatch(NUMERO_DE_LLAMADAS);
            List<Future<Resultado>> tareas = new ArrayList<>();
            for (int indice = 0; indice < NUMERO_DE_LLAMADAS; indice++) {
                int llamada = indice;
                tareas.add(executor.submit(() -> {
                    preparados.countDown();
                    inicio.await();
                    try {
                        return new Resultado(operacion.apply(llamada), null);
                    } catch (RuntimeException error) {
                        return new Resultado(null, error);
                    }
                }));
            }

            assertThat(preparados.await(10, TimeUnit.SECONDS))
                    .as("Los dos hilos deben estar listos")
                    .isTrue();
            inicio.countDown();
            boolean ambosLlegaron;
            try {
                ambosLlegaron = barrera.esperarParticipantes();
            } finally {
                barrera.abrir();
            }
            assertThat(ambosLlegaron)
                    .as("Las dos transacciones deben alcanzar la sección concurrente")
                    .isTrue();

            List<Resultado> resultados = new ArrayList<>();
            for (Future<Resultado> tarea : tareas) {
                resultados.add(tarea.get(20, TimeUnit.SECONDS));
            }
            return resultados;
        } finally {
            barrera.abrir();
        }
    }

    private EquipoEntity crearEquipo(EstadoEquipo estado) {
        String numeroActivo = "CONC-" + UUID.randomUUID().toString().substring(0, 12);
        EquipoEntity equipo = new EquipoEntity();
        equipo.setNumeroActivo(numeroActivo);
        equipo.setNombre("Equipo de concurrencia " + numeroActivo);
        equipo.setCategoria(Categoria.values()[0]);
        equipo.setCampus(Campus.values()[0]);
        equipo.setEstado(estado);
        EquipoEntity guardado = equipos.saveAndFlush(equipo);
        idsEquipos.add(guardado.getId());
        return guardado;
    }

    private Prestamo crearPrestamoEntregado(EquipoEntity equipo) {
        LocalDate hoy = LocalDate.now();
        Prestamo prestamo = Prestamo.crear(
                empleadoId,
                empleadoId,
                areaId,
                hoy.minusDays(1),
                hoy.plusDays(7),
                "Prueba concurrente de devolución",
                List.of(new EquipoRef(equipo.getId(), equipo.getNumeroActivo(), equipo.getNombre())));
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1});
        prestamo.entregar();
        Prestamo guardado = prestamos.guardar(prestamo);
        foliosPrestamo.add(guardado.getFolio());
        return guardado;
    }

    private record Resultado(Prestamo prestamo, RuntimeException error) {}

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfiguracionInventario {

        @Bean
        @Primary
        InventarioSincronizado inventarioSincronizado(InventarioAdapter adaptador) {
            return new InventarioSincronizado(adaptador);
        }
    }

    static class InventarioSincronizado implements mx.itson.potroalmacen.salidas.application.port.out.InventarioPort {

        private final InventarioAdapter adaptador;
        private volatile BarreraConcurrencia barreraBloqueoEquipo;
        private volatile BarreraConcurrencia barreraLiberacion;

        InventarioSincronizado(InventarioAdapter adaptador) {
            this.adaptador = adaptador;
        }

        BarreraConcurrencia sincronizarBloqueoEquipo() {
            barreraBloqueoEquipo = new BarreraConcurrencia(NUMERO_DE_LLAMADAS);
            return barreraBloqueoEquipo;
        }

        BarreraConcurrencia sincronizarLiberacion() {
            barreraLiberacion = new BarreraConcurrencia(NUMERO_DE_LLAMADAS);
            return barreraLiberacion;
        }

        void desactivarSincronizacion() {
            if (barreraBloqueoEquipo != null) barreraBloqueoEquipo.abrir();
            if (barreraLiberacion != null) barreraLiberacion.abrir();
            barreraBloqueoEquipo = null;
            barreraLiberacion = null;
        }

        @Override
        public mx.itson.potroalmacen.salidas.domain.MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            return adaptador.registrarSalida(codigoMaterial, cantidad);
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
            return adaptador.buscarEquipoDisponible(idEquipo);
        }

        @Override
        public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
            BarreraConcurrencia barrera = barreraBloqueoEquipo;
            if (barrera != null) barrera.participar();
            return adaptador.buscarEquipoDisponibleBloqueando(idEquipo);
        }

        @Override
        public void marcarDisponible(Long idEquipo) {
            BarreraConcurrencia barrera = barreraLiberacion;
            if (barrera != null) barrera.participar();
            adaptador.marcarDisponible(idEquipo);
        }

        @Override
        public void marcarPrestado(Long idEquipo) {
            adaptador.marcarPrestado(idEquipo);
        }
    }

    private static final class BarreraConcurrencia {

        private final CountDownLatch participantes;
        private final CountDownLatch abierta = new CountDownLatch(1);

        private BarreraConcurrencia(int numeroParticipantes) {
            participantes = new CountDownLatch(numeroParticipantes);
        }

        private void participar() {
            participantes.countDown();
            try {
                if (!abierta.await(15, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Se agotó el tiempo esperando la barrera de concurrencia");
                }
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("La espera de concurrencia fue interrumpida", error);
            }
        }

        private boolean esperarParticipantes() throws InterruptedException {
            return participantes.await(15, TimeUnit.SECONDS);
        }

        private void abrir() {
            abierta.countDown();
        }
    }
}
