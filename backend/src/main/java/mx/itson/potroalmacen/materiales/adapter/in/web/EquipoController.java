package mx.itson.potroalmacen.materiales.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.materiales.application.port.in.ConsultarDisponibilidadEquipoUseCase;
import mx.itson.potroalmacen.materiales.domain.Campus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de equipos de Mantenimiento: consulta de los equipos que se pueden prestar.
 *
 * <p>Solo traduce HTTP al puerto de entrada; la lógica vive en el caso de uso. Los errores los responde
 * {@code GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/materiales/equipos")
@Tag(name = "Equipos", description = "Consulta de equipos de Mantenimiento disponibles para préstamo")
class EquipoController {

    private final ConsultarDisponibilidadEquipoUseCase consultarDisponibilidad;

    EquipoController(ConsultarDisponibilidadEquipoUseCase consultarDisponibilidad) {
        this.consultarDisponibilidad = Objects.requireNonNull(consultarDisponibilidad);
    }

    @GetMapping
    @Operation(
            summary = "Lista los equipos disponibles de un campus",
            description = "Devuelve solo equipos disponibles, ordenados por nombre. campus es obligatorio")
    List<EquipoResponse> listarDisponibles(@RequestParam Campus campus) {
        return consultarDisponibilidad.consultarDisponibles(campus).stream()
                .map(EquipoResponse::de)
                .toList();
    }
}
