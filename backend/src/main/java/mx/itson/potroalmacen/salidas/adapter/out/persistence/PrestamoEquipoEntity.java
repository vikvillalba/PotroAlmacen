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
 * <p>El equipo es del módulo Materiales: solo se guarda su id, que en la base de datos es FK hacia {@code mat_equipo}.
 * No hay relación JPA hacia la entidad de Materiales; el nombre, el número de activo y la disponibilidad se consultan
 * a Materiales por su puerto.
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

    protected PrestamoEquipoEntity() {
        // Requerido por JPA.
    }

    public PrestamoEquipoEntity(Long equipoId) {
        this.equipoId = equipoId;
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
}