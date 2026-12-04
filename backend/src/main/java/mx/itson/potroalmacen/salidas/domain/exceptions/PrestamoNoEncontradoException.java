package mx.itson.potroalmacen.salidas.domain.exceptions;

import mx.itson.potroalmacen.compartido.excepcion.NoEncontradoException;

/** No existe un préstamo con el folio solicitado. Se responde con 404. */
public class PrestamoNoEncontradoException extends NoEncontradoException {

    public static final String CODIGO = "PRESTAMO_NO_ENCONTRADO";

    public PrestamoNoEncontradoException(String folio) {
        super(CODIGO, "No existe el préstamo con el folio " + folio);
    }
}
