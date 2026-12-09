package mx.itson.potroalmacen.materiales.adapter.out.persistence;

import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.application.port.out.EquipoRepositoryPort;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Equipo;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoModificadoConcurrentementeException;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoNoEncontradoException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Repository;

/** Implementa {@link EquipoRepositoryPort} con JPA sobre la tabla {@code mat_equipo}. */
@Repository
public class EquipoPersistenceAdapter implements EquipoRepositoryPort {

    private final SpringDataEquipoRepository repository;
    private final EquipoMapper mapper;

    public EquipoPersistenceAdapter(SpringDataEquipoRepository repository, EquipoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Optional<Equipo> buscarPorId(Long id) {
        if (id == null) return Optional.empty();
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Equipo> buscarPorIdConBloqueo(Long id) {
        if (id == null) return Optional.empty();
        return repository.findByIdConBloqueo(id).map(mapper::toDomain);
    }

    @Override
    public List<Equipo> buscarDisponiblesPorCampus(Campus campus) {
        if (campus == null) return List.of();
        return repository.findByCampusAndEstadoOrderByNombre(campus, EstadoEquipo.DISPONIBLE).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Equipo guardar(Equipo equipo) {
        EquipoEntity entity =
                repository.findById(equipo.getId()).orElseThrow(() -> new EquipoNoEncontradoException(equipo.getId()));
        entity.setEstado(equipo.getEstado());
        try {
            // saveAndFlush para que el conflicto salga aquí y no hasta el commit.
            return mapper.toDomain(repository.saveAndFlush(entity));
        } catch (ObjectOptimisticLockingFailureException ex) {
            throw new EquipoModificadoConcurrentementeException(equipo.getId());
        }
    }
}
