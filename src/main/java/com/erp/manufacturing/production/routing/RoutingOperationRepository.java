package com.erp.manufacturing.production.routing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RoutingOperationRepository extends JpaRepository<RoutingOperation, Long> {
}
