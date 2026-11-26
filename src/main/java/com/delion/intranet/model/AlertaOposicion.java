package com.delion.intranet.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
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
@Table(name = "alertas_oposicion")
public class AlertaOposicion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String marcaSolicitada;

    private String claseSolicitada;

    private String expedienteSolicitado;

    private String titularSolicitado;

    @ManyToOne
    @JoinColumn(name = "marca_cliente_id")
    private MarcaCliente marcaCliente;

    @Column(nullable = false)
    private Double probabilidadConfusion;

    @Column(length = 50)
    private String veredictoProyectado;

    @Column(columnDefinition = "TEXT")
    private String recomendacionLegal;

    @Column(columnDefinition = "TEXT")
    private String informeXai;

    @Builder.Default
    private String estado = "PENDIENTE"; // PENDIENTE, EN_REVISION, OPOSICION_PRESENTADA, DESCARTADA

    @Builder.Default
    private LocalDate fechaAlerta = LocalDate.now();

    private LocalDate fechaLimiteOposicion;
}
