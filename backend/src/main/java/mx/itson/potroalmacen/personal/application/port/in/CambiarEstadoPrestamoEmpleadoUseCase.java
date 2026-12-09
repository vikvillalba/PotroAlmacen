package mx.itson.potroalmacen.personal.application.port.in;

/** Caso de uso expuesto a otros módulos para actualizar el indicador {@code enPrestamo} de un empleado. */
public interface CambiarEstadoPrestamoEmpleadoUseCase {

    void marcarEnPrestamo(Integer idEmpleado);

    void liberarPrestamo(Integer idEmpleado);
}
