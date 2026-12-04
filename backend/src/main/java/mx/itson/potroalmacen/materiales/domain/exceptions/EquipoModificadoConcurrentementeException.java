package mx.itson.potroalmacen.materiales.domain.exceptions;

import mx.itson.potroalmacen.compartido.excepcion.DuplicadoException;

public class EquipoModificadoConcurrentementeException extends DuplicadoException {

    public static final String CODIGO = "EQUIPO_MODIFICADO";

    private final Long id;

    public EquipoModificadoConcurrentementeException(Long id) {
        super(CODIGO, "El equipo " + id + " fue modificado por otro proceso. Intenta de nuevo.");
        this.id = id;
    }

    public Long getId() {
        return id;
    }
}
