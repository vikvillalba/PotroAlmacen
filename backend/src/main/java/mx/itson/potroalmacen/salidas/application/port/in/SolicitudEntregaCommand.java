package mx.itson.potroalmacen.salidas.application.port.in;

import java.util.List;

/**
 * Comando que modela la solicitud de entrega de un listado de materiales.
 *
 * <p>Lo recibe el caso de uso que genera la boleta de entrega. Solo transporta datos: las reglas de
 * negocio (solicitante y entregador distintos, al menos un material, etc.) las valida el dominio
 * ({@link mx.itson.potroalmacen.salidas.domain.Boleta}).
 *
 * @param idSolicitante id del empleado que solicita los materiales.
 * @param idEntregador id del empleado que entrega los materiales.
 * @param idArea id del área para la que se solicitan los materiales; el solicitante debe pertenecer a ella y cada
 *     material debe estar catalogado en ella.
 * @param materiales listado de materiales solicitados; nunca es {@code null}.
 */
public record SolicitudEntregaCommand(
        Integer idSolicitante, Integer idEntregador, Integer idArea, List<MaterialSolicitado> materiales) {

    public SolicitudEntregaCommand {
        materiales = List.copyOf(materiales);
    }

    /**
     * Una línea de la solicitud: el material y la cantidad a entregar.
     *
     * <p>No lleva la existencia: el módulo Materiales es el dueño del inventario y la verifica al registrar la
     * salida.
     *
     * @param codigoMaterial código del material en el catálogo del módulo Materiales.
     * @param cantidadAEntregar unidades que se van a entregar.
     */
    public record MaterialSolicitado(String codigoMaterial, Integer cantidadAEntregar) {

        public MaterialSolicitado {
            codigoMaterial = (codigoMaterial == null || codigoMaterial.isBlank()) ? null : codigoMaterial.trim();
        }
    }
}
