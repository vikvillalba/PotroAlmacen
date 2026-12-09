package mx.itson.potroalmacen.salidas.application.port.out;

/** Actualiza en el módulo Personal si el empleado tiene un préstamo activo. */
public interface EmpleadoEstadoPrestamoPort {

    void marcarEnPrestamo(Long idEmpleado);

    void liberarPrestamo(Long idEmpleado);
}
