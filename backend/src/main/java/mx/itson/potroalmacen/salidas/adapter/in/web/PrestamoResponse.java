package mx.itson.potroalmacen.salidas.adapter.in.web;

import java.time.LocalDate;
import java.util.List;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;

/** Representación HTTP de una solicitud de préstamo. */
public record PrestamoResponse(
        Long id,
        String folio,
        Long empleadoId,
        Long autorizoId,
        Long areaId,
        EstadoPrestamo estado,
        LocalDate fechaPrestamo,
        LocalDate fechaDevolucionProyectada,
        LocalDate fechaDevolucionReal,
        CondicionEquipo condicionDevolucion,
        String observaciones,
        byte[] firmaSolicitante,
        List<EquipoPrestamoResponse> equipos) {

    public record EquipoPrestamoResponse(Long idEquipo, String numeroActivo, String nombre) {

        static EquipoPrestamoResponse fromDomain(EquipoRef equipo) {
            return new EquipoPrestamoResponse(equipo.idEquipo(), equipo.numeroActivo(), equipo.nombre());
        }
    }

    public static PrestamoResponse fromDomain(Prestamo prestamo) {
        List<EquipoPrestamoResponse> equipos = prestamo.getEquipos().stream()
                .map(EquipoPrestamoResponse::fromDomain)
                .toList();

        return new PrestamoResponse(
                prestamo.getId(),
                prestamo.getFolio(),
                prestamo.getEmpleadoId(),
                prestamo.getAutorizoId(),
                prestamo.getAreaId(),
                prestamo.getEstado(),
                prestamo.getFechaPrestamo(),
                prestamo.getFechaDevolucionProyectada(),
                prestamo.getFechaDevolucionReal(),
                prestamo.getCondicionDevolucion(),
                prestamo.getObservaciones(),
                prestamo.getFirmaSolicitante(),
                equipos);
    }
}
