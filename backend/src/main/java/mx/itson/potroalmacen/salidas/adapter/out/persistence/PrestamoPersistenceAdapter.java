package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class PrestamoPersistenceAdapter implements PrestamoRepositoryPort {

    private final SpringDataPrestamoRepository repository;
    private final PrestamoMapper mapper;

    public PrestamoPersistenceAdapter(SpringDataPrestamoRepository repository, PrestamoMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    @Transactional
    public Prestamo guardar(Prestamo prestamo) {
        PrestamoEntity entity;
        if (prestamo.getId() == null) {
            entity = mapper.toEntity(prestamo);
        } else {
            entity = repository
                    .findById(prestamo.getId())
                    .orElseThrow(() -> new IllegalStateException(
                            "No existe el préstamo con id " + prestamo.getId() + " que se intenta actualizar"));
            mapper.actualizar(entity, prestamo);
        }
        return mapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<Prestamo> buscarPorFolio(String folio) {
        return repository.findByFolio(folio).map(mapper::toDomain);
    }

    @Override
    public List<Prestamo> listarTodos() {
        return repository.findAllByOrderByIdDesc().stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Prestamo> buscarVencidosPorEmpleado(Long empleadoId, LocalDate hoy) {
        return repository
                .findByEmpleadoIdAndEstadoAndFechaDevolucionProyectadaBefore(empleadoId, EstadoPrestamo.ENTREGADO, hoy)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Prestamo> buscarActivosPorEmpleado(Long empleadoId) {
        return repository.findByEmpleadoIdAndEstado(empleadoId, EstadoPrestamo.ENTREGADO).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public boolean existeAsignacionAbiertaPorEquipo(Long idEquipo) {
        return !repository.buscarIdsPrestamoAbiertoPorEquipo(idEquipo).isEmpty();
    }
}
