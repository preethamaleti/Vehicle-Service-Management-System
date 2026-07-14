package com.system.vehicle.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "service_history")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ServiceHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", referencedColumnName = "id", nullable = false)
    private ServiceBooking booking;

    @Column(nullable = false)
    private String remarks;

    @Column(nullable = false)
    private Double cost;

    @Column(name = "completed_date", nullable = false)
    private LocalDate completedDate;
}
