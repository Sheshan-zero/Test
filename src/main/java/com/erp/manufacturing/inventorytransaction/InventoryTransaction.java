package com.erp.manufacturing.inventorytransaction;

import com.erp.manufacturing.employee.Employee;
import com.erp.manufacturing.item.Item;
import com.erp.manufacturing.warehouse.Warehouse;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "INVENTORYTRANSACTION")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InventoryTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TRANSACTION_ID", nullable = false)
    private Long transactionId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ITEM_ID")
    @NotNull(message = "Item is required")
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WAREHOUSE_ID")
    private Warehouse warehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DESTINATION_WAREHOUSE_ID")
    private Warehouse destinationWarehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "EMPLOYEE_ID")
    private Employee employee;

    @Size(max = 30, message = "Transaction type must not exceed 30 characters")
    @Column(name = "TRANSACTION_TYPE", length = 30)
    private String transactionType;

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be greater than 0")
    @Column(name = "QUANTITY", precision = 10, scale = 2)
    private BigDecimal quantity;

    @Column(name = "COUNTED_QUANTITY", precision = 10, scale = 2)
    private BigDecimal countedQuantity;

    @Column(name = "VARIANCE_QUANTITY", precision = 10, scale = 2)
    private BigDecimal varianceQuantity;

    @Size(max = 60, message = "Lot number must not exceed 60 characters")
    @Column(name = "LOT_NUMBER", length = 60)
    private String lotNumber;

    @Size(max = 60, message = "Serial number must not exceed 60 characters")
    @Column(name = "SERIAL_NUMBER", length = 60)
    private String serialNumber;

    @Column(name = "EXPIRY_DATE")
    private LocalDate expiryDate;

    @DecimalMin(value = "0.00", message = "Unit cost cannot be negative")
    @Column(name = "UNIT_COST", precision = 12, scale = 2)
    private BigDecimal unitCost;

    @DecimalMin(value = "0.00", message = "Total cost cannot be negative")
    @Column(name = "TOTAL_COST", precision = 14, scale = 2)
    private BigDecimal totalCost;

    @Size(max = 30, message = "Valuation method must not exceed 30 characters")
    @Column(name = "VALUATION_METHOD", length = 30)
    private String valuationMethod;

    @Column(name = "TRANSACTION_DATE")
    private LocalDateTime transactionDate;

    @Size(max = 255, message = "Remarks must not exceed 255 characters")
    @Column(name = "REMARKS", length = 255)
    private String remarks;
}
