package com.erp.manufacturing.production.routing;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductionOperationLogDto {
    private Long logId;
    private Long productionOrderId;
    private Long operationId;
    private Long employeeId;
    private BigDecimal completedQuantity;
    private BigDecimal scrapQuantity;
    private BigDecimal reworkQuantity;
    private BigDecimal actualHours;
    private LocalDateTime logDate;
}
