package mx.itson.potroalmacen.salidas.domain;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoEstadoInvalidoException;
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
    private LocalDate fechaDevolucionReal;
    private CondicionEquipo condicionDevolucion;
    private final String observaciones;
    /** Imagen de la firma del solicitante, tal como llega del front; {@code null} mientras no firma. */
    private byte[] firmaSolicitante;

    private final List<EquipoRef> equipos;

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
            byte[] firmaSolicitante,
            LocalDate fechaDevolucionReal,
            CondicionEquipo condicionDevolucion,
            List<EquipoRef> equipos) {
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
        this.firmaSolicitante = copiarFirma(firmaSolicitante);
        validarDatosDevolucion(fechaDevolucionReal, condicionDevolucion, fechaPrestamo);
        this.fechaDevolucionReal = fechaDevolucionReal;
        this.condicionDevolucion = condicionDevolucion;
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
            List<EquipoRef> equipos) {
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
                null,
                null,
                null,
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
            byte[] firmaSolicitante,
            LocalDate fechaDevolucionReal,
            CondicionEquipo condicionDevolucion,
            List<EquipoRef> equipos) {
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
                fechaDevolucionReal,
                condicionDevolucion,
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
                fechaDevolucionReal,
                condicionDevolucion,
                equipos);
    }

    public void validar() {
        requerirEstado(EstadoPrestamo.SOLICITADO, "Solo se puede validar un préstamo solicitado");
        estado = EstadoPrestamo.VALIDADO;
    }

    /**
     * Guarda la imagen de la firma del solicitante.
     *
     * @param firma bytes de la imagen de la firma; no puede venir vacía.
     */
    public void registrarFirmaSolicitante(byte[] firma) {
        if (estado == EstadoPrestamo.ENTREGADO || estado == EstadoPrestamo.DEVUELTO) {
            throw new PrestamoInvalidoException("No se puede registrar la firma después de entregar el préstamo");
        }
        if (firma == null || firma.length == 0) {
            throw new PrestamoInvalidoException("La firma del solicitante es obligatoria");
        }
        firmaSolicitante = firma.clone();
    }

    /** Solo un préstamo VALIDADO y con la firma del solicitante puede pasar a ENTREGADO. */
    public void entregar() {
        requerirEstado(EstadoPrestamo.VALIDADO, "Solo se puede entregar un préstamo validado");
        if (!tieneFirmaSolicitante()) {
            throw new PrestamoInvalidoException("No se puede entregar el préstamo sin la firma del solicitante");
        }
        estado = EstadoPrestamo.ENTREGADO;
    }

    public void registrarDevolucion(LocalDate fechaReal, CondicionEquipo condicion) {
        requerirEstado(EstadoPrestamo.ENTREGADO, "Solo se puede devolver un préstamo que ya fue entregado");
        if (fechaReal == null) {
            throw new PrestamoInvalidoException("La fecha real de devolución es obligatoria");
        }
        if (condicion == null) {
            throw new PrestamoInvalidoException("La condición de devolución es obligatoria");
        }
        if (fechaReal.isBefore(fechaPrestamo)) {
            throw new PrestamoInvalidoException("La fecha real de devolución no puede preceder al préstamo");
        }
        fechaDevolucionReal = fechaReal;
        condicionDevolucion = condicion;
        estado = EstadoPrestamo.DEVUELTO;
    }

    private void requerirEstado(EstadoPrestamo esperado, String mensaje) {
        if (estado != esperado) {
            throw new PrestamoEstadoInvalidoException(mensaje);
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

    private static void validarDatosDevolucion(
            LocalDate fechaReal, CondicionEquipo condicion, LocalDate fechaPrestamo) {
        if ((fechaReal == null) != (condicion == null)) {
            throw new PrestamoInvalidoException("La fecha real y la condición de devolución deben registrarse juntas");
        }
        if (fechaReal != null && fechaReal.isBefore(fechaPrestamo)) {
            throw new PrestamoInvalidoException("La fecha real de devolución no puede preceder al préstamo");
        }
    }

    private static List<EquipoRef> validarEquipos(List<EquipoRef> valores) {
        if (valores == null || valores.isEmpty()) {
            throw new PrestamoInvalidoException("El préstamo debe incluir al menos un equipo");
        }
        Set<Long> idsUnicos = new HashSet<>();
        for (EquipoRef equipo : valores) {
            if (equipo == null) {
                throw new PrestamoInvalidoException("El préstamo no puede incluir una referencia de equipo nula");
            }
            if (!idsUnicos.add(equipo.idEquipo())) {
                throw new PrestamoInvalidoException("No se puede incluir el mismo equipo más de una vez");
            }
        }
        return List.copyOf(valores);
    }

    /** Una firma vacía cuenta como sin firma; se copia para que nadie la cambie desde fuera. */
    private static byte[] copiarFirma(byte[] firma) {
        return firma == null || firma.length == 0 ? null : Arrays.copyOf(firma, firma.length);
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

    public LocalDate getFechaDevolucionReal() {
        return fechaDevolucionReal;
    }

    public CondicionEquipo getCondicionDevolucion() {
        return condicionDevolucion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public boolean tieneFirmaSolicitante() {
        return firmaSolicitante != null;
    }

    /** @return una copia de la imagen de la firma, o {@code null} si el solicitante no ha firmado. */
    public byte[] getFirmaSolicitante() {
        return copiarFirma(firmaSolicitante);
    }

    public List<EquipoRef> getEquipos() {
        return equipos;
    }
}
