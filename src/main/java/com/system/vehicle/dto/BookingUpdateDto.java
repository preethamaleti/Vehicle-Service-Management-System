package com.system.vehicle.dto;

import lombok.Data;

@Data
public class BookingUpdateDto {
    private String status; // Optional status update (e.g. CONFIRMED, IN_PROGRESS, CANCELLED)
    private Long mechanicId; // Optional mechanic assignment
}
