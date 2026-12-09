package mx.itson.potroalmacen.salidas.adapter.out.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDate;
import java.util.List;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import org.junit.jupiter.api.Test;

class PrestamoMapperTest {

    private static final LocalDate FECHA_PRESTAMO = LocalDate.of(2026, 12, 7);
    private static final LocalDate FECHA_DEVOLUCION_REAL = FECHA_PRESTAMO.plusDays(2);
    private static final EquipoRef EQUIPO = new EquipoRef(10L, "ACT-010", "Taladro");

    private final PrestamoMapper mapper = new PrestamoMapper();

    @Test
    void idaYVueltaConservaFechaYCondicionDeDevolucion() {
        Prestamo devolucion = prestamoDevuelto();

        PrestamoEntity entidad = mapper.toEntity(devolucion);
        entidad.setId(1L);

        assertEquals(FECHA_DEVOLUCION_REAL, entidad.getFechaDevolucionReal());
        assertEquals(CondicionEquipo.DANADO, entidad.getCondicionDevolucion());

        Prestamo reconstruido = mapper.toDomain(entidad);

        assertEquals(EstadoPrestamo.DEVUELTO, reconstruido.getEstado());
        assertEquals(FECHA_DEVOLUCION_REAL, reconstruido.getFechaDevolucionReal());
        assertEquals(CondicionEquipo.DANADO, reconstruido.getCondicionDevolucion());
    }

    @Test
    void actualizarCopiaFechaYCondicionDeDevolucion() {
        PrestamoEntity entidad = entidadHistorica();

        mapper.actualizar(entidad, prestamoDevuelto());

        assertEquals(FECHA_DEVOLUCION_REAL, entidad.getFechaDevolucionReal());
        assertEquals(CondicionEquipo.DANADO, entidad.getCondicionDevolucion());
    }

    @Test
    void reconstruyePrestamoHistoricoConDatosDeDevolucionNulos() {
        Prestamo reconstruido = mapper.toDomain(entidadHistorica());

        assertEquals(EstadoPrestamo.DEVUELTO, reconstruido.getEstado());
        assertNull(reconstruido.getFechaDevolucionReal());
        assertNull(reconstruido.getCondicionDevolucion());
    }

    private static Prestamo prestamoDevuelto() {
        Prestamo prestamo =
                Prestamo.crear(1L, 2L, 3L, FECHA_PRESTAMO, FECHA_PRESTAMO.plusDays(7), null, List.of(EQUIPO));
        prestamo.validar();
        prestamo.registrarFirmaSolicitante(new byte[] {1});
        prestamo.entregar();
        prestamo.registrarDevolucion(FECHA_DEVOLUCION_REAL, CondicionEquipo.DANADO);
        return prestamo;
    }

    private static PrestamoEntity entidadHistorica() {
        PrestamoEntity entidad = new PrestamoEntity();
        entidad.setId(1L);
        entidad.setFolio("PRE-HIST-1");
        entidad.setEmpleadoId(1L);
        entidad.setAutorizoId(2L);
        entidad.setAreaId(3L);
        entidad.setEstado(EstadoPrestamo.DEVUELTO);
        entidad.setFechaPrestamo(FECHA_PRESTAMO);
        entidad.setFechaDevolucionProyectada(FECHA_PRESTAMO.plusDays(7));
        entidad.setFechaDevolucionReal(null);
        entidad.setCondicionDevolucion(null);
        entidad.agregarEquipo(new PrestamoEquipoEntity(EQUIPO.idEquipo(), EQUIPO.numeroActivo(), EQUIPO.nombre()));
        return entidad;
    }
}
