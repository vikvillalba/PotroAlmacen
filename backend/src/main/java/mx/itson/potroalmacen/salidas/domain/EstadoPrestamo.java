package mx.itson.potroalmacen.salidas.domain;

/**
 * Etapa de un préstamo. Un préstamo "vencido" no es un estado: es un ENTREGADO cuya fecha proyectada de devolución
 * ya pasó.
 */
public enum EstadoPrestamo {
    SOLICITADO("Solicitado"),
    VALIDADO("Validado"),
    ENTREGADO("Entregado"),
    DEVUELTO("Devuelto");

    private final String etiqueta;

    EstadoPrestamo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Texto que se muestra en pantalla. */
    public String getEtiqueta() {
        return etiqueta;
    }
}
