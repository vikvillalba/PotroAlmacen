package mx.itson.potroalmacen.salidas.application.port.in;

import java.util.List;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;

/**
 * Caso de uso: consultar los préstamos activos de un empleado.
 */
public interface ConsultarPrestamosActivosEmpleadoUseCase {
    /**
     * Retorna los préstamos activos de un empleado. Si el empleado no cuenta con
     * préstamos activos, se retorna una lista vacía.
     * @param comando ID del empleado
     * @return Lista de préstamos activos
     */
    List<Prestamo> consultarPrestamoActivosEmpleado(ConsultarPrestamosActivosEmpleadoCommand comando)
            throws EmpleadoNoEncontradoException;
}
