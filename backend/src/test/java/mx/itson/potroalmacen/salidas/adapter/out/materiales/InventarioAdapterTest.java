package mx.itson.potroalmacen.salidas.adapter.out.materiales;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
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

    private static final ConsultarDisponibilidadEquipoUseCase SIN_EQUIPOS = equipos(Optional.empty());
    private static final RegistrarSalidaMaterialUseCase SIN_SALIDAS = (codigo, cantidad) -> {
        throw new AssertionError("no se esperaba registrar salidas");
    };

    @Test
    @DisplayName("Convierte la salida registrada por Materiales a la referencia de Salidas")
    void registrarSalida_conviertePorReferencia() {
        InventarioAdapter adapter = new InventarioAdapter(
                (codigo, cantidad) -> new SalidaRegistrada(codigo.trim().toUpperCase(), "Cloro", cantidad),
                SIN_EQUIPOS);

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
                SIN_EQUIPOS);

        assertSame(error, assertThrows(IllegalStateException.class, () -> adapter.registrarSalida("LIM-001", 1)));
    }

    @Test
    @DisplayName("Convierte el equipo disponible de Materiales a la referencia de Salidas")
    void buscarEquipoDisponible_conviertePorReferencia() {
        InventarioAdapter adapter = new InventarioAdapter(
                SIN_SALIDAS, equipos(Optional.of(new EquipoDisponible(7L, "ACT-001", "Aspiradora"))));

        assertEquals(Optional.of(new EquipoRef(7L, "ACT-001", "Aspiradora")), adapter.buscarEquipoDisponible(7L));
    }

    @Test
    @DisplayName("Si Materiales no tiene el equipo disponible, devuelve vacío")
    void buscarEquipoDisponible_noDisponible() {
        InventarioAdapter adapter = new InventarioAdapter(SIN_SALIDAS, SIN_EQUIPOS);

        assertTrue(adapter.buscarEquipoDisponible(7L).isEmpty());
    }

    /** Materiales falso que siempre responde el mismo equipo. */
    private static ConsultarDisponibilidadEquipoUseCase equipos(Optional<EquipoDisponible> respuesta) {
        return new ConsultarDisponibilidadEquipoUseCase() {
            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponible(Long idEquipo) {
                return respuesta;
            }

            @Override
            public List<EquipoDisponible> consultarDisponibles(Campus campus) {
                return respuesta.stream().toList();
            }
        };
    }
}
