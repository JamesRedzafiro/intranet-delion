package com.delion.intranet.model;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import lombok.Data;

@Data
@Entity
public class Marca {
    
    @Id @GeneratedValue
    private Long id;

    private String nombre;
    private String titular;
    private String clase;
    private String expediente;
    private LocalDate fecha;
    
}
