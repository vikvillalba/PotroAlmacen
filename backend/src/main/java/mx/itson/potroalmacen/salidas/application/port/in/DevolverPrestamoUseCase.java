package mx.itson.potroalmacen.salidas.application.port.in;

import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de entrada para registrar la devolución de un préstamo. */
public interface DevolverPrestamoUseCase {

    /**
     * Registra la devolución del préstamo identificado por el comando.
     *
     * @param comando folio del préstamo que se devolverá.
     * @return el préstamo actualizado.
     */
    Prestamo devolver(DevolverPrestamoCommand comando);
}
