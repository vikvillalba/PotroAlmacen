package mx.itson.potroalmacen.salidas.adapter.in.web;

import jakarta.validation.constraints.NotNull;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;

/** Cuerpo HTTP para registrar la condición del equipo al devolver un préstamo. */
public record DevolverPrestamoRequest(@NotNull CondicionEquipo condicionDevolucion) {

    public DevolverPrestamoCommand toCommand(String folio) {
        return new DevolverPrestamoCommand(folio, condicionDevolucion);
    }
}
