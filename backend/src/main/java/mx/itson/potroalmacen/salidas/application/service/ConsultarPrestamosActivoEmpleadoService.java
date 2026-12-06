package mx.itson.potroalmacen.salidas.application.service;

import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosActivosEmpleadoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosActivosEmpleadoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
@Transactional
public class ConsultarPrestamosActivoEmpleadoService implements ConsultarPrestamosActivosEmpleadoUseCase {
    private final PrestamoRepositoryPort prestamoRepositoryPort;
    private final EmpleadoConsultaPort empleadoConsultaPort;

    @Autowired
    public ConsultarPrestamosActivoEmpleadoService(
            PrestamoRepositoryPort prestamoRepositoryPort, EmpleadoConsultaPort empleadoConsultaPort) {
        this.prestamoRepositoryPort = Objects.requireNonNull(prestamoRepositoryPort);
        this.empleadoConsultaPort = Objects.requireNonNull(empleadoConsultaPort);
    }

    @Override
    public List<Prestamo> consultarPrestamoActivosEmpleado(ConsultarPrestamosActivosEmpleadoCommand comando)
            throws EmpleadoNoEncontradoException {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");
        Integer id = validarId(comando.idEmpleado());
        empleadoConsultaPort.buscarPorId(id).orElseThrow(() -> new EmpleadoNoEncontradoException(id));
        return this.prestamoRepositoryPort.buscarActivosPorEmpleado(comando.idEmpleado());
    }

    private static Integer validarId(Long id) {
        if (id == null || id <= 0) {
            throw new PrestamoInvalidoException("El ID no puede ser nulo o un número negativo o igual a cero.");
        }
        try {
            return Math.toIntExact(id);
        } catch (ArithmeticException ex) {
            throw new PrestamoInvalidoException("El ID excede el rango permitido.");
        }
    }
}
