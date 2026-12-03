package mx.itson.potroalmacen.areas.adapter.out.materiales;

import java.util.List;
import java.util.Objects;
import mx.itson.potroalmacen.areas.application.port.out.CatalogoMaterialesPort;
import mx.itson.potroalmacen.materiales.application.port.in.DescontarExistenciasUseCase;
import org.springframework.stereotype.Component;

/**
 * Implementa {@link CatalogoMaterialesPort} con el puerto de entrada de Materiales. Si un código no existe, Materiales
 * lanza {@code MaterialNoEncontradoException} (404) y se propaga sin cambios.
 */
@Component
class CatalogoMaterialesAdapter implements CatalogoMaterialesPort {

    private final DescontarExistenciasUseCase existencias;

    CatalogoMaterialesAdapter(DescontarExistenciasUseCase existencias) {
        this.existencias = Objects.requireNonNull(existencias, "existencias es obligatorio");
    }

    @Override
    public List<MaterialCatalogado> buscarPorCodigos(List<String> codigos) {
        if (codigos == null || codigos.isEmpty()) {
            return List.of();
        }
        return existencias.consultarExistencias(codigos).stream()
                .map(e -> new MaterialCatalogado(e.codigoMaterial(), e.nombreMaterial()))
                .toList();
    }
}
