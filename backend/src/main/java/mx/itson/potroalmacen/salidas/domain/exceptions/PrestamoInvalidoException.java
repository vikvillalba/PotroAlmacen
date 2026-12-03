package mx.itson.potroalmacen.salidas.domain.exceptions;

/**
 * Un préstamo incumple una regla de negocio del dominio.
 *
 * <p>Extiende {@link IllegalArgumentException} para que el manejador global responda 400 (VALIDACION).
 */
public class PrestamoInvalidoException extends IllegalArgumentException {

    public static final String CODIGO = "PRESTAMO_INVALIDO";

    /**
     * @param mensaje descripción de la regla de préstamo que no se cumplió.
     */
    public PrestamoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
