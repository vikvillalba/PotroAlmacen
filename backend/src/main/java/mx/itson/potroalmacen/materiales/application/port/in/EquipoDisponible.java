package mx.itson.potroalmacen.materiales.application.port.in;

/**
 * Equipo disponible para prestarse.
 *
 * <p>Se expone en lugar de {@link mx.itson.potroalmacen.materiales.domain.Equipo} para que otros módulos no dependan
 * del dominio de Materiales.
 *
 * @param idEquipo id del equipo.
 * @param numeroActivo número de activo del equipo.
 * @param nombre nombre del equipo.
 */
public record EquipoDisponible(Long idEquipo, String numeroActivo, String nombre) {}
