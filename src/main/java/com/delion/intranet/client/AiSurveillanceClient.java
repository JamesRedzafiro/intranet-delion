package com.delion.intranet.client;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.delion.intranet.dto.AiBatchComparisonRequestDTO;
import com.delion.intranet.dto.AiComparisonRequestDTO;
import com.delion.intranet.dto.AiPredictionResponseDTO;
import com.delion.intranet.model.MarcaCliente;

/**
 * Cliente HTTP reactivo (WebClient) para interactuar con el microservicio de IA en Python (FastAPI).
 * Proporciona vigilancia automatizada marcaria en tiempo real contra la cartera de clientes.
 */
@Component
public class AiSurveillanceClient {

    private static final Logger log = LoggerFactory.getLogger(AiSurveillanceClient.class);

    private final WebClient webClient;

    public AiSurveillanceClient(@Value("${delion.ai.service.url:http://localhost:8000}") String aiServiceUrl) {
        this.webClient = WebClient.builder()
                .baseUrl(aiServiceUrl)
                .build();
    }

    /**
     * Realiza un cotejo individual entre una marca solicitada y una del cliente.
     */
    public AiPredictionResponseDTO predecirConflicto(String brandProtected, String brandApplied,
                                                     String classProtected, String classApplied) {
        try {
            AiComparisonRequestDTO request = AiComparisonRequestDTO.builder()
                    .brandProtected(brandProtected)
                    .brandApplied(brandApplied)
                    .classProtected(classProtected)
                    .classApplied(classApplied)
                    .includeXaiReport(true)
                    .build();

            return webClient.post()
                    .uri("/api/v1/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(AiPredictionResponseDTO.class)
                    .timeout(Duration.ofSeconds(10))
                    .block();
        } catch (Exception e) {
            log.error("Error al invocar Delion AI Service (/api/v1/predict) para '{}' vs '{}': {}",
                    brandApplied, brandProtected, e.getMessage());
            return null;
        }
    }

    /**
     * Realiza un cotejo masivo (Batch) de una nueva marca solicitada en la Gaceta
     * contra la lista completa de marcas de los clientes.
     */
    public List<AiPredictionResponseDTO> predecirContraCarteraClientes(String brandApplied,
                                                                      String classApplied,
                                                                      List<MarcaCliente> clientes) {
        if (clientes == null || clientes.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            List<AiComparisonRequestDTO> subList = clientes.stream()
                    .map(c -> AiComparisonRequestDTO.builder()
                            .brandProtected(c.getNombre())
                            .brandApplied(brandApplied)
                            .classProtected(c.getClase())
                            .classApplied(classApplied)
                            .includeXaiReport(false)
                            .build())
                    .collect(Collectors.toList());

            AiBatchComparisonRequestDTO batchReq = AiBatchComparisonRequestDTO.builder()
                    .brandApplied(brandApplied)
                    .classApplied(classApplied)
                    .protectedBrands(subList)
                    .build();

            return webClient.post()
                    .uri("/api/v1/batch-predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(batchReq)
                    .retrieve()
                    .bodyToMono(new ParameterizedTypeReference<List<AiPredictionResponseDTO>>() {})
                    .timeout(Duration.ofSeconds(30))
                    .block();
        } catch (Exception e) {
            log.error("Error al invocar Delion AI Batch Service (/api/v1/batch-predict) para '{}': {}",
                    brandApplied, e.getMessage());
            return Collections.emptyList();
        }
    }
}
