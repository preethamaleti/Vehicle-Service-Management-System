package com.system.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponseDto {
    private Long id;
    private Long vehicleId;
    private String vehicleName;
    private String registrationNo;
    private Long customerId;
    private String customerName;
    private Long mechanicId;
    private String mechanicName;
    private Long serviceTypeId;
    private String serviceTypeName;
    private LocalDateTime bookingDate;
    private String status;
}
