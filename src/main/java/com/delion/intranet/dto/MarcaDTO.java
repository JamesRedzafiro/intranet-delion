package com.delion.intranet.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarcaDTO {

    private String nombre;
    private String titular;
    private String clase;
    private String expediente;
    private String fecha;
    private String descripcion;

    MarcaDTO dto = MarcaDTO.builder()
        .nombre(nombre)
        .titular(titular)
        .clase(clase)
        .expediente(expediente)
        .fecha(fecha)
        .descripcion(descripcion)
        .build();

}