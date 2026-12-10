package mx.itson.potroalmacen.salidas.application.port.out;

import java.time.LocalDate;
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

    /**
     * Busca los préstamos vencidos de un empleado: los que ya se entregaron, siguen sin devolverse y cuya fecha
     * proyectada de devolución es anterior a {@code hoy}. Un préstamo que vence hoy todavía no está vencido.
     *
     * @param empleadoId id del empleado que solicitó el préstamo.
     * @param hoy fecha contra la que se compara la fecha proyectada de devolución.
     * @return los préstamos vencidos del empleado; vacía si no tiene ninguno.
     */
    List<Prestamo> buscarVencidosPorEmpleado(Long empleadoId, LocalDate hoy);

    /**
     * Busca los préstamos activos de un empleado
     * @param empleadoId ID del empleado
     * @return Lista de préstamos activos encontrados. Devuelve una lista vacía si no tiene ninguno.
     */
    List<Prestamo> buscarActivosPorEmpleado(Long empleadoId);

    /**
     * Comprueba si el equipo está asociado a un préstamo abierto (`SOLICITADO`, `VALIDADO` o `ENTREGADO`).
     *
     * @param idEquipo id del equipo.
     * @return {@code true} si existe una asociación abierta.
     */
    boolean existeAsignacionAbiertaPorEquipo(Long idEquipo);
}
