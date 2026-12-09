package mx.itson.potroalmacen.salidas.application.port.in;

/** Datos necesarios para identificar el préstamo que se validará. */
public record ValidarPrestamoCommand(String folio) {}
