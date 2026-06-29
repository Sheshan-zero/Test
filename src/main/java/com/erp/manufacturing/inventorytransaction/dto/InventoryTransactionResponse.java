package com.erp.manufacturing.inventorytransaction.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class InventoryTransactionResponse {
    private Long transactionId;
    private Long itemId;
    private String itemName;
    private Long warehouseId;
    private String warehouseName;
    private Long destinationWarehouseId;
    private String destinationWarehouseName;
    private Long employeeId;
    private String employeeName;
    private String transactionType;
    private BigDecimal quantity;
    private BigDecimal countedQuantity;
    private BigDecimal varianceQuantity;
    private String lotNumber;
    private String serialNumber;
    private LocalDate expiryDate;
    private BigDecimal unitCost;
    private BigDecimal totalCost;
    private String valuationMethod;
    private LocalDateTime transactionDate;
    private String remarks;
}
