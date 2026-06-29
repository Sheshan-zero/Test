package com.erp.manufacturing.inventorybalance;

import com.erp.manufacturing.common.BusinessException;
import com.erp.manufacturing.item.Item;
import com.erp.manufacturing.warehouse.Warehouse;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class InventoryBalanceService {

    private final InventoryBalanceRepository inventoryBalanceRepository;
    private final EntityManager entityManager;

    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryBalance increaseStock(Long itemId, Long warehouseId, BigDecimal quantity) {
        return increaseStock(itemId, warehouseId, quantity, null);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryBalance increaseStock(Long itemId, Long warehouseId, BigDecimal quantity, BigDecimal unitCost) {
        InventoryBalance balance = getOrCreateBalance(itemId, warehouseId);
        BigDecimal receivedQuantity = requirePositive(quantity);
        BigDecimal currentQuantity = nonNull(balance.getQuantityOnHand());
        BigDecimal newQuantity = currentQuantity.add(receivedQuantity);

        balance.setQuantityOnHand(newQuantity);
        applyCost(balance, currentQuantity, receivedQuantity, unitCost);
        return inventoryBalanceRepository.save(balance);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryBalance decreaseStock(Long itemId, Long warehouseId, BigDecimal quantity) {
        InventoryBalance balance = getOrCreateBalance(itemId, warehouseId);
        BigDecimal issuedQuantity = requirePositive(quantity);

        if (getAvailableQuantity(balance).compareTo(issuedQuantity) < 0) {
            throw new BusinessException("Insufficient available warehouse stock for item id: "
                    + itemId + " in warehouse id: " + warehouseId);
        }

        balance.setQuantityOnHand(nonNull(balance.getQuantityOnHand()).subtract(issuedQuantity));
        refreshInventoryValue(balance);
        return inventoryBalanceRepository.save(balance);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void transferStock(Long itemId, Long fromWarehouseId, Long toWarehouseId, BigDecimal quantity) {
        if (fromWarehouseId != null && fromWarehouseId.equals(toWarehouseId)) {
            throw new BusinessException("Transfer destination warehouse must be different from source warehouse");
        }
        InventoryBalance source = decreaseStock(itemId, fromWarehouseId, quantity);
        increaseStock(itemId, toWarehouseId, quantity, source.getAverageUnitCost());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryBalance reserveStock(Long itemId, Long warehouseId, BigDecimal quantity) {
        InventoryBalance balance = getOrCreateBalance(itemId, warehouseId);
        BigDecimal reservationQuantity = requirePositive(quantity);
        if (getAvailableQuantity(balance).compareTo(reservationQuantity) < 0) {
            throw new BusinessException("Insufficient available warehouse stock to reserve item id: "
                    + itemId + " in warehouse id: " + warehouseId);
        }

        balance.setQuantityReserved(nonNull(balance.getQuantityReserved()).add(reservationQuantity));
        return inventoryBalanceRepository.save(balance);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryBalance releaseReservation(Long itemId, Long warehouseId, BigDecimal quantity) {
        InventoryBalance balance = getOrCreateBalance(itemId, warehouseId);
        BigDecimal releaseQuantity = requirePositive(quantity);
        BigDecimal reservedQuantity = nonNull(balance.getQuantityReserved());
        if (reservedQuantity.compareTo(releaseQuantity) < 0) {
            throw new BusinessException("Cannot release more reserved stock than exists for item id: "
                    + itemId + " in warehouse id: " + warehouseId);
        }

        balance.setQuantityReserved(reservedQuantity.subtract(releaseQuantity));
        return inventoryBalanceRepository.save(balance);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public InventoryBalance setPhysicalCount(Long itemId, Long warehouseId, BigDecimal countedQuantity) {
        if (countedQuantity == null || countedQuantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("Counted quantity cannot be negative");
        }
        InventoryBalance balance = getOrCreateBalance(itemId, warehouseId);
        if (countedQuantity.compareTo(nonNull(balance.getQuantityReserved())) < 0) {
            throw new BusinessException("Counted quantity cannot be below reserved stock for item id: "
                    + itemId + " in warehouse id: " + warehouseId);
        }
        balance.setQuantityOnHand(countedQuantity);
        balance.setLastCountedAt(LocalDateTime.now());
        refreshInventoryValue(balance);
        return inventoryBalanceRepository.save(balance);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal getTotalOnHand(Long itemId) {
        if (itemId == null) {
            throw new BusinessException("Item ID is required for stock summary");
        }
        return nonNull(inventoryBalanceRepository.sumQuantityOnHandByItemId(itemId));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal getQuantityOnHand(Long itemId, Long warehouseId) {
        return nonNull(getOrCreateBalance(itemId, warehouseId).getQuantityOnHand());
    }

    private InventoryBalance getOrCreateBalance(Long itemId, Long warehouseId) {
        if (itemId == null) {
            throw new BusinessException("Item ID is required for warehouse stock update");
        }
        if (warehouseId == null) {
            throw new BusinessException("Warehouse ID is required for stock movement");
        }

        return inventoryBalanceRepository
                .findByItemItemIdAndWarehouseWarehouseId(itemId, warehouseId)
                .orElseGet(() -> InventoryBalance.builder()
                        .item(entityManager.getReference(Item.class, itemId))
                        .warehouse(entityManager.getReference(Warehouse.class, warehouseId))
                        .quantityOnHand(BigDecimal.ZERO)
                        .quantityReserved(BigDecimal.ZERO)
                        .averageUnitCost(BigDecimal.ZERO)
                        .inventoryValue(BigDecimal.ZERO)
                        .build());
    }

    private BigDecimal requirePositive(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Stock quantity must be greater than 0");
        }
        return quantity;
    }

    private BigDecimal getAvailableQuantity(InventoryBalance balance) {
        return nonNull(balance.getQuantityOnHand()).subtract(nonNull(balance.getQuantityReserved()));
    }

    private void applyCost(
            InventoryBalance balance,
            BigDecimal currentQuantity,
            BigDecimal receivedQuantity,
            BigDecimal unitCost
    ) {
        if (unitCost != null) {
            if (unitCost.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("Unit cost cannot be negative");
            }
            BigDecimal newValue = nonNull(balance.getInventoryValue()).add(receivedQuantity.multiply(unitCost));
            balance.setInventoryValue(newValue.setScale(2, RoundingMode.HALF_UP));
            balance.setAverageUnitCost(newValue.divide(balance.getQuantityOnHand(), 2, RoundingMode.HALF_UP));
            return;
        }

        if (currentQuantity.compareTo(BigDecimal.ZERO) == 0) {
            balance.setAverageUnitCost(nonNull(balance.getAverageUnitCost()));
        }
        refreshInventoryValue(balance);
    }

    private void refreshInventoryValue(InventoryBalance balance) {
        BigDecimal value = nonNull(balance.getQuantityOnHand()).multiply(nonNull(balance.getAverageUnitCost()));
        balance.setInventoryValue(value.setScale(2, RoundingMode.HALF_UP));
    }

    private BigDecimal nonNull(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
