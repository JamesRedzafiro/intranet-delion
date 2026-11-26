package com.delion.intranet.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "marcas_clientes")
public class MarcaCliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nombre;

    @Column(nullable = false)
    private String titular;

    @Column(nullable = false, length = 10)
    private String clase;

    private String expediente;

    private String certificado;

    @Builder.Default
    private Boolean activo = true;

    private LocalDate fechaRegistro;

    private LocalDate fechaVencimiento;

    private String emailContacto;

    @Column(length = 20)
    private String rucEmpresa;

    @Builder.Default
    @Column(length = 30)
    private String tipoSigno = "DENOMINATIVA";

    @Builder.Default
    @Column(length = 30)
    private String origenCarga = "MANUAL";
}
