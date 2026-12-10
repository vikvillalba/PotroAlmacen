package mx.itson.potroalmacen.materiales.application.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.application.port.in.EquipoDisponible;
import mx.itson.potroalmacen.materiales.application.port.out.EquipoRepositoryPort;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.Equipo;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConsultarDisponibilidadEquipoServiceTest {

    private static final Campus CAMPUS = Campus.values()[0];
    private static final Campus OTRO_CAMPUS = Campus.values()[1];

    private FakeEquipoRepository repositorio;
    private ConsultarDisponibilidadEquipoService servicio;

    @BeforeEach
    void setUp() {
        repositorio = new FakeEquipoRepository();
        repositorio.equipos.add(equipo(1L, "ACT-001", "Taladro", CAMPUS, EstadoEquipo.DISPONIBLE));
        repositorio.equipos.add(equipo(2L, "ACT-002", "Aspiradora", CAMPUS, EstadoEquipo.PRESTADO));
        repositorio.equipos.add(equipo(3L, "ACT-003", "Escalera", OTRO_CAMPUS, EstadoEquipo.DISPONIBLE));
        servicio = new ConsultarDisponibilidadEquipoService(repositorio);
    }

    @Test
    @DisplayName("Devuelve el equipo si existe y está disponible")
    void buscarEquipoDisponible_disponible() {
        assertEquals(Optional.of(new EquipoDisponible(1L, "ACT-001", "Taladro")), servicio.buscarEquipoDisponible(1L));
    }

    @Test
    @DisplayName("Busca el equipo disponible mediante la consulta bloqueante")
    void buscarEquipoDisponibleBloqueando_disponible() {
        assertEquals(
                Optional.of(new EquipoDisponible(1L, "ACT-001", "Taladro")),
                servicio.buscarEquipoDisponibleBloqueando(1L));
        assertEquals(1, repositorio.consultasBloqueantes);
    }

    @Test
    @DisplayName("Un equipo prestado no está disponible")
    void buscarEquipoDisponible_prestado() {
        assertTrue(servicio.buscarEquipoDisponible(2L).isEmpty());
    }

    @Test
    @DisplayName("Un equipo que no existe o un id nulo devuelven vacío")
    void buscarEquipoDisponible_noExiste() {
        assertTrue(servicio.buscarEquipoDisponible(99L).isEmpty());
        assertTrue(servicio.buscarEquipoDisponible(null).isEmpty());
    }

    @Test
    @DisplayName("Lista solo los equipos disponibles del campus")
    void consultarDisponibles_filtraPorCampusYEstado() {
        assertEquals(List.of(new EquipoDisponible(1L, "ACT-001", "Taladro")), servicio.consultarDisponibles(CAMPUS));
    }

    @Test
    @DisplayName("El campus es obligatorio")
    void consultarDisponibles_sinCampus() {
        assertThrows(EquipoInvalidoException.class, () -> servicio.consultarDisponibles(null));
    }

    private static Equipo equipo(Long id, String activo, String nombre, Campus campus, EstadoEquipo estado) {
        return Equipo.reconstruir(id, activo, nombre, Categoria.values()[0], campus, estado);
    }

    /** Repositorio en memoria: el filtro por estado lo hace el servicio también, así que aquí solo filtra campus. */
    private static final class FakeEquipoRepository implements EquipoRepositoryPort {
        final List<Equipo> equipos = new ArrayList<>();
        int consultasBloqueantes;

        @Override
        public Optional<Equipo> buscarPorId(Long id) {
            return equipos.stream().filter(e -> e.getId().equals(id)).findFirst();
        }

        @Override
        public Optional<Equipo> buscarPorIdConBloqueo(Long id) {
            consultasBloqueantes++;
            return buscarPorId(id);
        }

        @Override
        public List<Equipo> buscarDisponiblesPorCampus(Campus campus) {
            return equipos.stream().filter(e -> e.getCampus() == campus).toList();
        }

        @Override
        public Equipo guardar(Equipo equipo) {
            throw new UnsupportedOperationException();
        }
    }
}
