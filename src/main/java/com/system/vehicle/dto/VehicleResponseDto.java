package com.system.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class VehicleResponseDto {
    private Long id;
    private Long customerId;
    private String customerName;
    private String brand;
    private String model;
    private Integer year;
    private String registrationNo;
    private String fuelType;
    private String vin;
}
