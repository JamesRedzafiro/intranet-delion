package com.delion.intranet.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiPredictionResponseDTO {

    @JsonProperty("brand_protected")
    private String brandProtected;

    @JsonProperty("brand_applied")
    private String brandApplied;

    @JsonProperty("class_protected")
    private String classProtected;

    @JsonProperty("class_applied")
    private String classApplied;

    @JsonProperty("risk_of_confusion")
    private Boolean riskOfConfusion;

    @JsonProperty("confusion_probability")
    private Double confusionProbability;

    @JsonProperty("predicted_verdict")
    private String predictedVerdict;

    @JsonProperty("legal_recommendation")
    private String legalRecommendation;

    @JsonProperty("days_opposition_deadline")
    private Integer daysOppositionDeadline;

    @JsonProperty("xai_report")
    private String xaiReport;
}
