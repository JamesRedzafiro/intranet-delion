package com.delion.intranet.config;

import java.time.LocalDate;
import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;

import com.delion.intranet.model.AlertaOposicion;
import com.delion.intranet.model.MarcaCliente;
import com.delion.intranet.repository.AlertaOposicionRepository;
import com.delion.intranet.repository.MarcaClienteRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Inicializador automático de datos para la base de datos PostgreSQL (local o cloud).
 * Inserta múltiples empresas titulares, cada una con varias marcas denominativas protegidas
 * (relación 1 Empresa : N Marcas), fechas de registro y vencimiento decenal (INDECOPI),
 * así como las alertas de colisión detectadas en la Gaceta.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final MarcaClienteRepository marcaClienteRepository;
    private final AlertaOposicionRepository alertaRepository;

    @Override
    public void run(String... args) throws Exception {
        if (marcaClienteRepository.count() > 0) {
            log.info("Base de datos ya cuenta con {} marcas de clientes. Inicialización omitida.", marcaClienteRepository.count());
            return;
        }

        log.info("Inicializando catálogo multi-marca por empresa y alertas en PostgreSQL...");

        // =====================================================================
        // EMPRESA 1: Leche Gloria S.A. (4 marcas denominativas en distintas clases)
        // =====================================================================
        MarcaCliente mGloria29 = MarcaCliente.builder()
                .nombre("GLORIA")
                .titular("Leche Gloria S.A.")
                .rucEmpresa("20100190797")
                .clase("29")
                .expediente("542198")
                .certificado("301245")
                .fechaRegistro(LocalDate.of(2017, 2, 14))
                .fechaVencimiento(LocalDate.of(2027, 2, 14)) // Próxima a renovación en < 12 meses
                .emailContacto("propiedadintelectual@gloria.com.pe")
                .origenCarga("LOTE_EXCEL")
                .activo(true)
                .build();

        MarcaCliente mBonle29 = MarcaCliente.builder()
                .nombre("BONLÉ")
                .titular("Leche Gloria S.A.")
                .rucEmpresa("20100190797")
                .clase("29")
                .expediente("612480")
                .certificado("214590")
                .fechaRegistro(LocalDate.of(2019, 6, 10))
                .fechaVencimiento(LocalDate.of(2029, 6, 10))
                .emailContacto("propiedadintelectual@gloria.com.pe")
                .origenCarga("LOTE_EXCEL")
                .activo(true)
                .build();

        MarcaCliente mBattimix30 = MarcaCliente.builder()
                .nombre("BATTIMIX")
                .titular("Leche Gloria S.A.")
                .rucEmpresa("20100190797")
                .clase("30")
                .expediente("701294")
                .certificado("254812")
                .fechaRegistro(LocalDate.of(2021, 4, 22))
                .fechaVencimiento(LocalDate.of(2031, 4, 22))
                .emailContacto("propiedadintelectual@gloria.com.pe")
                .origenCarga("LOTE_EXCEL")
                .activo(true)
                .build();

        MarcaCliente mPuraVida32 = MarcaCliente.builder()
                .nombre("PURA VIDA")
                .titular("Leche Gloria S.A.")
                .rucEmpresa("20100190797")
                .clase("32")
                .expediente("689102")
                .certificado("239011")
                .fechaRegistro(LocalDate.of(2017, 5, 18))
                .fechaVencimiento(LocalDate.of(2027, 5, 18)) // Próxima a renovación
                .emailContacto("propiedadintelectual@gloria.com.pe")
                .origenCarga("LOTE_EXCEL")
                .activo(true)
                .build();

        // =====================================================================
        // EMPRESA 2: Laboratorios Vitalis S.A. (3 marcas denominativas)
        // =====================================================================
        MarcaCliente mVitalis05 = MarcaCliente.builder()
                .nombre("VITALIS")
                .titular("Laboratorios Vitalis S.A.")
                .rucEmpresa("20514892104")
                .clase("05")
                .expediente("765412")
                .certificado("198421")
                .fechaRegistro(LocalDate.of(2018, 3, 20))
                .fechaVencimiento(LocalDate.of(2028, 3, 20))
                .emailContacto("regulatorio@vitalis.com.pe")
                .origenCarga("LOTE_CSV")
                .activo(true)
                .build();

        MarcaCliente mVitafort05 = MarcaCliente.builder()
                .nombre("VITAFORT")
                .titular("Laboratorios Vitalis S.A.")
                .rucEmpresa("20514892104")
                .clase("05")
                .expediente("798120")
                .certificado("209412")
                .fechaRegistro(LocalDate.of(2020, 8, 12))
                .fechaVencimiento(LocalDate.of(2030, 8, 12))
                .emailContacto("regulatorio@vitalis.com.pe")
                .origenCarga("LOTE_CSV")
                .activo(true)
                .build();

        MarcaCliente mDermavital03 = MarcaCliente.builder()
                .nombre("DERMAVITAL")
                .titular("Laboratorios Vitalis S.A.")
                .rucEmpresa("20514892104")
                .clase("03")
                .expediente("812004")
                .certificado("229840")
                .fechaRegistro(LocalDate.of(2017, 1, 15))
                .fechaVencimiento(LocalDate.of(2027, 1, 15)) // Próxima a renovación
                .emailContacto("regulatorio@vitalis.com.pe")
                .origenCarga("LOTE_CSV")
                .activo(true)
                .build();

        // =====================================================================
        // EMPRESA 3: Eckerd Perú S.A. - InRetail Pharma (3 marcas denominativas)
        // =====================================================================
        MarcaCliente mInka35 = MarcaCliente.builder()
                .nombre("INKAFARMA")
                .titular("Eckerd Perú S.A.")
                .rucEmpresa("20331066703")
                .clase("35")
                .expediente("612984")
                .certificado("189230")
                .fechaRegistro(LocalDate.of(2019, 4, 18))
                .fechaVencimiento(LocalDate.of(2029, 4, 18))
                .emailContacto("asuntoslegales@inretailpharma.pe")
                .origenCarga("LOTE_JSON")
                .activo(true)
                .build();

        MarcaCliente mMifarma35 = MarcaCliente.builder()
                .nombre("MIFARMA")
                .titular("Eckerd Perú S.A.")
                .rucEmpresa("20331066703")
                .clase("35")
                .expediente("645910")
                .certificado("194502")
                .fechaRegistro(LocalDate.of(2018, 11, 5))
                .fechaVencimiento(LocalDate.of(2028, 11, 5))
                .emailContacto("asuntoslegales@inretailpharma.pe")
                .origenCarga("LOTE_JSON")
                .activo(true)
                .build();

        MarcaCliente mAlbis05 = MarcaCliente.builder()
                .nombre("ALBIS")
                .titular("Eckerd Perú S.A.")
                .rucEmpresa("20331066703")
                .clase("05")
                .expediente("689230")
                .certificado("210495")
                .fechaRegistro(LocalDate.of(2021, 7, 30))
                .fechaVencimiento(LocalDate.of(2031, 7, 30))
                .emailContacto("asuntoslegales@inretailpharma.pe")
                .origenCarga("LOTE_JSON")
                .activo(true)
                .build();

        // =====================================================================
        // EMPRESA 4: Inversiones Farmavita S.A.C. (2 marcas denominativas)
        // =====================================================================
        MarcaCliente mFarmavita05 = MarcaCliente.builder()
                .nombre("FARMAVITA")
                .titular("Inversiones Farmavita S.A.C.")
                .rucEmpresa("20601928374")
                .clase("05")
                .expediente("812390")
                .certificado("245671")
                .fechaRegistro(LocalDate.of(2020, 11, 5))
                .fechaVencimiento(LocalDate.of(2030, 11, 5))
                .emailContacto("gerencia@farmavita.pe")
                .origenCarga("MANUAL")
                .activo(true)
                .build();

        MarcaCliente mBiovita05 = MarcaCliente.builder()
                .nombre("BIOVITA PLUS")
                .titular("Inversiones Farmavita S.A.C.")
                .rucEmpresa("20601928374")
                .clase("05")
                .expediente("845120")
                .certificado("258910")
                .fechaRegistro(LocalDate.of(2022, 2, 19))
                .fechaVencimiento(LocalDate.of(2032, 2, 19))
                .emailContacto("gerencia@farmavita.pe")
                .origenCarga("MANUAL")
                .activo(true)
                .build();

        // =====================================================================
        // EMPRESA 5: Burger King Corporation (2 marcas denominativas)
        // =====================================================================
        MarcaCliente mKing43 = MarcaCliente.builder()
                .nombre("THE KING")
                .titular("Burger King Corporation")
                .rucEmpresa("99001482910")
                .clase("43")
                .expediente("912345")
                .certificado("267890")
                .fechaRegistro(LocalDate.of(2017, 9, 25))
                .fechaVencimiento(LocalDate.of(2027, 9, 25)) // Próxima a renovación
                .emailContacto("iplaw@rbi.com")
                .origenCarga("LOTE_XML")
                .activo(true)
                .build();

        MarcaCliente mWhopper30 = MarcaCliente.builder()
                .nombre("WHOPPER")
                .titular("Burger King Corporation")
                .rucEmpresa("99001482910")
                .clase("30")
                .expediente("892341")
                .certificado("241098")
                .fechaRegistro(LocalDate.of(2019, 3, 14))
                .fechaVencimiento(LocalDate.of(2029, 3, 14))
                .emailContacto("iplaw@rbi.com")
                .origenCarga("LOTE_XML")
                .activo(true)
                .build();

        // =====================================================================
        // EMPRESA 6: Alicorp S.A.A. (2 marcas denominativas)
        // =====================================================================
        MarcaCliente mAlacena29 = MarcaCliente.builder()
                .nombre("ALACENA")
                .titular("Alicorp S.A.A.")
                .rucEmpresa("20100055237")
                .clase("29")
                .expediente("684210")
                .certificado("210984")
                .fechaRegistro(LocalDate.of(2018, 5, 12))
                .fechaVencimiento(LocalDate.of(2028, 5, 12))
                .emailContacto("marcas@alicorp.com.pe")
                .origenCarga("LOTE_EXCEL")
                .activo(true)
                .build();

        MarcaCliente mDonVittorio30 = MarcaCliente.builder()
                .nombre("DON VITTORIO")
                .titular("Alicorp S.A.A.")
                .rucEmpresa("20100055237")
                .clase("30")
                .expediente("692140")
                .certificado("219402")
                .fechaRegistro(LocalDate.of(2019, 10, 8))
                .fechaVencimiento(LocalDate.of(2029, 10, 8))
                .emailContacto("marcas@alicorp.com.pe")
                .origenCarga("LOTE_EXCEL")
                .activo(true)
                .build();

        marcaClienteRepository.saveAll(List.of(
                mGloria29, mBonle29, mBattimix30, mPuraVida32,
                mVitalis05, mVitafort05, mDermavital03,
                mInka35, mMifarma35, mAlbis05,
                mFarmavita05, mBiovita05,
                mKing43, mWhopper30,
                mAlacena29, mDonVittorio30
        ));

        // 2. Alertas de Oposición Detectadas en Gaceta INDECOPI
        AlertaOposicion a1 = AlertaOposicion.builder()
                .marcaSolicitada("ALACENITA")
                .claseSolicitada("29")
                .expedienteSolicitado("1024589")
                .titularSolicitado("Gastronomía & Salsas del Sur S.A.")
                .marcaCliente(mAlacena29)
                .probabilidadConfusion(0.964)
                .veredictoProyectado("Riesgo Crítico de Confusión Directa e Indirecta")
                .recomendacionLegal("Formular oposición formal inmediata al amparo del Art. 136 inc. a) de la Decisión 486 CAN antes del vencimiento de los 30 días hábiles.")
                .informeXai("Reproducción íntegra de la raíz distintiva ALACEN- adicionando únicamente un sufijo diminutivo (-ITA) que induce al consumidor a creer que se trata de una nueva presentación del mismo origen empresarial.")
                .estado("PENDIENTE")
                .fechaAlerta(LocalDate.now().minusDays(2))
                .fechaLimiteOposicion(LocalDate.now().plusDays(28))
                .build();

        AlertaOposicion a2 = AlertaOposicion.builder()
                .marcaSolicitada("VITALITÉ")
                .claseSolicitada("05")
                .expedienteSolicitado("984210")
                .titularSolicitado("Dermo Andina S.A.C.")
                .marcaCliente(mVitalis05)
                .probabilidadConfusion(0.942)
                .veredictoProyectado("Riesgo Crítico de Confusión")
                .recomendacionLegal("Oposición prioritaria. La tilde o acento francés final no desvirtúa la confusión en productos farmacéuticos.")
                .informeXai("Similitud fonética del 94.2% sobre raíz dominante VITAL. Precedente Resolución 0412-2025 INDECOPI.")
                .estado("PENDIENTE")
                .fechaAlerta(LocalDate.now().minusDays(5))
                .fechaLimiteOposicion(LocalDate.now().plusDays(25))
                .build();

        AlertaOposicion a3 = AlertaOposicion.builder()
                .marcaSolicitada("GLORIOSA")
                .claseSolicitada("29")
                .expedienteSolicitado("973145")
                .titularSolicitado("Lácteos del Valle E.I.R.L.")
                .marcaCliente(mGloria29)
                .probabilidadConfusion(0.918)
                .veredictoProyectado("Riesgo de Asociación y Aprovechamiento de Notoriedad")
                .recomendacionLegal("Oposición fundada por notoriedad de marca según el Art. 136 inc. h) de la Decisión 486.")
                .informeXai("Apropiación íntegra de marca notoria agregando sufijo adjetivo calificativo. Precedente Resolución 0891-2025.")
                .estado("PENDIENTE")
                .fechaAlerta(LocalDate.now().minusDays(3))
                .fechaLimiteOposicion(LocalDate.now().plusDays(27))
                .build();

        AlertaOposicion a4 = AlertaOposicion.builder()
                .marcaSolicitada("FARMAVIDA")
                .claseSolicitada("05")
                .expedienteSolicitado("995112")
                .titularSolicitado("Distribuidora Farmavida Perú")
                .marcaCliente(mFarmavita05)
                .probabilidadConfusion(0.845)
                .veredictoProyectado("Riesgo de Confusión por Semejanza Fonética")
                .recomendacionLegal("Formular oposición por alternancia oclusiva dental T/D con idéntica estructura silábica.")
                .informeXai("Similitud fonética 86.0%, ortográfica 88.0%. Semejanza de impacto en el consumidor de medicamentos.")
                .estado("PENDIENTE")
                .fechaAlerta(LocalDate.now().minusDays(4))
                .fechaLimiteOposicion(LocalDate.now().plusDays(26))
                .build();

        AlertaOposicion a5 = AlertaOposicion.builder()
                .marcaSolicitada("BOTICAS INKA")
                .claseSolicitada("35")
                .expedienteSolicitado("1002341")
                .titularSolicitado("Representaciones Inka S.R.L.")
                .marcaCliente(mInka35)
                .probabilidadConfusion(0.782)
                .veredictoProyectado("Riesgo de Asociación Ideológica")
                .recomendacionLegal("Evaluar oposición por inclusión de término genérico añadido a denominación notoria previa.")
                .informeXai("Similitud conceptual 82.0%. Comparten canal minorista farmacéutico.")
                .estado("PENDIENTE")
                .fechaAlerta(LocalDate.now().minusDays(6))
                .fechaLimiteOposicion(LocalDate.now().plusDays(24))
                .build();

        AlertaOposicion a6 = AlertaOposicion.builder()
                .marcaSolicitada("EL REY")
                .claseSolicitada("43")
                .expedienteSolicitado("1018902")
                .titularSolicitado("Carnes & Asados del Norte")
                .marcaCliente(mKing43)
                .probabilidadConfusion(0.685)
                .veredictoProyectado("Similitud Conceptual / Traducción Directa")
                .recomendacionLegal("Oposición viable por traducción literal directa español-inglés en la misma clase de restauración.")
                .informeXai("Similitud semántica SBERT 95.0%. Equivalencia conceptual protegida por la Decisión 486.")
                .estado("PENDIENTE")
                .fechaAlerta(LocalDate.now().minusDays(1))
                .fechaLimiteOposicion(LocalDate.now().plusDays(29))
                .build();

        alertaRepository.saveAll(List.of(a1, a2, a3, a4, a5, a6));
        log.info("Inicialización completada: 16 marcas de 6 empresas y 6 alertas registradas en PostgreSQL.");
    }
}
