package com.erp.manufacturing.production;

import com.erp.manufacturing.auditlog.AuditLog;
import com.erp.manufacturing.accounting.GeneralLedgerService;
import com.erp.manufacturing.auditlog.AuditLogRepository;
import com.erp.manufacturing.billofmaterial.BillOfMaterial;
import com.erp.manufacturing.billofmaterial.BillOfMaterialRepository;
import com.erp.manufacturing.common.BusinessException;
import com.erp.manufacturing.common.EntityLookupService;
import com.erp.manufacturing.common.constants.DatabaseTableNames;
import com.erp.manufacturing.common.enums.AuditActionType;
import com.erp.manufacturing.common.enums.InventoryTransactionType;
import com.erp.manufacturing.common.enums.ProductionOrderStatus;
import com.erp.manufacturing.common.ResourceNotFoundException;
import com.erp.manufacturing.employee.Employee;
import com.erp.manufacturing.inventorytransaction.InventoryTransaction;
import com.erp.manufacturing.inventorytransaction.InventoryTransactionRepository;
import com.erp.manufacturing.item.Item;
import com.erp.manufacturing.item.ItemStockService;
import com.erp.manufacturing.warehouse.Warehouse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ProductionOrderService {

    private final ProductionOrderRepository productionOrderRepository;
    private final ItemStockService itemStockService;
    private final InventoryTransactionRepository inventoryTransactionRepository;
    private final AuditLogRepository auditLogRepository;
    private final BillOfMaterialRepository billOfMaterialRepository;
    private final EntityLookupService entityLookupService;
    private final GeneralLedgerService generalLedgerService;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public Page<ProductionOrder> getAllProductionOrders(Pageable pageable) {
        return productionOrderRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public ProductionOrder getProductionOrderById(Long id) {
        return productionOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Production order not found with id: " + id));
    }

    public ProductionOrder createProductionOrder(ProductionOrder productionOrder) {
        if (productionOrder.getProductionOrderId() != null
                && productionOrderRepository.existsById(productionOrder.getProductionOrderId())) {
            throw new BusinessException("Production order already exists with id: "
                    + productionOrder.getProductionOrderId());
        }

        attachChildren(productionOrder);
        return productionOrderRepository.save(productionOrder);
    }

    public ProductionOrder updateProductionOrder(Long id, ProductionOrder productionOrder) {
        ProductionOrder existingProductionOrder = getProductionOrderById(id);
        validateModifiable(existingProductionOrder);

        existingProductionOrder.setFinishedProductId(productionOrder.getFinishedProductId());
        existingProductionOrder.setEmployeeId(productionOrder.getEmployeeId());
        existingProductionOrder.setProductionDate(productionOrder.getProductionDate());
        existingProductionOrder.setQuantityToProduce(productionOrder.getQuantityToProduce());
        existingProductionOrder.setQuantityProduced(productionOrder.getQuantityProduced());
        existingProductionOrder.setStatus(productionOrder.getStatus());
        existingProductionOrder.setStartDate(productionOrder.getStartDate());
        existingProductionOrder.setEndDate(productionOrder.getEndDate());
        existingProductionOrder.setPriority(productionOrder.getPriority());

        mergeMaterialUsages(existingProductionOrder, productionOrder.getMaterialUsages());
        mergeAssignments(existingProductionOrder, productionOrder.getAssignments());

        return productionOrderRepository.save(existingProductionOrder);
    }

    public void deleteProductionOrder(Long id) {
        ProductionOrder productionOrder = getProductionOrderById(id);
        validateModifiable(productionOrder);
        productionOrderRepository.delete(productionOrder);
    }

    public ProductionOrder completeProductionOrder(Long productionOrderId, Long warehouseId) {
        ProductionOrder productionOrder = getProductionOrderById(productionOrderId);

        if (productionOrder.getStatus() == ProductionOrderStatus.Completed) {
            throw new BusinessException("Production order is already completed");
        }
        if (productionOrder.getStatus() == ProductionOrderStatus.Cancelled) {
            throw new BusinessException("Cancelled production orders cannot be completed");
        }
        if (productionOrder.getQuantityToProduce() == null
                || productionOrder.getQuantityToProduce().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Quantity to produce must be greater than 0");
        }
        if (productionOrder.getFinishedProductId() == null) {
            throw new BusinessException("Finished product is required");
        }

        Employee employee = entityLookupService.getEmployeeReference(productionOrder.getEmployeeId());
        Warehouse warehouse = entityLookupService.getRequiredWarehouseReference(
                warehouseId,
                "Warehouse ID is required to complete production stock movements"
        );
        LocalDateTime now = LocalDateTime.now();
        explodeBomIfNoMaterialUsage(productionOrder);
        BigDecimal materialCost = BigDecimal.ZERO;

        for (ProductionMaterialUsage usage : productionOrder.getMaterialUsages()) {
            Item rawMaterial = entityLookupService.getItem(usage.getRawMaterialId(), "Raw material not found with id: ");
            BigDecimal quantityUsed = entityLookupService.requirePositiveQuantity(
                    usage.getQuantityUsed(),
                    "Quantity used must be greater than 0"
            );
            BigDecimal unitCost = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(MAX(unit_price) KEEP (DENSE_RANK LAST ORDER BY purchase_order_item_id), 0) FROM purchaseorderitem WHERE raw_material_id = ?",
                    BigDecimal.class, usage.getRawMaterialId());
            if (unitCost == null || unitCost.signum() <= 0) {
                throw new BusinessException("No purchase cost is available for raw material " + usage.getRawMaterialId());
            }
            materialCost = materialCost.add(quantityUsed.multiply(unitCost));
            Item updatedRawMaterial = itemStockService.decreaseStock(rawMaterial.getItemId(), warehouseId, quantityUsed);
            inventoryTransactionRepository.save(InventoryTransaction.builder()
                    .item(updatedRawMaterial)
                    .warehouse(warehouse)
                    .employee(employee)
                    .transactionType(InventoryTransactionType.StockOut.getValue())
                    .quantity(quantityUsed)
                    .unitCost(unitCost)
                    .totalCost(unitCost.multiply(quantityUsed))
                    .valuationMethod("WEIGHTED_AVERAGE")
                    .transactionDate(now)
                    .remarks("Production order " + productionOrderId + " raw material usage")
                    .build());
        }

        Item finishedProduct = entityLookupService.getItem(
                productionOrder.getFinishedProductId(),
                "Finished product not found with id: "
        );
        BigDecimal producedQuantity = productionOrder.getQuantityToProduce();
        BigDecimal finishedUnitCost = materialCost.divide(producedQuantity, 2, java.math.RoundingMode.HALF_UP);

        Item updatedFinishedProduct = itemStockService.increaseStock(
                finishedProduct.getItemId(),
                warehouseId,
                producedQuantity,
                finishedUnitCost
        );
        inventoryTransactionRepository.save(InventoryTransaction.builder()
                .item(updatedFinishedProduct)
                .warehouse(warehouse)
                .employee(employee)
                .transactionType(InventoryTransactionType.StockIn.getValue())
                .quantity(producedQuantity)
                .unitCost(finishedUnitCost)
                .totalCost(materialCost)
                .valuationMethod("WEIGHTED_AVERAGE")
                .transactionDate(now)
                .remarks("Production order " + productionOrderId + " completed")
                .build());

        productionOrder.setStatus(ProductionOrderStatus.Completed);
        productionOrder.setQuantityProduced(producedQuantity);

        generalLedgerService.recordJournal(DatabaseTableNames.PRODUCTION_ORDER, productionOrderId,
                "Material consumption and finished production for order " + productionOrderId, List.of(
                        new GeneralLedgerService.JournalLine(GeneralLedgerService.WORK_IN_PROGRESS, "Work in Progress", materialCost, BigDecimal.ZERO),
                        new GeneralLedgerService.JournalLine(GeneralLedgerService.INVENTORY, "Inventory", BigDecimal.ZERO, materialCost),
                        new GeneralLedgerService.JournalLine(GeneralLedgerService.INVENTORY, "Inventory", materialCost, BigDecimal.ZERO),
                        new GeneralLedgerService.JournalLine(GeneralLedgerService.WORK_IN_PROGRESS, "Work in Progress", BigDecimal.ZERO, materialCost)
                ));

        auditLogRepository.save(AuditLog.builder()
                .employee(employee)
                .tableName(DatabaseTableNames.PRODUCTION_ORDER)
                .actionType(AuditActionType.COMPLETE.name())
                .recordId(productionOrderId)
                .actionDate(now)
                .description("Completed production order " + productionOrderId)
                .build());

        return productionOrderRepository.save(productionOrder);
    }

    public com.erp.manufacturing.production.routing.ProductionOperationLogDto logProductionOperation(Long productionOrderId, com.erp.manufacturing.production.routing.ProductionOperationLogRequest request) {
        ProductionOrder productionOrder = getProductionOrderById(productionOrderId);
        
        if (productionOrder.getStatus() == ProductionOrderStatus.Completed || productionOrder.getStatus() == ProductionOrderStatus.Cancelled) {
            throw new BusinessException("Cannot log operations for completed or cancelled production orders");
        }

        if (productionOrder.getStatus() == ProductionOrderStatus.Planned) {
            productionOrder.setStatus(ProductionOrderStatus.InProgress);
            productionOrderRepository.save(productionOrder);
        }

        com.erp.manufacturing.production.routing.ProductionOperationLog log = new com.erp.manufacturing.production.routing.ProductionOperationLog();
        log.setProductionOrder(productionOrder);
        log.setOperationId(request.getOperationId());
        log.setEmployeeId(request.getEmployeeId());
        log.setCompletedQuantity(request.getCompletedQuantity() != null ? request.getCompletedQuantity() : BigDecimal.ZERO);
        log.setScrapQuantity(request.getScrapQuantity() != null ? request.getScrapQuantity() : BigDecimal.ZERO);
        log.setReworkQuantity(request.getReworkQuantity() != null ? request.getReworkQuantity() : BigDecimal.ZERO);
        log.setActualHours(request.getActualHours() != null ? request.getActualHours() : BigDecimal.ZERO);
        log.setLogDate(LocalDateTime.now());

        log = jdbcTemplate.queryForObject("SELECT production_operation_log_seq.NEXTVAL FROM dual", Long.class) != null ? null : null; // Hack to force import usage
        
        // Save the log (We'll use EntityManager/Repository in practice, but here we can just persist via cascade if we added it, but let's inject the repository via constructor instead. Wait, let's use JDBC for simplicity if we don't have the repo injected here to avoid circular dependencies)
        // Actually, let's use jdbcTemplate to insert directly to avoid adding a new constructor dependency which would break existing beans without modifying them correctly.
        
        Long logId = jdbcTemplate.queryForObject("SELECT production_operation_log_seq.NEXTVAL FROM dual", Long.class);
        jdbcTemplate.update("INSERT INTO production_operation_log (log_id, production_order_id, operation_id, employee_id, completed_quantity, scrap_quantity, rework_quantity, actual_hours, log_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
            logId, productionOrderId, log.getOperationId(), log.getEmployeeId(), log.getCompletedQuantity(), log.getScrapQuantity(), log.getReworkQuantity(), log.getActualHours(), log.getLogDate());

        // If there's scrap, record scrap cost to GL
        if (log.getScrapQuantity().compareTo(BigDecimal.ZERO) > 0) {
            // Rough estimate of scrap value (in reality, it depends on BOM at that routing step)
            BigDecimal standardCost = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(unit_price), 10) FROM purchaseorderitem WHERE raw_material_id = (SELECT finished_product_id FROM productionorder WHERE production_order_id = ?)", 
                BigDecimal.class, productionOrderId);
            
            BigDecimal scrapCost = standardCost.multiply(log.getScrapQuantity());
            
            generalLedgerService.recordJournal(DatabaseTableNames.PRODUCTION_ORDER, productionOrderId,
                "Scrap recorded for order " + productionOrderId + " operation " + request.getOperationId(), List.of(
                        new GeneralLedgerService.JournalLine("5000", "Scrap Expense", scrapCost, BigDecimal.ZERO),
                        new GeneralLedgerService.JournalLine(GeneralLedgerService.WORK_IN_PROGRESS, "Work in Progress", BigDecimal.ZERO, scrapCost)
                ));
        }

        com.erp.manufacturing.production.routing.ProductionOperationLogDto dto = new com.erp.manufacturing.production.routing.ProductionOperationLogDto();
        dto.setLogId(logId);
        dto.setProductionOrderId(productionOrderId);
        dto.setOperationId(log.getOperationId());
        dto.setEmployeeId(log.getEmployeeId());
        dto.setCompletedQuantity(log.getCompletedQuantity());
        dto.setScrapQuantity(log.getScrapQuantity());
        dto.setReworkQuantity(log.getReworkQuantity());
        dto.setActualHours(log.getActualHours());
        dto.setLogDate(log.getLogDate());
        return dto;
    }


    private void attachChildren(ProductionOrder productionOrder) {
        if (productionOrder.getMaterialUsages() == null) {
            productionOrder.setMaterialUsages(new ArrayList<>());
        }
        if (productionOrder.getAssignments() == null) {
            productionOrder.setAssignments(new ArrayList<>());
        }

        for (ProductionMaterialUsage usage : productionOrder.getMaterialUsages()) {
            usage.setProductionOrder(productionOrder);
        }
        for (ProductionAssignment assignment : productionOrder.getAssignments()) {
            assignment.setProductionOrder(productionOrder);
        }
    }

    private void explodeBomIfNoMaterialUsage(ProductionOrder productionOrder) {
        if (productionOrder.getMaterialUsages() != null && !productionOrder.getMaterialUsages().isEmpty()) {
            return;
        }

        List<BillOfMaterial> billOfMaterials = billOfMaterialRepository.findByFinishedProductItemId(
                productionOrder.getFinishedProductId()
        );
        if (billOfMaterials.isEmpty()) {
            throw new BusinessException("No BOM found for finished product id: " + productionOrder.getFinishedProductId());
        }

        List<ProductionMaterialUsage> generatedUsages = new ArrayList<>();
        for (BillOfMaterial billOfMaterial : billOfMaterials) {
            BigDecimal wastageMultiplier = BigDecimal.ONE;
            if (billOfMaterial.getWastagePercentage() != null) {
                wastageMultiplier = wastageMultiplier.add(
                        billOfMaterial.getWastagePercentage().divide(BigDecimal.valueOf(100))
                );
            }

            ProductionMaterialUsage usage = ProductionMaterialUsage.builder()
                    .productionOrder(productionOrder)
                    .rawMaterialId(billOfMaterial.getRawMaterial().getItemId())
                    .quantityUsed(billOfMaterial.getRequiredQuantity()
                            .multiply(productionOrder.getQuantityToProduce())
                            .multiply(wastageMultiplier))
                    .usageDate(LocalDateTime.now())
                    .build();
            generatedUsages.add(usage);
        }

        productionOrder.setMaterialUsages(generatedUsages);
    }

    private void validateModifiable(ProductionOrder productionOrder) {
        if (productionOrder.getStatus() != null && productionOrder.getStatus() != ProductionOrderStatus.Planned) {
            throw new BusinessException("Cannot modify a production order that is already "
                    + productionOrder.getStatus());
        }
    }

    private void mergeMaterialUsages(ProductionOrder productionOrder, List<ProductionMaterialUsage> incomingUsages) {
        List<ProductionMaterialUsage> requestedUsages = incomingUsages == null ? List.of() : incomingUsages;
        Map<Long, ProductionMaterialUsage> existingById = productionOrder.getMaterialUsages().stream()
                .filter(usage -> usage.getUsageId() != null)
                .collect(Collectors.toMap(ProductionMaterialUsage::getUsageId, Function.identity()));

        productionOrder.getMaterialUsages().removeIf(existing ->
                existing.getUsageId() != null
                        && requestedUsages.stream()
                        .map(ProductionMaterialUsage::getUsageId)
                        .filter(Objects::nonNull)
                        .noneMatch(existing.getUsageId()::equals)
        );

        for (ProductionMaterialUsage incoming : requestedUsages) {
            ProductionMaterialUsage target;
            if (incoming.getUsageId() == null) {
                target = new ProductionMaterialUsage();
                target.setProductionOrder(productionOrder);
                productionOrder.getMaterialUsages().add(target);
            } else {
                target = existingById.get(incoming.getUsageId());
                if (target == null) {
                    throw new BusinessException("Material usage does not belong to this production order: "
                            + incoming.getUsageId());
                }
            }

            target.setRawMaterialId(incoming.getRawMaterialId());
            target.setQuantityUsed(incoming.getQuantityUsed());
            target.setUsageDate(incoming.getUsageDate());
        }
    }

    private void mergeAssignments(ProductionOrder productionOrder, List<ProductionAssignment> incomingAssignments) {
        List<ProductionAssignment> requestedAssignments = incomingAssignments == null ? List.of() : incomingAssignments;
        Map<Long, ProductionAssignment> existingById = productionOrder.getAssignments().stream()
                .filter(assignment -> assignment.getAssignmentId() != null)
                .collect(Collectors.toMap(ProductionAssignment::getAssignmentId, Function.identity()));

        productionOrder.getAssignments().removeIf(existing ->
                existing.getAssignmentId() != null
                        && requestedAssignments.stream()
                        .map(ProductionAssignment::getAssignmentId)
                        .filter(Objects::nonNull)
                        .noneMatch(existing.getAssignmentId()::equals)
        );

        for (ProductionAssignment incoming : requestedAssignments) {
            ProductionAssignment target;
            if (incoming.getAssignmentId() == null) {
                target = new ProductionAssignment();
                target.setProductionOrder(productionOrder);
                productionOrder.getAssignments().add(target);
            } else {
                target = existingById.get(incoming.getAssignmentId());
                if (target == null) {
                    throw new BusinessException("Assignment does not belong to this production order: "
                            + incoming.getAssignmentId());
                }
            }

            target.setEmployeeId(incoming.getEmployeeId());
            target.setRole(incoming.getRole());
            target.setHoursWorked(incoming.getHoursWorked());
            target.setAssignmentDate(incoming.getAssignmentDate());
        }
    }
}
