package com.erp.manufacturing.production.routing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoutingRepository extends JpaRepository<Routing, Long> {
    List<Routing> findByFinishedProductItemId(Long finishedProductItemId);
}
