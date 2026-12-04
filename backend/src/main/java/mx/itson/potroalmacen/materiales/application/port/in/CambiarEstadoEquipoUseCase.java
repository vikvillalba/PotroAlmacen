package mx.itson.potroalmacen.materiales.application.port.in;

/**
 * Puerto de entrada para cambiar el estado de un equipo.
 *
 * <p>Materiales es el dueño de los equipos y de su estado: otros módulos (por ejemplo, Salidas al entregar o recibir un
 * préstamo) lo usan para marcar un equipo como prestado o disponible.
 */
public interface CambiarEstadoEquipoUseCase {

    /**
     * Cambia el estado de un equipo.
     *
     * @param comando equipo y estado al que debe pasar.
     * @throws mx.itson.potroalmacen.materiales.domain.exceptions.EquipoNoEncontradoException si no existe un equipo
     *     con ese id.
     * @throws mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException si falta el equipo o el
     *     estado, o si el equipo no puede pasar a ese estado desde el que tiene.
     */
    void cambiarEstado(CambiarEstadoEquipoCommand comando);
}
