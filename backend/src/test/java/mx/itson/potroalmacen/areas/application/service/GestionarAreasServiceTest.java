package mx.itson.potroalmacen.areas.application.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mx.itson.potroalmacen.areas.application.port.in.AsignarMaterialAreaCommand;
import mx.itson.potroalmacen.areas.application.port.out.AreaRepositoryPort;
import mx.itson.potroalmacen.areas.application.port.out.CatalogoMaterialesPort;
import mx.itson.potroalmacen.areas.application.port.out.CatalogoMaterialesPort.MaterialCatalogado;
import mx.itson.potroalmacen.areas.domain.Area;
import mx.itson.potroalmacen.areas.domain.Espacio;
import mx.itson.potroalmacen.areas.domain.FrecuenciaLimpieza;
import mx.itson.potroalmacen.areas.domain.MaterialRef;
import mx.itson.potroalmacen.areas.domain.TipoArea;
import mx.itson.potroalmacen.areas.domain.exceptions.AreaNoEncontradaException;
import mx.itson.potroalmacen.materiales.domain.exceptions.MaterialNoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class GestionarAreasServiceTest {

    private static final int ID_AREA = 1;

    /** Catálogo de Materiales en memoria: guarda los códigos en mayúsculas, como el real. */
    private static final Map<String, String> CATALOGO = Map.of("SG-0001", "Limpiador multiusos", "SG-0002", "Cloro");

    private FakeAreaRepository areas;
    private GestionarAreasService service;

    @BeforeEach
    void setUp() {
        areas = new FakeAreaRepository();
        areas.almacen.put(
                ID_AREA,
                Area.crear(
                                "Edificio A",
                                TipoArea.ACADEMICA,
                                new BigDecimal("120.00"),
                                List.of(new Espacio("Aula 101", null, FrecuenciaLimpieza.DIARIA)),
                                List.of(new MaterialRef("SG-0002", 3)))
                        .conId(ID_AREA));
        CatalogoMaterialesPort catalogo = codigos -> codigos.stream()
                .map(codigo -> {
                    String canonico = codigo.trim().toUpperCase();
                    String nombre = CATALOGO.get(canonico);
                    if (nombre == null) {
                        throw new MaterialNoEncontradoException(codigo);
                    }
                    return new MaterialCatalogado(canonico, nombre);
                })
                .toList();
        service = new GestionarAreasService(areas, catalogo);
    }

    @Test
    @DisplayName("Asigna el material con el código canónico de Materiales")
    void asignar_materialExistente_usaCodigoCanonico() {
        Area area = service.asignar(new AsignarMaterialAreaCommand(ID_AREA, " sg-0001 ", 4));

        assertTrue(area.getMateriales().contains(new MaterialRef("SG-0001", 4)));
    }

    @Test
    @DisplayName("Reasignar un material ya catalogado actualiza su cantidad sin duplicarlo")
    void asignar_materialYaCatalogado_actualizaCantidad() {
        Area area = service.asignar(new AsignarMaterialAreaCommand(ID_AREA, "SG-0002", 8));

        assertEquals(List.of(new MaterialRef("SG-0002", 8)), area.getMateriales());
    }

    @Test
    @DisplayName("Un material que no existe en Materiales no se asigna")
    void asignar_materialInexistente_lanzaExcepcion() {
        assertThrows(
                MaterialNoEncontradoException.class,
                () -> service.asignar(new AsignarMaterialAreaCommand(ID_AREA, "NO-EXISTE", 1)));
        assertEquals(
                List.of(new MaterialRef("SG-0002", 3)),
                areas.almacen.get(ID_AREA).getMateriales());
    }

    @Test
    @DisplayName("Un área inexistente lanza AreaNoEncontradaException")
    void asignar_areaInexistente_lanzaExcepcion() {
        assertThrows(
                AreaNoEncontradaException.class,
                () -> service.asignar(new AsignarMaterialAreaCommand(99, "SG-0001", 1)));
    }

    private static final class FakeAreaRepository implements AreaRepositoryPort {
        final Map<Integer, Area> almacen = new HashMap<>();

        @Override
        public Optional<Area> buscarPorId(Integer id) {
            return Optional.ofNullable(almacen.get(id));
        }

        @Override
        public List<Area> listarTodas() {
            return List.copyOf(almacen.values());
        }

        @Override
        public Area guardar(Area area) {
            almacen.put(area.getId(), area);
            return area;
        }
    }
}
