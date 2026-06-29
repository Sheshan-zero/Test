package com.erp.manufacturing.production.routing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductionOperationLogRepository extends JpaRepository<ProductionOperationLog, Long> {
    List<ProductionOperationLog> findByProductionOrder_ProductionOrderId(Long productionOrderId);
}
