package mx.itson.potroalmacen.materiales.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import mx.itson.potroalmacen.compartido.web.GlobalExceptionHandler;
import mx.itson.potroalmacen.materiales.application.port.in.ConsultarDisponibilidadEquipoUseCase;
import mx.itson.potroalmacen.materiales.application.port.in.EquipoDisponible;
import mx.itson.potroalmacen.materiales.domain.Campus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EquipoControllerTest {

    private Campus ultimoCampus;
    private List<EquipoDisponible> equiposAResponder;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ultimoCampus = null;
        equiposAResponder = List.of(
                new EquipoDisponible(1L, "ACT-0145", "Martillo de uña"),
                new EquipoDisponible(2L, "ACT-0310", "Rodillo para pintar"));

        ConsultarDisponibilidadEquipoUseCase consultar = new ConsultarDisponibilidadEquipoUseCase() {
            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponible(Long idEquipo) {
                return Optional.empty();
            }

            @Override
            public Optional<EquipoDisponible> buscarEquipoDisponibleBloqueando(Long idEquipo) {
                return Optional.empty();
            }

            @Override
            public List<EquipoDisponible> consultarDisponibles(Campus campus) {
                ultimoCampus = campus;
                return equiposAResponder;
            }
        };

        mockMvc = MockMvcBuilders.standaloneSetup(new EquipoController(consultar))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void listaLosEquiposDisponiblesDelCampus() throws Exception {
        mockMvc.perform(get("/api/materiales/equipos").param("campus", "OBREGON_NAINARI"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].numeroActivo").value("ACT-0145"))
                .andExpect(jsonPath("$[0].nombre").value("Martillo de uña"))
                .andExpect(jsonPath("$[1].numeroActivo").value("ACT-0310"));

        assertEquals(Campus.OBREGON_NAINARI, ultimoCampus);
    }

    @Test
    void respondeListaVaciaSiElCampusNoTieneEquiposDisponibles() throws Exception {
        equiposAResponder = List.of();

        mockMvc.perform(get("/api/materiales/equipos").param("campus", "EMPALME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void respondeBadRequestSiFaltaElCampus() throws Exception {
        mockMvc.perform(get("/api/materiales/equipos")).andExpect(status().isBadRequest());
    }

    @Test
    void respondeBadRequestSiElCampusNoExiste() throws Exception {
        mockMvc.perform(get("/api/materiales/equipos").param("campus", "MARTE")).andExpect(status().isBadRequest());
    }
}
