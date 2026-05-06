package com.delion.intranet.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.delion.intranet.model.Marca;

public interface MarcaRepository extends JpaRepository<Marca, Long> {
}