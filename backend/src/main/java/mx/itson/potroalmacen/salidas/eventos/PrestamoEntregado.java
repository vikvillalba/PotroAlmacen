package mx.itson.potroalmacen.salidas.eventos;

import java.time.Instant;
import java.util.Objects;
import mx.itson.potroalmacen.compartido.auditoria.AccionAuditoria;
import mx.itson.potroalmacen.compartido.auditoria.EventoAuditable;

/**
 * Se publica cuando se entregan al empleado los equipos de un préstamo.
 *
 * <p>Implementa {@link EventoAuditable}, así que Auditoría lo registra en la bitácora como una acción
 * {@link AccionAuditoria#ENTREGAR} de quien autorizó el préstamo, con el folio como referencia.
 *
 * @param prestamoId id del préstamo.
 * @param folio folio del préstamo (por ejemplo, {@code PRE-1A2B3C4D}).
 * @param idEmpleado id del empleado que recibe los equipos.
 * @param idAutorizo id del empleado que autorizó el préstamo; es el usuario que se audita.
 * @param ocurridoEn momento en que se entregó el préstamo.
 */
public record PrestamoEntregado(Long prestamoId, String folio, Long idEmpleado, Long idAutorizo, Instant ocurridoEn)
        implements EventoAuditable {

    public PrestamoEntregado {
        Objects.requireNonNull(prestamoId, "prestamoId es obligatorio");
        Objects.requireNonNull(folio, "folio es obligatorio");
        Objects.requireNonNull(idEmpleado, "idEmpleado es obligatorio");
        Objects.requireNonNull(idAutorizo, "idAutorizo es obligatorio");
        Objects.requireNonNull(ocurridoEn, "ocurridoEn es obligatorio");
    }

    @Override
    public Long usuarioId() {
        return idAutorizo;
    }

    /** El préstamo todavía no registra campus. */
    @Override
    public String campus() {
        return null;
    }

    @Override
    public AccionAuditoria accion() {
        return AccionAuditoria.ENTREGAR;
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
