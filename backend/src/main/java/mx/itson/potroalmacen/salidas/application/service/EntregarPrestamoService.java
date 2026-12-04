package mx.itson.potroalmacen.salidas.application.service;

import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registra la entrega del préstamo y marca como prestados sus equipos.
 *
 * <p>Todo ocurre en una transacción: si Materiales no puede marcar algún equipo, no se guarda nada.
 */
@Service
@Transactional
public class EntregarPrestamoService implements EntregarPrestamoUseCase {

    private final PrestamoRepositoryPort prestamos;
    private final InventarioPort inventario;

    public EntregarPrestamoService(PrestamoRepositoryPort prestamos, InventarioPort inventario) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
        this.inventario = Objects.requireNonNull(inventario, "inventario es obligatorio");
    }

    @Override
    public Prestamo entregar(EntregarPrestamoCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");
        if (comando.folio() == null || comando.folio().isBlank()) {
            throw new PrestamoInvalidoException("El folio del préstamo es obligatorio");
        }

        String folio = comando.folio().trim();
        Prestamo prestamo = prestamos.buscarPorFolio(folio).orElseThrow(() -> new PrestamoNoEncontradoException(folio));

        prestamo.entregar();
        prestamo.getEquipos().forEach(equipo -> inventario.marcarPrestado(equipo.idEquipo()));

        return prestamos.guardar(prestamo);
    }
}
