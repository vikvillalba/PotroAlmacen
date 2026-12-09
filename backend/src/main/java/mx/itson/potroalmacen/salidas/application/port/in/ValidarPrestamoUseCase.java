package mx.itson.potroalmacen.salidas.application.port.in;

import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de entrada para validar una solicitud de préstamo antes de entregar los equipos. */
public interface ValidarPrestamoUseCase {

    /**
     * Revisa que el préstamo se pueda autorizar y lo deja en estado {@code VALIDADO}.
     *
     * @param comando folio del préstamo que se validará.
     * @return el préstamo actualizado.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException si no existe un préstamo
     *     con ese folio.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException si el solicitante o quien
     *     autoriza no existe.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoInactivoException si el solicitante o quien
     *     autoriza está inactivo.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException si el solicitante no
     *     pertenece al área del préstamo.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException si falta el folio, el préstamo
     *     no está solicitado, el solicitante tiene un préstamo vencido o algún equipo ya no está disponible.
     */
    Prestamo validar(ValidarPrestamoCommand comando);
}
