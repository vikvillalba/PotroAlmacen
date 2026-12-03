package mx.itson.potroalmacen.salidas.domain;

/** Referencia a un equipo del módulo Materiales, sin depender de su entidad de dominio. */
public record EquipoRef(Long idEquipo, String numeroActivo, String nombre) {

    public EquipoRef {
        if (idEquipo == null || idEquipo <= 0) {
            throw new IllegalArgumentException("El ID del equipo debe ser positivo.");
        }
        if (numeroActivo == null || numeroActivo.isBlank()) {
            throw new IllegalArgumentException("El número de activo del equipo es obligatorio.");
        }
        numeroActivo = numeroActivo.trim();
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre del equipo es obligatorio.");
        }
        nombre = nombre.trim();
    }
}
