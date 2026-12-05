package mx.itson.potroalmacen.salidas.adapter.in.web;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarPrestamoUseCase;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API HTTP para solicitar, consultar y listar préstamos de equipo. */
@RestController
@RequestMapping("/api/salidas/prestamos")
@Tag(name = "Préstamos", description = "Solicitudes y consultas de préstamos de equipo")
class PrestamoController {

    private final SolicitarPrestamoUseCase solicitarPrestamo;
    private final ConsultarPrestamosUseCase consultarPrestamos;

    PrestamoController(SolicitarPrestamoUseCase solicitarPrestamo, ConsultarPrestamosUseCase consultarPrestamos) {
        this.solicitarPrestamo = Objects.requireNonNull(solicitarPrestamo);
        this.consultarPrestamos = Objects.requireNonNull(consultarPrestamos);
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
    @Operation(summary = "Lista las solicitudes de préstamo registradas")
    List<PrestamoResponse> listar() {
        return consultarPrestamos.listar().stream()
                .map(PrestamoResponse::fromDomain)
                .toList();
    }
}
