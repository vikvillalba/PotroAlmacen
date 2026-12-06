package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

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
}
