package mx.itson.potroalmacen.salidas.application.port.out;

/**
 * Puerto de salida hacia el módulo Áreas: valida materiales y áreas contra el catálogo de Áreas.
 *
 * <p>Salidas solo usa tipos propios y no depende de las clases de Áreas.
 */
public interface AreaConsultaPort {

    /**
     * Valida que un material esté permitido para un área y que la cantidad corresponda a lo asignado.
     *
     * @param idArea id del área que solicita el material.
     * @param codigoMaterial código del material solicitado.
     * @param cantidad unidades solicitadas; mayor a cero.
     */
    void validarMaterialPermitido(Integer idArea, String codigoMaterial, int cantidad);

    /**
     * Valida que el área exista en el módulo Áreas.
     *
     * <p>Los equipos de Mantenimiento no tienen relación con las áreas, por eso no se valida el equipo contra el
     * área: solo que el área del préstamo sea una área real.
     *
     * @param idArea id del área.
     * @throws RuntimeException {@code AreaNoEncontradaException} si el área no existe.
     */
    void validarAreaExiste(Integer idArea);
}
