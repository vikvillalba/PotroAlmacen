package mx.itson.potroalmacen.areas.adapter.in.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Cuerpo de {@code POST /api/areas/{idArea}/materiales}. El nombre del material lo conoce Materiales. */
public record AsignarMaterialAreaRequest(
        @NotBlank String codigoMaterial,
        @NotNull @Positive @Max(999_999) Integer cantidad) {}
