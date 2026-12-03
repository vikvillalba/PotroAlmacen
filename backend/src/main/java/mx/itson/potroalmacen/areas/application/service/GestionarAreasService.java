package mx.itson.potroalmacen.areas.application.service;

import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.areas.application.port.in.AsignarMaterialAreaCommand;
import mx.itson.potroalmacen.areas.application.port.in.AsignarMaterialAreaUseCase;
import mx.itson.potroalmacen.areas.application.port.in.ConsultarAreasUseCase;
import mx.itson.potroalmacen.areas.application.port.out.AreaRepositoryPort;
import mx.itson.potroalmacen.areas.application.port.out.CatalogoMaterialesPort;
import mx.itson.potroalmacen.areas.domain.Area;
import mx.itson.potroalmacen.areas.domain.MaterialRef;
import mx.itson.potroalmacen.areas.domain.exceptions.AreaNoEncontradaException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GestionarAreasService implements ConsultarAreasUseCase, AsignarMaterialAreaUseCase {

    private final AreaRepositoryPort areaRepository;
    private final CatalogoMaterialesPort catalogoMateriales;

    public GestionarAreasService(AreaRepositoryPort areaRepository, CatalogoMaterialesPort catalogoMateriales) {
        this.areaRepository = Objects.requireNonNull(areaRepository, "areaRepository es obligatorio");
        this.catalogoMateriales = Objects.requireNonNull(catalogoMateriales, "catalogoMateriales es obligatorio");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Area> listarTodas() {
        return areaRepository.listarTodas();
    }

    @Override
    @Transactional
    public Area asignar(AsignarMaterialAreaCommand comando) {
        Objects.requireNonNull(comando, "El comando es obligatorio.");
        Area area = areaRepository
                .buscarPorId(comando.idArea())
                .orElseThrow(() -> new AreaNoEncontradaException(comando.idArea()));

        if (comando.codigoMaterial() == null || comando.codigoMaterial().isBlank()) {
            throw new IllegalArgumentException("El código del material es obligatorio.");
        }
        // Verifica que el material exista y usa su código tal como lo guarda Materiales (la FK lo exige).
        String codigo = catalogoMateriales
                .buscarPorCodigos(List.of(comando.codigoMaterial().trim()))
                .get(0)
                .codigo();
        area.agregarMaterial(new MaterialRef(codigo, comando.cantidad()));

        return areaRepository.guardar(area);
    }
}
