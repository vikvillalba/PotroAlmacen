package mx.itson.potroalmacen.areas.application.port.out;

import java.util.List;

/**
 * Puerto de salida para consultar el catálogo del módulo Materiales.
 *
 * <p>Áreas solo guarda el código de cada material catalogado; el nombre (y la existencia del material) los conoce
 * Materiales.
 */
public interface CatalogoMaterialesPort {

    /**
     * Busca los materiales con los códigos indicados.
     *
     * @param codigos códigos de los materiales; si viene vacía, se devuelve una lista vacía.
     * @return cada material con su código canónico (como lo guarda Materiales) y su nombre, en el mismo orden.
     * @throws mx.itson.potroalmacen.compartido.excepcion.NoEncontradoException si alguno de los códigos no existe.
     */
    List<MaterialCatalogado> buscarPorCodigos(List<String> codigos);

    /**
     * Material del catálogo de Materiales.
     *
     * @param codigo código canónico del material.
     * @param nombre nombre del material.
     */
    record MaterialCatalogado(String codigo, String nombre) {}
}
