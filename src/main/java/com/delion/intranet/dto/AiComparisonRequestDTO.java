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
public class AiComparisonRequestDTO {

    @JsonProperty("brand_protected")
    private String brandProtected;

    @JsonProperty("brand_applied")
    private String brandApplied;

    @JsonProperty("class_protected")
    private String classProtected;

    @JsonProperty("class_applied")
    private String classApplied;

    @JsonProperty("include_xai_report")
    @Builder.Default
    private Boolean includeXaiReport = true;
}
