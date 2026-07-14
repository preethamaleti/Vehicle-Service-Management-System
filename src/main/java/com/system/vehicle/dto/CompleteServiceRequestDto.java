package com.system.vehicle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CompleteServiceRequestDto {
    @NotBlank(message = "Service remarks are required")
    private String remarks;

    @NotNull(message = "Service cost is required")
    @Positive(message = "Service cost must be positive")
    private Double cost;
}
