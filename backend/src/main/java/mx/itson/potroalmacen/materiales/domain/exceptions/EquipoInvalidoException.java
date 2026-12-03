package mx.itson.potroalmacen.materiales.domain.exceptions;

/**
 * Un dato del equipo no cumple las reglas del dominio.
 *
 * <p>Extiende {@link IllegalArgumentException} para que el manejador global responda 400 (VALIDACION).
 */
public class EquipoInvalidoException extends IllegalArgumentException {
    public EquipoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
