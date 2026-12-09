package mx.itson.potroalmacen.salidas.application.port.out;

/** El almacenamiento de firmas falló (error de lectura o escritura, o referencia inválida). */
public class AlmacenamientoFirmaException extends RuntimeException {

    public AlmacenamientoFirmaException(String mensaje) {
        super(mensaje);
    }

    public AlmacenamientoFirmaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
