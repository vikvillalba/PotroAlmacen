package mx.itson.potroalmacen.salidas.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.compartido.web.RespuestaError;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoEstadoInvalidoException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API HTTP para solicitar, consultar y listar préstamos de equipo. */
@RestController
@RequestMapping("/api/salidas/prestamos")
@Tag(name = "Préstamos", description = "Solicitudes, consultas y devoluciones de préstamos de equipo")
class PrestamoController {

    private final SolicitarPrestamoUseCase solicitarPrestamo;
    private final ConsultarPrestamosUseCase consultarPrestamos;
    private final DevolverPrestamoUseCase devolverPrestamo;

    PrestamoController(
            SolicitarPrestamoUseCase solicitarPrestamo,
            ConsultarPrestamosUseCase consultarPrestamos,
            DevolverPrestamoUseCase devolverPrestamo) {
        this.solicitarPrestamo = Objects.requireNonNull(solicitarPrestamo);
        this.consultarPrestamos = Objects.requireNonNull(consultarPrestamos);
        this.devolverPrestamo = Objects.requireNonNull(devolverPrestamo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Genera una solicitud de préstamo de equipos")
    PrestamoResponse solicitar(@Valid @RequestBody SolicitarPrestamoRequest solicitud) {
        return PrestamoResponse.fromDomain(solicitarPrestamo.solicitar(solicitud.toCommand()));
    }

    @GetMapping("/{folio}")
    @Operation(summary = "Obtiene una solicitud de préstamo por su folio")
    PrestamoResponse obtenerPorFolio(@PathVariable String folio) {
        return PrestamoResponse.fromDomain(consultarPrestamos.obtenerPorFolio(folio));
    }

    @GetMapping
    @Operation(
            summary = "Lista los préstamos registrados",
            description = "Del más reciente al más antiguo. Se puede filtrar por empleado solicitante y por estado; "
                    + "los préstamos activos son los ENTREGADO, y los vencidos son los ENTREGADO cuya fecha proyectada "
                    + "de devolución ya pasó.")
    List<PrestamoResponse> listar(
            @RequestParam(required = false) Long empleadoId, @RequestParam(required = false) EstadoPrestamo estado) {
        return consultarPrestamos.listar().stream()
                .filter(prestamo -> empleadoId == null || empleadoId.equals(prestamo.getEmpleadoId()))
                .filter(prestamo -> estado == null || prestamo.getEstado() == estado)
                .map(PrestamoResponse::fromDomain)
                .toList();
    }

    @PostMapping("/{folio}/devolucion")
    @Operation(
            summary = "Registra la devolución de un préstamo",
            description = "Solo un préstamo ENTREGADO se puede devolver; si está en otra etapa responde 409.")
    PrestamoResponse devolver(@PathVariable String folio) {
        return PrestamoResponse.fromDomain(devolverPrestamo.devolver(new DevolverPrestamoCommand(folio)));
    }
    
    @ExceptionHandler(PrestamoEstadoInvalidoException.class)
    ResponseEntity<RespuestaError> manejarEstadoInvalido(PrestamoEstadoInvalidoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(RespuestaError.de(PrestamoEstadoInvalidoException.CODIGO, ex.getMessage()));
    }
}