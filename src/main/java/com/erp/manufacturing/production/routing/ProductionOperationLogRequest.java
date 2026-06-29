package com.erp.manufacturing.production.routing;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductionOperationLogRequest {
    @NotNull(message = "Operation ID is required")
    private Long operationId;

    private Long employeeId;
    
    private BigDecimal completedQuantity;
    private BigDecimal scrapQuantity;
    private BigDecimal reworkQuantity;
    private BigDecimal actualHours;
}
