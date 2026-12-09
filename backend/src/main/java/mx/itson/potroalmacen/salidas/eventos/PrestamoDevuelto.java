package mx.itson.potroalmacen.salidas.eventos;

import java.time.Instant;
import java.util.Objects;
import mx.itson.potroalmacen.compartido.auditoria.AccionAuditoria;
import mx.itson.potroalmacen.compartido.auditoria.EventoAuditable;

/** Se publica cuando se completa la devolución de un préstamo. */
public record PrestamoDevuelto(Long prestamoId, String folio, Long empleadoId, Instant ocurridoEn)
        implements EventoAuditable {

    public PrestamoDevuelto {
        Objects.requireNonNull(prestamoId, "prestamoId es obligatorio");
        Objects.requireNonNull(folio, "folio es obligatorio");
        Objects.requireNonNull(empleadoId, "empleadoId es obligatorio");
        Objects.requireNonNull(ocurridoEn, "ocurridoEn es obligatorio");
    }

    @Override
    public Long usuarioId() {
        return empleadoId;
    }

    @Override
    public String campus() {
        return null;
    }

    @Override
    public AccionAuditoria accion() {
        return AccionAuditoria.DEVOLVER;
    }

    @Override
    public String modulo() {
        return "salidas";
    }

    @Override
    public String entidad() {
        return "Prestamo";
    }

    @Override
    public String referencia() {
        return folio;
    }
}
