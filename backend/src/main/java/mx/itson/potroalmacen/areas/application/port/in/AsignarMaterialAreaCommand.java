package mx.itson.potroalmacen.areas.application.port.in;

/**
 * Datos para catalogar un material en un área.
 *
 * @param idArea id del área.
 * @param codigoMaterial código del material; debe existir en el módulo Materiales.
 * @param cantidad cantidad máxima del material que se puede entregar al área en una solicitud.
 */
public record AsignarMaterialAreaCommand(Integer idArea, String codigoMaterial, int cantidad) {}
