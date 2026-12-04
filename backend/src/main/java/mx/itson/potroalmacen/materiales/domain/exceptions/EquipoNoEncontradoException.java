package mx.itson.potroalmacen.materiales.domain.exceptions;

import mx.itson.potroalmacen.compartido.excepcion.NoEncontradoException;

/** No existe un equipo con el id solicitado. Se responde con 404. */
public class EquipoNoEncontradoException extends NoEncontradoException {

    public static final String CODIGO = "EQUIPO_NO_ENCONTRADO";

    private final Long id;

    public EquipoNoEncontradoException(Long id) {
        super(CODIGO, "No existe un equipo con el id " + id);
        this.id = id;
    }

    public Long getId() {
        return id;
    }
}
