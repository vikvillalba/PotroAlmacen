package mx.itson.potroalmacen.materiales.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;
import org.junit.jupiter.api.Test;

class EquipoTest {

    @Test
    void crearRechazaTextoObligatorioNuloOVacio() {
        assertThrows(
                EquipoInvalidoException.class,
                () -> crear(null, "Taladro", Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS));
        assertThrows(
                EquipoInvalidoException.class,
                () -> crear(" ", "Taladro", Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS));
        assertThrows(
                EquipoInvalidoException.class, () -> crear("ACT-1", " ", Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS));
    }

    @Test
    void crearRechazaCamposEnumeradosObligatoriosNulos() {
        assertThrows(EquipoInvalidoException.class, () -> crear("ACT-1", "Taladro", null, Campus.GUAYMAS));
        assertThrows(EquipoInvalidoException.class, () -> crear("ACT-1", "Taladro", Categoria.HERRAMIENTA_MENOR, null));
    }

    @Test
    void crearRechazaTextosQueExcedenLaLongitudPermitida() {
        assertThrows(
                EquipoInvalidoException.class,
                () -> crear(
                        "A".repeat(Equipo.NUMERO_ACTIVO_MAXIMO + 1),
                        "Taladro",
                        Categoria.HERRAMIENTA_MENOR,
                        Campus.GUAYMAS));
        assertThrows(
                EquipoInvalidoException.class,
                () -> crear(
                        "ACT-1", "T".repeat(Equipo.NOMBRE_MAXIMO + 1), Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS));
    }

    @Test
    void crearRecortaTextoYNaceDisponible() {
        Equipo equipo = crear(" ACT-1 ", " Taladro ", Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS);

        assertEquals("ACT-1", equipo.getNumeroActivo());
        assertEquals("Taladro", equipo.getNombre());
        assertTrue(equipo.estaDisponible());
    }

    @Test
    void reconstruirRequiereIdYEstado() {
        assertThrows(
                EquipoInvalidoException.class,
                () -> Equipo.reconstruir(
                        null,
                        "ACT-1",
                        "Taladro",
                        Categoria.HERRAMIENTA_MENOR,
                        Campus.GUAYMAS,
                        EstadoEquipo.DISPONIBLE));
        assertThrows(
                EquipoInvalidoException.class,
                () -> Equipo.reconstruir(1L, "ACT-1", "Taladro", Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS, null));
    }

    @Test
    void cambiarEstadoRechazaNuloOEstadoActual() {
        Equipo equipo = crear("ACT-1", "Taladro", Categoria.HERRAMIENTA_MENOR, Campus.GUAYMAS);

        assertThrows(EquipoInvalidoException.class, () -> equipo.cambiarEstado(null));
        assertThrows(EquipoInvalidoException.class, () -> equipo.cambiarEstado(EstadoEquipo.DISPONIBLE));
        Equipo prestado = equipo.cambiarEstado(EstadoEquipo.PRESTADO);

        assertFalse(prestado.estaDisponible());
        assertTrue(equipo.estaDisponible());
    }

    private static Equipo crear(String numero, String nombre, Categoria categoria, Campus campus) {
        return Equipo.crear(numero, nombre, categoria, campus);
    }
}
