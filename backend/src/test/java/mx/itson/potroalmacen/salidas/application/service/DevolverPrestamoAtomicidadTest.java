package mx.itson.potroalmacen.salidas.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.TestcontainersConfiguration;
import mx.itson.potroalmacen.materiales.adapter.out.persistence.EquipoEntity;
import mx.itson.potroalmacen.materiales.adapter.out.persistence.SpringDataEquipoRepository;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoCommand;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoUseCase;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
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
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, DevolverPrestamoAtomicidadTest.ConfiguracionInventario.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class DevolverPrestamoAtomicidadTest {

    @Autowired
    private DevolverPrestamoUseCase devolverPrestamo;

    @Autowired
    private PrestamoRepositoryPort prestamos;

    @Autowired
    private SpringDataEquipoRepository equipos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private InventarioConFallo inventario;

    private final List<Long> idsEquipos = new ArrayList<>();
    private String folioPrestamo;

    @BeforeEach
    void preparar() {
        idsEquipos.clear();
        folioPrestamo = null;
        inventario.desactivarFallo();
    }

    @AfterEach
    void limpiar() {
        if (folioPrestamo != null) {
            jdbcTemplate.update("DELETE FROM aud_registro_auditoria WHERE referencia = ?", folioPrestamo);
            jdbcTemplate.update(
                    "DELETE FROM pre_prestamo_equipo WHERE prestamo_id IN "
                            + "(SELECT id FROM pre_prestamo WHERE folio = ?)",
                    folioPrestamo);
            jdbcTemplate.update("DELETE FROM pre_prestamo WHERE folio = ?", folioPrestamo);
        }
        idsEquipos.forEach(id -> jdbcTemplate.update("DELETE FROM mat_equipo WHERE id = ?", id));
    }

    @Test
    @DisplayName("La devolución exitosa persiste fecha real y condición junto con el estado")
    void devolver_persisteFechaYCondicion() {
        EquipoEntity equipo = crearEquipo("DEV-AT-003");
        Prestamo entregado = crearPrestamoEntregado(List.of(equipo));
        LocalDate hoy = LocalDate.now();

        Prestamo resultado =
                devolverPrestamo.devolver(new DevolverPrestamoCommand(folioPrestamo, CondicionEquipo.DANADO));

        assertThat(resultado.getEstado()).isEqualTo(EstadoPrestamo.DEVUELTO);
        assertThat(resultado.getFechaDevolucionReal()).isEqualTo(hoy);
        assertThat(resultado.getCondicionDevolucion()).isEqualTo(CondicionEquipo.DANADO);
        Prestamo persistido = prestamos.buscarPorFolio(folioPrestamo).orElseThrow();
        assertThat(persistido.getEstado()).isEqualTo(EstadoPrestamo.DEVUELTO);
        assertThat(persistido.getFechaDevolucionReal()).isEqualTo(hoy);
        assertThat(persistido.getCondicionDevolucion()).isEqualTo(CondicionEquipo.DANADO);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT fecha_devolucion_real FROM pre_prestamo WHERE folio = ?",
                        LocalDate.class,
                        folioPrestamo))
                .isEqualTo(hoy);
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT condicion_devolucion FROM pre_prestamo WHERE folio = ?", String.class, folioPrestamo))
                .isEqualTo("DANADO");
        assertThat(equipos.findById(equipo.getId()).orElseThrow().getEstado()).isEqualTo(EstadoEquipo.DISPONIBLE);
        assertThat(entregado.getEstado()).isEqualTo(EstadoPrestamo.ENTREGADO);
    }

    @Test
    @DisplayName("Un fallo al liberar el segundo equipo revierte el primero y conserva el préstamo entregado")
    void devolver_fallaAlLiberarSegundoEquipo_revierteCambiosDeInventarioYPrestamo() {
        EquipoEntity primerEquipo = crearEquipo("DEV-AT-001");
        EquipoEntity segundoEquipo = crearEquipo("DEV-AT-002");
        crearPrestamoEntregado(List.of(primerEquipo, segundoEquipo));
        inventario.fallarAlLiberar(segundoEquipo.getId());

        assertThrows(
                IllegalStateException.class,
                () -> devolverPrestamo.devolver(new DevolverPrestamoCommand(folioPrestamo, CondicionEquipo.BUENO)));

        assertThat(inventario.intentos).containsExactly(primerEquipo.getId(), segundoEquipo.getId());
        Prestamo persistido = prestamos.buscarPorFolio(folioPrestamo).orElseThrow();
        assertThat(persistido.getEstado()).isEqualTo(EstadoPrestamo.ENTREGADO);
        assertThat(persistido.getFechaDevolucionReal()).isNull();
        assertThat(persistido.getCondicionDevolucion()).isNull();
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT fecha_devolucion_real FROM pre_prestamo WHERE folio = ?",
                        LocalDate.class,
                        folioPrestamo))
                .isNull();
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT condicion_devolucion FROM pre_prestamo WHERE folio = ?", String.class, folioPrestamo))
                .isNull();
        assertThat(equipos.findById(primerEquipo.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoEquipo.PRESTADO);
        assertThat(equipos.findById(segundoEquipo.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoEquipo.PRESTADO);
    }

    @Test
    @DisplayName("Una fila histórica devuelta admite ambos valores nulos y rechaza un par incompleto")
    void prestamoHistoricoPermiteNulosYBaseRechazaDevolucionParcial() {
        EquipoEntity equipo = crearEquipo("DEV-AT-004");
        crearPrestamoEntregado(List.of(equipo));
        jdbcTemplate.update("UPDATE pre_prestamo SET estado = 'DEVUELTO' WHERE folio = ?", folioPrestamo);

        Prestamo historico = prestamos.buscarPorFolio(folioPrestamo).orElseThrow();

        assertThat(historico.getEstado()).isEqualTo(EstadoPrestamo.DEVUELTO);
        assertThat(historico.getFechaDevolucionReal()).isNull();
        assertThat(historico.getCondicionDevolucion()).isNull();
        assertThrows(
                DataAccessException.class,
                () -> jdbcTemplate.update(
                        "UPDATE pre_prestamo SET fecha_devolucion_real = ? WHERE folio = ?",
                        LocalDate.now(),
                        folioPrestamo));
        assertThrows(
                DataAccessException.class,
                () -> jdbcTemplate.update(
                        "UPDATE pre_prestamo SET condicion_devolucion = 'BUENO' WHERE folio = ?", folioPrestamo));

        Prestamo aunHistorico = prestamos.buscarPorFolio(folioPrestamo).orElseThrow();
        assertThat(aunHistorico.getFechaDevolucionReal()).isNull();
        assertThat(aunHistorico.getCondicionDevolucion()).isNull();
    }

    private EquipoEntity crearEquipo(String numeroActivo) {
        EquipoEntity equipo = new EquipoEntity();
        equipo.setNumeroActivo(numeroActivo);
        equipo.setNombre("Equipo de prueba " + numeroActivo);
        equipo.setCategoria(Categoria.values()[0]);
        equipo.setCampus(Campus.values()[0]);
        equipo.setEstado(EstadoEquipo.PRESTADO);
        EquipoEntity guardado = equipos.saveAndFlush(equipo);
        idsEquipos.add(guardado.getId());
        return guardado;
    }

    private Prestamo crearPrestamoEntregado(List<EquipoEntity> equipoEntities) {
        Long idEmpleado = jdbcTemplate.queryForObject("SELECT MIN(id) FROM per_empleado", Long.class);
        Long idArea = jdbcTemplate.queryForObject("SELECT MIN(id) FROM are_area", Long.class);
        List<EquipoRef> referencias = equipoEntities.stream()
                .map(DevolverPrestamoAtomicidadTest::referencia)
                .toList();
        LocalDate fechaPrestamo = LocalDate.now().minusDays(1);

        Prestamo prestamo = Prestamo.crear(
                idEmpleado,
                idEmpleado,
                idArea,
                fechaPrestamo,
                fechaPrestamo.plusDays(7),
                "Prueba de atomicidad",
                referencias);
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1, 2, 3});
        prestamo.entregar();
        Prestamo guardado = prestamos.guardar(prestamo);
        folioPrestamo = guardado.getFolio();
        return guardado;
    }

    private static EquipoRef referencia(EquipoEntity equipo) {
        return new EquipoRef(equipo.getId(), equipo.getNumeroActivo(), equipo.getNombre());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfiguracionInventario {

        @Bean
        @Primary
        InventarioConFallo inventarioConFallo(CambiarEstadoEquipoUseCase cambiarEstadoEquipo) {
            return new InventarioConFallo(cambiarEstadoEquipo);
        }
    }

    static class InventarioConFallo implements InventarioPort {

        private final CambiarEstadoEquipoUseCase cambiarEstadoEquipo;
        private final List<Long> intentos = new ArrayList<>();
        private Long idEquipoQueFalla;

        InventarioConFallo(CambiarEstadoEquipoUseCase cambiarEstadoEquipo) {
            this.cambiarEstadoEquipo = cambiarEstadoEquipo;
        }

        void fallarAlLiberar(Long idEquipo) {
            idEquipoQueFalla = idEquipo;
        }

        void desactivarFallo() {
            idEquipoQueFalla = null;
            intentos.clear();
        }

        @Override
        public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
            throw new UnsupportedOperationException("Esta prueba no registra salidas de materiales.");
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
            intentos.add(idEquipo);
            if (idEquipo.equals(idEquipoQueFalla)) {
                throw new IllegalStateException("Fallo intencional al liberar el equipo");
            }
            cambiarEstadoEquipo.cambiarEstado(
                    new CambiarEstadoEquipoCommand(idEquipo, CambiarEstadoEquipoCommand.Estado.DISPONIBLE));
        }

        @Override
        public void marcarPrestado(Long idEquipo) {
            throw new UnsupportedOperationException("Esta prueba no presta equipos.");
        }
    }
}
