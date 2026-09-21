package com.yorgohaykal.album_rating_tracker.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdateWeightsRequest {

    @NotNull(message = "Songwriting weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be at least 0")
    @DecimalMax(value = "100.0", message = "Weight must be at most 100")
    private BigDecimal songwritingWeight;

    @NotNull(message = "Production weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be at least 0")
    @DecimalMax(value = "100.0", message = "Weight must be at most 100")
    private BigDecimal productionWeight;

    @NotNull(message = "Cohesion weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be at least 0")
    @DecimalMax(value = "100.0", message = "Weight must be at most 100")
    private BigDecimal cohesionWeight;

    @NotNull(message = "Tracklist weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be at least 0")
    @DecimalMax(value = "100.0", message = "Weight must be at most 100")
    private BigDecimal tracklistWeight;

    @NotNull(message = "Replay value weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be at least 0")
    @DecimalMax(value = "100.0", message = "Weight must be at most 100")
    private BigDecimal replayValueWeight;

    @NotNull(message = "Emotional impact weight is required")
    @DecimalMin(value = "0.0", message = "Weight must be at least 0")
    @DecimalMax(value = "100.0", message = "Weight must be at most 100")
    private BigDecimal emotionalImpactWeight;
}
