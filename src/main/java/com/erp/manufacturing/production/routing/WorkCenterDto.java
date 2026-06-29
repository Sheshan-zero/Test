package com.erp.manufacturing.production.routing;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WorkCenterDto {
    private Long workCenterId;
    private String name;
    private BigDecimal costPerHour;
    private BigDecimal capacityHoursPerDay;
    private String status;
}
