package mx.itson.potroalmacen.salidas.adapter.out.materiales;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoCommand;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.ConsultarDisponibilidadEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.EquipoDisponible;
import mx.itson.potroalmacen.materiales.application.port.in.RegistrarSalidaMaterialUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.SalidaRegistrada;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class InventarioAdapterTest {

    private static final CambiarEstadoEquipoUseCase SIN_CAMBIOS = comando -> {
        throw new AssertionError("no se esperaba cambiar el estado del equipo");
    };
    private static final ConsultarDisponibilidadEquipoUseCase SIN_EQUIPOS = equipos(Optional.empty());
    private static final RegistrarSalidaMaterialUseCase SIN_SALIDAS = (codigo, cantidad) -> {
        throw new AssertionError("no se esperaba registrar salidas");
    };

    @Test
    @DisplayName("Convierte la salida registrada por Materiales a la referencia de Salidas")
    void registrarSalida_conviertePorReferencia() {
        InventarioAdapter adapter = new InventarioAdapter(
                (codigo, cantidad) -> new SalidaRegistrada(codigo.trim().toUpperCase(), "Cloro", cantidad),
                SIN_EQUIPOS,
                SIN_CAMBIOS);

        assertEquals(new MaterialRef("LIM-001", "Cloro", 3), adapter.registrarSalida("lim-001", 3));
    }

    @Test
    @DisplayName("Las excepciones de Materiales se propagan sin cambios")
    void registrarSalida_propagaExcepciones() {
        RuntimeException error = new IllegalStateException("sin existencia");
        InventarioAdapter adapter = new InventarioAdapter(
                (codigo, cantidad) -> {
                    throw error;
                },
                SIN_EQUIPOS,
                SIN_CAMBIOS);

        assertSame(error, assertThrows(IllegalStateException.class, () -> adapter.registrarSalida("LIM-001", 1)));
    }

    @Test
    @DisplayName("Convierte el equipo disponible de Materiales a la referencia de Salidas")
    void buscarEquipoDisponible_conviertePorReferencia() {
        InventarioAdapter adapter = new InventarioAdapter(
                SIN_SALIDAS, equipos(Optional.of(new EquipoDisponible(7L, "ACT-001", "Aspiradora"))), SIN_CAMBIOS);

        assertEquals(Optional.of(new EquipoRef(7L, "ACT-001", "Aspiradora")), adapter.buscarEquipoDisponible(7L));
    }

    @Test
    @DisplayName("Si Materiales no tiene el equipo disponible, devuelve vacío")
    void buscarEquipoDisponible_noDisponible() {
        InventarioAdapter adapter = new InventarioAdapter(SIN_SALIDAS, SIN_EQUIPOS, SIN_CAMBIOS);

        assertTrue(adapter.buscarEquipoDisponible(7L).isEmpty());
    }

    @Test
    @DisplayName("Busca el equipo con bloqueo y convierte la referencia de Materiales")
    void buscarEquipoDisponibleBloqueando_conviertePorReferencia() {
        AtomicReference<Long> idBloqueado = new AtomicReference<>();
        ConsultarDisponibilidadEquipoUseCase consulta = new ConsultarDisponibilidadEquipoUseCase() {
            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponible(Long idEquipo) {
                return Optional.empty();
            }

            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponibleBloqueando(Long idEquipo) {
                idBloqueado.set(idEquipo);
                return Optional.of(new EquipoDisponible(7L, "ACT-001", "Aspiradora"));
            }

            @Override
            public List<EquipoDisponible> consultarDisponibles(Campus campus) {
                return List.of();
            }
        };
        InventarioAdapter adapter = new InventarioAdapter(SIN_SALIDAS, consulta, SIN_CAMBIOS);

        assertEquals(
                Optional.of(new EquipoRef(7L, "ACT-001", "Aspiradora")), adapter.buscarEquipoDisponibleBloqueando(7L));
        assertEquals(7L, idBloqueado.get());
    }

    @Test
    @DisplayName("Solicita a Materiales marcar disponible el equipo recibido")
    void marcarDisponible_delegaIdYEstado() {
        AtomicReference<CambiarEstadoEquipoCommand> comandoRecibido = new AtomicReference<>();
        InventarioAdapter adapter = new InventarioAdapter(SIN_SALIDAS, SIN_EQUIPOS, comandoRecibido::set);

        adapter.marcarDisponible(7L);

        assertEquals(
                new CambiarEstadoEquipoCommand(7L, CambiarEstadoEquipoCommand.Estado.DISPONIBLE),
                comandoRecibido.get());
    }

    @Test
    @DisplayName("Propaga los errores de Materiales al liberar el equipo")
    void marcarDisponible_propagaExcepciones() {
        RuntimeException error = new IllegalStateException("equipo no encontrado");
        InventarioAdapter adapter = new InventarioAdapter(SIN_SALIDAS, SIN_EQUIPOS, comando -> {
            throw error;
        });

        assertSame(error, assertThrows(IllegalStateException.class, () -> adapter.marcarDisponible(7L)));
    }

    @Test
    @DisplayName("Solicita a Materiales marcar prestado el equipo entregado")
    void marcarPrestado_delegaIdYEstado() {
        AtomicReference<CambiarEstadoEquipoCommand> comandoRecibido = new AtomicReference<>();
        InventarioAdapter adapter = new InventarioAdapter(SIN_SALIDAS, SIN_EQUIPOS, comandoRecibido::set);

        adapter.marcarPrestado(7L);

        assertEquals(
                new CambiarEstadoEquipoCommand(7L, CambiarEstadoEquipoCommand.Estado.PRESTADO), comandoRecibido.get());
    }

    /** Materiales falso que siempre responde el mismo equipo. */
    private static ConsultarDisponibilidadEquipoUseCase equipos(Optional<EquipoDisponible> respuesta) {
        return new ConsultarDisponibilidadEquipoUseCase() {
            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponible(Long idEquipo) {
                return respuesta;
            }

            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponibleBloqueando(Long idEquipo) {
                return respuesta;
            }

            @Override
            public List<EquipoDisponible> consultarDisponibles(Campus campus) {
                return respuesta.stream().toList();
            }
        };
    }
}
