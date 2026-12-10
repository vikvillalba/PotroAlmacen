package mx.itson.potroalmacen.salidas.adapter.in.web;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoCommand;

/** Cuerpo HTTP de la entrega. La firma viaja en Base64. */
public record EntregarPrestamoRequest(
        @NotEmpty @Size(max = 1_000_000) byte[] firma) {

    public EntregarPrestamoCommand toCommand(String folio) {
        return new EntregarPrestamoCommand(folio, firma);
    }
}
