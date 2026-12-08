package com.grupo10.epicentrogourmet.dtos;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class PlatoAltaDTO {
    private String nombre;
    private double precioVenta;
    private double costoProduccion;
    @Schema(nullable = true, example = "null")
    private Integer stockPlato;
    @Schema(nullable = true, example = "null")
    private String imagenUrl;
    private Long unidadVentaId;
}