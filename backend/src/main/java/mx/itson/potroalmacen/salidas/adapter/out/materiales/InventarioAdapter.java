package mx.itson.potroalmacen.salidas.adapter.out.materiales;

import java.util.Objects;
import java.util.Optional;
import mx.itson.potroalmacen.materiales.application.port.in.ConsultarDisponibilidadEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.RegistrarSalidaMaterialUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.SalidaRegistrada;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import org.springframework.stereotype.Component;

/**
 * Implementa {@link InventarioPort} con el módulo Materiales: registra las salidas de material y consulta la
 * disponibilidad de los equipos.
 */
@Component
public class InventarioAdapter implements InventarioPort {

    private final RegistrarSalidaMaterialUseCase registrarSalidaMaterial;
    private final ConsultarDisponibilidadEquipoUseCase consultarDisponibilidadEquipo;

    public InventarioAdapter(
            RegistrarSalidaMaterialUseCase registrarSalidaMaterial,
            ConsultarDisponibilidadEquipoUseCase consultarDisponibilidadEquipo) {
        this.registrarSalidaMaterial =
                Objects.requireNonNull(registrarSalidaMaterial, "registrarSalidaMaterial es obligatorio");
        this.consultarDisponibilidadEquipo =
                Objects.requireNonNull(consultarDisponibilidadEquipo, "consultarDisponibilidadEquipo es obligatorio");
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
}
