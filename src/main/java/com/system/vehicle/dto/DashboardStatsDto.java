package com.system.vehicle.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardStatsDto {
    private long totalCustomers;
    private long totalVehicles;
    private long todaysServices;
    private long pendingServices;
    private long completedServices;
}
