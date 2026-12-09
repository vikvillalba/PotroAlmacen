package mx.itson.potroalmacen.salidas.domain.exceptions;

/**
 * El préstamo no está en la etapa que pide la operación; por ejemplo, devolver uno que todavía no se entrega.
 *
 * <p>Es un {@link PrestamoInvalidoException}, pero la capa web lo responde con 409 (conflicto de estado) en lugar de
 * 400.
 */
public class PrestamoEstadoInvalidoException extends PrestamoInvalidoException {

    public static final String CODIGO = "PRESTAMO_ESTADO_INVALIDO";

    public PrestamoEstadoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
