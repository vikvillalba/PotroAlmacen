package mx.itson.potroalmacen.salidas.application.port.in;

import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de entrada para entregar al empleado los equipos de un préstamo. */
public interface EntregarPrestamoUseCase {

    /**
     * Registra la entrega del préstamo identificado por el comando y lo deja en estado {@code ENTREGADO}.
     *
     * @param comando folio del préstamo que se entregará.
     * @return el préstamo actualizado.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException si el préstamo no está
     *     validado.
     */
    Prestamo entregar(EntregarPrestamoCommand comando);
}
