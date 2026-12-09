package mx.itson.potroalmacen.materiales.application.service;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoCommand;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoCommand.Estado;
import mx.itson.potroalmacen.materiales.application.port.out.EquipoRepositoryPort;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.Equipo;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoModificadoConcurrentementeException;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoNoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CambiarEstadoEquipoServiceTest {

    private FakeEquipoRepository repositorio;
    private CambiarEstadoEquipoService servicio;

    @BeforeEach
    void setUp() {
        repositorio = new FakeEquipoRepository();
        repositorio.equipos.add(equipo(1L, "ACT-001", EstadoEquipo.DISPONIBLE));
        repositorio.equipos.add(equipo(2L, "ACT-002", EstadoEquipo.PRESTADO));
        servicio = new CambiarEstadoEquipoService(repositorio);
    }

    @Test
    @DisplayName("Un equipo disponible pasa a prestado")
    void prestar() {
        servicio.cambiarEstado(new CambiarEstadoEquipoCommand(1L, Estado.PRESTADO));

        assertEquals(
                EstadoEquipo.PRESTADO, repositorio.buscarPorId(1L).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("Un equipo prestado pasa a disponible")
    void liberar() {
        servicio.cambiarEstado(new CambiarEstadoEquipoCommand(2L, Estado.DISPONIBLE));

        assertEquals(
                EstadoEquipo.DISPONIBLE,
                repositorio.buscarPorId(2L).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("No se puede prestar un equipo que ya está prestado y no se guarda nada")
    void prestarYaPrestado() {
        assertThrows(
                EquipoInvalidoException.class,
                () -> servicio.cambiarEstado(new CambiarEstadoEquipoCommand(2L, Estado.PRESTADO)));

        assertEquals(0, repositorio.guardados);
        assertEquals(
                EstadoEquipo.PRESTADO, repositorio.buscarPorId(2L).orElseThrow().getEstado());
    }

    @Test
    @DisplayName("Un equipo que no existe lanza EquipoNoEncontradoException")
    void noExiste() {
        assertThrows(
                EquipoNoEncontradoException.class,
                () -> servicio.cambiarEstado(new CambiarEstadoEquipoCommand(99L, Estado.PRESTADO)));
    }

    @Test
    @DisplayName("Comando sin equipo, sin estado o nulo lanza EquipoInvalidoException")
    void datosFaltantes() {
        assertThrows(
                EquipoInvalidoException.class,
                () -> servicio.cambiarEstado(new CambiarEstadoEquipoCommand(null, Estado.PRESTADO)));
        assertThrows(
                EquipoInvalidoException.class, () -> servicio.cambiarEstado(new CambiarEstadoEquipoCommand(1L, null)));
        assertThrows(EquipoInvalidoException.class, () -> servicio.cambiarEstado(null));
    }

    @Test
    @DisplayName("Si otro proceso modificó el equipo, el conflicto de concurrencia se propaga")
    void conflictoDeConcurrencia() {
        repositorio.conflictoAlGuardar = true;

        assertThrows(
                EquipoModificadoConcurrentementeException.class,
                () -> servicio.cambiarEstado(new CambiarEstadoEquipoCommand(1L, Estado.PRESTADO)));
    }

    private static Equipo equipo(Long id, String activo, EstadoEquipo estado) {
        return Equipo.reconstruir(id, activo, "Equipo " + activo, Categoria.values()[0], Campus.values()[0], estado);
    }

    private static final class FakeEquipoRepository implements EquipoRepositoryPort {
        final List<Equipo> equipos = new ArrayList<>();
        boolean conflictoAlGuardar;
        int guardados;

        @Override
        public Optional<Equipo> buscarPorId(Long id) {
            return equipos.stream().filter(e -> e.getId().equals(id)).findFirst();
        }

        @Override
        public Optional<Equipo> buscarPorIdConBloqueo(Long id) {
            return buscarPorId(id);
        }

        @Override
        public List<Equipo> buscarDisponiblesPorCampus(Campus campus) {
            return equipos.stream().filter(e -> e.getCampus() == campus).toList();
        }

        @Override
        public Equipo guardar(Equipo equipo) {
            if (conflictoAlGuardar) {
                throw new EquipoModificadoConcurrentementeException(equipo.getId());
            }
            equipos.removeIf(e -> e.getId().equals(equipo.getId()));
            equipos.add(equipo);
            guardados++;
            return equipo;
        }
    }
}
