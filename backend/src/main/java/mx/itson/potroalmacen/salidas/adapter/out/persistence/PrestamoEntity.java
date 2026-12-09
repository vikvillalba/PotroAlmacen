package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;

/**
 * Tabla {@code pre_prestamo}: encabezado del préstamo de uno o más equipos a un empleado, para un área.
 *
 * <p>El empleado que solicita, el que autoriza (Personal) y el área (Áreas) son de otros módulos: aquí solo se guarda
 * su id, que en la base de datos es FK hacia {@code per_empleado} y {@code are_area}. No hay relación JPA entre
 * módulos para no acoplarlos; sus nombres se consultan por los puertos de cada módulo. Los equipos van en {@link
 * PrestamoEquipoEntity}, que es del mismo módulo y se relaciona directamente. {@code version} da el bloqueo
 * optimista al cambiar de estado.
 */
@Entity
@Table(name = "pre_prestamo")
public class PrestamoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String folio;

    @Column(name = "empleado_id", nullable = false)
    private Long empleadoId;

    @Column(name = "autorizo_id", nullable = false)
    private Long autorizoId;

    @Column(name = "area_id", nullable = false)
    private Long areaId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoPrestamo estado;

    @Column(name = "fecha_prestamo", nullable = false)
    private LocalDate fechaPrestamo;

    @Column(name = "fecha_devolucion_proyectada", nullable = false)
    private LocalDate fechaDevolucionProyectada;

    /** Día en que realmente se devolvió el equipo; {@code null} mientras el préstamo no se devuelve. */
    @Column(name = "fecha_devolucion_real")
    private LocalDate fechaDevolucionReal;

    /** Condición en que regresó el equipo; {@code null} mientras el préstamo no se devuelve. */
    @Enumerated(EnumType.STRING)
    @Column(name = "condicion_devolucion", length = 10)
    private CondicionEquipo condicionDevolucion;

    @Column(length = 500)
    private String observaciones;

    /** Imagen de la firma del solicitante; {@code null} mientras no firma. */
    @Lob
    @Column(name = "firma_solicitante", columnDefinition = "LONGBLOB")
    private byte[] firmaSolicitante;

    @OneToMany(mappedBy = "prestamo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PrestamoEquipoEntity> equipos = new ArrayList<>();

    @Version
    private Long version;

    public PrestamoEntity() {}

    /** Agrega un equipo y mantiene los dos lados de la relación sincronizados. */
    public void agregarEquipo(PrestamoEquipoEntity equipo) {
        equipo.setPrestamo(this);
        equipos.add(equipo);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFolio() {
        return folio;
    }

    public void setFolio(String folio) {
        this.folio = folio;
    }

    public Long getEmpleadoId() {
        return empleadoId;
    }

    public void setEmpleadoId(Long empleadoId) {
        this.empleadoId = empleadoId;
    }

    public Long getAutorizoId() {
        return autorizoId;
    }

    public void setAutorizoId(Long autorizoId) {
        this.autorizoId = autorizoId;
    }

    public Long getAreaId() {
        return areaId;
    }

    public void setAreaId(Long areaId) {
        this.areaId = areaId;
    }

    public EstadoPrestamo getEstado() {
        return estado;
    }

    public void setEstado(EstadoPrestamo estado) {
        this.estado = estado;
    }

    public LocalDate getFechaPrestamo() {
        return fechaPrestamo;
    }

    public void setFechaPrestamo(LocalDate fechaPrestamo) {
        this.fechaPrestamo = fechaPrestamo;
    }

    public LocalDate getFechaDevolucionProyectada() {
        return fechaDevolucionProyectada;
    }

    public void setFechaDevolucionProyectada(LocalDate fechaDevolucionProyectada) {
        this.fechaDevolucionProyectada = fechaDevolucionProyectada;
    }

    public LocalDate getFechaDevolucionReal() {
        return fechaDevolucionReal;
    }

    public void setFechaDevolucionReal(LocalDate fechaDevolucionReal) {
        this.fechaDevolucionReal = fechaDevolucionReal;
    }

    public CondicionEquipo getCondicionDevolucion() {
        return condicionDevolucion;
    }

    public void setCondicionDevolucion(CondicionEquipo condicionDevolucion) {
        this.condicionDevolucion = condicionDevolucion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public byte[] getFirmaSolicitante() {
        return firmaSolicitante;
    }

    public void setFirmaSolicitante(byte[] firmaSolicitante) {
        this.firmaSolicitante = firmaSolicitante;
    }

    public List<PrestamoEquipoEntity> getEquipos() {
        return equipos;
    }

    public Long getVersion() {
        return version;
    }
}
