package mx.itson.potroalmacen.materiales.adapter.in.web;

import mx.itson.potroalmacen.materiales.application.port.in.EquipoDisponible;

public record EquipoResponse(Long id, String numeroActivo, String nombre) {

    public static EquipoResponse de(EquipoDisponible e) {
        return new EquipoResponse(e.idEquipo(), e.numeroActivo(), e.nombre());
    }
}
