package mx.itson.potroalmacen.salidas.application.port.out;

import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de salida para persistir y consultar préstamos de equipo en la base de datos. */
public interface PrestamoRepositoryPort {

    /**
     * Guarda un préstamo con sus equipos. Si es nuevo (sin id) lo crea; si ya existe, actualiza su estado, su firma y
     * lo demás que haya cambiado.
     *
     * @param prestamo préstamo a guardar.
     * @return el préstamo guardado, ya con su id.
     */
    Prestamo guardar(Prestamo prestamo);

    /**
     * Busca un préstamo por su folio (el número de solicitud).
     *
     * @param folio folio del préstamo.
     * @return el préstamo, o vacío si no existe.
     */
    Optional<Prestamo> buscarPorFolio(String folio);

    /**
     * Lista todos los préstamos registrados, del más reciente al más antiguo.
     *
     * @return lista de préstamos.
     */
    List<Prestamo> listarTodos();
}