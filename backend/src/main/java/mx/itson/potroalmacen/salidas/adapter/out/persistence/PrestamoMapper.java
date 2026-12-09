package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import org.springframework.stereotype.Component;

@Component
public class PrestamoMapper {

    /** Arma la entidad de un préstamo nuevo, con sus equipos. */
    public PrestamoEntity toEntity(Prestamo domain) {
        PrestamoEntity entity = new PrestamoEntity();
        entity.setFolio(domain.getFolio());
        entity.setEmpleadoId(domain.getEmpleadoId());
        entity.setAutorizoId(domain.getAutorizoId());
        entity.setAreaId(domain.getAreaId());
        entity.setFechaPrestamo(domain.getFechaPrestamo());
        entity.setFechaDevolucionProyectada(domain.getFechaDevolucionProyectada());
        entity.setObservaciones(domain.getObservaciones());
        actualizar(entity, domain);

        for (EquipoRef equipo : domain.getEquipos()) {
            entity.agregarEquipo(new PrestamoEquipoEntity(equipo.idEquipo(), equipo.numeroActivo(), equipo.nombre()));
        }
        return entity;
    }

    /**
     * Copia a una entidad ya guardada los datos mutables del préstamo. Se parte de la entidad cargada (y no de una
     * nueva) para conservar su versión y que funcione el bloqueo optimista.
     */
    public void actualizar(PrestamoEntity entity, Prestamo domain) {
        entity.setEstado(domain.getEstado());
        entity.setFirmaSolicitante(domain.getFirmaSolicitante());
        entity.setFechaDevolucionReal(domain.getFechaDevolucionReal());
        entity.setCondicionDevolucion(domain.getCondicionDevolucion());
    }

    public Prestamo toDomain(PrestamoEntity entity) {
        return Prestamo.reconstruir(
                entity.getId(),
                entity.getFolio(),
                entity.getEmpleadoId(),
                entity.getAutorizoId(),
                entity.getAreaId(),
                entity.getEstado(),
                entity.getFechaPrestamo(),
                entity.getFechaDevolucionProyectada(),
                entity.getObservaciones(),
                entity.getFirmaSolicitante(),
                entity.getFechaDevolucionReal(),
                entity.getCondicionDevolucion(),
                entity.getEquipos().stream()
                        .map(e -> new EquipoRef(e.getEquipoId(), e.getNumeroActivo(), e.getNombreEquipo()))
                        .toList());
    }
}
