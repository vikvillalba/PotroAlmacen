package mx.itson.potroalmacen.areas.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;
import mx.itson.potroalmacen.areas.domain.exceptions.AreaSinEspaciosException;
import mx.itson.potroalmacen.areas.domain.exceptions.MetrosCuadradosInvalidosException;
import org.junit.jupiter.api.Test;

class AreaTest {

    private static final Espacio ESPACIO = new Espacio("Aula 1", null, FrecuenciaLimpieza.DIARIA);

    @Test
    void crearRechazaNombreNuloOVacio() {
        assertThrows(IllegalArgumentException.class, () -> crear(null, BigDecimal.TEN, List.of(ESPACIO)));
        assertThrows(IllegalArgumentException.class, () -> crear("  ", BigDecimal.TEN, List.of(ESPACIO)));
    }

    @Test
    void crearRechazaMetrosNulosONoPositivos() {
        assertThrows(MetrosCuadradosInvalidosException.class, () -> crear("Laboratorio", null, List.of(ESPACIO)));
        assertThrows(
                MetrosCuadradosInvalidosException.class, () -> crear("Laboratorio", BigDecimal.ZERO, List.of(ESPACIO)));
        assertThrows(
                MetrosCuadradosInvalidosException.class,
                () -> crear("Laboratorio", BigDecimal.valueOf(-1), List.of(ESPACIO)));
    }

    @Test
    void crearRequiereAlMenosUnEspacio() {
        assertThrows(AreaSinEspaciosException.class, () -> crear("Laboratorio", BigDecimal.TEN, null));
        assertThrows(AreaSinEspaciosException.class, () -> crear("Laboratorio", BigDecimal.TEN, List.of()));
    }

    @Test
    void actualizarInformacionValidaNombreYMetrosYConservaTipoSiNoSeIndica() {
        Area area = crear("Laboratorio", BigDecimal.TEN, List.of(ESPACIO));

        assertThrows(
                IllegalArgumentException.class,
                () -> area.actualizarInformacion(" ", TipoArea.ACADEMICA, BigDecimal.ONE));
        assertThrows(
                MetrosCuadradosInvalidosException.class,
                () -> area.actualizarInformacion("Aula", null, BigDecimal.ZERO));
        area.actualizarInformacion("  Aula  ", null, BigDecimal.ONE);

        assertEquals("Aula", area.getNombreArea());
        assertEquals(TipoArea.LABORATORIO, area.getTipoArea());
    }

    @Test
    void agregarMaterialYEspacioRechazaReferenciasNulas() {
        Area area = crear("Laboratorio", BigDecimal.TEN, List.of(ESPACIO));

        assertThrows(IllegalArgumentException.class, () -> area.agregarMaterial(null));
        assertThrows(IllegalArgumentException.class, () -> area.agregarEspacio(null));
    }

    private static Area crear(String nombre, BigDecimal metros, List<Espacio> espacios) {
        return Area.crear(nombre, TipoArea.LABORATORIO, metros, espacios, List.of());
    }
}
