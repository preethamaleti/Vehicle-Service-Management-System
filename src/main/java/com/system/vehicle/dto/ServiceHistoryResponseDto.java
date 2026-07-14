package com.system.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceHistoryResponseDto {
    private Long id;
    private Long bookingId;
    private Long vehicleId;
    private String vehicleName;
    private String registrationNo;
    private String customerName;
    private String mechanicName;
    private String serviceTypeName;
    private String remarks;
    private Double cost;
    private LocalDate completedDate;
}
