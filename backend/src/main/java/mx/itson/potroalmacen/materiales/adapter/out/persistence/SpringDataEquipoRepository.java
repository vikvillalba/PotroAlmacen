package mx.itson.potroalmacen.materiales.adapter.out.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataEquipoRepository extends JpaRepository<EquipoEntity, Long> {

    List<EquipoEntity> findByCampusAndEstadoOrderByNombre(Campus campus, EstadoEquipo estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select equipo from EquipoEntity equipo where equipo.id = :id")
    Optional<EquipoEntity> findByIdConBloqueo(@Param("id") Long id);
}
