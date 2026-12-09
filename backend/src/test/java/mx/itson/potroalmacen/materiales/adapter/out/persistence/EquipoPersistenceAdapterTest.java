package mx.itson.potroalmacen.materiales.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.Equipo;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

@SpringBootTest
@Testcontainers
@Transactional
class EquipoPersistenceAdapterTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysqlContainer = new MySQLContainer("mysql:8.4");

    @Autowired
    private EquipoPersistenceAdapter persistenceAdapter;

    @Autowired
    private SpringDataEquipoRepository repository;

    @Test
    void debeBuscarEquipoPorIdYConvertirloAlDominio() {
        EquipoEntity guardado =
                repository.saveAndFlush(entity("ACT-TC-001", "Taladro TC", Campus.values()[0], EstadoEquipo.PRESTADO));

        Equipo equipo = persistenceAdapter.buscarPorId(guardado.getId()).orElseThrow();

        assertThat(equipo.getNumeroActivo()).isEqualTo("ACT-TC-001");
        assertThat(equipo.getEstado()).isEqualTo(EstadoEquipo.PRESTADO);
        assertThat(persistenceAdapter.buscarPorId(-1L)).isEmpty();
    }

    @Test
    void debeBuscarEquipoPorIdConBloqueoYConvertirloAlDominio() {
        EquipoEntity guardado = repository.saveAndFlush(
                entity("ACT-TC-002", "Taladro bloqueado TC", Campus.values()[0], EstadoEquipo.DISPONIBLE));

        Equipo equipo =
                persistenceAdapter.buscarPorIdConBloqueo(guardado.getId()).orElseThrow();

        assertThat(equipo.getId()).isEqualTo(guardado.getId());
        assertThat(equipo.getNumeroActivo()).isEqualTo("ACT-TC-002");
        assertThat(equipo.estaDisponible()).isTrue();
        assertThat(persistenceAdapter.buscarPorIdConBloqueo(-1L)).isEmpty();
    }

    @Test
    void debeListarSoloDisponiblesDelCampusOrdenadosPorNombre() {
        Campus campus = Campus.values()[0];
        repository.saveAndFlush(entity("ACT-TC-010", "ZZ Disponible TC", campus, EstadoEquipo.DISPONIBLE));
        repository.saveAndFlush(entity("ACT-TC-011", "ZZ Prestado TC", campus, EstadoEquipo.PRESTADO));

        List<Equipo> disponibles = persistenceAdapter.buscarDisponiblesPorCampus(campus);

        assertThat(disponibles).allMatch(e -> e.getCampus() == campus && e.estaDisponible());
        assertThat(disponibles)
                .extracting(Equipo::getNumeroActivo)
                .contains("ACT-TC-010")
                .doesNotContain("ACT-TC-011");
        assertThat(disponibles).extracting(Equipo::getNombre).isSorted();
    }

    @Test
    void debeGuardarElNuevoEstadoDelEquipo() {
        EquipoEntity guardado = repository.saveAndFlush(
                entity("ACT-TC-020", "Taladro TC", Campus.values()[0], EstadoEquipo.DISPONIBLE));
        Equipo equipo = persistenceAdapter.buscarPorId(guardado.getId()).orElseThrow();

        Equipo resultado = persistenceAdapter.guardar(equipo.cambiarEstado(EstadoEquipo.PRESTADO));

        assertThat(resultado.getEstado()).isEqualTo(EstadoEquipo.PRESTADO);
        assertThat(repository.findById(guardado.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoEquipo.PRESTADO);
    }

    private static EquipoEntity entity(String activo, String nombre, Campus campus, EstadoEquipo estado) {
        EquipoEntity entity = new EquipoEntity();
        entity.setNumeroActivo(activo);
        entity.setNombre(nombre);
        entity.setCategoria(Categoria.values()[0]);
        entity.setCampus(campus);
        entity.setEstado(estado);
        return entity;
    }
}
