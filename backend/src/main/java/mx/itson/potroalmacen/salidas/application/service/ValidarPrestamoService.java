package mx.itson.potroalmacen.salidas.application.service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.AreaConsultaPort;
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
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Valida una solicitud de préstamo y la deja en estado {@code VALIDADO}.
 *
 * <p>Vuelve a revisar todo lo que pudo cambiar desde que se solicitó: que el solicitante y quien autoriza existan y
 * estén activos, que el área exista, que el solicitante siga en ella, que no tenga préstamos vencidos y que cada
 * equipo siga disponible. Si algo falla, el préstamo no cambia.
 */
@Service
@Transactional
public class ValidarPrestamoService implements ValidarPrestamoUseCase {

    private final PrestamoRepositoryPort prestamos;
    private final InventarioPort inventario;
    private final EmpleadoConsultaPort empleados;
    private final PertenenciaAreaPort pertenenciaArea;
    private final AreaConsultaPort areas;
    private final Clock reloj;

    @Autowired
    public ValidarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            EmpleadoConsultaPort empleados,
            PertenenciaAreaPort pertenenciaArea,
            AreaConsultaPort areas) {
        this(prestamos, inventario, empleados, pertenenciaArea, areas, Clock.systemDefaultZone());
    }

    ValidarPrestamoService(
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
    public Prestamo validar(ValidarPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");
        if (comando.folio() == null || comando.folio().isBlank()) {
            throw new PrestamoInvalidoException("El folio del préstamo es obligatorio");
        }

        String folio = comando.folio().trim();
        Prestamo prestamo = prestamos.buscarPorFolio(folio).orElseThrow(() -> new PrestamoNoEncontradoException(folio));

        if (prestamo.getEstado() != EstadoPrestamo.SOLICITADO) {
            throw new PrestamoInvalidoException("Solo se puede validar un préstamo solicitado");
        }

        Integer idEmpleado = comoEntero(prestamo.getEmpleadoId(), "empleado");
        Integer idAutorizo = comoEntero(prestamo.getAutorizoId(), "quien autoriza");
        Integer idArea = comoEntero(prestamo.getAreaId(), "área");

        validarEmpleado(idEmpleado);
        validarEmpleado(idAutorizo);
        areas.validarAreaExiste(idArea);
        if (!pertenenciaArea.perteneceAArea(idEmpleado, idArea)) {
            throw new EmpleadoNoPerteneceAreaException(idEmpleado, idArea);
        }
        validarSinPrestamosVencidos(prestamo);
        prestamo.getEquipos().forEach(this::validarEquipoDisponible);

        prestamo.validar();
        return prestamos.guardar(prestamo);
    }

    private void validarEmpleado(Integer idEmpleado) {
        empleados.buscarPorId(idEmpleado).orElseThrow(() -> new EmpleadoNoEncontradoException(idEmpleado));
    }

    private void validarSinPrestamosVencidos(Prestamo prestamo) {
        LocalDate hoy = LocalDate.now(reloj);
        if (!prestamos.buscarVencidosPorEmpleado(prestamo.getEmpleadoId(), hoy).isEmpty()) {
            throw new PrestamoInvalidoException(
                    "El empleado " + prestamo.getEmpleadoId() + " tiene un préstamo vencido pendiente de devolución.");
        }
    }

    private void validarEquipoDisponible(EquipoRef equipo) {
        if (inventario.buscarEquipoDisponible(equipo.idEquipo()).isEmpty()) {
            throw new PrestamoInvalidoException(
                    "El equipo " + equipo.numeroActivo() + " no existe o ya no está disponible.");
        }
    }

    private static Integer comoEntero(Long id, String campo) {
        try {
            return Math.toIntExact(id);
        } catch (ArithmeticException ex) {
            throw new PrestamoInvalidoException("El ID de " + campo + " excede el rango permitido.");
        }
    }
}
