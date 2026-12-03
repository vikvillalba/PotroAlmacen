package mx.itson.potroalmacen.areas.domain;

/**
 * Material catalogado para un área, con la cantidad máxima que se le puede entregar al área en una solicitud.
 *
 * <p>El material es del módulo Materiales: aquí solo se guarda su código. El nombre se consulta a Materiales cuando se
 * necesita mostrarlo.
 *
 * @param codigoMaterial código del material en el catálogo de Materiales.
 * @param cantidad cantidad máxima por solicitud; mayor a cero.
 */
public record MaterialRef(String codigoMaterial, int cantidad) {
    public MaterialRef {
        if (codigoMaterial == null || codigoMaterial.isBlank()) {
            throw new IllegalArgumentException("El código del material es obligatorio.");
        }
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad del material debe ser mayor a cero.");
        }
        codigoMaterial = codigoMaterial.trim();
    }

    /** Compara el código sin distinguir mayúsculas, igual que el catálogo de Materiales. */
    public boolean esDelMaterial(String codigo) {
        return codigo != null && codigoMaterial.equalsIgnoreCase(codigo.trim());
    }
}
