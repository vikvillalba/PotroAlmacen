package mx.itson.potroalmacen.salidas.application.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand.EquipoSolicitado;
import mx.itson.potroalmacen.salidas.application.port.out.AreaConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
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

    public static final int DIAS_PRESTAMO_MAXIMO = 90;

    private final PrestamoRepositoryPort prestamos;
    private final InventarioPort inventario;
    private final EmpleadoConsultaPort empleados;
    private final PertenenciaAreaPort pertenenciaArea;
    private final AreaConsultaPort areas;
    private final Clock reloj;

    @Autowired
    public SolicitarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            EmpleadoConsultaPort empleados,
            PertenenciaAreaPort pertenenciaArea,
            AreaConsultaPort areas) {
        this(prestamos, inventario, empleados, pertenenciaArea, areas, Clock.systemDefaultZone());
    }

    SolicitarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            EmpleadoConsultaPort empleados,
            PertenenciaAreaPort pertenenciaArea,
            AreaConsultaPort areas,
            Clock reloj) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
        this.inventario = Objects.requireNonNull(inventario, "inventario es obligatorio");
        this.empleados = Objects.requireNonNull(empleados, "empleados es obligatorio");
        this.pertenenciaArea = Objects.requireNonNull(pertenenciaArea, "pertenenciaArea es obligatorio");
        this.areas = Objects.requireNonNull(areas, "areas es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "reloj es obligatorio");
    }

    @Override
    public Prestamo solicitar(SolicitudPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");

        validarFechas(comando.fechaPrestamo(), comando.fechaDevolucionProyectada());
        validarEmpleadoActivo(comando.empleadoId());
        validarEmpleadoActivo(comando.autorizoId());
        validarSinPrestamosVencidos(comando.empleadoId());
        validarArea(comando.empleadoId(), comando.areaId());

        List<EquipoRef> equipos = comando.equipos().stream()
                .sorted(Comparator.comparing(
                        EquipoSolicitado::idEquipo, Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(equipo -> {
                    Long idEquipo = equipo.idEquipo();
                    EquipoRef referencia = inventario
                            .buscarEquipoDisponibleBloqueando(idEquipo)
                            .orElseThrow(() -> new PrestamoInvalidoException(
                                    "El equipo con id " + idEquipo + " no existe o no está disponible."));
                    if (prestamos.existeAsignacionAbiertaPorEquipo(idEquipo)) {
                        throw new PrestamoInvalidoException(
                                "El equipo con id " + idEquipo + " ya está asociado a un préstamo abierto.");
                    }
                    return referencia;
                })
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

    private void validarFechas(LocalDate fechaPrestamo, LocalDate fechaDevolucionProyectada) {
        LocalDate hoy = LocalDate.now(reloj);
        if (fechaPrestamo != null && !fechaPrestamo.equals(hoy)) {
            throw new PrestamoInvalidoException("La fecha del préstamo debe ser la de hoy (" + hoy + ").");
        }
        if (fechaDevolucionProyectada != null
                && fechaDevolucionProyectada.isAfter(hoy.plusDays(DIAS_PRESTAMO_MAXIMO))) {
            throw new PrestamoInvalidoException("El préstamo no puede durar más de " + DIAS_PRESTAMO_MAXIMO + " días.");
        }
    }

    /** Rechaza solicitudes si el empleado conserva algún préstamo entregado cuyo plazo ya venció. */
    private void validarSinPrestamosVencidos(Long idEmpleado) {
        if (idEmpleado == null || idEmpleado <= 0) {
            return;
        }

        if (!prestamos
                .buscarVencidosPorEmpleado(idEmpleado, LocalDate.now(reloj))
                .isEmpty()) {
            throw new PrestamoInvalidoException(
                    "El empleado " + idEmpleado + " tiene un préstamo vencido pendiente de devolución.");
        }
    }

    /** El adaptador de Personal rechaza a los empleados inactivos; si no existe, se lanza el error de no encontrado. */
    private void validarEmpleadoActivo(Long idEmpleado) {
        Integer id = idComoEntero(idEmpleado, "empleado");
        if (id != null) {
            empleados.buscarPorId(id).orElseThrow(() -> new EmpleadoNoEncontradoException(id));
        }
    }

    private void validarArea(Long idEmpleado, Long idArea) {
        Integer empleadoId = idComoEntero(idEmpleado, "empleado");
        Integer areaId = idComoEntero(idArea, "área");
        if (areaId != null) {
            areas.validarAreaExiste(areaId);
        }
        if (empleadoId != null && areaId != null && !pertenenciaArea.perteneceAArea(empleadoId, areaId)) {
            throw new EmpleadoNoPerteneceAreaException(empleadoId, areaId);
        }
    }

    private static Integer idComoEntero(Long id, String campo) {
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
