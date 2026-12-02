package mx.itson.potroalmacen.materiales.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import mx.itson.potroalmacen.materiales.domain.Campus;
import mx.itson.potroalmacen.materiales.domain.Categoria;
import mx.itson.potroalmacen.materiales.domain.EstadoEquipo;

/**
 * Tabla {@code mat_equipo}: equipo de Mantenimiento (herramienta, aspiradora, etc.) que se presta a un empleado.
 *
 * <p>Cada equipo se identifica por su número de activo. El préstamo es de otro módulo, así que aquí solo se guarda el
 * estado del equipo, sin relación hacia el préstamo. {@code version} da el bloqueo optimista para cambiar el estado.
 */
@Entity
@Table(name = "mat_equipo")
public class EquipoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_activo", nullable = false, unique = true, length = 30)
    private String numeroActivo;

    @Column(nullable = false, length = 500)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 120)
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 80)
    private Campus campus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EstadoEquipo estado = EstadoEquipo.DISPONIBLE;

    @Version
    private Long version;

    public EquipoEntity() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNumeroActivo() {
        return numeroActivo;
    }

    public void setNumeroActivo(String numeroActivo) {
        this.numeroActivo = numeroActivo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public Campus getCampus() {
        return campus;
    }

    public void setCampus(Campus campus) {
        this.campus = campus;
    }

    public EstadoEquipo getEstado() {
        return estado;
    }

    public void setEstado(EstadoEquipo estado) {
        this.estado = estado;
    }

    public Long getVersion() {
        return version;
    }
}
