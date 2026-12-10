package mx.itson.potroalmacen.salidas.adapter.out.materiales;

import java.util.Objects;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoCommand;
import mx.itson.potroalmacen.materiales.application.port.in.CambiarEstadoEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.ConsultarDisponibilidadEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.RegistrarSalidaMaterialUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.SalidaRegistrada;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import org.springframework.stereotype.Component;

/**
 * Implementa {@link InventarioPort} con el módulo Materiales: registra las salidas de material, consulta la
 * disponibilidad de los equipos y los libera cuando se devuelven.
 */
@Component
public class InventarioAdapter implements InventarioPort {

    private final RegistrarSalidaMaterialUseCase registrarSalidaMaterial;
    private final ConsultarDisponibilidadEquipoUseCase consultarDisponibilidadEquipo;
    private final CambiarEstadoEquipoUseCase cambiarEstadoEquipo;

    public InventarioAdapter(
            RegistrarSalidaMaterialUseCase registrarSalidaMaterial,
            ConsultarDisponibilidadEquipoUseCase consultarDisponibilidadEquipo,
            CambiarEstadoEquipoUseCase cambiarEstadoEquipo) {
        this.registrarSalidaMaterial =
                Objects.requireNonNull(registrarSalidaMaterial, "registrarSalidaMaterial es obligatorio");
        this.consultarDisponibilidadEquipo =
                Objects.requireNonNull(consultarDisponibilidadEquipo, "consultarDisponibilidadEquipo es obligatorio");
        this.cambiarEstadoEquipo = Objects.requireNonNull(cambiarEstadoEquipo, "cambiarEstadoEquipo es obligatorio");
    }

    @Override
    public MaterialRef registrarSalida(String codigoMaterial, int cantidad) {
        SalidaRegistrada salida = registrarSalidaMaterial.registrarSalida(codigoMaterial, cantidad);
        return new MaterialRef(salida.codigoMaterial(), salida.nombreMaterial(), salida.cantidad());
    }

    @Override
    public Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo) {
        return consultarDisponibilidadEquipo
                .buscarEquipoDisponible(idEquipo)
                .map(equipo -> new EquipoRef(equipo.idEquipo(), equipo.numeroActivo(), equipo.nombre()));
    }

    @Override
    public Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo) {
        return consultarDisponibilidadEquipo
                .buscarEquipoDisponibleBloqueando(idEquipo)
                .map(equipo -> new EquipoRef(equipo.idEquipo(), equipo.numeroActivo(), equipo.nombre()));
    }

    @Override
    public void marcarDisponible(Long idEquipo) {
        cambiarEstadoEquipo.cambiarEstado(
                new CambiarEstadoEquipoCommand(idEquipo, CambiarEstadoEquipoCommand.Estado.DISPONIBLE));
    }

    @Override
    public void marcarPrestado(Long idEquipo) {
        cambiarEstadoEquipo.cambiarEstado(
                new CambiarEstadoEquipoCommand(idEquipo, CambiarEstadoEquipoCommand.Estado.PRESTADO));
    }
}
