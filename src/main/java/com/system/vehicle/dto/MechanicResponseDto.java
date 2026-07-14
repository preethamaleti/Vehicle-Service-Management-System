package com.system.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MechanicResponseDto {
    private Long id;
    private Long userId;
    private String name;
    private String email;
    private String specialization;
    private Integer experience;
}
