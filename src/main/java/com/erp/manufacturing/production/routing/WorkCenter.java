package com.erp.manufacturing.production.routing;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "work_center")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkCenter {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "work_center_seq_gen")
    @SequenceGenerator(name = "work_center_seq_gen", sequenceName = "work_center_seq", allocationSize = 1)
    @Column(name = "work_center_id", nullable = false)
    private Long workCenterId;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "cost_per_hour", precision = 10, scale = 2)
    private BigDecimal costPerHour;

    @Column(name = "capacity_hours_per_day", precision = 5, scale = 2)
    private BigDecimal capacityHoursPerDay;

    @Column(name = "status", length = 50)
    private String status;

    @Column(name = "created_date", updatable = false)
    private LocalDateTime createdDate;

    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @PrePersist
    protected void onCreate() {
        createdDate = LocalDateTime.now();
        lastModifiedDate = LocalDateTime.now();
        if (status == null) {
            status = "Active";
        }
    }

    @PreUpdate
    protected void onUpdate() {
        lastModifiedDate = LocalDateTime.now();
    }
}
