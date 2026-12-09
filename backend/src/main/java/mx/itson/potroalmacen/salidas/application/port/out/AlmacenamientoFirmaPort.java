package mx.itson.potroalmacen.salidas.application.port.out;

import java.util.Optional;

/**
 * Puerto de salida para guardar y recuperar los documentos firmados: la imagen de la firma del solicitante de un
 * préstamo. El dominio no sabe dónde ni cómo se guarda; solo recibe de vuelta una referencia opaca.
 */
public interface AlmacenamientoFirmaPort {

    /**
     * Guarda la imagen de la firma de un préstamo. Si el préstamo ya tenía una firma guardada, la reemplaza.
     *
     * @param folio folio del préstamo al que pertenece la firma.
     * @param imagen bytes de la imagen de la firma (PNG); no puede venir vacía.
     * @return referencia con la que se recupera después con {@link #cargar(String)}; es opaca para quien la usa.
     * @throws mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException si el folio o la imagen no
     *     son válidos.
     * @throws AlmacenamientoFirmaException si el almacenamiento falla.
     */
    String guardar(String folio, byte[] imagen);

    /**
     * Recupera una firma guardada.
     *
     * @param referencia la que devolvió {@link #guardar(String, byte[])}.
     * @return los bytes de la imagen, o vacío si la referencia es nula o ya no existe.
     * @throws AlmacenamientoFirmaException si la referencia no es válida o el almacenamiento falla.
     */
    Optional<byte[]> cargar(String referencia);
}
