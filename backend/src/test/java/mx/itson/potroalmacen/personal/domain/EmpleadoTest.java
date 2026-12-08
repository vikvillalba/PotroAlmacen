package mx.itson.potroalmacen.personal.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import mx.itson.potroalmacen.personal.domain.exceptions.EmpleadoInvalidoException;
import org.junit.jupiter.api.Test;

class EmpleadoTest {

    @Test
    void crearRechazaCamposObligatoriosNulosOVacios() {
        assertThrows(EmpleadoInvalidoException.class, () -> crear(null, "López", TipoEmpleado.ITSON, "Técnica"));
        assertThrows(EmpleadoInvalidoException.class, () -> crear("María", " ", TipoEmpleado.ITSON, "Técnica"));
        assertThrows(EmpleadoInvalidoException.class, () -> crear("María", "López", null, "Técnica"));
        assertThrows(EmpleadoInvalidoException.class, () -> crear("María", "López", TipoEmpleado.ITSON, null));
    }

    @Test
    void crearNormalizaCamposOpcionalesYActivaAlEmpleado() {
        Empleado empleado = Empleado.crear(
                " María ", " López ", " Ruiz ", TipoEmpleado.ITSON, " Técnica ", " Jefa ", " 123 ", List.of());

        assertEquals("María López Ruiz", empleado.getNombreCompleto());
        assertEquals("Jefa", empleado.getJefeDirecto());
        assertEquals("123", empleado.getTelefono());
        assertTrue(empleado.isActivo());
    }

    @Test
    void actualizarInformacionValidaNombreApellidosYpuesto() {
        Empleado empleado = crear("María", "López", TipoEmpleado.ITSON, "Técnica");

        assertThrows(
                EmpleadoInvalidoException.class,
                () -> empleado.actualizarInformacion(null, "López", null, "Técnica", null, null));
        assertThrows(
                EmpleadoInvalidoException.class,
                () -> empleado.actualizarInformacion("María", " ", null, "Técnica", null, null));
        assertThrows(
                EmpleadoInvalidoException.class,
                () -> empleado.actualizarInformacion("María", "López", null, " ", null, null));
        empleado.actualizarInformacion(" Ana ", " Pérez ", null, " Profesora ", null, null);

        assertEquals("Ana Pérez", empleado.getNombreCompleto());
        assertEquals("Profesora", empleado.getPuesto());
    }

    @Test
    void asignarAreaRechazaNulosYNoDuplicaReferencias() {
        Empleado empleado = crear("María", "López", TipoEmpleado.ITSON, "Técnica");
        AreaRef area = new AreaRef(1, "Mantenimiento");

        assertThrows(IllegalArgumentException.class, () -> empleado.asignarArea(null));
        empleado.asignarArea(area);
        empleado.asignarArea(area);

        assertEquals(List.of(area), empleado.getAreasAsignadas());
    }

    private static Empleado crear(String nombre, String apellido, TipoEmpleado tipo, String puesto) {
        return Empleado.crear(nombre, apellido, null, tipo, puesto, null, null, List.of());
    }
}
