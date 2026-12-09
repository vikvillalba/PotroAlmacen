package mx.itson.potroalmacen.salidas.adapter.in.web;

import jakarta.validation.constraints.NotEmpty;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoCommand;

/** Cuerpo HTTP de la entrega. La firma viaja en Base64. */
public record EntregarPrestamoRequest(@NotEmpty byte[] firma) {

    public EntregarPrestamoCommand toCommand(String folio) {
        return new EntregarPrestamoCommand(folio, firma);
    }
}
