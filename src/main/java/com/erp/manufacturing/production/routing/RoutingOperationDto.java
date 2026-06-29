package com.erp.manufacturing.production.routing;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RoutingOperationDto {
    private Long operationId;
    private Long workCenterId;
    private Integer sequenceNumber;
    private String operationName;
    private BigDecimal setupTimeMinutes;
    private BigDecimal runTimeMinutes;
}
