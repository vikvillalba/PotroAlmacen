package mx.itson.potroalmacen.salidas.application.service;

import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa el caso de uso de generación de solicitudes de préstamo. */
@Service
@Transactional
public class SolicitarPrestamoService implements SolicitarPrestamoUseCase {

    private final PrestamoRepositoryPort prestamos;

    public SolicitarPrestamoService(PrestamoRepositoryPort prestamos) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
    }

    @Override
    public Prestamo solicitar(SolicitudPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");

        var equipos = comando.equipos().stream()
                .map(equipo -> new EquipoRef(equipo.idEquipo(), equipo.numeroActivo(), equipo.nombre()))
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
}
