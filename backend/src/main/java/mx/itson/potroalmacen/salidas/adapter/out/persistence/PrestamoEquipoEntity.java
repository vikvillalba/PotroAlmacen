package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla {@code pre_prestamo_equipo}: un equipo incluido en un préstamo.
 *
 * <p>El equipo es del módulo Materiales: se guarda su id (en la base de datos es FK hacia {@code mat_equipo}) y una
 * copia de su número de activo y nombre al momento del préstamo. No hay relación JPA hacia la entidad de Materiales;
 * la disponibilidad del equipo se consulta a Materiales por su puerto.
 */
@Entity
@Table(name = "pre_prestamo_equipo")
public class PrestamoEquipoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prestamo_id", nullable = false)
    private PrestamoEntity prestamo;

    @Column(name = "equipo_id", nullable = false)
    private Long equipoId;

    @Column(name = "numero_activo", nullable = false, length = 30)
    private String numeroActivo;

    @Column(name = "nombre_equipo", nullable = false, length = 500)
    private String nombreEquipo;

    protected PrestamoEquipoEntity() {
        // Requerido por JPA.
    }

    public PrestamoEquipoEntity(Long equipoId, String numeroActivo, String nombreEquipo) {
        this.equipoId = equipoId;
        this.numeroActivo = numeroActivo;
        this.nombreEquipo = nombreEquipo;
    }

    public Long getId() {
        return id;
    }

    public PrestamoEntity getPrestamo() {
        return prestamo;
    }

    void setPrestamo(PrestamoEntity prestamo) {
        this.prestamo = prestamo;
    }

    public Long getEquipoId() {
        return equipoId;
    }

    public void setEquipoId(Long equipoId) {
        this.equipoId = equipoId;
    }

    public String getNumeroActivo() {
        return numeroActivo;
    }

    public void setNumeroActivo(String numeroActivo) {
        this.numeroActivo = numeroActivo;
    }

    public String getNombreEquipo() {
        return nombreEquipo;
    }

    public void setNombreEquipo(String nombreEquipo) {
        this.nombreEquipo = nombreEquipo;
    }
}
