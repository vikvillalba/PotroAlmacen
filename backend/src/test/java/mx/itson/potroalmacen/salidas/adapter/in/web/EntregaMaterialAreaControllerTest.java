package mx.itson.potroalmacen.salidas.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import mx.itson.potroalmacen.areas.domain.exceptions.MaterialNoPermitidoEnAreaException;
import mx.itson.potroalmacen.compartido.web.GlobalExceptionHandler;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarEntregaUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudEntregaCommand;
import mx.itson.potroalmacen.salidas.domain.Boleta;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoBoleta;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EntregaMaterialAreaControllerTest {

    private static final String SOLICITUD = """
            {
              "idSolicitante": 1,
              "idEntregador": 2,
              "materiales": [
                { "codigoMaterial": "001", "cantidadAEntregar": 1 }
              ]
            }
            """;

    private SolicitudEntregaCommand comandoRegistrado;
    private RuntimeException errorAlSolicitar;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SolicitarEntregaUseCase solicitarEntrega = comando -> {
            comandoRegistrado = comando;
            if (errorAlSolicitar != null) {
                throw errorAlSolicitar;
            }
            return Boleta.reconstruir(
                    10,
                    "BOL-TEST001",
                    new EmpleadoRef(1, "María López", "Intendente"),
                    new EmpleadoRef(2, "José Ramírez", "Almacenista"),
                    LocalDateTime.of(2026, 11, 24, 10, 0),
                    EstadoBoleta.COMPLETADA,
                    List.of(new MaterialRef("001", "Limpiador multiusos", 1)));
        };

        mockMvc = MockMvcBuilders.standaloneSetup(new EntregaMaterialAreaController(solicitarEntrega))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void solicitarEntregaUsaElAreaDeLaRuta() throws Exception {
        mockMvc.perform(post("/api/salidas/areas/3/entregas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SOLICITUD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.estado").value("COMPLETADA"))
                .andExpect(jsonPath("$.materiales[0].codigoMaterial").value("001"));

        assertEquals(1, comandoRegistrado.idSolicitante());
        assertEquals(2, comandoRegistrado.idEntregador());
        assertEquals(3, comandoRegistrado.idArea());
        assertEquals(List.of(new SolicitudEntregaCommand.MaterialSolicitado("001", 1)), comandoRegistrado.materiales());
    }

    @Test
    void materialNoPermitidoEnElAreaResponde400() throws Exception {
        errorAlSolicitar = new MaterialNoPermitidoEnAreaException("022");

        mockMvc.perform(post("/api/salidas/areas/1/entregas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SOLICITUD.replace("001", "022")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }
}
