package com.delion.intranet.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiBatchComparisonRequestDTO {

    @JsonProperty("brand_applied")
    private String brandApplied;

    @JsonProperty("class_applied")
    private String classApplied;

    @JsonProperty("protected_brands")
    private List<AiComparisonRequestDTO> protectedBrands;
}
