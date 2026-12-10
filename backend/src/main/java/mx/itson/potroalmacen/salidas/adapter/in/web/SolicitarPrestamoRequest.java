package mx.itson.potroalmacen.salidas.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudPrestamoCommand.EquipoSolicitado;

/** Cuerpo HTTP para generar una solicitud de préstamo. */
public record SolicitarPrestamoRequest(
        @NotNull @Positive Long empleadoId,
        @NotNull @Positive Long autorizoId,
        @NotNull @Positive Long areaId,
        @NotNull LocalDate fechaPrestamo,
        @NotNull LocalDate fechaDevolucionProyectada,
        @Size(max = 500) String observaciones,
        @NotEmpty List<@Valid EquipoSolicitadoRequest> equipos) {

    public record EquipoSolicitadoRequest(@NotNull @Positive Long idEquipo) {

        EquipoSolicitado toCommand() {
            return new EquipoSolicitado(idEquipo);
        }
    }

    public SolicitudPrestamoCommand toCommand() {
        List<EquipoSolicitado> equiposSolicitados = equipos == null
                ? List.of()
                : equipos.stream().map(EquipoSolicitadoRequest::toCommand).toList();
        return new SolicitudPrestamoCommand(
                empleadoId,
                autorizoId,
                areaId,
                fechaPrestamo,
                fechaDevolucionProyectada,
                observaciones,
                equiposSolicitados);
    }
}
