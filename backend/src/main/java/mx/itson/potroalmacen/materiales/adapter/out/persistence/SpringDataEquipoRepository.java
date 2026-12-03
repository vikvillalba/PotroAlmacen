package mx.itson.potroalmacen.materiales.adapter.out.persistence;

import java.util.List;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataEquipoRepository extends JpaRepository<EquipoEntity, Long> {

    List<EquipoEntity> findByCampusAndEstadoOrderByNombre(Campus campus, EstadoEquipo estado);
}
