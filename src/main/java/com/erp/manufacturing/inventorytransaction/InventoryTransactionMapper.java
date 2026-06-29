package com.erp.manufacturing.inventorytransaction;

import com.erp.manufacturing.employee.Employee;
import com.erp.manufacturing.inventorytransaction.dto.InventoryTransactionRequest;
import com.erp.manufacturing.inventorytransaction.dto.InventoryTransactionResponse;
import com.erp.manufacturing.item.Item;
import com.erp.manufacturing.warehouse.Warehouse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
public class InventoryTransactionMapper {

    public InventoryTransaction toEntity(InventoryTransactionRequest request) {
        return InventoryTransaction.builder()
                .item(Item.builder().itemId(request.getItemId()).build())
                .warehouse(request.getWarehouseId() == null ? null : Warehouse.builder().warehouseId(request.getWarehouseId()).build())
                .destinationWarehouse(request.getDestinationWarehouseId() == null ? null : Warehouse.builder().warehouseId(request.getDestinationWarehouseId()).build())
                .employee(request.getEmployeeId() == null ? null : Employee.builder().employeeId(request.getEmployeeId()).build())
                .transactionType(request.getTransactionType())
                .quantity(request.getQuantity())
                .countedQuantity(request.getCountedQuantity())
                .lotNumber(request.getLotNumber())
                .serialNumber(request.getSerialNumber())
                .expiryDate(request.getExpiryDate())
                .unitCost(request.getUnitCost())
                .valuationMethod(request.getValuationMethod())
                .transactionDate(request.getTransactionDate())
                .remarks(request.getRemarks())
                .build();
    }

    public InventoryTransactionResponse toResponse(InventoryTransaction transaction) {
        Item item = transaction.getItem();
        Warehouse warehouse = transaction.getWarehouse();
        Warehouse destinationWarehouse = transaction.getDestinationWarehouse();
        Employee employee = transaction.getEmployee();

        return new InventoryTransactionResponse(
                transaction.getTransactionId(),
                item == null ? null : item.getItemId(),
                item == null ? null : item.getItemName(),
                warehouse == null ? null : warehouse.getWarehouseId(),
                warehouse == null ? null : warehouse.getWarehouseName(),
                destinationWarehouse == null ? null : destinationWarehouse.getWarehouseId(),
                destinationWarehouse == null ? null : destinationWarehouse.getWarehouseName(),
                employee == null ? null : employee.getEmployeeId(),
                employee == null ? null : employee.getEmployeeName(),
                transaction.getTransactionType(),
                transaction.getQuantity(),
                transaction.getCountedQuantity(),
                transaction.getVarianceQuantity(),
                transaction.getLotNumber(),
                transaction.getSerialNumber(),
                transaction.getExpiryDate(),
                transaction.getUnitCost(),
                transaction.getTotalCost(),
                transaction.getValuationMethod(),
                transaction.getTransactionDate(),
                transaction.getRemarks()
        );
    }

    public Page<InventoryTransactionResponse> toResponsePage(Page<InventoryTransaction> page) {
        return page.map(this::toResponse);
    }
}
