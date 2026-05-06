package com.delion.intranet.service;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.delion.intranet.dto.MarcaDTO;
import com.delion.intranet.mapper.MarcaMapper;
import com.delion.intranet.model.Marca;
import com.delion.intranet.parser.MarcaParser;
import com.delion.intranet.repository.MarcaRepository;

@Service
public class MarcaService {

    @Autowired
    private MarcaParser parser;

    @Autowired
    private MarcaRepository repository;

    public void procesarPDF(File pdf) throws IOException {
        List<MarcaDTO> dtos = parser.parse(pdf);

        for (MarcaDTO dto : dtos) {
            if (dto.getNombre() == null || dto.getClase() == null) continue;

            Marca marca = MarcaMapper.toEntity(dto);
            repository.save(marca);
        }
    }
}