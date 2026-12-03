package mx.itson.potroalmacen.salidas.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudEntregaCommand;

/** Datos HTTP de una entrega para el área indicada en la ruta. */
public record EntregaMaterialAreaRequest(
        @NotNull Integer idSolicitante,
        @NotNull Integer idEntregador,
        @NotEmpty List<SolicitarEntregaRequest.@Valid MaterialSolicitadoRequest> materiales) {

    public SolicitudEntregaCommand toCommand(Integer idArea) {
        List<SolicitudEntregaCommand.MaterialSolicitado> lineas = materiales == null
                ? List.of()
                : materiales.stream()
                        .map(SolicitarEntregaRequest.MaterialSolicitadoRequest::toCommand)
                        .toList();
        return new SolicitudEntregaCommand(idSolicitante, idEntregador, idArea, lineas);
    }
}
