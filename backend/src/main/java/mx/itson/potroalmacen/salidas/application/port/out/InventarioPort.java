package mx.itson.potroalmacen.salidas.application.port.out;

import java.util.Optional;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;

/**
 * Puerto de salida hacia el inventario.
 *
 * <p>El módulo Materiales es el dueño del inventario: el adaptador que lo implemente le pide registrar la salida, y
 * es Materiales quien verifica la existencia y la descuenta. También es dueño de los equipos, así que aquí se consulta
 * si un equipo se puede prestar.
 */
public interface InventarioPort {

    /**
     * Registra la salida de un material del inventario.
     *
     * <p>Si el material no existe o la cantidad supera su existencia, se propaga la excepción que lanza el módulo
     * Materiales; Salidas no la captura ni depende de su clase.
     *
     * @param codigoMaterial código del material.
     * @param cantidad unidades que salen; mayor a cero.
     * @return la referencia del material entregado (código, nombre y cantidad).
     */
    MaterialRef registrarSalida(String codigoMaterial, int cantidad);

    /**
     * Consulta si un equipo está disponible para prestarse.
     *
     * <p>Materiales decide la disponibilidad según el estado del equipo; Salidas no depende de su clase de dominio.
     *
     * @param idEquipo id del equipo.
     * @return la referencia del equipo (id, número de activo y nombre) si existe y está disponible; vacío si no existe
     *     o ya está prestado.
     */
    Optional<EquipoRef> buscarEquipoDisponible(Long idEquipo);

    /**
     * Busca un equipo disponible bloqueando su fila hasta que termine la transacción actual.
     *
     * <p>Debe utilizarse al solicitar un préstamo para que el bloqueo permanezca hasta guardar la asociación.
     *
     * @param idEquipo id del equipo.
     * @return la referencia del equipo si existe y está disponible; vacío si no existe o ya está prestado.
     */
    Optional<EquipoRef> buscarEquipoDisponibleBloqueando(Long idEquipo);

    /**
     * Marca como disponible un equipo que se devuelve.
     *
     * @param idEquipo id del equipo.
     */
    void marcarDisponible(Long idEquipo);

    /**
     * Marca como prestado un equipo que se entrega.
     *
     * <p>Si el equipo no existe o no puede pasar a prestado, se propaga la excepción que lanza el módulo Materiales.
     *
     * @param idEquipo id del equipo.
     */
    void marcarPrestado(Long idEquipo);
}
