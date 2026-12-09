package mx.itson.potroalmacen.salidas.application.port.in;

import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;

/** Datos necesarios para registrar la devolución de un préstamo. */
public record DevolverPrestamoCommand(String folio, CondicionEquipo condicionDevolucion) {}
