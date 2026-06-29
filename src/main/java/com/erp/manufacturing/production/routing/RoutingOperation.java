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
@Table(name = "routing_operation")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutingOperation {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "routing_operation_seq_gen")
    @SequenceGenerator(name = "routing_operation_seq_gen", sequenceName = "routing_operation_seq", allocationSize = 1)
    @Column(name = "operation_id", nullable = false)
    private Long operationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "routing_id", nullable = false)
    private Routing routing;

    @Column(name = "work_center_id", nullable = false)
    private Long workCenterId;

    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;

    @Column(name = "operation_name", nullable = false, length = 100)
    private String operationName;

    @Column(name = "setup_time_minutes", precision = 10, scale = 2)
    private BigDecimal setupTimeMinutes;

    @Column(name = "run_time_minutes", precision = 10, scale = 2)
    private BigDecimal runTimeMinutes;

    @Column(name = "created_date", updatable = false)
    private LocalDateTime createdDate;

    @PrePersist
    protected void onCreate() {
        createdDate = LocalDateTime.now();
    }
}
