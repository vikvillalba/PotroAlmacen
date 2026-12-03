package mx.itson.potroalmacen.materiales.adapter.out.persistence;

import mx.itson.potroalmacen.materiales.domain.Equipo;
import org.springframework.stereotype.Component;

/** Convierte la tabla {@code mat_equipo} al dominio {@link Equipo}. */
@Component
public class EquipoMapper {

    public Equipo toDomain(EquipoEntity entity) {
        if (entity == null) return null;

        return Equipo.reconstruir(
                entity.getId(),
                entity.getNumeroActivo(),
                entity.getNombre(),
                entity.getCategoria(),
                entity.getCampus(),
                entity.getEstado());
    }
}
