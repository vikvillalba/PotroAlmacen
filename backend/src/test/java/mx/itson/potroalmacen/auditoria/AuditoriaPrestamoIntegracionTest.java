package mx.itson.potroalmacen.auditoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mx.itson.potroalmacen.TestcontainersConfiguration;
import mx.itson.potroalmacen.materiales.adapter.out.persistence.EquipoEntity;
import mx.itson.potroalmacen.materiales.adapter.out.persistence.SpringDataEquipoRepository;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.application.port.out.PublicadorEventosPort;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.eventos.PrestamoDevuelto;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, AuditoriaPrestamoIntegracionTest.ConfiguracionPublicador.class})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class AuditoriaPrestamoIntegracionTest {

    @Autowired
    private DevolverPrestamoUseCase devolverPrestamo;

    @Autowired
    private PrestamoRepositoryPort prestamos;

    @Autowired
    private SpringDataEquipoRepository equipos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PublicadorEventosDePrueba publicadorEventos;

    private final List<String> foliosPrestamo = new ArrayList<>();
    private final List<Long> idsEquipos = new ArrayList<>();

    @BeforeEach
    void preparar() {
        foliosPrestamo.clear();
        idsEquipos.clear();
        publicadorEventos.reiniciar();
    }

    @AfterEach
    void limpiar() {
        for (String folio : foliosPrestamo) {
            jdbcTemplate.update("DELETE FROM aud_registro_auditoria WHERE referencia = ?", folio);
            jdbcTemplate.update(
                    "DELETE FROM pre_prestamo_equipo WHERE prestamo_id = (SELECT id FROM pre_prestamo WHERE folio = ?)",
                    folio);
            jdbcTemplate.update("DELETE FROM pre_prestamo WHERE folio = ?", folio);
        }
        idsEquipos.forEach(id -> jdbcTemplate.update("DELETE FROM mat_equipo WHERE id = ?", id));
    }

    @Test
    @DisplayName("La devolución confirmada registra DEVOLVER después del commit")
    void devolver_dejaRegistroDeAuditoria() {
        Prestamo prestamo = crearPrestamoEntregado();

        devolverPrestamo.devolver(new DevolverPrestamoCommand(prestamo.getFolio(), CondicionEquipo.BUENO));

        List<Map<String, Object>> registros = jdbcTemplate.queryForList(
                "SELECT usuario_id, campus, accion, modulo, entidad, referencia, ocurrido_en "
                        + "FROM aud_registro_auditoria WHERE referencia = ?",
                prestamo.getFolio());
        assertThat(registros)
                .as("Debe existir exactamente un registro de auditoría")
                .hasSize(1);

        Map<String, Object> registro = registros.getFirst();
        assertThat(((Number) registro.get("usuario_id")).longValue()).isEqualTo(prestamo.getEmpleadoId());
        assertThat(registro.get("campus")).isNull();
        assertThat(registro.get("accion")).isEqualTo("DEVOLVER");
        assertThat(registro.get("modulo")).isEqualTo("salidas");
        assertThat(registro.get("entidad")).isEqualTo("Prestamo");
        assertThat(registro.get("referencia")).isEqualTo(prestamo.getFolio());
        assertThat(registro.get("ocurrido_en")).isNotNull();
        assertThat(publicadorEventos.eventos()).hasSize(1);
        assertThat(publicadorEventos.eventos().getFirst()).isInstanceOf(PrestamoDevuelto.class);
    }

    @Test
    @DisplayName("Si la transacción revierte después de publicar, no queda auditoría")
    void devolver_conRollbackDespuesDePublicar_noDejaRegistroDeAuditoria() {
        Prestamo prestamo = crearPrestamoEntregado();
        Long idEquipo = prestamo.getEquipos().getFirst().idEquipo();
        publicadorEventos.fallarDespuesDePublicar();

        assertThrows(
                IllegalStateException.class,
                () -> devolverPrestamo.devolver(
                        new DevolverPrestamoCommand(prestamo.getFolio(), CondicionEquipo.BUENO)));

        assertThat(publicadorEventos.eventos()).hasSize(1);
        assertThat(prestamos.buscarPorFolio(prestamo.getFolio()).orElseThrow().getEstado())
                .isEqualTo(EstadoPrestamo.ENTREGADO);
        assertThat(equipos.findById(idEquipo).orElseThrow().getEstado()).isEqualTo(EstadoEquipo.PRESTADO);
        Integer registros = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM aud_registro_auditoria WHERE referencia = ?", Integer.class, prestamo.getFolio());
        assertThat(registros).isZero();
    }

    private Prestamo crearPrestamoEntregado() {
        Long empleadoId = jdbcTemplate.queryForObject("SELECT MIN(id) FROM per_empleado", Long.class);
        Long areaId = jdbcTemplate.queryForObject("SELECT MIN(id) FROM are_area", Long.class);

        EquipoEntity equipo = new EquipoEntity();
        equipo.setNumeroActivo("AUD-DEV-" + (idsEquipos.size() + 1));
        equipo.setNombre("Equipo de prueba de devolución");
        equipo.setCategoria(Categoria.values()[0]);
        equipo.setCampus(Campus.values()[0]);
        equipo.setEstado(EstadoEquipo.PRESTADO);
        EquipoEntity equipoGuardado = equipos.saveAndFlush(equipo);
        idsEquipos.add(equipoGuardado.getId());

        LocalDate hoy = LocalDate.now();
        Prestamo prestamo = Prestamo.crear(
                empleadoId,
                empleadoId,
                areaId,
                hoy,
                hoy.plusDays(7),
                "Prueba de auditoría de devolución",
                List.of(new EquipoRef(
                        equipoGuardado.getId(), equipoGuardado.getNumeroActivo(), equipoGuardado.getNombre())));
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1, 2, 3});
        prestamo.entregar();

        Prestamo guardado = prestamos.guardar(prestamo);
        foliosPrestamo.add(guardado.getFolio());
        return guardado;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfiguracionPublicador {

        @Bean
        @Primary
        PublicadorEventosDePrueba publicadorEventosDePrueba(ApplicationEventPublisher publisher) {
            return new PublicadorEventosDePrueba(publisher);
        }
    }

    static class PublicadorEventosDePrueba implements PublicadorEventosPort {

        private final ApplicationEventPublisher publisher;
        private final List<Object> eventos = new ArrayList<>();
        private boolean fallarDespuesDePublicar;

        PublicadorEventosDePrueba(ApplicationEventPublisher publisher) {
            this.publisher = publisher;
        }

        void reiniciar() {
            eventos.clear();
            fallarDespuesDePublicar = false;
        }

        void fallarDespuesDePublicar() {
            fallarDespuesDePublicar = true;
        }

        List<Object> eventos() {
            return List.copyOf(eventos);
        }

        @Override
        public void publicar(Object evento) {
            eventos.add(evento);
            publisher.publishEvent(evento);
            if (fallarDespuesDePublicar) {
                throw new IllegalStateException("Fallo intencional después de publicar el evento");
            }
        }
    }
}
