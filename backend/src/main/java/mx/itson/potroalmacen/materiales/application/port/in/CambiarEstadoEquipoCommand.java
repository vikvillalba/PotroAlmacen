package mx.itson.potroalmacen.materiales.application.port.in;

/**
 * Datos para cambiar el estado de un equipo.
 *
 * <p>Este comando solo transporta la petición. Qué cambios de estado son válidos lo decide el dominio.
 *
 * <p>El estado se declara aquí, y no con el del dominio de Materiales, para que otros módulos (por ejemplo, Salidas al
 * prestar un equipo) puedan usar el comando sin depender de ese dominio.
 *
 * @param idEquipo id del equipo.
 * @param nuevoEstado estado al que debe pasar el equipo.
 */
public record CambiarEstadoEquipoCommand(Long idEquipo, Estado nuevoEstado) {

    /** Estados a los que se puede pasar un equipo. Tienen los mismos nombres que {@code EstadoEquipo}. */
    public enum Estado {
        DISPONIBLE,
        PRESTADO
    }
}
