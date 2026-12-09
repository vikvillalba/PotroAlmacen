package mx.itson.potroalmacen.salidas.application.port.in;

import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de entrada para registrar la devolución de un préstamo. */
public interface DevolverPrestamoUseCase {

    /**
     * Registra la devolución del préstamo identificado por el comando, usando la fecha del servidor.
     *
     * @param comando folio y condición en que regresó el equipo.
     * @return el préstamo actualizado.
     */
    Prestamo devolver(DevolverPrestamoCommand comando);
}
