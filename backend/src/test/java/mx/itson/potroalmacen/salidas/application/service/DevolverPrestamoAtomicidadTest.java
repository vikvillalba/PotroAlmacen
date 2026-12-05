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
            jdbcTemplate.update(
                    "DELETE FROM pre_prestamo_equipo WHERE prestamo_id IN "
                            + "(SELECT id FROM pre_prestamo WHERE folio = ?)",
                    folioPrestamo);
            jdbcTemplate.update("DELETE FROM pre_prestamo WHERE folio = ?", folioPrestamo);
        }
        idsEquipos.forEach(id -> jdbcTemplate.update("DELETE FROM mat_equipo WHERE id = ?", id));
    }

    @Test
    @DisplayName("Un fallo al liberar el segundo equipo revierte el primero y conserva el préstamo entregado")
    void devolver_fallaAlLiberarSegundoEquipo_revierteCambiosDeInventarioYPrestamo() {
        EquipoEntity primerEquipo = crearEquipo("DEV-AT-001");
        EquipoEntity segundoEquipo = crearEquipo("DEV-AT-002");
        Long idEmpleado = jdbcTemplate.queryForObject("SELECT MIN(id) FROM per_empleado", Long.class);
        Long idArea = jdbcTemplate.queryForObject("SELECT MIN(id) FROM are_area", Long.class);
        List<EquipoRef> referencias = List.of(referencia(primerEquipo), referencia(segundoEquipo));

        Prestamo prestamo = Prestamo.crear(
                idEmpleado,
                idEmpleado,
                idArea,
                LocalDate.of(2026, 12, 3),
                LocalDate.of(2026, 12, 10),
                "Prueba de atomicidad",
                referencias);
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1, 2, 3});
        prestamo.entregar();
        folioPrestamo = prestamos.guardar(prestamo).getFolio();
        inventario.fallarAlLiberar(segundoEquipo.getId());

        assertThrows(
                IllegalStateException.class,
                () -> devolverPrestamo.devolver(new DevolverPrestamoCommand(folioPrestamo)));

        assertThat(inventario.intentos).containsExactly(primerEquipo.getId(), segundoEquipo.getId());
        assertThat(prestamos.buscarPorFolio(folioPrestamo).orElseThrow().getEstado())
                .isEqualTo(EstadoPrestamo.ENTREGADO);
        assertThat(equipos.findById(primerEquipo.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoEquipo.PRESTADO);
        assertThat(equipos.findById(segundoEquipo.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoEquipo.PRESTADO);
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
