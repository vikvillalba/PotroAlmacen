package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataPrestamoRepository extends JpaRepository<PrestamoEntity, Long> {

    /** Trae los equipos junto con el préstamo para poder armar el dominio fuera de una transacción. */
    @EntityGraph(attributePaths = "equipos")
    Optional<PrestamoEntity> findByFolio(String folio);

    @EntityGraph(attributePaths = "equipos")
    List<PrestamoEntity> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = "equipos")
    List<PrestamoEntity> findByEmpleadoIdAndEstadoAndFechaDevolucionProyectadaBefore(
            Long empleadoId, EstadoPrestamo estado, LocalDate fecha);

    @EntityGraph(attributePaths = "equipos")
    List<PrestamoEntity> findByEmpleadoIdAndEstado(Long empleadoId, EstadoPrestamo estado);

    /**
     * Lectura bloqueante para observar el estado confirmado más reciente aunque la transacción tenga un snapshot previo.
     */
    @Query(value = """
                    SELECT p.id
                    FROM pre_prestamo p
                    INNER JOIN pre_prestamo_equipo pe ON pe.prestamo_id = p.id
                    WHERE pe.equipo_id = :idEquipo
                      AND p.estado IN ('SOLICITADO', 'VALIDADO', 'ENTREGADO')
                    LIMIT 1
                    FOR UPDATE
                    """, nativeQuery = true)
    List<Long> buscarIdsPrestamoAbiertoPorEquipo(@Param("idEquipo") Long idEquipo);
}
