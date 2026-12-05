package mx.itson.potroalmacen.salidas.application.service;

import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.PrestamoRepositoryPort;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa la consulta de solicitudes de préstamo. */
@Service
@Transactional(readOnly = true)
public class ConsultarPrestamosService implements ConsultarPrestamosUseCase {

    private final PrestamoRepositoryPort prestamos;

    public ConsultarPrestamosService(PrestamoRepositoryPort prestamos) {
        this.prestamos = Objects.requireNonNull(prestamos, "prestamos es obligatorio");
    }

    @Override
    public List<Prestamo> listar() {
        return prestamos.listarTodos();
    }

    @Override
    public Prestamo obtenerPorFolio(String folio) {
        return prestamos.buscarPorFolio(folio).orElseThrow(() -> new PrestamoNoEncontradoException(folio));
    }
}
