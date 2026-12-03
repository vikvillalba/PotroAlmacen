package mx.itson.potroalmacen.salidas.domain.exceptions;

/**
 * El solicitante no tiene asignada el área para la que pide el material.
 *
 * <p>Extiende {@link IllegalArgumentException} para que el manejador global responda 400 (VALIDACION).
 */
public class EmpleadoNoPerteneceAreaException extends IllegalArgumentException {
    public static final String CODIGO = "EMPLEADO_NO_PERTENECE_AREA";

    private final Integer idEmpleado;
    private final Integer idArea;

    public EmpleadoNoPerteneceAreaException(Integer idEmpleado, Integer idArea) {
        super("El empleado con id " + idEmpleado + " no pertenece al área con id " + idArea + ".");
        this.idEmpleado = idEmpleado;
        this.idArea = idArea;
    }

    public Integer getIdEmpleado() {
        return idEmpleado;
    }

    public Integer getIdArea() {
        return idArea;
    }
}
