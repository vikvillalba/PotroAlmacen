package mx.itson.potroalmacen.materiales.application.service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.application.port.in.ConsultarDisponibilidadEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.EquipoDisponible;
import mx.itson.potroalmacen.materiales.application.port.out.EquipoRepositoryPort;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Equipo;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación de {@link ConsultarDisponibilidadEquipoUseCase}.
 *
 * <p>La disponibilidad la decide el dominio con {@link Equipo#estaDisponible()}.
 */
@Service
@Transactional(readOnly = true)
public class ConsultarDisponibilidadEquipoService implements ConsultarDisponibilidadEquipoUseCase {

    private final EquipoRepositoryPort repositorio;

    public ConsultarDisponibilidadEquipoService(EquipoRepositoryPort repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio es obligatorio");
    }

    @Override
    public Optional<EquipoDisponible> buscarEquipoDisponible(Long idEquipo) {
        if (idEquipo == null) {
            return Optional.empty();
        }
        return repositorio.buscarPorId(idEquipo).filter(Equipo::estaDisponible).map(this::aDisponible);
    }

    @Override
    @Transactional
    public Optional<EquipoDisponible> buscarEquipoDisponibleBloqueando(Long idEquipo) {
        if (idEquipo == null) {
            return Optional.empty();
        }
        return repositorio
                .buscarPorIdConBloqueo(idEquipo)
                .filter(Equipo::estaDisponible)
                .map(this::aDisponible);
    }

    @Override
    public List<EquipoDisponible> consultarDisponibles(Campus campus) {
        if (campus == null) {
            throw new EquipoInvalidoException("El campus es obligatorio");
        }
        return repositorio.buscarDisponiblesPorCampus(campus).stream()
                .filter(Equipo::estaDisponible)
                .map(this::aDisponible)
                .toList();
    }

    private EquipoDisponible aDisponible(Equipo equipo) {
        return new EquipoDisponible(equipo.getId(), equipo.getNumeroActivo(), equipo.getNombre());
    }
}
