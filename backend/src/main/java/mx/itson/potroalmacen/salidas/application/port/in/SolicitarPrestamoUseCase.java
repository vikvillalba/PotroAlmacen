package mx.itson.potroalmacen.salidas.application.port.in;

import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de entrada para generar una solicitud de préstamo de equipos. */
public interface SolicitarPrestamoUseCase {

    /**
     * Genera la solicitud de préstamo en estado {@code SOLICITADO}.
     *
     * <p>La implementación crea el agregado, resuelve los equipos indicados y persiste la solicitud.
     *
     * @param comando datos del empleado, autorización, área, fechas, observaciones y equipos.
     * @return el préstamo generado.
     */
    Prestamo solicitar(SolicitudPrestamoCommand comando);
}
