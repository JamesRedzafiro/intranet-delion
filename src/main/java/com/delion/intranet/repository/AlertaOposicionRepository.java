package com.delion.intranet.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.delion.intranet.model.AlertaOposicion;

@Repository
public interface AlertaOposicionRepository extends JpaRepository<AlertaOposicion, Long> {

    List<AlertaOposicion> findByEstado(String estado);

    List<AlertaOposicion> findByProbabilidadConfusionGreaterThanEqualOrderByProbabilidadConfusionDesc(Double umbral);

    List<AlertaOposicion> findByMarcaClienteId(Long marcaClienteId);

    @Transactional
    void deleteByMarcaClienteId(Long marcaClienteId);
}
