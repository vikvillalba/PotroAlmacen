package mx.itson.potroalmacen.salidas.domain;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoInvalidoException;

/** Préstamo de uno o más equipos a un empleado para un área determinada. */
public final class Prestamo {

    public static final int FOLIO_MAXIMO = 20;
    public static final int OBSERVACIONES_MAXIMO = 500;

    private final Long id;
    private final String folio;
    private final Long empleadoId;
    private final Long autorizoId;
    private final Long areaId;
    private EstadoPrestamo estado;
    private final LocalDate fechaPrestamo;
    private final LocalDate fechaDevolucionProyectada;
    private final String observaciones;
    private boolean firmaSolicitante;
    private final List<Long> equipos;

    private Prestamo(
            Long id,
            String folio,
            Long empleadoId,
            Long autorizoId,
            Long areaId,
            EstadoPrestamo estado,
            LocalDate fechaPrestamo,
            LocalDate fechaDevolucionProyectada,
            String observaciones,
            boolean firmaSolicitante,
            List<Long> equipos) {
        this.id = id;
        this.folio = validarFolio(folio);
        this.empleadoId = validarId(empleadoId, "empleado");
        this.autorizoId = validarId(autorizoId, "quien autoriza");
        this.areaId = validarId(areaId, "área");
        this.estado = Objects.requireNonNull(estado, "El estado del préstamo es obligatorio");
        this.fechaPrestamo = Objects.requireNonNull(fechaPrestamo, "La fecha del préstamo es obligatoria");
        this.fechaDevolucionProyectada =
                Objects.requireNonNull(fechaDevolucionProyectada, "La fecha proyectada de devolución es obligatoria");
        if (fechaDevolucionProyectada.isBefore(fechaPrestamo)) {
            throw new PrestamoInvalidoException("La fecha proyectada de devolución no puede preceder al préstamo");
        }
        this.observaciones = validarObservaciones(observaciones);
        this.firmaSolicitante = firmaSolicitante;
        this.equipos = validarEquipos(equipos);
    }

    /** Crea un préstamo solicitado, sin ID persistido y con un folio generado por el dominio. */
    public static Prestamo crear(
            Long empleadoId,
            Long autorizoId,
            Long areaId,
            LocalDate fechaPrestamo,
            LocalDate fechaDevolucionProyectada,
            String observaciones,
            List<Long> equipos) {
        return new Prestamo(
                null,
                generarFolio(),
                empleadoId,
                autorizoId,
                areaId,
                EstadoPrestamo.SOLICITADO,
                fechaPrestamo,
                fechaDevolucionProyectada,
                observaciones,
                false,
                equipos);
    }

    /** Reconstruye el agregado con sus datos persistidos. */
    public static Prestamo reconstruir(
            Long id,
            String folio,
            Long empleadoId,
            Long autorizoId,
            Long areaId,
            EstadoPrestamo estado,
            LocalDate fechaPrestamo,
            LocalDate fechaDevolucionProyectada,
            String observaciones,
            boolean firmaSolicitante,
            List<Long> equipos) {
        if (id == null || id <= 0) {
            throw new PrestamoInvalidoException("El ID del préstamo persistido es obligatorio y debe ser positivo");
        }
        return new Prestamo(
                id,
                folio,
                empleadoId,
                autorizoId,
                areaId,
                estado,
                fechaPrestamo,
                fechaDevolucionProyectada,
                observaciones,
                firmaSolicitante,
                equipos);
    }

    /** Devuelve una copia del préstamo con el ID y folio asignados por persistencia. */
    public Prestamo conIdYFolio(Long nuevoId, String nuevoFolio) {
        return reconstruir(
                nuevoId,
                nuevoFolio,
                empleadoId,
                autorizoId,
                areaId,
                estado,
                fechaPrestamo,
                fechaDevolucionProyectada,
                observaciones,
                firmaSolicitante,
                equipos);
    }

    public void validar() {
        requerirEstado(EstadoPrestamo.SOLICITADO, "Solo se puede validar un préstamo solicitado");
        estado = EstadoPrestamo.VALIDADO;
    }

    public void registrarFirmaSolicitante() {
        if (estado == EstadoPrestamo.ENTREGADO || estado == EstadoPrestamo.DEVUELTO) {
            throw new PrestamoInvalidoException("No se puede registrar la firma después de entregar el préstamo");
        }
        firmaSolicitante = true;
    }

    public void entregar() {
        requerirEstado(EstadoPrestamo.VALIDADO, "Solo se puede entregar un préstamo validado");
        estado = EstadoPrestamo.ENTREGADO;
    }

    public void registrarDevolucion() {
        requerirEstado(EstadoPrestamo.ENTREGADO, "Solo se puede devolver un préstamo que ya fue entregado");
        estado = EstadoPrestamo.DEVUELTO;
    }

    private void requerirEstado(EstadoPrestamo esperado, String mensaje) {
        if (estado != esperado) {
            throw new PrestamoInvalidoException(mensaje);
        }
    }

    private static Long validarId(Long valor, String campo) {
        if (valor == null || valor <= 0) {
            throw new PrestamoInvalidoException("El ID de " + campo + " es obligatorio y debe ser positivo");
        }
        return valor;
    }

    private static String validarFolio(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new PrestamoInvalidoException("El folio del préstamo es obligatorio");
        }
        String limpio = valor.trim();
        if (limpio.length() > FOLIO_MAXIMO) {
            throw new PrestamoInvalidoException("El folio no puede exceder " + FOLIO_MAXIMO + " caracteres");
        }
        return limpio;
    }

    private static String validarObservaciones(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.length() > OBSERVACIONES_MAXIMO) {
            throw new PrestamoInvalidoException(
                    "Las observaciones no pueden exceder " + OBSERVACIONES_MAXIMO + " caracteres");
        }
        return limpio;
    }

    private static List<Long> validarEquipos(List<Long> valores) {
        if (valores == null || valores.isEmpty()) {
            throw new PrestamoInvalidoException("El préstamo debe incluir al menos un equipo");
        }
        List<Long> copia = new ArrayList<>(valores.size());
        Set<Long> idsUnicos = new HashSet<>();
        for (Long equipoId : valores) {
            if (equipoId == null || equipoId <= 0) {
                throw new PrestamoInvalidoException("Cada equipo debe tener un ID positivo");
            }
            if (!idsUnicos.add(equipoId)) {
                throw new PrestamoInvalidoException("No se puede incluir el mismo equipo más de una vez");
            }
            copia.add(equipoId);
        }
        return copia;
    }

    private static String generarFolio() {
        return "PRE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public Long getId() {
        return id;
    }

    public String getFolio() {
        return folio;
    }

    public Long getEmpleadoId() {
        return empleadoId;
    }

    public Long getAutorizoId() {
        return autorizoId;
    }

    public Long getAreaId() {
        return areaId;
    }

    public EstadoPrestamo getEstado() {
        return estado;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public LocalDate getFechaDevolucionProyectada() {
        return fechaDevolucionProyectada;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public boolean isFirmaSolicitante() {
        return firmaSolicitante;
    }

    public List<Long> getEquipos() {
        return Collections.unmodifiableList(equipos);
    }
}
