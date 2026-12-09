package mx.itson.potroalmacen.salidas.application.port.in;

/** Datos necesarios para entregar un préstamo: su folio y la firma del solicitante. */
public record EntregarPrestamoCommand(String folio, byte[] firma) {

    /** Compatibilidad con código y tests que solo pasan el folio. */
    public EntregarPrestamoCommand(String folio) {
        this(folio, null);
    }
}
