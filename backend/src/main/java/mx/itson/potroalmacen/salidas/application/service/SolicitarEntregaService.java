package mx.itson.potroalmacen.salidas.application.service;

import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitarEntregaUseCase;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudEntregaCommand;
import mx.itson.potroalmacen.salidas.application.port.in.SolicitudEntregaCommand.MaterialSolicitado;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarEmpleadoMaterialCommand;
import mx.itson.potroalmacen.salidas.application.port.in.ValidarEmpleadoMaterialUseCase;
import mx.itson.potroalmacen.salidas.application.port.out.AreaConsultaPort;
import mx.itson.potroalmacen.salidas.application.port.out.BoletaRepositoryPort;
import mx.itson.potroalmacen.salidas.application.port.out.EmpleadoConsultaConcurrenciaPort;
import mx.itson.potroalmacen.salidas.application.port.out.InventarioPort;
import mx.itson.potroalmacen.salidas.application.port.out.PertenenciaAreaPort;
import mx.itson.potroalmacen.salidas.application.port.out.PublicadorEventosPort;
import mx.itson.potroalmacen.salidas.domain.Boleta;
import mx.itson.potroalmacen.salidas.domain.EmpleadoRef;
import mx.itson.potroalmacen.salidas.domain.MaterialRef;
import mx.itson.potroalmacen.salidas.domain.exceptions.BoletaInvalidaException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoEncontradoException;
import mx.itson.potroalmacen.salidas.domain.exceptions.EmpleadoNoPerteneceAreaException;
import mx.itson.potroalmacen.salidas.eventos.BoletaGenerada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementación del caso de uso SolicitarEntregaUseCase.
 * <p>
 * Obtiene al solicitante y al entregador, valida que el solicitante pertenezca al área de la solicitud, que cada
 * material esté catalogado en esa área sin superar la cantidad asignada, y que no se rebasen los límites de entrega
 * por empleado. Después registra en el inventario la salida de cada material (Materiales verifica la existencia), crea la boleta con
 * las reglas del dominio, la guarda y publica {@link BoletaGenerada} para que Auditoría la registre en la
 * bitácora. Ocurre en una transacción: si algo falla, las salidas ya registradas se revierten y el evento no
 * llega a Auditoría (su listener se ejecuta solo después del commit).
 */
@Service
@Transactional
public class SolicitarEntregaService implements SolicitarEntregaUseCase {

    private final EmpleadoConsultaConcurrenciaPort empleados;
    private final InventarioPort inventario;
    private final BoletaRepositoryPort boletaRepository;
    private final ValidarEmpleadoMaterialUseCase validarEmpleado;
    private final PublicadorEventosPort publicadorEventos;
    private final PertenenciaAreaPort pertenenciaArea;
    private final AreaConsultaPort areas;

    public SolicitarEntregaService(
            EmpleadoConsultaConcurrenciaPort empleados,
            InventarioPort inventario,
            BoletaRepositoryPort boletaRepository,
            ValidarEmpleadoMaterialUseCase validarEmpleado,
            PublicadorEventosPort publicadorEventos,
            PertenenciaAreaPort pertenenciaArea,
            AreaConsultaPort areas) {
        this.empleados = Objects.requireNonNull(empleados, "empleados es obligatorio");
        this.inventario = Objects.requireNonNull(inventario, "inventario es obligatorio");
        this.boletaRepository = Objects.requireNonNull(boletaRepository, "boletaRepository es obligatorio");
        this.validarEmpleado = Objects.requireNonNull(validarEmpleado, "validarEmpleado es obligatorio");
        this.publicadorEventos = Objects.requireNonNull(publicadorEventos, "publicadorEventos es obligatorio");
        this.pertenenciaArea = Objects.requireNonNull(pertenenciaArea, "pertenenciaArea es obligatorio");
        this.areas = Objects.requireNonNull(areas, "areas es obligatorio");
    }

    @Override
    public Boleta solicitar(SolicitudEntregaCommand comando) {
        Objects.requireNonNull(comando, "El comando no puede ser nulo");

        EmpleadoRef solicitante = buscarEmpleado(comando.idSolicitante());
        EmpleadoRef entregador = buscarEmpleado(comando.idEntregador());

        comando.materiales().forEach(SolicitarEntregaService::validarLinea);

        validarArea(comando);

        if (comando.idSolicitante() != null && !comando.materiales().isEmpty()) {
            validarEmpleado.validarEmpleado(
                    new ValidarEmpleadoMaterialCommand(comando.idSolicitante(), comando.materiales()));
        }

        List<MaterialRef> materiales = comando.materiales().stream()
                .map(linea -> inventario.registrarSalida(linea.codigoMaterial(), linea.cantidadAEntregar()))
                .toList();

        Boleta guardada = boletaRepository.guardar(Boleta.crear(solicitante, entregador, materiales));
        publicadorEventos.publicar(new BoletaGenerada(
                guardada.getId(),
                guardada.getFolio(),
                guardada.getSolicitante().idEmpleado(),
                guardada.getEntregador().idEmpleado(),
                guardada.getFechaHora().atZone(ZoneId.systemDefault()).toInstant()));
        return guardada;
    }

    /**
     * El solicitante debe pertenecer al área y cada material debe estar catalogado en ella sin superar la cantidad
     * asignada. Si un código se repite, se valida la suma de sus cantidades. Un solicitante nulo se deja pasar para
     * que el dominio responda con su regla de campo obligatorio.
     */
    private void validarArea(SolicitudEntregaCommand comando) {
        Integer idArea = comando.idArea();
        if (idArea == null) {
            throw new BoletaInvalidaException("El área de la solicitud es obligatoria.");
        }
        Integer idSolicitante = comando.idSolicitante();
        if (idSolicitante != null && !pertenenciaArea.perteneceAArea(idSolicitante, idArea)) {
            throw new EmpleadoNoPerteneceAreaException(idSolicitante, idArea);
        }

        Map<String, Integer> cantidadPorCodigo = new LinkedHashMap<>();
        for (MaterialSolicitado linea : comando.materiales()) {
            cantidadPorCodigo.merge(
                    linea.codigoMaterial().toUpperCase(Locale.ROOT), linea.cantidadAEntregar(), Math::addExact);
        }
        cantidadPorCodigo.forEach((codigo, cantidad) -> areas.validarMaterialPermitido(idArea, codigo, cantidad));
    }

    /** Un id nulo se deja pasar como null para que el dominio responda con su regla de campo obligatorio. */
    private EmpleadoRef buscarEmpleado(Integer idEmpleado) {
        if (idEmpleado == null) {
            return null;
        }
        return empleados
                .buscarPorIdConBloqueo(idEmpleado)
                .orElseThrow(() -> new EmpleadoNoEncontradoException(idEmpleado));
    }

    /** Se valida antes de tocar el inventario para no registrar salidas de una solicitud mal formada. */
    private static void validarLinea(MaterialSolicitado linea) {
        if (linea.codigoMaterial() == null) {
            throw new BoletaInvalidaException("El código del material es obligatorio.");
        }
        if (linea.cantidadAEntregar() == null || linea.cantidadAEntregar() <= 0) {
            throw new BoletaInvalidaException(
                    "La cantidad a entregar del material " + linea.codigoMaterial() + " debe ser mayor a cero.");
        }
    }
}
