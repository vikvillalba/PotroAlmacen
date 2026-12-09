package mx.itson.potroalmacen.salidas.adapter.in.web;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;
import mx.itson.potroalmacen.compartido.web.GlobalExceptionHandler;
import mx.itson.potroalmacen.salidas.application.port.in.ConsultarPrestamosUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.DevolverPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.EntregarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoCommand;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarPrestamoUseCase;
import mx.itson.potroalmacen.salidas.domain.CondicionEquipo;
import mx.itson.potroalmacen.salidas.domain.EquipoRef;
import mx.itson.potroalmacen.salidas.domain.EstadoPrestamo;
import mx.itson.potroalmacen.salidas.domain.Prestamo;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoInactivoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.PrestamoNoEncontradoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PrestamoControllerTest {

    private static final LocalDate HOY = LocalDate.now();

    private DevolverPrestamoCommand comandoDevolucion;
    private ValidarPrestamoCommand comandoValidacion;
    private EntregarPrestamoCommand comandoEntrega;

    private MockMvc mockMvc(List<Prestamo> existentes, DevolverPrestamoUseCase devolver) {
        return mockMvc(
                existentes,
                devolver,
                comando -> {
                    throw new UnsupportedOperationException();
                },
                comando -> {
                    throw new UnsupportedOperationException();
                });
    }

    private MockMvc mockMvc(
            List<Prestamo> existentes,
            DevolverPrestamoUseCase devolver,
            ValidarPrestamoUseCase validar,
            EntregarPrestamoUseCase entregar) {
        ConsultarPrestamosUseCase consultar = new ConsultarPrestamosUseCase() {
            @Override
            public List<Prestamo> listar() {
                return existentes;
            }

            @Override
            public Prestamo obtenerPorFolio(String folio) {
                throw new UnsupportedOperationException();
            }
        };
        PrestamoController controller = new PrestamoController(
                comando -> {
                    throw new UnsupportedOperationException();
                },
                consultar,
                devolver,
                validar,
                entregar);
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private static Prestamo prestamo(long id, long empleadoId, EstadoPrestamo estado) {
        return Prestamo.reconstruir(
                id,
                "PRE-TEST000" + id,
                empleadoId,
                9L,
                3L,
                estado,
                HOY,
                HOY.plusDays(7),
                null,
                null,
                null,
                null,
                List.of(new EquipoRef(id, "ACT-000" + id, "Equipo " + id)));
    }

    @Test
    @DisplayName("Validar un préstamo solicitado responde 200 y usa el folio de la ruta")
    void validar_solicitado() throws Exception {
        ValidarPrestamoUseCase validar = comando -> {
            comandoValidacion = comando;
            Prestamo prestamo = prestamo(1, 1, EstadoPrestamo.SOLICITADO);
            prestamo.validar();
            return prestamo;
        };

        mockMvc(List.of(), comando -> null, validar, comando -> null)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/validacion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("VALIDADO"));

        assertEquals("PRE-TEST0001", comandoValidacion.folio());
    }

    @Test
    @DisplayName("Validar con empleado inactivo o fuera de área responde 400 con el código propio")
    void validar_erroresDeReglaDeNegocio() throws Exception {
        ValidarPrestamoUseCase validarInactivo = comando -> {
            throw new EmpleadoInactivoException(1);
        };
        ValidarPrestamoUseCase validarFueraDeArea = comando -> {
            throw new EmpleadoNoPerteneceAreaException(1, 3);
        };

        mockMvc(List.of(), comando -> null, validarInactivo, comando -> null)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/validacion"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(EmpleadoInactivoException.CODIGO));

        mockMvc(List.of(), comando -> null, validarFueraDeArea, comando -> null)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/validacion"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value(EmpleadoNoPerteneceAreaException.CODIGO));
    }

    @Test
    @DisplayName("Entregar un préstamo validado con firma Base64 responde 200")
    void entregar_validado() throws Exception {
        byte[] firmaBytes = "firma-solicitante".getBytes(StandardCharsets.UTF_8);
        String firmaBase64 = Base64.getEncoder().encodeToString(firmaBytes);

        EntregarPrestamoUseCase entregar = comando -> {
            comandoEntrega = comando;
            Prestamo prestamo = prestamo(1, 1, EstadoPrestamo.VALIDADO);
            prestamo.registrarFirmaSolicitante(comando.firma());
            prestamo.entregar();
            return prestamo;
        };

        mockMvc(List.of(), comando -> null, comando -> null, entregar)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/entrega")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firma\":\"" + firmaBase64 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENTREGADO"));

        assertEquals("PRE-TEST0001", comandoEntrega.folio());
        assertArrayEquals(firmaBytes, comandoEntrega.firma());
    }

    @Test
    @DisplayName("Entregar sin firma o con firma vacía responde 400 y no invoca el caso de uso")
    void entregar_sinFirma() throws Exception {
        EntregarPrestamoUseCase entregar = comando -> {
            throw new AssertionError("No debe invocar el caso de uso sin firma");
        };

        mockMvc(List.of(), comando -> null, comando -> null, entregar)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/entrega")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.campos[0].campo").value("firma"));
    }

    @Test
    @DisplayName("Entregar un préstamo que no está validado responde 409")
    void entregar_noValidado() throws Exception {
        byte[] firmaBytes = "firma-solicitante".getBytes(StandardCharsets.UTF_8);
        String firmaBase64 = Base64.getEncoder().encodeToString(firmaBytes);

        EntregarPrestamoUseCase entregar = comando -> {
            Prestamo prestamo = prestamo(1, 1, EstadoPrestamo.SOLICITADO);
            prestamo.registrarFirmaSolicitante(comando.firma());
            prestamo.entregar();
            return prestamo;
        };

        mockMvc(List.of(), comando -> null, comando -> null, entregar)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/entrega")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firma\":\"" + firmaBase64 + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("PRESTAMO_ESTADO_INVALIDO"));
    }

    @Test
    @DisplayName("Devolver un préstamo entregado responde 200 y usa el folio de la ruta")
    void devolver_entregado() throws Exception {
        DevolverPrestamoUseCase devolver = comando -> {
            comandoDevolucion = comando;
            Prestamo prestamo = prestamo(1, 1, EstadoPrestamo.ENTREGADO);
            prestamo.registrarDevolucion(HOY, comando.condicionDevolucion());
            return prestamo;
        };

        mockMvc(List.of(), devolver)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/devolucion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"condicionDevolucion\":\"DANADO\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("DEVUELTO"))
                .andExpect(jsonPath("$.fechaDevolucionReal").value(HOY.toString()))
                .andExpect(jsonPath("$.condicionDevolucion").value("DANADO"));

        assertEquals("PRE-TEST0001", comandoDevolucion.folio());
        assertEquals(CondicionEquipo.DANADO, comandoDevolucion.condicionDevolucion());
    }

    @Test
    @DisplayName("Devolver un préstamo que no está entregado responde 409")
    void devolver_noEntregado() throws Exception {
        DevolverPrestamoUseCase devolver = comando -> {
            Prestamo prestamo = prestamo(1, 1, EstadoPrestamo.VALIDADO);
            prestamo.registrarDevolucion(LocalDate.now(), comando.condicionDevolucion());
            return prestamo;
        };

        mockMvc(List.of(), devolver)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/devolucion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"condicionDevolucion\":\"BUENO\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("PRESTAMO_ESTADO_INVALIDO"));
    }

    @Test
    @DisplayName("Devolver un folio que no existe responde 404")
    void devolver_folioInexistente() throws Exception {
        DevolverPrestamoUseCase devolver = comando -> {
            throw new PrestamoNoEncontradoException(comando.folio());
        };

        mockMvc(List.of(), devolver)
                .perform(post("/api/salidas/prestamos/NO-EXISTE/devolucion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"condicionDevolucion\":\"BUENO\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Sin condición de devolución responde 400 y no invoca el caso de uso")
    void devolver_sinCondicion() throws Exception {
        DevolverPrestamoUseCase devolver = comando -> {
            throw new AssertionError("No debe invocar el caso de uso sin condición");
        };

        mockMvc(List.of(), devolver)
                .perform(post("/api/salidas/prestamos/PRE-TEST0001/devolucion")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.campos[0].campo").value("condicionDevolucion"));
    }

    @Test
    @DisplayName("Sin filtros, el listado devuelve todos los préstamos")
    void listar_sinFiltros() throws Exception {
        List<Prestamo> existentes = List.of(
                prestamo(1, 1, EstadoPrestamo.ENTREGADO),
                prestamo(2, 2, EstadoPrestamo.DEVUELTO),
                prestamo(3, 1, EstadoPrestamo.SOLICITADO));

        mockMvc(existentes, comando -> null)
                .perform(get("/api/salidas/prestamos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    @DisplayName("Filtrar por estado ENTREGADO devuelve solo los activos")
    void listar_porEstado() throws Exception {
        List<Prestamo> existentes = List.of(
                prestamo(1, 1, EstadoPrestamo.ENTREGADO),
                prestamo(2, 2, EstadoPrestamo.DEVUELTO),
                prestamo(3, 1, EstadoPrestamo.ENTREGADO));

        mockMvc(existentes, comando -> null)
                .perform(get("/api/salidas/prestamos").param("estado", "ENTREGADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].estado").value("ENTREGADO"))
                .andExpect(jsonPath("$[1].estado").value("ENTREGADO"));
    }

    @Test
    @DisplayName("Filtrar por empleado devuelve solo sus préstamos")
    void listar_porEmpleado() throws Exception {
        List<Prestamo> existentes = List.of(
                prestamo(1, 1, EstadoPrestamo.ENTREGADO),
                prestamo(2, 2, EstadoPrestamo.ENTREGADO),
                prestamo(3, 1, EstadoPrestamo.DEVUELTO));

        mockMvc(existentes, comando -> null)
                .perform(get("/api/salidas/prestamos").param("empleadoId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].empleadoId").value(1))
                .andExpect(jsonPath("$[1].empleadoId").value(1));
    }

    @Test
    @DisplayName("Los filtros de empleado y estado se combinan")
    void listar_empleadoYEstado() throws Exception {
        List<Prestamo> existentes = List.of(
                prestamo(1, 1, EstadoPrestamo.ENTREGADO),
                prestamo(2, 2, EstadoPrestamo.ENTREGADO),
                prestamo(3, 1, EstadoPrestamo.DEVUELTO));

        mockMvc(existentes, comando -> null)
                .perform(get("/api/salidas/prestamos").param("empleadoId", "1").param("estado", "ENTREGADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].folio").value("PRE-TEST0001"));
    }
}
