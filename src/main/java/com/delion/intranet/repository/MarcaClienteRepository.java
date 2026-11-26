package com.delion.intranet.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.delion.intranet.model.MarcaCliente;

@Repository
public interface MarcaClienteRepository extends JpaRepository<MarcaCliente, Long> {

    List<MarcaCliente> findByActivoTrue();

    List<MarcaCliente> findByClaseAndActivoTrue(String clase);

    List<MarcaCliente> findByTitularIgnoreCaseOrderByNombreAsc(String titular);

    Optional<MarcaCliente> findByNombreIgnoreCaseAndClaseAndTitularIgnoreCase(String nombre, String clase, String titular);

    List<MarcaCliente> findAllByOrderByTitularAscNombreAsc();

    @Transactional
    void deleteByTitularIgnoreCase(String titular);
}
