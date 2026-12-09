package mx.itson.potroalmacen.salidas.application.service;

import java.time.Clock;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoEstadoPrestamoPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.application.port.out.PublicadorEventosPort;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import mx.itson.potroalmacen.salidas.eventos.PrestamoEntregado;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EntregarPrestamoService implements EntregarPrestamoUseCase {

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
    private final Clock reloj;

    @Autowired
    public EntregarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            PublicadorEventosPort publicadorEventos,
            EmpleadoEstadoPrestamoPort empleadoEstado) {
        this(prestamos, inventario, publicadorEventos, empleadoEstado, Clock.systemDefaultZone());
    }

    public EntregarPrestamoService(
            PrestamoRepositoryPort prestamos, InventarioPort inventario, PublicadorEventosPort publicadorEventos) {
        this(prestamos, inventario, publicadorEventos, NO_OP_ESTADO, Clock.systemDefaultZone());
    }

    EntregarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            PublicadorEventosPort publicadorEventos,
            Clock reloj) {
        this(prestamos, inventario, publicadorEventos, NO_OP_ESTADO, reloj);
    }

    EntregarPrestamoService(
            PrestamoRepositoryPort prestamos,
            InventarioPort inventario,
            PublicadorEventosPort publicadorEventos,
            EmpleadoEstadoPrestamoPort empleadoEstado,
            Clock reloj) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
        this.inventario = Objects.requireNonNull(inventario, "inventario es obligatorio");
        this.publicadorEventos = Objects.requireNonNull(publicadorEventos, "publicadorEventos es obligatorio");
        this.empleadoEstado = Objects.requireNonNull(empleadoEstado, "empleadoEstado es obligatorio");
        this.reloj = Objects.requireNonNull(reloj, "reloj es obligatorio");
    }

    @Override
    public Prestamo entregar(EntregarPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");
        if (comando.folio() == null || comando.folio().isBlank()) {
            throw new PrestamoInvalidoException("El folio del préstamo es obligatorio");
        }

        String folio = comando.folio().trim();
        Prestamo prestamo = prestamos.buscarPorFolio(folio).orElseThrow(() -> new PrestamoNoEncontradoException(folio));

        if (comando.firma() != null) {
            prestamo.registrarFirmaSolicitante(comando.firma());
        }
        prestamo.entregar();
        prestamo.getEquipos().forEach(equipo -> inventario.marcarPrestado(equipo.idEquipo()));

        Prestamo guardado = prestamos.guardar(prestamo);
        empleadoEstado.marcarEnPrestamo(guardado.getEmpleadoId());

        publicadorEventos.publicar(new PrestamoEntregado(
                guardado.getId(),
                guardado.getFolio(),
                guardado.getEmpleadoId(),
                guardado.getAutorizoId(),
                reloj.instant()));
        return guardado;
    }
}
