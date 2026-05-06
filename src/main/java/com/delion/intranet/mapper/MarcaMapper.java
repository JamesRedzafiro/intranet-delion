package com.delion.intranet.mapper;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import com.delion.intranet.dto.MarcaDTO;
import com.delion.intranet.model.Marca;

public class MarcaMapper {

    public static Marca toEntity(MarcaDTO dto) {
        Marca m = new Marca();
        m.setNombre(dto.getNombre());
        m.setTitular(dto.getTitular());
        m.setClase(dto.getClase());
        m.setExpediente(dto.getExpediente());
        m.setFecha(LocalDate.parse(dto.getFecha(), DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        return m;
    }
}