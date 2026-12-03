package mx.itson.potroalmacen.salidas.application.port.in;

import java.time.LocalDate;
import java.util.List;

/**
 * Datos necesarios para solicitar el préstamo de uno o más equipos.
 *
 * <p>Este comando solo transporta la solicitud. Las reglas de validez pertenecen al agregado {@code Prestamo}.
 *
 * @param empleadoId id del empleado que recibirá los equipos.
 * @param autorizoId id del empleado que autoriza el préstamo.
 * @param areaId id del área para la que se solicitan los equipos.
 * @param fechaPrestamo fecha del préstamo.
 * @param fechaDevolucionProyectada fecha en que se espera devolver los equipos.
 * @param observaciones comentarios opcionales de la solicitud.
 * @param equipos equipos solicitados.
 */
public record SolicitudPrestamoCommand(
        Long empleadoId,
        Long autorizoId,
        Long areaId,
        LocalDate fechaPrestamo,
        LocalDate fechaDevolucionProyectada,
        String observaciones,
        List<EquipoSolicitado> equipos) {

    public SolicitudPrestamoCommand {
        equipos = List.copyOf(equipos);
    }

    /** Datos de referencia del equipo que se incluye en la solicitud de préstamo. */
    public record EquipoSolicitado(Long idEquipo, String numeroActivo, String nombre) {}
}
