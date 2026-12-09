package mx.itson.potroalmacen.materiales.application.port.out;

import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Equipo;

/** Puerto de salida para leer los equipos guardados. */
public interface EquipoRepositoryPort {

    /**
     * @param id id del equipo.
     * @return el equipo, o vacío si no existe.
     */
    Optional<Equipo> buscarPorId(Long id);

    /**
     * Busca un equipo por ID bloqueando su fila hasta que termine la transacción actual.
     *
     * @param id id del equipo.
     * @return el equipo, o vacío si no existe.
     */
    Optional<Equipo> buscarPorIdConBloqueo(Long id);

    /**
     * @param campus campus de los equipos.
     * @return los equipos disponibles del campus, ordenados por nombre; vacía si no hay ninguno.
     */
    List<Equipo> buscarDisponiblesPorCampus(Campus campus);

    /**
     * @param equipo equipo con el estado nuevo.
     * @return el equipo guardado.
     */
    Equipo guardar(Equipo equipo);
}
