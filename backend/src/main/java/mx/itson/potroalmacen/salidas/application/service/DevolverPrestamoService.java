package mx.itson.potroalmacen.salidas.application.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoEstadoPrestamoPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.application.port.out.PublicadorEventosPort;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import mx.itson.potroalmacen.salidas.eventos.PrestamoDevuelto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra la devolución del préstamo y libera los equipos asociados. */
@Service
@Transactional
public class DevolverPrestamoService implements DevolverPrestamoUseCase {

    private static final EmpleadoEstadoPrestamoPort NO_OP_ESTADO = new EmpleadoEstadoPrestamoPort() {
        @Override
        public void marcarEnPrestamo(Long idEmpleado) {}

        @Override
        public void liberarPrestamo(Long idEmpleado) {}
    };

    private final PrestamoRepositoryPort prestamos;
    private final InventarioPort inventario;
    private final PublicadorEventosPort publicadorEventos;
    private final EmpleadoEstadoPrestamoPort empleadoEstado;

    @Autowired
    public DevolverPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            PublicadorEventosPort publicadorEventos,
            EmpleadoEstadoPrestamoPort empleadoEstado) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
        this.inventario = Objects.requireNonNull(inventario, "inventario es obligatorio");
        this.publicadorEventos = Objects.requireNonNull(publicadorEventos, "publicadorEventos es obligatorio");
        this.empleadoEstado = Objects.requireNonNull(empleadoEstado, "empleadoEstado es obligatorio");
    }

    public DevolverPrestamoService(
            PrestamoRepositoryPort prestamos, InventarioPort inventario, PublicadorEventosPort publicadorEventos) {
        this(prestamos, inventario, publicadorEventos, NO_OP_ESTADO);
    }

    @Override
    public Prestamo devolver(DevolverPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");
        if (comando.folio() == null || comando.folio().isBlank()) {
            throw new PrestamoInvalidoException("El folio del préstamo es obligatorio");
        }

        String folio = comando.folio().trim();
        Prestamo prestamo = prestamos.buscarPorFolio(folio).orElseThrow(() -> new PrestamoNoEncontradoException(folio));

        prestamo.registrarDevolucion(LocalDate.now(), comando.condicionDevolucion());
        prestamo.getEquipos().forEach(equipo -> inventario.marcarDisponible(equipo.idEquipo()));

        Prestamo guardado = prestamos.guardar(prestamo);

        boolean sigueConPrestamosActivos =
                !prestamos.buscarActivosPorEmpleado(guardado.getEmpleadoId()).isEmpty();
        if (!sigueConPrestamosActivos) {
            empleadoEstado.liberarPrestamo(guardado.getEmpleadoId());
        }
        if (!sigueConPrestamosActivos) {
            empleadoEstado.liberarPrestamo(guardado.getEmpleadoId());
        }

        publicadorEventos.publicar(
                new PrestamoDevuelto(guardado.getId(), guardado.getFolio(), guardado.getEmpleadoId(), Instant.now()));
        return guardado;
    }
}
