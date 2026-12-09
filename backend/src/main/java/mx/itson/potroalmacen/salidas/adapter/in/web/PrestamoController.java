package mx.itson.potroalmacen.salidas.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.compartido.web.RespuestaError;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoInactivoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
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

/** API HTTP para solicitar, validar, entregar, consultar, listar y devolver préstamos de equipo. */
@RestController
@RequestMapping("/api/salidas/prestamos")
@Tag(name = "Préstamos", description = "Solicitudes, validaciones, entregas, consultas y devoluciones de préstamos")
class PrestamoController {

    private final SolicitarPrestamoUseCase solicitarPrestamo;
    private final ConsultarPrestamosUseCase consultarPrestamos;
    private final DevolverPrestamoUseCase devolverPrestamo;
    private final ValidarPrestamoUseCase validarPrestamo;
    private final EntregarPrestamoUseCase entregarPrestamo;

    PrestamoController(
            SolicitarPrestamoUseCase solicitarPrestamo,
            ConsultarPrestamosUseCase consultarPrestamos,
            DevolverPrestamoUseCase devolverPrestamo,
            ValidarPrestamoUseCase validarPrestamo,
            EntregarPrestamoUseCase entregarPrestamo) {
        this.solicitarPrestamo = Objects.requireNonNull(solicitarPrestamo);
        this.consultarPrestamos = Objects.requireNonNull(consultarPrestamos);
        this.devolverPrestamo = Objects.requireNonNull(devolverPrestamo);
        this.validarPrestamo = Objects.requireNonNull(validarPrestamo);
        this.entregarPrestamo = Objects.requireNonNull(entregarPrestamo);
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

    @PostMapping("/{folio}/validacion")
    @Operation(
            summary = "Valida una solicitud de préstamo",
            description = "Revisa empleado, área, préstamos vencidos y equipos. Solo un préstamo SOLICITADO pasa a "
                    + "VALIDADO.")
    PrestamoResponse validar(@PathVariable String folio) {
        return PrestamoResponse.fromDomain(validarPrestamo.validar(new ValidarPrestamoCommand(folio)));
    }

    @PostMapping("/{folio}/entrega")
    @Operation(
            summary = "Entrega un préstamo con la firma del solicitante",
            description = "Solo un préstamo VALIDADO se puede entregar; si está en otra etapa responde 409. "
                    + "La firma es obligatoria y va en Base64.")
    PrestamoResponse entregar(@PathVariable String folio, @Valid @RequestBody EntregarPrestamoRequest solicitud) {
        return PrestamoResponse.fromDomain(entregarPrestamo.entregar(solicitud.toCommand(folio)));
    }

    @PostMapping("/{folio}/devolucion")
    @Operation(
            summary = "Registra la devolución de un préstamo",
            description = "Solo un préstamo ENTREGADO se puede devolver; si está en otra etapa responde 409.")
    PrestamoResponse devolver(@PathVariable String folio, @Valid @RequestBody DevolverPrestamoRequest solicitud) {
        return PrestamoResponse.fromDomain(devolverPrestamo.devolver(solicitud.toCommand(folio)));
    }

    @ExceptionHandler(PrestamoEstadoInvalidoException.class)
    ResponseEntity<RespuestaError> manejarEstadoInvalido(PrestamoEstadoInvalidoException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(RespuestaError.de(PrestamoEstadoInvalidoException.CODIGO, ex.getMessage()));
    }

    @ExceptionHandler(EmpleadoInactivoException.class)
    ResponseEntity<RespuestaError> manejarEmpleadoInactivo(EmpleadoInactivoException ex) {
        return ResponseEntity.badRequest().body(RespuestaError.de(EmpleadoInactivoException.CODIGO, ex.getMessage()));
    }

    @ExceptionHandler(EmpleadoNoPerteneceAreaException.class)
    ResponseEntity<RespuestaError> manejarEmpleadoFueraDeArea(EmpleadoNoPerteneceAreaException ex) {
        return ResponseEntity.badRequest()
                .body(RespuestaError.de(EmpleadoNoPerteneceAreaException.CODIGO, ex.getMessage()));
    }
}
