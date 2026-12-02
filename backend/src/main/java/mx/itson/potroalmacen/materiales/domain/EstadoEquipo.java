package mx.itson.potroalmacen.materiales.domain;

/** Disponibilidad de un equipo para ser prestado. */
public enum EstadoEquipo {
    DISPONIBLE("Disponible"),
    PRESTADO("Prestado");

    private final String etiqueta;

    EstadoEquipo(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    /** Texto que se muestra en pantalla. */
    public String getEtiqueta() {
        return etiqueta;
    }
}
