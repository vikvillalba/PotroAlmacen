package mx.itson.potroalmacen.salidas.application.port.out;

import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Puerto de salida para guardar solicitudes de préstamo. */
public interface PrestamoRepositoryPort {

    /**
     * Persiste un préstamo y devuelve su representación con los datos generados por persistencia.
     *
     * @param prestamo agregado que se va a guardar.
     * @return el préstamo guardado.
     */
    Prestamo guardar(Prestamo prestamo);

    /**
     * Lista todas los prestamos registrados.
     */
    List<Prestamo> listarTodas();

    /**
     * Busca un prestamo por su identificador.
     */
    Optional<Prestamo> buscarPorId(Long id);
}
