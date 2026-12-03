package mx.itson.potroalmacen.salidas.application.port.out;

/**
 * Puerto de salida para saber si un empleado pertenece a un área.
 *
 * <p>La asignación de áreas a empleados es del módulo Personal; el adaptador que implemente este puerto se lo pregunta
 * a ese módulo.
 */
public interface PertenenciaAreaPort {

    /**
     * @param idEmpleado id del empleado.
     * @param idArea id del área.
     * @return {@code true} si el empleado tiene asignada el área.
     */
    boolean perteneceAArea(Integer idEmpleado, Integer idArea);
}
