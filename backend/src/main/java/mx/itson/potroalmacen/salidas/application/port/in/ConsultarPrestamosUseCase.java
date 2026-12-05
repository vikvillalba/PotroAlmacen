package mx.itson.potroalmacen.salidas.application.port.in;

import java.util.List;
import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de entrada para consultar solicitudes de préstamo. */
public interface ConsultarPrestamosUseCase {

    /** Lista los préstamos registrados, del más reciente al más antiguo. */
    List<Prestamo> listar();

    /** Busca un préstamo por su folio; si no existe, lanza {@code PrestamoNoEncontradoException}. */
    Prestamo obtenerPorFolio(String folio);
}
