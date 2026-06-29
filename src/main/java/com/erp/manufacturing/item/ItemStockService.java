package com.erp.manufacturing.item;

import com.erp.manufacturing.common.BusinessException;
import com.erp.manufacturing.common.ResourceNotFoundException;
import com.erp.manufacturing.inventorybalance.InventoryBalanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ItemStockService {

    private final ItemRepository itemRepository;
    private final InventoryBalanceService inventoryBalanceService;

    @Transactional
    public Item increaseStock(Long itemId, BigDecimal quantity) {
        throw new BusinessException("Warehouse ID is required for stock movement");
    }

    @Transactional
    public Item increaseStock(Long itemId, Long warehouseId, BigDecimal quantity) {
        return increaseStock(itemId, warehouseId, quantity, null);
    }

    @Transactional
    public Item increaseStock(Long itemId, Long warehouseId, BigDecimal quantity, BigDecimal unitCost) {
        requirePositiveQuantity(quantity);
        inventoryBalanceService.increaseStock(itemId, warehouseId, quantity, unitCost);
        return syncCurrentStockFromWarehouseBalances(itemId);
    }

    @Transactional
    public Item decreaseStock(Long itemId, BigDecimal quantity) {
        throw new BusinessException("Warehouse ID is required for stock movement");
    }

    @Transactional
    public Item decreaseStock(Long itemId, Long warehouseId, BigDecimal quantity) {
        requirePositiveQuantity(quantity);
        inventoryBalanceService.decreaseStock(itemId, warehouseId, quantity);
        return syncCurrentStockFromWarehouseBalances(itemId);
    }

    @Transactional
    public Item transferStock(Long itemId, Long fromWarehouseId, Long toWarehouseId, BigDecimal quantity) {
        requirePositiveQuantity(quantity);
        inventoryBalanceService.transferStock(itemId, fromWarehouseId, toWarehouseId, quantity);
        return syncCurrentStockFromWarehouseBalances(itemId);
    }

    @Transactional
    public Item reserveStock(Long itemId, Long warehouseId, BigDecimal quantity) {
        requirePositiveQuantity(quantity);
        inventoryBalanceService.reserveStock(itemId, warehouseId, quantity);
        return syncCurrentStockFromWarehouseBalances(itemId);
    }

    @Transactional
    public Item releaseReservation(Long itemId, Long warehouseId, BigDecimal quantity) {
        requirePositiveQuantity(quantity);
        inventoryBalanceService.releaseReservation(itemId, warehouseId, quantity);
        return syncCurrentStockFromWarehouseBalances(itemId);
    }

    @Transactional
    public Item setPhysicalCount(Long itemId, Long warehouseId, BigDecimal countedQuantity) {
        inventoryBalanceService.setPhysicalCount(itemId, warehouseId, countedQuantity);
        return syncCurrentStockFromWarehouseBalances(itemId);
    }

    @Transactional
    public Item syncCurrentStockFromWarehouseBalances(Long itemId) {
        if (itemId == null) {
            throw new BusinessException("Item ID is required for stock update");
        }

        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with id: " + itemId));
        item.setCurrentStock(inventoryBalanceService.getTotalOnHand(itemId));
        return itemRepository.save(item);
    }

    private BigDecimal requirePositiveQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Stock quantity must be greater than 0");
        }
        return quantity;
    }
}
