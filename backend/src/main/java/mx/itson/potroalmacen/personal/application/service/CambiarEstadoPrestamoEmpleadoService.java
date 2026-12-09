package mx.itson.potroalmacen.personal.application.service;

import java.util.Objects;
import mx.itson.potroalmacen.personal.application.port.in.CambiarEstadoPrestamoEmpleadoUseCase;
import mx.itson.potroalmacen.personal.application.port.out.EmpleadoRepositoryPort;
import mx.itson.potroalmacen.personal.domain.Empleado;
import mx.itson.potroalmacen.personal.domain.exceptions.EmpleadoInvalidoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CambiarEstadoPrestamoEmpleadoService implements CambiarEstadoPrestamoEmpleadoUseCase {

    private final EmpleadoRepositoryPort empleados;

    public CambiarEstadoPrestamoEmpleadoService(EmpleadoRepositoryPort empleados) {
        this.empleados = Objects.requireNonNull(empleados, "empleados es obligatorio");
    }

    @Override
    public void marcarEnPrestamo(Integer idEmpleado) {
        Empleado empleado = empleados
                .buscarPorId(idEmpleado)
                .orElseThrow(() -> new EmpleadoInvalidoException("Empleado no encontrado: " + idEmpleado));
        empleado.marcarEnPrestamo();
        empleados.guardar(empleado);
    }

    @Override
    public void liberarPrestamo(Integer idEmpleado) {
        Empleado empleado = empleados
                .buscarPorId(idEmpleado)
                .orElseThrow(() -> new EmpleadoInvalidoException("Empleado no encontrado: " + idEmpleado));
        empleado.liberarPrestamo();
        empleados.guardar(empleado);
    }
}
