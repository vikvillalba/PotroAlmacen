package mx.itson.potroalmacen.materiales.application.service;

import java.util.Objects;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoCommand;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.out.EquipoRepositoryPort;
import mx.itson.potroalmacen.materiales.domain.Equipo;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;
import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoNoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación de {@link CambiarEstadoEquipoUseCase}.
 */
@Service
@Transactional
public class CambiarEstadoEquipoService implements CambiarEstadoEquipoUseCase {

    private final EquipoRepositoryPort repositorio;

    public CambiarEstadoEquipoService(EquipoRepositoryPort repositorio) {
        this.repositorio = Objects.requireNonNull(repositorio, "repositorio es obligatorio");
    }

    @Override
    public void cambiarEstado(CambiarEstadoEquipoCommand comando) {
        if (comando == null) {
            throw new EquipoInvalidoException("El comando es obligatorio");
        }
        if (comando.idEquipo() == null) {
            throw new EquipoInvalidoException("El equipo es obligatorio");
        }
        if (comando.nuevoEstado() == null) {
            throw new EquipoInvalidoException("El estado es obligatorio");
        }

        Equipo equipo = repositorio
                .buscarPorId(comando.idEquipo())
                .orElseThrow(() -> new EquipoNoEncontradoException(comando.idEquipo()));

        // El enum del comando tiene los mismos nombres que EstadoEquipo.
        EstadoEquipo nuevoEstado = EstadoEquipo.valueOf(comando.nuevoEstado().name());
        repositorio.guardar(equipo.cambiarEstado(nuevoEstado));
    }
}
