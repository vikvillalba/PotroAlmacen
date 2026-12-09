package mx.itson.potroalmacen.salidas.adapter.out.personal;

import java.util.Objects;
import java.util.Optional;
import mx.itson.potroalmacen.personal.application.port.in.CambiarEstadoPrestamoEmpleadoUseCase;
import mx.itson.potroalmacen.personal.application.port.in.ConsultarEmpleadoConcurrenciaUseCase;
import mx.itson.potroalmacen.personal.application.port.in.ConsultarEmpleadoUseCase;
import mx.itson.potroalmacen.personal.application.port.in.EmpleadoResumen;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaConcurrenciaPort;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoEstadoPrestamoPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoInactivoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class EmpleadoConsultaAdapter
        implements EmpleadoConsultaPort,
                EmpleadoConsultaConcurrenciaPort,
                PertenenciaAreaPort,
                EmpleadoEstadoPrestamoPort {

    private final ConsultarEmpleadoUseCase consultarEmpleado;
    private final ConsultarEmpleadoConcurrenciaUseCase bloquearEmpleado;
    private final CambiarEstadoPrestamoEmpleadoUseCase cambiarEstadoPrestamo;

    @Autowired
    public EmpleadoConsultaAdapter(
            ConsultarEmpleadoUseCase consultarEmpleado,
            ConsultarEmpleadoConcurrenciaUseCase bloquearEmpleado,
            CambiarEstadoPrestamoEmpleadoUseCase cambiarEstadoPrestamo) {
        this.consultarEmpleado = Objects.requireNonNull(consultarEmpleado, "consultarEmpleado es obligatorio");
        this.bloquearEmpleado = Objects.requireNonNull(bloquearEmpleado, "bloquearEmpleado es obligatorio");
        this.cambiarEstadoPrestamo =
                Objects.requireNonNull(cambiarEstadoPrestamo, "cambiarEstadoPrestamo es obligatorio");
    }

    public EmpleadoConsultaAdapter(ConsultarEmpleadoUseCase consultarEmpleado) {
        this.consultarEmpleado = Objects.requireNonNull(consultarEmpleado, "consultarEmpleado es obligatorio");
        this.bloquearEmpleado =
                (consultarEmpleado instanceof ConsultarEmpleadoConcurrenciaUseCase b) ? b : id -> Optional.empty();
        this.cambiarEstadoPrestamo = new CambiarEstadoPrestamoEmpleadoUseCase() {
            @Override
            public void marcarEnPrestamo(Integer idEmpleado) {}

            @Override
            public void liberarPrestamo(Integer idEmpleado) {}
        };
    }

    @Override
    public Optional<EmpleadoRef> buscarPorId(Integer idEmpleado) {
        return consultarEmpleado.buscarPorId(idEmpleado).map(EmpleadoConsultaAdapter::aReferencia);
    }

    @Override
    public Optional<EmpleadoRef> buscarPorIdConBloqueo(Integer idEmpleado) {
        return bloquearEmpleado.buscarPorIdConBloqueo(idEmpleado).map(EmpleadoConsultaAdapter::aReferencia);
    }

    @Override
    public boolean perteneceAArea(Integer idEmpleado, Integer idArea) {
        return consultarEmpleado.perteneceAArea(idEmpleado, idArea);
    }

    @Override
    public void marcarEnPrestamo(Long idEmpleado) {
        if (idEmpleado != null && idEmpleado > 0) {
            cambiarEstadoPrestamo.marcarEnPrestamo(Math.toIntExact(idEmpleado));
        }
    }

    @Override
    public void liberarPrestamo(Long idEmpleado) {
        if (idEmpleado != null && idEmpleado > 0) {
            cambiarEstadoPrestamo.liberarPrestamo(Math.toIntExact(idEmpleado));
        }
    }

    private static EmpleadoRef aReferencia(EmpleadoResumen empleado) {
        if (!empleado.activo()) {
            throw new EmpleadoInactivoException(empleado.id());
        }
        return new EmpleadoRef(empleado.id(), empleado.nombreCompleto(), empleado.puesto());
    }
}
