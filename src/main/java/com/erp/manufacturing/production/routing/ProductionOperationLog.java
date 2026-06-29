package com.erp.manufacturing.production.routing;

import com.erp.manufacturing.production.ProductionOrder;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "production_operation_log")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProductionOperationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "production_operation_log_seq_gen")
    @SequenceGenerator(name = "production_operation_log_seq_gen", sequenceName = "production_operation_log_seq", allocationSize = 1)
    @Column(name = "log_id", nullable = false)
    private Long logId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "production_order_id", nullable = false)
    private ProductionOrder productionOrder;

    @Column(name = "operation_id", nullable = false)
    private Long operationId;

    @Column(name = "employee_id")
    private Long employeeId;

    @Column(name = "completed_quantity", precision = 19, scale = 4)
    private BigDecimal completedQuantity;

    @Column(name = "scrap_quantity", precision = 19, scale = 4)
    private BigDecimal scrapQuantity;

    @Column(name = "rework_quantity", precision = 19, scale = 4)
    private BigDecimal reworkQuantity;

    @Column(name = "actual_hours", precision = 10, scale = 2)
    private BigDecimal actualHours;

    @Column(name = "log_date")
    private LocalDateTime logDate;

    @PrePersist
    protected void onCreate() {
        if (logDate == null) {
            logDate = LocalDateTime.now();
        }
    }
}
