package mx.itson.potroalmacen.materiales.application.port.in;

import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.domain.Campus;

/**
 * Puerto de entrada para consultar qué equipos se pueden prestar.
 *
 * <p>Materiales es el dueño de los equipos y de su estado: otros módulos (por ejemplo, Salidas al registrar un
 * préstamo) lo usan para saber si un equipo está disponible.
 */
public interface ConsultarDisponibilidadEquipoUseCase {

    /**
     * Busca un equipo que esté disponible para prestarse.
     *
     * @param idEquipo id del equipo.
     * @return el equipo si existe y está disponible; vacío si no existe o ya está prestado.
     */
    Optional<EquipoDisponible> buscarEquipoDisponible(Long idEquipo);

    /**
     * Busca un equipo disponible y bloquea su fila hasta que termine la transacción actual.
     *
     * <p>La operación debe ejecutarse dentro de la transacción que persiste la asociación del equipo.
     *
     * @param idEquipo id del equipo.
     * @return el equipo si existe y está disponible; vacío si no existe o ya está prestado.
     */
    Optional<EquipoDisponible> buscarEquipoDisponibleBloqueando(Long idEquipo);

    /**
     * Lista los equipos disponibles para prestarse en un campus, ordenados por nombre.
     *
     * @param campus campus donde están los equipos; obligatorio.
     * @return los equipos disponibles; vacía si no hay ninguno.
     * @throws mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException si no se indica el campus.
     */
    List<EquipoDisponible> consultarDisponibles(Campus campus);
}
