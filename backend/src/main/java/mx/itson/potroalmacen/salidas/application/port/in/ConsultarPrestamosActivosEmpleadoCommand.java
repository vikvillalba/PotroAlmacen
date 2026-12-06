package mx.itson.potroalmacen.salidas.application.port.in;

/**
 * Se obtienen los préstamos activos de un empleado a partir de su id.
 * @param idEmpleado ID del empleado
 */
public record ConsultarPrestamosActivosEmpleadoCommand(Long idEmpleado) {}
