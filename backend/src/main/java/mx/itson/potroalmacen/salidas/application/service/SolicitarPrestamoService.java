package mx.itson.potroalmacen.salidas.application.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa la generación y persistencia de solicitudes de préstamo. */
@Service
@Transactional
public class SolicitarPrestamoService implements SolicitarPrestamoUseCase {

    private final PrestamoRepositoryPort prestamos;
    private final InventarioPort inventario;
    private final EmpleadoConsultaPort empleados;
    private final PertenenciaAreaPort pertenenciaArea;
    private final Clock reloj;

    @Autowired
    public SolicitarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            EmpleadoConsultaPort empleados,
            PertenenciaAreaPort pertenenciaArea) {
        this(prestamos, inventario, empleados, pertenenciaArea, Clock.systemDefaultZone());
    }

    SolicitarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            EmpleadoConsultaPort empleados,
            PertenenciaAreaPort pertenenciaArea,
            Clock reloj) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
        this.inventario = Objects.requireNonNull(inventario, "inventario es obligatorio");
        this.empleados = Objects.requireNonNull(empleados, "empleados es obligatorio");
        this.pertenenciaArea = Objects.requireNonNull(pertenenciaArea, "pertenenciaArea es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "reloj es obligatorio");
    }

    @Override
    public Prestamo solicitar(SolicitudPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");

        validarEmpleado(comando.empleadoId());
        validarEmpleado(comando.autorizoId());
        validarSinPrestamosVencidos(comando.empleadoId());
        validarPertenenciaArea(comando.empleadoId(), comando.areaId());

        List<EquipoRef> equipos = comando.equipos().stream()
                .map(equipo -> inventario
                        .buscarEquipoDisponible(equipo.idEquipo())
                        .orElseThrow(() -> new PrestamoInvalidoException(
                                "El equipo con id " + equipo.idEquipo() + " no existe o no está disponible.")))
                .toList();

        Prestamo solicitud = Prestamo.crear(
                comando.empleadoId(),
                comando.autorizoId(),
                comando.areaId(),
                comando.fechaPrestamo(),
                comando.fechaDevolucionProyectada(),
                comando.observaciones(),
                equipos);

        return prestamos.guardar(solicitud);
    }

    /** Rechaza solicitudes si el empleado conserva algún préstamo entregado cuyo plazo ya venció. */
    private void validarSinPrestamosVencidos(Long idEmpleado) {
        if (idEmpleado == null || idEmpleado <= 0) {
            return;
        }

        LocalDate hoy = LocalDate.now(reloj);
        boolean tienePrestamoVencido = prestamos.listarTodos().stream()
                .anyMatch(prestamo -> prestamo.getEmpleadoId().equals(idEmpleado)
                        && prestamo.getEstado() == EstadoPrestamo.ENTREGADO
                        && prestamo.getFechaDevolucionProyectada().isBefore(hoy));

        if (tienePrestamoVencido) {
            throw new PrestamoInvalidoException(
                    "El empleado " + idEmpleado + " tiene un préstamo vencido pendiente de devolución.");
        }
    }

    /** Consulta también el estado activo: el adaptador de Personal rechaza empleados inactivos. */
    private void validarEmpleado(Long idEmpleado) {
        Integer id = idEmpleadoComoEntero(idEmpleado, "empleado");
        if (id != null) {
            empleados.buscarPorId(id).orElseThrow(() -> new EmpleadoNoEncontradoException(id));
        }
    }

    private void validarPertenenciaArea(Long idEmpleado, Long idArea) {
        Integer empleadoId = idEmpleadoComoEntero(idEmpleado, "empleado");
        Integer areaId = idEmpleadoComoEntero(idArea, "área");
        if (empleadoId != null && areaId != null && !pertenenciaArea.perteneceAArea(empleadoId, areaId)) {
            throw new EmpleadoNoPerteneceAreaException(empleadoId, areaId);
        }
    }

    /** Deja que el agregado informe los IDs nulos o no positivos; los demás deben caber en los puertos de Personal. */
    private static Integer idEmpleadoComoEntero(Long id, String campo) {
        if (id == null || id <= 0) {
            return null;
        }
        try {
            return Math.toIntExact(id);
        } catch (ArithmeticException ex) {
            throw new PrestamoInvalidoException("El ID de " + campo + " excede el rango permitido.");
        }
    }
}
