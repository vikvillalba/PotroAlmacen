package mx.itson.potroalmacen.materiales.domain;

import mx.itson.potroalmacen.materiales.domain.exceptions.EquipoInvalidoException;

/**
 * Equipo de Mantenimiento (herramienta, aspiradora, etc.) que se presta a un empleado.
 *
 * <p>Se identifica por su número de activo, que no cambia. Un equipo nuevo siempre nace {@link
 * EstadoEquipo#DISPONIBLE}. Es Java puro: no depende de Spring ni de JPA.
 */
public final class Equipo {

    public static final int NUMERO_ACTIVO_MAXIMO = 30;
    public static final int NOMBRE_MAXIMO = 500;

    private final Long id;
    private final String numeroActivo;
    private final String nombre;
    private final Categoria categoria;
    private final Campus campus;
    private final EstadoEquipo estado;

    private Equipo(
            Long id, String numeroActivo, String nombre, Categoria categoria, Campus campus, EstadoEquipo estado) {
        this.id = id;
        this.numeroActivo = requerirTexto(numeroActivo, "número de activo", NUMERO_ACTIVO_MAXIMO);
        this.nombre = requerirTexto(nombre, "nombre", NOMBRE_MAXIMO);
        this.categoria = requerir(categoria, "categoría");
        this.campus = requerir(campus, "campus");
        this.estado = requerir(estado, "estado");
    }

    /** Equipo nuevo: todavía sin id y disponible para prestar. */
    public static Equipo crear(String numeroActivo, String nombre, Categoria categoria, Campus campus) {
        return new Equipo(null, numeroActivo, nombre, categoria, campus, EstadoEquipo.DISPONIBLE);
    }

    /** Rearma un equipo ya guardado (lo usa el adaptador de persistencia). */
    public static Equipo reconstruir(
            Long id, String numeroActivo, String nombre, Categoria categoria, Campus campus, EstadoEquipo estado) {
        return new Equipo(requerir(id, "id"), numeroActivo, nombre, categoria, campus, estado);
    }

    /** Solo un equipo disponible se puede prestar. */
    public boolean estaDisponible() {
        return estado == EstadoEquipo.DISPONIBLE;
    }

    public Long getId() {
        return id;
    }

    public String getNumeroActivo() {
        return numeroActivo;
    }

    public String getNombre() {
        return nombre;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Campus getCampus() {
        return campus;
    }

    public EstadoEquipo getEstado() {
        return estado;
    }

    private static <T> T requerir(T valor, String campo) {
        if (valor == null) {
            throw new EquipoInvalidoException("El campo " + campo + " es obligatorio");
        }
        return valor;
    }

    private static String requerirTexto(String valor, String campo, int max) {
        if (valor == null || valor.isBlank()) {
            throw new EquipoInvalidoException("El campo " + campo + " es obligatorio");
        }
        String limpio = valor.trim();
        if (limpio.length() > max) {
            throw new EquipoInvalidoException("El campo " + campo + " no puede pasar de " + max + " caracteres");
        }
        return limpio;
    }

    public Equipo cambiarEstado(EstadoEquipo nuevoEstado) {
        requerir(nuevoEstado, "estado");
        if (nuevoEstado == estado) {
            throw new EquipoInvalidoException(
                    "El equipo " + numeroActivo + " ya está " + estado.getEtiqueta().toLowerCase());
        }
        return new Equipo(id, numeroActivo, nombre, categoria, campus, nuevoEstado);
    }
}
